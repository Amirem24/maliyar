package com.maliyar.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maliyar.app.data.FinanceRepository
import com.maliyar.app.data.TransactionEntity
import com.maliyar.app.util.AccountBalance
import com.maliyar.app.util.CategoryExpense
import com.maliyar.app.util.FinanceCalc
import com.maliyar.app.util.Jalali
import com.maliyar.app.util.TransactionUi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class DashboardUiState(
    val loading: Boolean = true,
    val totalBalance: Long = 0,
    val accounts: List<AccountBalance> = emptyList(),
    val monthLabel: String = "",
    val monthIncome: Long = 0,
    val monthExpense: Long = 0,
    val expenseSlices: List<CategoryExpense> = emptyList(),
    val recent: List<TransactionUi> = emptyList(),
    val expenseDeltaPercent: Int? = null,
    val hasAnyTransaction: Boolean = false,
)

class DashboardViewModel(repository: FinanceRepository) : ViewModel() {

    val state: StateFlow<DashboardUiState> = combine(
        repository.accounts,
        repository.categories,
        repository.transactions,
    ) { accounts, categories, transactions ->
        val today = LocalDate.now()
        val jToday = Jalali.fromGregorian(today)
        val range = Jalali.monthRange(jToday.year, jToday.month)
        val (prevYear, prevMonth) = Jalali.previousMonth(jToday.year, jToday.month)
        val prevRange = Jalali.monthRange(prevYear, prevMonth)

        val summary = FinanceCalc.summarize(transactions, range)
        val prevSummary = FinanceCalc.summarize(transactions, prevRange)
        val sorted = transactions.sortedWith(
            compareByDescending<TransactionEntity> { it.dateEpochDay }
                .thenByDescending { it.createdAt }
                .thenByDescending { it.id },
        )

        DashboardUiState(
            loading = false,
            totalBalance = FinanceCalc.totalBalance(accounts, transactions),
            accounts = FinanceCalc.balances(accounts, transactions),
            monthLabel = Jalali.monthLabel(jToday.year, jToday.month),
            monthIncome = summary.income,
            monthExpense = summary.expense,
            expenseSlices = FinanceCalc.expensesByCategory(transactions, categories, range),
            recent = FinanceCalc.toUi(sorted.take(5), categories, accounts),
            expenseDeltaPercent = FinanceCalc.deltaPercent(summary.expense, prevSummary.expense),
            hasAnyTransaction = transactions.isNotEmpty(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())
}
