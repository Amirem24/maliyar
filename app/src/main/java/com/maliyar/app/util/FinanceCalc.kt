package com.maliyar.app.util

import com.maliyar.app.data.AccountEntity
import com.maliyar.app.data.BudgetEntity
import com.maliyar.app.data.CategoryEntity
import com.maliyar.app.data.TYPE_EXPENSE
import com.maliyar.app.data.TYPE_INCOME
import com.maliyar.app.data.TYPE_TRANSFER
import com.maliyar.app.data.TransactionEntity
import java.time.LocalDate
import kotlin.math.roundToInt

data class AccountBalance(val account: AccountEntity, val balance: Long)

data class MonthSummary(val income: Long, val expense: Long)

data class CategoryExpense(
    val categoryId: Long,
    val name: String,
    val color: Int,
    val icon: String,
    val amount: Long,
    val share: Float,
)

data class BudgetProgress(
    val categoryId: Long,
    val name: String,
    val icon: String,
    val color: Int,
    val budget: Long,
    val spent: Long,
) {
    val remaining: Long get() = budget - spent
    val progress: Float get() = if (budget > 0L) spent.toFloat() / budget else 0f
    val percent: Int get() = (progress * 100).roundToInt()
    val isOver: Boolean get() = spent > budget
}

data class MonthBreakdown(
    val month: JMonth,
    val income: Long,
    val expense: Long,
) {
    val net: Long get() = income - expense
}

data class TransactionUi(
    val tx: TransactionEntity,
    val categoryName: String,
    val categoryIcon: String,
    val categoryColor: Int,
    val accountName: String,
    val transferAccountName: String? = null,
) {
    val isIncome: Boolean get() = tx.type == TYPE_INCOME
    val isExpense: Boolean get() = tx.type == TYPE_EXPENSE
    val isTransfer: Boolean get() = tx.type == TYPE_TRANSFER
}

/** Pure finance calculations, unit tested in FinanceCalcTest. */
object FinanceCalc {

    val transferColor: Int = 0xFF2F6FED.toInt()

    fun balances(accounts: List<AccountEntity>, transactions: List<TransactionEntity>): List<AccountBalance> {
        val deltas = HashMap<Long, Long>()
        for (tx in transactions) {
            when (tx.type) {
                TYPE_INCOME -> deltas[tx.accountId] = (deltas[tx.accountId] ?: 0L) + tx.amount
                TYPE_EXPENSE -> deltas[tx.accountId] = (deltas[tx.accountId] ?: 0L) - tx.amount
                TYPE_TRANSFER -> {
                    deltas[tx.accountId] = (deltas[tx.accountId] ?: 0L) - tx.amount
                    val destination = tx.transferAccountId ?: continue
                    deltas[destination] = (deltas[destination] ?: 0L) + tx.amount
                }
            }
        }
        return accounts.map { account ->
            AccountBalance(account, account.initialBalance + (deltas[account.id] ?: 0L))
        }
    }

    fun totalBalance(accounts: List<AccountEntity>, transactions: List<TransactionEntity>): Long =
        balances(accounts, transactions).sumOf { it.balance }

    fun summarize(transactions: List<TransactionEntity>, range: EpochRange): MonthSummary {
        var income = 0L
        var expense = 0L
        for (tx in transactions) {
            if (tx.dateEpochDay !in range) continue
            when (tx.type) {
                TYPE_INCOME -> income += tx.amount
                TYPE_EXPENSE -> expense += tx.amount
            }
        }
        return MonthSummary(income, expense)
    }

    fun expensesByCategory(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        range: EpochRange,
    ): List<CategoryExpense> {
        val totals = LinkedHashMap<Long, Long>()
        var sum = 0L
        for (tx in transactions) {
            if (tx.type != TYPE_EXPENSE || tx.dateEpochDay !in range) continue
            totals[tx.categoryId] = (totals[tx.categoryId] ?: 0L) + tx.amount
            sum += tx.amount
        }
        if (sum == 0L) return emptyList()
        val byId = categories.associateBy { it.id }
        return totals.map { (categoryId, amount) ->
            val category = byId[categoryId]
            CategoryExpense(
                categoryId = categoryId,
                name = category?.name ?: "سایر",
                color = category?.color ?: 0xFF8B8D98.toInt(),
                icon = category?.icon ?: "other",
                amount = amount,
                share = amount.toFloat() / sum,
            )
        }.sortedByDescending { it.amount }
    }

