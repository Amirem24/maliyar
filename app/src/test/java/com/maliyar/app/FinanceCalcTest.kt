package com.maliyar.app

import com.maliyar.app.data.AccountEntity
import com.maliyar.app.data.CategoryEntity
import com.maliyar.app.data.TYPE_EXPENSE
import com.maliyar.app.data.TYPE_INCOME
import com.maliyar.app.data.TransactionEntity
import com.maliyar.app.util.EpochRange
import com.maliyar.app.util.FinanceCalc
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
    )

    private val transactions = listOf(
        TransactionEntity(id = 1, type = TYPE_EXPENSE, amount = 120_000, categoryId = 10, accountId = 1, dateEpochDay = 100, createdAt = 1),
        TransactionEntity(id = 2, type = TYPE_EXPENSE, amount = 80_000, categoryId = 11, accountId = 2, dateEpochDay = 101, createdAt = 2),
        TransactionEntity(id = 3, type = TYPE_EXPENSE, amount = 30_000, categoryId = 10, accountId = 1, dateEpochDay = 102, createdAt = 3),
        TransactionEntity(id = 4, type = TYPE_INCOME, amount = 1_000_000, categoryId = 20, accountId = 2, dateEpochDay = 103, createdAt = 4),
        TransactionEntity(id = 5, type = TYPE_EXPENSE, amount = 55_000, categoryId = 10, accountId = 1, dateEpochDay = 200, createdAt = 5),
    )

    @Test
    fun accountBalancesIncludeInitialBalanceAndTransactions() {
        val balances = FinanceCalc.balances(accounts, transactions).associate { it.account.id to it.balance }

        assertEquals(500_000L - 120_000 - 30_000 - 55_000, balances[1])
        assertEquals(2_000_000L - 80_000 + 1_000_000, balances[2])
        assertEquals(balances.values.sum(), FinanceCalc.totalBalance(accounts, transactions))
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

        val income = FinanceCalc.toUi(listOf(transactions[3]), categories, accounts).first()
        assertTrue(income.isIncome)
        assertEquals("حقوق", income.categoryName)
    }
}
