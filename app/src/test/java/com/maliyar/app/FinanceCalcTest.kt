package com.maliyar.app

import com.maliyar.app.data.AccountEntity
import com.maliyar.app.data.BudgetEntity
import com.maliyar.app.data.CategoryEntity
import com.maliyar.app.data.TYPE_EXPENSE
import com.maliyar.app.data.TYPE_INCOME
import com.maliyar.app.data.TYPE_TRANSFER
import com.maliyar.app.data.TransactionEntity
import com.maliyar.app.util.EpochRange
import com.maliyar.app.util.FinanceCalc
import com.maliyar.app.util.JMonth
import com.maliyar.app.util.Jalali
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinanceCalcTest {

    private val accounts = listOf(
        AccountEntity(id = 1, name = "نقدی", initialBalance = 500_000, color = 1, createdAt = 1),
        AccountEntity(id = 2, name = "کارت", initialBalance = 2_000_000, color = 2, createdAt = 2),
    )

    private val categories = listOf(
        CategoryEntity(id = 10, name = "خوراک", type = TYPE_EXPENSE, icon = "restaurant", color = 1),
        CategoryEntity(id = 11, name = "خرید", type = TYPE_EXPENSE, icon = "cart", color = 2),
        CategoryEntity(id = 20, name = "حقوق", type = TYPE_INCOME, icon = "salary", color = 3),
        CategoryEntity(id = 12, name = "تفریح", type = TYPE_EXPENSE, icon = "other", color = 4),
    )

    private val transactions = listOf(
        TransactionEntity(id = 1, type = TYPE_EXPENSE, amount = 120_000, categoryId = 10, accountId = 1, dateEpochDay = 100, createdAt = 1),
        TransactionEntity(id = 2, type = TYPE_EXPENSE, amount = 80_000, categoryId = 11, accountId = 2, dateEpochDay = 101, createdAt = 2),
        TransactionEntity(id = 3, type = TYPE_EXPENSE, amount = 30_000, categoryId = 10, accountId = 1, dateEpochDay = 102, createdAt = 3),
        TransactionEntity(id = 4, type = TYPE_INCOME, amount = 1_000_000, categoryId = 20, accountId = 2, dateEpochDay = 103, createdAt = 4),
        TransactionEntity(id = 5, type = TYPE_EXPENSE, amount = 55_000, categoryId = 10, accountId = 1, dateEpochDay = 200, createdAt = 5),
        TransactionEntity(
            id = 6,
            type = TYPE_TRANSFER,
            amount = 300_000,
            categoryId = 0,
            accountId = 2,
            dateEpochDay = 104,
            createdAt = 6,
            transferAccountId = 1,
        ),
    )

    private val transfer = transactions.last()

    @Test
    fun accountBalancesIncludeInitialBalanceAndTransactions() {
        val balances = FinanceCalc.balances(accounts, transactions).associate { it.account.id to it.balance }

        // Account 1 pays 120k + 30k + 55k and receives the 300k transfer.
        assertEquals(500_000L - 120_000 - 30_000 - 55_000 + 300_000, balances[1])
        // Account 2 pays 80k, receives 1,000,000 income and sends the 300k transfer.
        assertEquals(2_000_000L - 80_000 + 1_000_000 - 300_000, balances[2])
        assertEquals(balances.values.sum(), FinanceCalc.totalBalance(accounts, transactions))
    }

    @Test
    fun transferMovesMoneyBetweenAccountsWithoutChangingTotal() {
        val withoutTransfer = FinanceCalc.totalBalance(accounts, transactions.filter { it.id != transfer.id })
        val withTransfer = FinanceCalc.totalBalance(accounts, transactions)
        assertEquals(withoutTransfer, withTransfer)

        val balancesBefore = FinanceCalc.balances(accounts, transactions.filter { it.id != transfer.id })
            .associate { it.account.id to it.balance }
        val balancesAfter = FinanceCalc.balances(accounts, transactions)
            .associate { it.account.id to it.balance }
        assertEquals(balancesBefore[1]!! + 300_000, balancesAfter[1]!!)
        assertEquals(balancesBefore[2]!! - 300_000, balancesAfter[2]!!)
    }

    @Test
    fun monthlySummaryRespectsRangeBoundaries() {
        val summary = FinanceCalc.summarize(transactions, EpochRange(100, 104))
        assertEquals(1_000_000L, summary.income)
        assertEquals(230_000L, summary.expense)

        // End is exclusive: day 102 is not included
        val partial = FinanceCalc.summarize(transactions, EpochRange(100, 102))
        assertEquals(200_000L, partial.expense)
        assertEquals(0L, partial.income)
    }

    @Test
    fun transfersAreExcludedFromIncomeAndExpenseSummaries() {
        val transferOnly = FinanceCalc.summarize(transactions, EpochRange(104, 105))
        assertEquals(0L, transferOnly.income)
        assertEquals(0L, transferOnly.expense)

        val includingTransfer = FinanceCalc.summarize(transactions, EpochRange(100, 105))
        assertEquals(1_000_000L, includingTransfer.income)
        assertEquals(230_000L, includingTransfer.expense)

        val slices = FinanceCalc.expensesByCategory(transactions, categories, EpochRange(100, 105))
        assertEquals(230_000L, slices.sumOf { it.amount })
        assertFalse(slices.any { it.categoryId == 0L })
    }

    @Test
    fun expensesByCategoryAreSortedAndSharesSumToOne() {
        val slices = FinanceCalc.expensesByCategory(transactions, categories, EpochRange(100, 104))
        assertEquals(2, slices.size)
        assertEquals(10L, slices[0].categoryId)
        assertEquals("خوراک", slices[0].name)
        assertEquals(150_000L, slices[0].amount)
        assertEquals(11L, slices[1].categoryId)
        assertEquals(80_000L, slices[1].amount)

        val shareSum = slices.sumOf { it.share.toDouble() }
        assertEquals(1.0, shareSum, 0.0001)
        assertTrue(FinanceCalc.expensesByCategory(transactions, categories, EpochRange(300, 400)).isEmpty())
    }

    @Test
    fun spendingByCategoryIgnoresNonExpensesAndOutOfRange() {
        val spending = FinanceCalc.spendingByCategory(transactions, EpochRange(100, 104))
        assertEquals(mapOf(10L to 150_000L, 11L to 80_000L), spending)
        assertTrue(FinanceCalc.spendingByCategory(transactions, EpochRange(300, 400)).isEmpty())
    }

    @Test
    fun budgetProgressCombinesBudgetsWithMonthlySpending() {
        val budgets = listOf(
            BudgetEntity(id = 1, categoryId = 10, amount = 200_000, createdAt = 1),
            BudgetEntity(id = 2, categoryId = 11, amount = 50_000, createdAt = 2),
            BudgetEntity(id = 3, categoryId = 20, amount = 999_999, createdAt = 3), // income category ignored
            BudgetEntity(id = 4, categoryId = 99, amount = 10_000, createdAt = 4), // missing category ignored
            BudgetEntity(id = 5, categoryId = 12, amount = 0, createdAt = 5), // zero budget ignored
        )
        val progress = FinanceCalc.budgetProgress(budgets, categories, transactions, EpochRange(100, 104))
        assertEquals(2, progress.size)

        // Sorted by progress descending: 80k/50k (over budget) before 150k/200k.
        val over = progress[0]
        assertEquals(11L, over.categoryId)
        assertEquals("خرید", over.name)
        assertEquals(50_000L, over.budget)
        assertEquals(80_000L, over.spent)
        assertEquals(-30_000L, over.remaining)
        assertEquals(160, over.percent)
        assertTrue(over.isOver)

        val under = progress[1]
        assertEquals(10L, under.categoryId)
        assertEquals(200_000L, under.budget)
        assertEquals(150_000L, under.spent)
        assertEquals(50_000L, under.remaining)
        assertEquals(75, under.percent)
        assertFalse(under.isOver)

        val emptyMonth = FinanceCalc.budgetProgress(budgets, categories, transactions, EpochRange(300, 400))
        assertEquals(2, emptyMonth.size)
        assertTrue(emptyMonth.all { it.spent == 0L && it.percent == 0 && !it.isOver })
    }

    @Test
    fun monthlyBreakdownCoversRangeAndIncludesEmptyMonths() {
        val start = Jalali.toGregorian(1404, 11, 15).toEpochDay()
        val end = Jalali.toGregorian(1405, 1, 10).toEpochDay()
        val rangeTransactions = listOf(
            TransactionEntity(id = 1, type = TYPE_EXPENSE, amount = 10_000, categoryId = 10, accountId = 1, dateEpochDay = Jalali.toGregorian(1404, 11, 20).toEpochDay(), createdAt = 1),
            TransactionEntity(id = 2, type = TYPE_INCOME, amount = 50_000, categoryId = 20, accountId = 2, dateEpochDay = Jalali.toGregorian(1405, 1, 5).toEpochDay(), createdAt = 2),
            TransactionEntity(id = 3, type = TYPE_EXPENSE, amount = 7_000, categoryId = 10, accountId = 1, dateEpochDay = end, createdAt = 3),
            TransactionEntity(id = 4, type = TYPE_EXPENSE, amount = 99_000, categoryId = 10, accountId = 1, dateEpochDay = Jalali.toGregorian(1404, 11, 14).toEpochDay(), createdAt = 4),
            TransactionEntity(id = 5, type = TYPE_INCOME, amount = 88_000, categoryId = 20, accountId = 2, dateEpochDay = Jalali.toGregorian(1405, 1, 11).toEpochDay(), createdAt = 5),
            TransactionEntity(id = 6, type = TYPE_TRANSFER, amount = 40_000, categoryId = 0, accountId = 2, dateEpochDay = Jalali.toGregorian(1405, 1, 2).toEpochDay(), createdAt = 6, transferAccountId = 1),
        )

        val months = FinanceCalc.monthlyBreakdown(rangeTransactions, start, end)
        assertEquals(3, months.size)
        assertEquals(JMonth(1404, 11), months[0].month)
        assertEquals(0L, months[0].income)
        assertEquals(10_000L, months[0].expense)
        assertEquals(JMonth(1404, 12), months[1].month)
        assertEquals(0L, months[1].income)
        assertEquals(0L, months[1].expense)
        assertEquals(JMonth(1405, 1), months[2].month)
        assertEquals(50_000L, months[2].income)
        assertEquals(7_000L, months[2].expense)
        assertEquals(43_000L, months[2].net)

        val capped = FinanceCalc.monthlyBreakdown(rangeTransactions, start, end, maxMonths = 2)
        assertEquals(2, capped.size)
        assertEquals(JMonth(1404, 11), capped.first().month)
        assertEquals(JMonth(1404, 12), capped.last().month)
    }

    @Test
    fun deltaPercent() {
        assertNull(FinanceCalc.deltaPercent(100, 0))
        assertEquals(50, FinanceCalc.deltaPercent(150, 100))
        assertEquals(-25, FinanceCalc.deltaPercent(75, 100))
        assertEquals(0, FinanceCalc.deltaPercent(100, 100))
    }

    @Test
    fun toUiMapsCategoryAndAccountNames() {
        val ui = FinanceCalc.toUi(transactions.take(1), categories, accounts).first()
        assertEquals("خوراک", ui.categoryName)
        assertEquals("نقدی", ui.accountName)
        assertEquals("restaurant", ui.categoryIcon)
        assertFalse(ui.isIncome)
        assertFalse(ui.isTransfer)

        val income = FinanceCalc.toUi(listOf(transactions[3]), categories, accounts).first()
        assertTrue(income.isIncome)
        assertEquals("حقوق", income.categoryName)
        assertNull(income.transferAccountName)
    }

    @Test
    fun toUiMapsTransferLabelsAndAccounts() {
        val ui = FinanceCalc.toUi(listOf(transfer), categories, accounts).first()
        assertTrue(ui.isTransfer)
        assertFalse(ui.isIncome)
        assertFalse(ui.isExpense)
        assertEquals("انتقال", ui.categoryName)
        assertEquals("transfer", ui.categoryIcon)
        assertEquals(FinanceCalc.transferColor, ui.categoryColor)
        assertEquals("کارت", ui.accountName)
        assertEquals("نقدی", ui.transferAccountName)
    }
}