    /** Total expense per category for all transactions in [range]. */
    fun spendingByCategory(transactions: List<TransactionEntity>, range: EpochRange): Map<Long, Long> {
        val totals = HashMap<Long, Long>()
        for (tx in transactions) {
            if (tx.type != TYPE_EXPENSE || tx.dateEpochDay !in range) continue
            totals[tx.categoryId] = (totals[tx.categoryId] ?: 0L) + tx.amount
        }
        return totals
    }

    /**
     * Monthly budgets with this month's spending. Budgets for missing or non-expense
     * categories are ignored. Sorted by progress (highest first).
     */
    fun budgetProgress(
        budgets: List<BudgetEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        range: EpochRange,
    ): List<BudgetProgress> {
        val spending = spendingByCategory(transactions, range)
        val categoryById = categories.associateBy { it.id }
        return budgets.mapNotNull { budget ->
            val category = categoryById[budget.categoryId] ?: return@mapNotNull null
            if (category.type != TYPE_EXPENSE || budget.amount <= 0L) return@mapNotNull null
            BudgetProgress(
                categoryId = category.id,
                name = category.name,
                icon = category.icon,
                color = category.color,
                budget = budget.amount,
                spent = spending[category.id] ?: 0L,
            )
        }.sortedWith(compareByDescending<BudgetProgress> { it.progress }.thenBy { it.name })
    }

    /**
     * Per-Jalali-month income/expense for all months touched by the inclusive epoch-day range.
     * Months without transactions are included with zeros.
     */
    fun monthlyBreakdown(
        transactions: List<TransactionEntity>,
        startEpochDayInclusive: Long,
        endEpochDayInclusive: Long,
        maxMonths: Int = 600,
    ): List<MonthBreakdown> {
        val from = minOf(startEpochDayInclusive, endEpochDayInclusive)
        val to = maxOf(startEpochDayInclusive, endEpochDayInclusive)
        val rangeStart = from
        val rangeEndExclusive = to + 1
        val firstMonth = Jalali.currentMonth(LocalDate.ofEpochDay(from))
        val lastMonth = Jalali.currentMonth(LocalDate.ofEpochDay(to))
        val result = ArrayList<MonthBreakdown>()
        var month = firstMonth
        while (month <= lastMonth && result.size < maxMonths) {
            val monthRange = month.range()
            val clipped = EpochRange(
                start = maxOf(monthRange.start, rangeStart),
                endExclusive = minOf(monthRange.endExclusive, rangeEndExclusive),
            )
            val summary = summarize(transactions, clipped)
            result.add(MonthBreakdown(month, summary.income, summary.expense))
            month = month.next()
        }
        return result
    }

    fun toUi(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        accounts: List<AccountEntity>,
    ): List<TransactionUi> {
        val categoriesById = categories.associateBy { it.id }
        val accountsById = accounts.associateBy { it.id }
        return transactions.map { tx ->
            if (tx.type == TYPE_TRANSFER) {
                TransactionUi(
                    tx = tx,
                    categoryName = "انتقال",
                    categoryIcon = "transfer",
                    categoryColor = transferColor,
                    accountName = accountsById[tx.accountId]?.name ?: "",
                    transferAccountName = accountsById[tx.transferAccountId]?.name ?: "",
                )
            } else {
                val category = categoriesById[tx.categoryId]
                TransactionUi(
                    tx = tx,
                    categoryName = category?.name ?: "سایر",
                    categoryIcon = category?.icon ?: "other",
                    categoryColor = category?.color ?: 0xFF8B8D98.toInt(),
                    accountName = accountsById[tx.accountId]?.name ?: "",
                )
            }
        }
    }

    /** Percent change between two months; null when there is no meaningful comparison. */
    fun deltaPercent(current: Long, previous: Long): Int? {
        if (previous <= 0L) return null
        return ((current - previous) * 100.0 / previous).roundToInt()
    }
}
