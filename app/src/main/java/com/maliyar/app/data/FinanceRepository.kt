package com.maliyar.app.data

import androidx.room.withTransaction
import com.maliyar.app.util.Presets
import com.maliyar.app.util.RecurringSchedule
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import kotlin.math.abs

class FinanceRepository(private val db: MaliyarDatabase) {

    private val dao = db.financeDao()

    val accounts: Flow<List<AccountEntity>> = dao.observeAccounts()
    val categories: Flow<List<CategoryEntity>> = dao.observeCategories()
    val transactions: Flow<List<TransactionEntity>> = dao.observeTransactions()
    val budgets: Flow<List<BudgetEntity>> = dao.observeBudgets()
    val recurring: Flow<List<RecurringEntity>> = dao.observeRecurring()

    suspend fun seedDefaults() {
        if (dao.countAccounts() == 0) {
            dao.insertAccount(
                AccountEntity(
                    name = "نقدی",
                    initialBalance = 0,
                    color = Presets.accountColors.first(),
                ),
            )
        }
        if (dao.countCategories() == 0) {
            dao.insertCategories(Presets.defaultCategories())
        }
    }

    // ---- Transactions ----

    suspend fun saveTransaction(transaction: TransactionEntity) {
        val normalized = normalizeTransaction(transaction) ?: return
        if (normalized.id == 0L) dao.insertTransaction(normalized) else dao.updateTransaction(normalized)
    }

    suspend fun deleteTransaction(transaction: TransactionEntity) = dao.deleteTransaction(transaction)

    suspend fun restoreTransaction(transaction: TransactionEntity) {
        dao.insertTransaction(transaction)
    }

    private fun normalizeTransaction(transaction: TransactionEntity): TransactionEntity? {
        val amount = abs(transaction.amount)
        val note = transaction.note.take(200)
        return when (transaction.type) {
            TYPE_TRANSFER -> {
                val destination = transaction.transferAccountId ?: return null
                if (destination == transaction.accountId) return null
                transaction.copy(
                    amount = amount,
                    categoryId = 0,
                    note = note,
                    transferAccountId = destination,
                )
            }
            TYPE_INCOME, TYPE_EXPENSE -> transaction.copy(
                amount = amount,
                note = note,
                transferAccountId = null,
            )
            else -> null
        }
    }

    // ---- Accounts ----

    suspend fun addAccount(name: String, initialBalance: Long, color: Int) {
        dao.insertAccount(AccountEntity(name = name.trim(), initialBalance = initialBalance, color = color))
    }

    suspend fun updateAccount(account: AccountEntity) = dao.updateAccount(account)

    /**
     * Deletes an account when it is not the last account, has no transactions
     * (as source or transfer destination) and is not used by a recurring rule.
     */
    suspend fun deleteAccount(account: AccountEntity): Boolean {
        if (dao.countAccounts() <= 1) return false
        if (dao.countTransactionsForAccount(account.id) > 0) return false
        if (dao.countRecurringForAccount(account.id) > 0) return false
        dao.deleteAccount(account)
        return true
    }

    // ---- Categories ----

    suspend fun addCategory(name: String, type: String, icon: String, color: Int) {
        dao.insertCategory(CategoryEntity(name = name.trim(), type = type, icon = icon, color = color))
    }

    suspend fun updateCategory(category: CategoryEntity) = dao.updateCategory(category)

    /**
     * Deletes a category and moves its transactions and recurring rules to the fallback
     * ("سایر") category of the same type. Its monthly budget is removed.
     * Fallback categories cannot be deleted.
     */
    suspend fun deleteCategory(category: CategoryEntity): Boolean {
        if (category.isFallback) return false
        val fallback = dao.getCategories().firstOrNull { it.type == category.type && it.isFallback } ?: return false
        db.withTransaction {
            dao.reassignCategory(category.id, fallback.id)
            dao.reassignRecurringCategory(category.id, fallback.id)
            dao.deleteBudgetForCategory(category.id)
            dao.deleteCategory(category)
        }
        return true
    }

    // ---- Budgets ----

    /** Sets the monthly budget for [categoryId]; a non-positive amount removes it. */
    suspend fun setBudget(categoryId: Long, amount: Long) {
        if (amount <= 0L) {
            dao.deleteBudgetForCategory(categoryId)
            return
        }
        val existing = dao.getBudgetForCategory(categoryId)
        if (existing == null) {
            dao.insertBudget(BudgetEntity(categoryId = categoryId, amount = amount))
        } else {
            dao.updateBudget(existing.copy(amount = amount))
        }
    }

    suspend fun removeBudget(categoryId: Long) = dao.deleteBudgetForCategory(categoryId)

    // ---- Recurring ----

