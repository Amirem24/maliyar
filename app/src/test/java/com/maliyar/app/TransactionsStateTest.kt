package com.maliyar.app

import com.maliyar.app.data.AccountEntity
import com.maliyar.app.data.CategoryEntity
import com.maliyar.app.data.TYPE_EXPENSE
import com.maliyar.app.data.TYPE_INCOME
import com.maliyar.app.data.TransactionEntity
import com.maliyar.app.ui.transactions.TransactionsViewModel
import com.maliyar.app.ui.transactions.TxFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TransactionsStateTest {

    private val today = LocalDate.of(2026, 12, 16)
    private val todayDay = today.toEpochDay()

    private val accounts = listOf(
        AccountEntity(id = 1, name = "نقدی", initialBalance = 0, color = 1, createdAt = 1),
        AccountEntity(id = 2, name = "کارت", initialBalance = 0, color = 2, createdAt = 2),
    )

    private val categories = listOf(
        CategoryEntity(id = 10, name = "خوراک", type = TYPE_EXPENSE, icon = "restaurant", color = 1),
        CategoryEntity(id = 11, name = "خرید", type = TYPE_EXPENSE, icon = "cart", color = 2),
        CategoryEntity(id = 20, name = "حقوق", type = TYPE_INCOME, icon = "salary", color = 3),
    )

    private val transactions = listOf(
        TransactionEntity(id = 1, type = TYPE_EXPENSE, amount = 50_000, categoryId = 10, accountId = 1, note = "ناهار", dateEpochDay = todayDay, createdAt = 1),
        TransactionEntity(id = 2, type = TYPE_EXPENSE, amount = 20_000, categoryId = 11, accountId = 2, note = "", dateEpochDay = todayDay - 5, createdAt = 2),
        TransactionEntity(id = 3, type = TYPE_INCOME, amount = 1_000_000, categoryId = 20, accountId = 2, note = "حقوق ماه", dateEpochDay = todayDay - 1, createdAt = 3),
    )

    private fun state(query: String = "", filter: TxFilter = TxFilter.ALL) =
        TransactionsViewModel.buildState(transactions, categories, accounts, query, filter, today)

    @Test
    fun groupsByDayNewestFirstWithRelativeTitles() {
        val result = state()
        assertEquals(3, result.groups.size)
        assertEquals(3, result.totalCount)

        assertEquals("امروز", result.groups[0].title)
        assertEquals(1, result.groups[0].items.size)
        assertEquals(1L, result.groups[0].items.first().tx.id)

        assertEquals("دیروز", result.groups[1].title)
        assertEquals(3L, result.groups[1].items.first().tx.id)

        // Older day in the same Jalali year has no year suffix
        assertTrue(!result.groups[2].title.contains("۱۴۰۵"))
        assertEquals(2L, result.groups[2].items.first().tx.id)
    }

    @Test
    fun filtersByType() {
        assertEquals(2, state(filter = TxFilter.EXPENSE).totalCount)
        assertEquals(1, state(filter = TxFilter.INCOME).totalCount)
        assertEquals(3L, state(filter = TxFilter.INCOME).groups.first().items.first().tx.id)
    }

    @Test
    fun searchesByNoteCategoryAccountAndAmount() {
        assertEquals(1, state(query = "ناهار").totalCount)
        assertEquals(1, state(query = "حقوق").totalCount)
        assertEquals(2, state(query = "کارت").totalCount)
        assertEquals(1, state(query = "خرید").totalCount)
        assertEquals(1, state(query = "۵۰٬۰۰۰").totalCount)
        assertEquals(0, state(query = "چیزی که نیست").totalCount)
    }

    @Test
    fun emptyTransactionsAreReported() {
        val empty = TransactionsViewModel.buildState(emptyList(), categories, accounts, "", TxFilter.ALL, today)
        assertTrue(empty.groups.isEmpty())
        assertEquals(0, empty.totalCount)
        assertTrue(!empty.hasAnyTransaction)
        assertTrue(state().hasAnyTransaction)
    }
}
