package com.maliyar.app.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maliyar.app.data.AccountEntity
import com.maliyar.app.data.CategoryEntity
import com.maliyar.app.data.FinanceRepository
import com.maliyar.app.data.TYPE_EXPENSE
import com.maliyar.app.data.TYPE_INCOME
import com.maliyar.app.data.TYPE_TRANSFER
import com.maliyar.app.data.TransactionEntity
import com.maliyar.app.util.FinanceCalc
import com.maliyar.app.util.Fmt
import com.maliyar.app.util.Jalali
import com.maliyar.app.util.TransactionUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

enum class TxTypeFilter(val label: String) {
    ALL("همه"),
    EXPENSE("هزینه"),
    INCOME("درآمد"),
    TRANSFER("انتقال"),
}

data class TransactionFilters(
    val type: TxTypeFilter = TxTypeFilter.ALL,
    val categoryId: Long? = null,
    val accountId: Long? = null,
    val startEpochDay: Long? = null,
    val endEpochDay: Long? = null,
) {
    val hasDateFilter: Boolean get() = startEpochDay != null || endEpochDay != null

    /** Number of active filters excluding the visible type pills. */
    val extraFilterCount: Int
        get() = listOf(
            categoryId != null,
            accountId != null,
            startEpochDay != null,
            endEpochDay != null,
        ).count { it }

    val hasExtraFilters: Boolean get() = extraFilterCount > 0
}

data class TxGroup(
    val epochDay: Long,
    val title: String,
    val items: List<TransactionUi>,
)

data class FilterSummary(
    val income: Long = 0,
    val expense: Long = 0,
    val transfer: Long = 0,
    val count: Int = 0,
)

data class TransactionsUiState(
    val query: String = "",
    val filters: TransactionFilters = TransactionFilters(),
    val groups: List<TxGroup> = emptyList(),
    val totalCount: Int = 0,
    val hasAnyTransaction: Boolean = false,
    val summary: FilterSummary = FilterSummary(),
    val accounts: List<AccountEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
)

class TransactionsViewModel(repository: FinanceRepository) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filters = MutableStateFlow(TransactionFilters())
    private val categoriesCache = repository.categories.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        emptyList(),
    )

    val state: StateFlow<TransactionsUiState> = combine(
        repository.transactions,
        repository.categories,
        repository.accounts,
        query,
        filters,
    ) { transactions, categories, accounts, q, f ->
        buildState(transactions, categories, accounts, q, f)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TransactionsUiState())

    fun setQuery(value: String) {
        query.value = value
    }

    fun setType(type: TxTypeFilter) {
        filters.value = sanitizeFilters(filters.value.copy(type = type), categoriesCache.value)
    }

    fun applyFilters(value: TransactionFilters) {
        filters.value = sanitizeFilters(value, categoriesCache.value)
    }

    /** Clears category/account/date filters but keeps the selected type pill. */
    fun clearExtraFilters() {
        filters.value = sanitizeFilters(
            filters.value.copy(
                categoryId = null,
                accountId = null,
                startEpochDay = null,
                endEpochDay = null,
            ),
            categoriesCache.value,
        )
    }

    fun clearAllFilters() {
        filters.value = sanitizeFilters(TransactionFilters(), categoriesCache.value)
    }

    companion object {
        internal fun sanitizeFilters(
            filters: TransactionFilters,
            categories: List<CategoryEntity>,
        ): TransactionFilters {
            var result = filters
            if (result.type == TxTypeFilter.TRANSFER && result.categoryId != null) {
                result = result.copy(categoryId = null)
            }
            if (result.categoryId != null) {
                val category = categories.firstOrNull { it.id == result.categoryId }
                val valid = when (result.type) {
                    TxTypeFilter.EXPENSE -> category?.type == TYPE_EXPENSE
                    TxTypeFilter.INCOME -> category?.type == TYPE_INCOME
                    TxTypeFilter.ALL -> category != null
                    TxTypeFilter.TRANSFER -> false
                }
                if (!valid) result = result.copy(categoryId = null)
            }
            val start = result.startEpochDay
            val end = result.endEpochDay
            if (start != null && end != null && start > end) {
                result = result.copy(startEpochDay = end, endEpochDay = start)
            }
            return result
        }

        fun buildState(
            transactions: List<TransactionEntity>,
            categories: List<CategoryEntity>,
            accounts: List<AccountEntity>,
            query: String,
            filters: TransactionFilters,
            today: LocalDate = LocalDate.now(),
        ): TransactionsUiState {
            val safeFilters = sanitizeFilters(filters, categories)
            val sorted = transactions.sortedWith(
                compareByDescending<TransactionEntity> { it.dateEpochDay }
                    .thenByDescending { it.createdAt }
                    .thenByDescending { it.id },
            )
            val allUi = FinanceCalc.toUi(sorted, categories, accounts)
            val q = query.trim()
            val normalizedQ = Fmt.toEnglishDigits(q).lowercase()

            val filtered = allUi.filter { item ->
                val tx = item.tx
                val matchesType = when (safeFilters.type) {
                    TxTypeFilter.ALL -> true
                    TxTypeFilter.EXPENSE -> item.isExpense
                    TxTypeFilter.INCOME -> item.isIncome
                    TxTypeFilter.TRANSFER -> item.isTransfer
                }
                val matchesCategory = safeFilters.categoryId?.let { id ->
                    !item.isTransfer && tx.categoryId == id
                } ?: true
                val matchesAccount = safeFilters.accountId?.let { id ->
                    tx.accountId == id || tx.transferAccountId == id
                } ?: true
                val matchesStart = safeFilters.startEpochDay?.let { tx.dateEpochDay >= it } ?: true
                val matchesEnd = safeFilters.endEpochDay?.let { tx.dateEpochDay <= it } ?: true
                val matchesQuery = q.isEmpty() ||
                    item.categoryName.contains(q, ignoreCase = true) ||
                    item.accountName.contains(q, ignoreCase = true) ||
                    item.transferAccountName?.contains(q, ignoreCase = true) == true ||
                    tx.note.contains(q, ignoreCase = true) ||
                    tx.amount.toString().contains(normalizedQ) ||
                    Fmt.group(tx.amount).contains(q) ||
                    Fmt.group(tx.amount).contains(normalizedQ)
                matchesType && matchesCategory && matchesAccount && matchesStart && matchesEnd && matchesQuery
            }

            var income = 0L
            var expense = 0L
            var transfer = 0L
            for (item in filtered) {
                when {
                    item.isIncome -> income += item.tx.amount
                    item.isExpense -> expense += item.tx.amount
                    item.isTransfer -> transfer += item.tx.amount
                }
            }

            val groups = filtered
                .groupBy { it.tx.dateEpochDay }
                .map { (epochDay, items) ->
                    TxGroup(
                        epochDay = epochDay,
                        title = Jalali.dayTitle(epochDay, today),
                        items = items,
                    )
                }
                .sortedByDescending { it.epochDay }

            return TransactionsUiState(
                query = query,
                filters = safeFilters,
                groups = groups,
                totalCount = filtered.size,
                hasAnyTransaction = transactions.isNotEmpty(),
                summary = FilterSummary(
                    income = income,
                    expense = expense,
                    transfer = transfer,
                    count = filtered.size,
                ),
                accounts = accounts,
                categories = categories,
            )
        }
    }
}