    suspend fun saveRecurring(rule: RecurringEntity) {
        val normalized = normalizeRecurring(rule) ?: return
        if (normalized.id == 0L) dao.insertRecurring(normalized) else dao.updateRecurring(normalized)
    }

    suspend fun deleteRecurring(rule: RecurringEntity) = dao.deleteRecurring(rule)

    private fun normalizeRecurring(rule: RecurringEntity): RecurringEntity? {
        val amount = abs(rule.amount)
        if (amount <= 0L) return null
        val note = rule.note.take(200)
        val day = rule.dayOfMonth.coerceIn(1, 31)
        return when (rule.type) {
            TYPE_TRANSFER -> {
                val destination = rule.transferAccountId ?: return null
                if (destination == rule.accountId) return null
                rule.copy(
                    amount = amount,
                    categoryId = 0,
                    transferAccountId = destination,
                    note = note,
                    dayOfMonth = day,
                )
            }
            TYPE_INCOME, TYPE_EXPENSE -> rule.copy(
                amount = amount,
                transferAccountId = null,
                note = note,
                dayOfMonth = day,
            )
            else -> null
        }
    }

    /**
     * Inserts all due occurrences of enabled recurring rules up to [today] and advances
     * each rule to its next occurrence. Runs atomically. Returns the number of inserted
     * transactions.
     */
    suspend fun generateDueRecurring(today: LocalDate = LocalDate.now()): Int {
        val todayEpochDay = today.toEpochDay()
        return db.withTransaction {
            val due = dao.getDueRecurring(todayEpochDay)
            if (due.isEmpty()) return@withTransaction 0

            val accountIds = dao.getAccounts().map { it.id }.toSet()
            val categories = dao.getCategories().associateBy { it.id }
            val now = System.currentTimeMillis()
            var inserted = 0

            for (rule in due) {
                val destination = rule.transferAccountId
                val referencesValid = when (rule.type) {
                    TYPE_TRANSFER ->
                        rule.accountId in accountIds &&
                            destination != null && destination in accountIds && destination != rule.accountId
                    TYPE_INCOME, TYPE_EXPENSE ->
                        rule.accountId in accountIds && categories[rule.categoryId]?.type == rule.type
                    else -> false
                }
                if (rule.amount <= 0L || !referencesValid) {
                    // References were broken by external data; disable instead of failing forever.
                    dao.updateRecurring(rule.copy(enabled = false))
                    continue
                }

                val (occurrences, nextEpochDay) = RecurringSchedule.dueOccurrences(
                    nextEpochDay = rule.nextEpochDay,
                    dayOfMonth = rule.dayOfMonth,
                    todayEpochDay = todayEpochDay,
                )
                if (occurrences.isEmpty()) continue

                for (day in occurrences) {
                    dao.insertTransaction(
                        TransactionEntity(
                            type = rule.type,
                            amount = rule.amount,
                            categoryId = if (rule.type == TYPE_TRANSFER) 0L else rule.categoryId,
                            accountId = rule.accountId,
                            note = rule.note,
                            dateEpochDay = day,
                            createdAt = now + inserted,
                            transferAccountId = if (rule.type == TYPE_TRANSFER) rule.transferAccountId else null,
                        ),
                    )
                    inserted++
                }
                dao.updateRecurring(rule.copy(nextEpochDay = nextEpochDay))
            }
            inserted
        }
    }

    // ---- Backup ----

    suspend fun getAccounts(): List<AccountEntity> = dao.getAccounts()

    suspend fun getCategories(): List<CategoryEntity> = dao.getCategories()

    suspend fun getTransactions(): List<TransactionEntity> = dao.getTransactions()

    suspend fun getBudgets(): List<BudgetEntity> = dao.getBudgets()

    suspend fun getRecurring(): List<RecurringEntity> = dao.getRecurring()

