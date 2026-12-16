package com.maliyar.app.data

import androidx.room.withTransaction
import com.maliyar.app.util.Presets
import kotlinx.coroutines.flow.Flow
import kotlin.math.abs

class FinanceRepository(private val db: MaliyarDatabase) {

    private val dao = db.financeDao()

    val accounts: Flow<List<AccountEntity>> = dao.observeAccounts()
    val categories: Flow<List<CategoryEntity>> = dao.observeCategories()
    val transactions: Flow<List<TransactionEntity>> = dao.observeTransactions()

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
        if (transaction.id == 0L) dao.insertTransaction(transaction) else dao.updateTransaction(transaction)
    }

    suspend fun deleteTransaction(transaction: TransactionEntity) = dao.deleteTransaction(transaction)

    suspend fun restoreTransaction(transaction: TransactionEntity) {
        dao.insertTransaction(transaction)
    }

    // ---- Accounts ----

    suspend fun addAccount(name: String, initialBalance: Long, color: Int) {
        dao.insertAccount(AccountEntity(name = name.trim(), initialBalance = initialBalance, color = color))
    }

    suspend fun updateAccount(account: AccountEntity) = dao.updateAccount(account)

    /**
     * Deletes an account when it is not the last account and has no transactions.
     * Returns true on success.
     */
    suspend fun deleteAccount(account: AccountEntity): Boolean {
        if (dao.countAccounts() <= 1) return false
        if (dao.countTransactionsForAccount(account.id) > 0) return false
        dao.deleteAccount(account)
        return true
    }

    // ---- Categories ----

    suspend fun addCategory(name: String, type: String, icon: String, color: Int) {
        dao.insertCategory(CategoryEntity(name = name.trim(), type = type, icon = icon, color = color))
    }

    suspend fun updateCategory(category: CategoryEntity) = dao.updateCategory(category)

    /**
     * Deletes a category and moves its transactions to the fallback ("سایر") category of the same type.
     * Fallback categories cannot be deleted.
     */
    suspend fun deleteCategory(category: CategoryEntity): Boolean {
        if (category.isFallback) return false
        val fallback = dao.getCategories().firstOrNull { it.type == category.type && it.isFallback } ?: return false
        db.withTransaction {
            dao.reassignCategory(category.id, fallback.id)
            dao.deleteCategory(category)
        }
        return true
    }

    // ---- Backup ----

    suspend fun getAccounts(): List<AccountEntity> = dao.getAccounts()

    suspend fun getCategories(): List<CategoryEntity> = dao.getCategories()

    suspend fun getTransactions(): List<TransactionEntity> = dao.getTransactions()

    /**
     * Replaces all local data with the content of a backup (inside a single transaction).
     * Invalid references are repaired so the database stays consistent.
     */
    suspend fun replaceAll(
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
    ) {
        require(accounts.isNotEmpty()) { "Backup has no accounts" }
        db.withTransaction {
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

            val fixedTransactions = transactions.mapNotNull { tx ->
                val type = if (tx.type == TYPE_INCOME) TYPE_INCOME else TYPE_EXPENSE
                val accountId = if (tx.accountId in accountIds) tx.accountId else firstAccountId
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
                    note = tx.note.take(200),
                )
            }
            dao.insertTransactions(fixedTransactions)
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
