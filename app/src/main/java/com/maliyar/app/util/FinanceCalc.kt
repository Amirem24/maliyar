package com.maliyar.app.util

import com.maliyar.app.data.AccountEntity
import com.maliyar.app.data.CategoryEntity
import com.maliyar.app.data.TYPE_EXPENSE
import com.maliyar.app.data.TYPE_INCOME
import com.maliyar.app.data.TransactionEntity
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

data class TransactionUi(
    val tx: TransactionEntity,
    val categoryName: String,
    val categoryIcon: String,
    val categoryColor: Int,
    val accountName: String,
) {
    val isIncome: Boolean get() = tx.type == TYPE_INCOME
}

/** Pure finance calculations, unit tested in FinanceCalcTest. */
object FinanceCalc {

    fun balances(accounts: List<AccountEntity>, transactions: List<TransactionEntity>): List<AccountBalance> {
        val deltas = HashMap<Long, Long>()
        for (tx in transactions) {
            val signed = if (tx.type == TYPE_INCOME) tx.amount else -tx.amount
            deltas[tx.accountId] = (deltas[tx.accountId] ?: 0L) + signed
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
            if (tx.type == TYPE_INCOME) income += tx.amount else expense += tx.amount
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

    fun toUi(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        accounts: List<AccountEntity>,
    ): List<TransactionUi> {
        val categoriesById = categories.associateBy { it.id }
        val accountsById = accounts.associateBy { it.id }
        return transactions.map { tx ->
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

    /** Percent change between two months; null when there is no meaningful comparison. */
    fun deltaPercent(current: Long, previous: Long): Int? {
        if (previous <= 0L) return null
        return ((current - previous) * 100.0 / previous).roundToInt()
    }
}