    /**
     * Replaces all local data with the content of a backup (inside a single transaction).
     * Invalid references are repaired so the database stays consistent.
     */
    suspend fun replaceAll(
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity> = emptyList(),
        recurring: List<RecurringEntity> = emptyList(),
    ) {
        require(accounts.isNotEmpty()) { "Backup has no accounts" }
        db.withTransaction {
            dao.clearRecurring()
            dao.clearBudgets()
            dao.clearTransactions()
            dao.clearCategories()
            dao.clearAccounts()

            val fixedCategories = ensureFallbacks(categories)
            dao.insertAccounts(accounts)
            dao.insertCategories(fixedCategories)

            val accountIds = accounts.map { it.id }.toSet()
            val firstAccountId = accounts.first().id
            val categoryById = fixedCategories.associateBy { it.id }
            val fallbackByType = fixedCategories.filter { it.isFallback }.associate { it.type to it.id }
            val firstByType = fixedCategories.groupBy { it.type }.mapValues { it.value.first().id }

            fun resolveDestination(sourceId: Long, requested: Long?): Long? {
                if (requested != null && requested in accountIds && requested != sourceId) return requested
                return accounts.firstOrNull { it.id != sourceId }?.id
            }

            val fixedTransactions = transactions.mapNotNull { tx ->
                val accountId = if (tx.accountId in accountIds) tx.accountId else firstAccountId
                when (tx.type) {
                    TYPE_TRANSFER -> {
                        val destination = resolveDestination(accountId, tx.transferAccountId)
                            ?: return@mapNotNull null
                        tx.copy(
                            type = TYPE_TRANSFER,
                            amount = abs(tx.amount),
                            accountId = accountId,
                            categoryId = 0,
                            transferAccountId = destination,
                            note = tx.note.take(200),
                        )
                    }
                    else -> {
                        val type = if (tx.type == TYPE_INCOME) TYPE_INCOME else TYPE_EXPENSE
                        val categoryId = if (categoryById[tx.categoryId]?.type == type) {
                            tx.categoryId
                        } else {
                            fallbackByType[type] ?: firstByType[type] ?: return@mapNotNull null
                        }
                        tx.copy(
                            type = type,
                            amount = abs(tx.amount),
                            accountId = accountId,
                            categoryId = categoryId,
                            transferAccountId = null,
                            note = tx.note.take(200),
                        )
                    }
                }
            }
            dao.insertTransactions(fixedTransactions)

            val expenseCategoryIds = fixedCategories.filter { it.type == TYPE_EXPENSE }.map { it.id }.toSet()
            val seenBudgetCategories = HashSet<Long>()
            val fixedBudgets = budgets.mapNotNull { budget ->
                if (budget.categoryId !in expenseCategoryIds) return@mapNotNull null
                if (budget.amount <= 0L) return@mapNotNull null
                if (!seenBudgetCategories.add(budget.categoryId)) return@mapNotNull null
                BudgetEntity(
                    categoryId = budget.categoryId,
                    amount = budget.amount,
                    createdAt = budget.createdAt,
                )
            }
            if (fixedBudgets.isNotEmpty()) dao.insertBudgets(fixedBudgets)

            val fixedRecurring = recurring.mapNotNull { rule ->
                val type = when (rule.type) {
                    TYPE_INCOME, TYPE_EXPENSE, TYPE_TRANSFER -> rule.type
                    else -> return@mapNotNull null
                }
                val amount = abs(rule.amount)
                if (amount <= 0L) return@mapNotNull null
                val accountId = if (rule.accountId in accountIds) rule.accountId else firstAccountId
                val day = rule.dayOfMonth.coerceIn(1, 31)
                if (type == TYPE_TRANSFER) {
                    val destination = resolveDestination(accountId, rule.transferAccountId)
                        ?: return@mapNotNull null
                    RecurringEntity(
                        type = TYPE_TRANSFER,
                        amount = amount,
                        categoryId = 0,
                        accountId = accountId,
                        transferAccountId = destination,
                        note = rule.note.take(200),
                        dayOfMonth = day,
                        nextEpochDay = rule.nextEpochDay,
                        enabled = rule.enabled,
                        createdAt = rule.createdAt,
                    )
                } else {
                    val categoryId = if (categoryById[rule.categoryId]?.type == type) {
                        rule.categoryId
                    } else {
                        fallbackByType[type] ?: firstByType[type] ?: return@mapNotNull null
                    }
                    RecurringEntity(
                        type = type,
                        amount = amount,
                        categoryId = categoryId,
                        accountId = accountId,
                        transferAccountId = null,
                        note = rule.note.take(200),
                        dayOfMonth = day,
                        nextEpochDay = rule.nextEpochDay,
                        enabled = rule.enabled,
                        createdAt = rule.createdAt,
                    )
                }
            }
            if (fixedRecurring.isNotEmpty()) dao.insertRecurrings(fixedRecurring)
        }
    }

    private fun ensureFallbacks(categories: List<CategoryEntity>): List<CategoryEntity> {
        val result = categories.toMutableList()
        var nextId = (result.maxOfOrNull { it.id } ?: 0L) + 1
        var nextCreatedAt = (result.maxOfOrNull { it.createdAt } ?: 0L) + 1
        for (type in listOf(TYPE_EXPENSE, TYPE_INCOME)) {
            if (result.none { it.type == type && it.isFallback }) {
                result.add(
                    CategoryEntity(
                        id = nextId++,
                        name = "سایر",
                        type = type,
                        icon = "other",
                        color = 0xFF8B8D98.toInt(),
                        isFallback = true,
                        createdAt = nextCreatedAt++,
                    ),
                )
            }
        }
        return result
    }
}
