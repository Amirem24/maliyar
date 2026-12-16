package com.maliyar.app

import com.maliyar.app.data.AccountEntity
import com.maliyar.app.data.CategoryEntity
import com.maliyar.app.data.TYPE_EXPENSE
import com.maliyar.app.data.TYPE_INCOME
import com.maliyar.app.data.TYPE_TRANSFER
import com.maliyar.app.data.TransactionEntity
import com.maliyar.app.ui.transactions.TransactionFilters
import com.maliyar.app.ui.transactions.TransactionsViewModel
import com.maliyar.app.ui.transactions.TxTypeFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
        TransactionEntity(id = 4, type = TYPE_TRANSFER, amount = 100_000, categoryId = 0, accountId = 2, note = "انتقال به نقدی", dateEpochDay = todayDay - 2, createdAt = 4, transferAccountId = 1),
    )

    private fun state(
        query: String = "",
        filters: TransactionFilters = TransactionFilters(),
    ) = TransactionsViewModel.buildState(transactions, categories, accounts, query, filters, today)

    @Test
    fun groupsByDayNewestFirstWithRelativeTitles() {
        val result = state()
        assertEquals(4, result.groups.size)
        assertEquals(4, result.totalCount)

        assertEquals("امروز", result.groups[0].title)
        assertEquals(1, result.groups[0].items.size)
        assertEquals(1L, result.groups[0].items.first().tx.id)

        assertEquals("دیروز", result.groups[1].title)
        assertEquals(3L, result.groups[1].items.first().tx.id)

        assertEquals(4L, result.groups[2].items.first().tx.id)

        // Older day in the same Jalali year has no year suffix
        assertFalse(result.groups[3].title.contains("۱۴۰۵"))
        assertEquals(2L, result.groups[3].items.first().tx.id)
    }

    @Test
    fun filtersByTypeIncludingTransfers() {
        assertEquals(4, state(filters = TransactionFilters(type = TxTypeFilter.ALL)).totalCount)
        assertEquals(2, state(filters = TransactionFilters(type = TxTypeFilter.EXPENSE)).totalCount)
        assertEquals(1, state(filters = TransactionFilters(type = TxTypeFilter.INCOME)).totalCount)
        val transfers = state(filters = TransactionFilters(type = TxTypeFilter.TRANSFER))
        assertEquals(1, transfers.totalCount)
        val item = transfers.groups.first().items.first()
        assertEquals(4L, item.tx.id)
        assertTrue(item.isTransfer)
        assertEquals("انتقال", item.categoryName)
        assertEquals("کارت", item.accountName)
        assertEquals("نقدی", item.transferAccountName)
        assertEquals(3L, state(filters = TransactionFilters(type = TxTypeFilter.INCOME)).groups.first().items.first().tx.id)
    }

    @Test
    fun filtersByCategoryAndSanitizesAgainstType() {
        assertEquals(1, state(filters = TransactionFilters(categoryId = 10)).totalCount)
        assertEquals(1, state(filters = TransactionFilters(type = TxTypeFilter.EXPENSE, categoryId = 11)).totalCount)
        assertEquals(1, state(filters = TransactionFilters(type = TxTypeFilter.INCOME, categoryId = 20)).totalCount)

        // Category is cleared when it does not match the chosen type.
        val mismatched = state(filters = TransactionFilters(type = TxTypeFilter.EXPENSE, categoryId = 20))
        assertNull(mismatched.filters.categoryId)
        assertEquals(2, mismatched.totalCount)

        // Transfers have no category; any selected category is dropped.
        val transferWithCategory = state(
            filters = TransactionFilters(type = TxTypeFilter.TRANSFER, categoryId = 10),
        )
        assertNull(transferWithCategory.filters.categoryId)
        assertEquals(1, transferWithCategory.totalCount)
    }

    @Test
    fun accountFilterMatchesSourceOrTransferDestination() {
        // Account 2 is the source for expense, income and the transfer -> 3 transactions.
        val card = state(filters = TransactionFilters(accountId = 2))
        assertEquals(3, card.totalCount)
        assertEquals(setOf(2L, 3L, 4L), card.groups.flatMap { g -> g.items.map { it.tx.id } }.toSet())

        // Account 1 is the source of one expense and the destination of the transfer.
        val cash = state(filters = TransactionFilters(accountId = 1))
        assertEquals(2, cash.totalCount)
        assertEquals(setOf(1L, 4L), cash.groups.flatMap { g -> g.items.map { it.tx.id } }.toSet())
    }

    @Test
    fun dateRangeFilterIsInclusiveAndSwapsInvertedBounds() {
        assertEquals(2, state(filters = TransactionFilters(startEpochDay = todayDay - 1)).totalCount)
        assertEquals(1, state(filters = TransactionFilters(endEpochDay = todayDay - 5)).totalCount)
        assertEquals(3, state(filters = TransactionFilters(startEpochDay = todayDay - 5, endEpochDay = todayDay - 1)).totalCount)

        val inverted = state(filters = TransactionFilters(startEpochDay = todayDay - 1, endEpochDay = todayDay - 5))
        assertEquals(todayDay - 5, inverted.filters.startEpochDay)
        assertEquals(todayDay - 1, inverted.filters.endEpochDay)
        assertEquals(3, inverted.totalCount)
    }

    @Test
    fun summaryReflectsFilteredTransactions() {
        val all = state().summary
        assertEquals(1_000_000L, all.income)
        assertEquals(70_000L, all.expense)
        assertEquals(100_000L, all.transfer)
        assertEquals(4, all.count)

        val transfersOnly = state(filters = TransactionFilters(type = TxTypeFilter.TRANSFER)).summary
        assertEquals(0L, transfersOnly.income)
        assertEquals(0L, transfersOnly.expense)
        assertEquals(100_000L, transfersOnly.transfer)
        assertEquals(1, transfersOnly.count)

        val card = state(filters = TransactionFilters(accountId = 2)).summary
        assertEquals(1_000_000L, card.income)
        assertEquals(20_000L, card.expense)
        assertEquals(100_000L, card.transfer)
        assertEquals(3, card.count)
    }

    @Test
    fun filterModelCountsExtraFiltersSeparatelyFromType() {
        val none = TransactionFilters()
        assertFalse(none.hasExtraFilters)
        assertFalse(none.hasDateFilter)
        assertEquals(0, none.extraFilterCount)

        val typeOnly = TransactionFilters(type = TxTypeFilter.EXPENSE)
        assertFalse(typeOnly.hasExtraFilters)
        assertEquals(0, typeOnly.extraFilterCount)

        val combined = TransactionFilters(
            type = TxTypeFilter.EXPENSE,
            categoryId = 10,
            accountId = 1,
            startEpochDay = todayDay - 10,
        )
        assertTrue(combined.hasExtraFilters)
        assertTrue(combined.hasDateFilter)
        assertEquals(3, combined.extraFilterCount)

        assertTrue(TransactionFilters(endEpochDay = todayDay).hasDateFilter)
    }

    @Test
    fun searchesByNoteCategoryAccountAndAmount() {
        assertEquals(1, state(query = "ناهار").totalCount)
        assertEquals(1, state(query = "حقوق").totalCount)
        assertEquals(3, state(query = "کارت").totalCount)
        assertEquals(1, state(query = "خرید").totalCount)
        assertEquals(1, state(query = "۵۰٬۰۰۰").totalCount)
        assertEquals(2, state(query = "نقدی").totalCount)
        assertEquals(1, state(query = "انتقال").totalCount)
        assertEquals(0, state(query = "چیزی که نیست").totalCount)
    }

    @Test
    fun emptyTransactionsAreReported() {
        val empty = TransactionsViewModel.buildState(
            emptyList(),
            categories,
            accounts,
            "",
            TransactionFilters(),
            today,
        )
        assertTrue(empty.groups.isEmpty())
        assertEquals(0, empty.totalCount)
        assertEquals(0, empty.summary.count)
        assertFalse(empty.hasAnyTransaction)
        assertTrue(state().hasAnyTransaction)
    }
}
