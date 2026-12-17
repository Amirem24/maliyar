package com.maliyar.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maliyar.app.data.FinanceRepository
import com.maliyar.app.data.TransactionEntity
import com.maliyar.app.util.AccountBalance
import com.maliyar.app.util.BudgetProgress
import com.maliyar.app.util.CategoryExpense
import com.maliyar.app.util.FinanceCalc
import com.maliyar.app.util.JMonth
import com.maliyar.app.util.Jalali
import com.maliyar.app.util.TransactionUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class DashboardUiState(
    val loading: Boolean = true,
    val totalBalance: Long = 0,
    val accounts: List<AccountBalance> = emptyList(),
    val month: JMonth = Jalali.currentMonth(),
    val monthLabel: String = Jalali.currentMonth().label(),
    val monthIncome: Long = 0,
    val monthExpense: Long = 0,
    val expenseSlices: List<CategoryExpense> = emptyList(),
    val recent: List<TransactionUi> = emptyList(),
    val budgets: List<BudgetProgress> = emptyList(),
    val expenseDeltaPercent: Int? = null,
    val hasAnyTransaction: Boolean = false,
)

class DashboardViewModel(repository: FinanceRepository) : ViewModel() {

    /**
     * Internal clock for the current Jalali month. There is deliberately no user-facing month
     * selection: the dashboard is always a current-month snapshot. [refreshCurrentMonth] is
     * called on resume so the snapshot rolls over when the month changes while the app lives.
     */
    private val currentMonth = MutableStateFlow(Jalali.currentMonth())

    val state: StateFlow<DashboardUiState> = combine(
        repository.accounts,
        repository.categories,
        repository.transactions,
        repository.budgets,
        currentMonth,
    ) { accounts, categories, transactions, budgets, month ->
        val range = month.range()
        val previousRange = month.previous().range()
        val summary = FinanceCalc.summarize(transactions, range)
        val previous = FinanceCalc.summarize(transactions, previousRange)
        val monthTransactions = transactions
            .filter { it.dateEpochDay in range }
            .sortedWith(
                compareByDescending<TransactionEntity> { it.dateEpochDay }
                    .thenByDescending { it.createdAt }
                    .thenByDescending { it.id },
            )
        DashboardUiState(
            loading = false,
            totalBalance = FinanceCalc.totalBalance(accounts, transactions),
            accounts = FinanceCalc.balances(accounts, transactions),
            month = month,
            monthLabel = month.label(),
            monthIncome = summary.income,
            monthExpense = summary.expense,
            expenseSlices = FinanceCalc.expensesByCategory(transactions, categories, range),
            recent = FinanceCalc.toUi(monthTransactions.take(5), categories, accounts),
            budgets = FinanceCalc.budgetProgress(budgets, categories, transactions, range),
            expenseDeltaPercent = FinanceCalc.deltaPercent(summary.expense, previous.expense),
            hasAnyTransaction = transactions.isNotEmpty(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())

    fun refreshCurrentMonth() {
        val month = Jalali.currentMonth()
        if (month != currentMonth.value) currentMonth.value = month
    }
}
