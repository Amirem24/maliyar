package com.maliyar.app.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maliyar.app.data.AccountEntity
import com.maliyar.app.data.CategoryEntity
import com.maliyar.app.data.FinanceRepository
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

enum class TxFilter(val label: String) {
    ALL("همه"),
    EXPENSE("هزینه"),
    INCOME("درآمد"),
}

data class TxGroup(
    val epochDay: Long,
    val title: String,
    val items: List<TransactionUi>,
)

data class TransactionsUiState(
    val query: String = "",
    val filter: TxFilter = TxFilter.ALL,
    val groups: List<TxGroup> = emptyList(),
    val totalCount: Int = 0,
    val hasAnyTransaction: Boolean = false,
)

class TransactionsViewModel(repository: FinanceRepository) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(TxFilter.ALL)

    val state: StateFlow<TransactionsUiState> = combine(
        repository.transactions,
        repository.categories,
        repository.accounts,
        query,
        filter,
    ) { transactions, categories, accounts, q, f ->
        buildState(transactions, categories, accounts, q, f)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TransactionsUiState())

    fun setQuery(value: String) {
        query.value = value
    }

    fun setFilter(value: TxFilter) {
        filter.value = value
    }

    companion object {
        fun buildState(
            transactions: List<TransactionEntity>,
            categories: List<CategoryEntity>,
            accounts: List<AccountEntity>,
            query: String,
            filter: TxFilter,
            today: LocalDate = LocalDate.now(),
        ): TransactionsUiState {
            val sorted = transactions.sortedWith(
                compareByDescending<TransactionEntity> { it.dateEpochDay }
                    .thenByDescending { it.createdAt }
                    .thenByDescending { it.id },
            )
            val all = FinanceCalc.toUi(sorted, categories, accounts)
            val q = query.trim().lowercase()

            val filtered = all.filter { item ->
                val matchesFilter = when (filter) {
                    TxFilter.ALL -> true
                    TxFilter.INCOME -> item.isIncome
                    TxFilter.EXPENSE -> !item.isIncome
                }
                val matchesQuery = q.isEmpty() ||
                    item.categoryName.lowercase().contains(q) ||
                    item.accountName.lowercase().contains(q) ||
                    item.tx.note.lowercase().contains(q) ||
                    item.tx.amount.toString().contains(q) ||
                    Fmt.group(item.tx.amount).contains(q) ||
                    Fmt.fa(item.tx.amount.toString()).contains(q)
                matchesFilter && matchesQuery
            }

            val groups = filtered
                .groupBy { it.tx.dateEpochDay }
                .map { (day, items) -> TxGroup(day, Jalali.dayTitle(day, today), items) }

            return TransactionsUiState(
                query = query,
                filter = filter,
                groups = groups,
                totalCount = filtered.size,
                hasAnyTransaction = transactions.isNotEmpty(),
            )
        }
    }
}
