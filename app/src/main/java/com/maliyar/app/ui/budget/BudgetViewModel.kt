package com.maliyar.app.ui.budget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maliyar.app.data.CategoryEntity
import com.maliyar.app.data.FinanceRepository
import com.maliyar.app.data.TYPE_EXPENSE
import com.maliyar.app.util.BudgetProgress
import com.maliyar.app.util.FinanceCalc
import com.maliyar.app.util.JMonth
import com.maliyar.app.util.Jalali
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UnbudgetedSpending(
    val category: CategoryEntity,
    val spent: Long,
)

data class BudgetUiState(
    val loading: Boolean = true,
    val month: JMonth = Jalali.currentMonth(),
    val monthLabel: String = "",
    val isCurrentMonth: Boolean = true,
    val totalBudget: Long = 0,
    val totalBudgetedSpent: Long = 0,
    val totalMonthExpense: Long = 0,
    val budgets: List<BudgetProgress> = emptyList(),
    val unbudgeted: List<UnbudgetedSpending> = emptyList(),
    val expenseCategories: List<CategoryEntity> = emptyList(),
)

class BudgetViewModel(private val repository: FinanceRepository) : ViewModel() {

    private val selectedMonth = MutableStateFlow(Jalali.currentMonth())

    val state: StateFlow<BudgetUiState> = combine(
        repository.budgets,
        repository.categories,
        repository.transactions,
        selectedMonth,
    ) { budgets, categories, transactions, month ->
        val current = Jalali.currentMonth()
        val range = month.range()
        val progress = FinanceCalc.budgetProgress(budgets, categories, transactions, range)
        val spending = FinanceCalc.spendingByCategory(transactions, range)
        val expenseCategories = categories.filter { it.type == TYPE_EXPENSE }
        val budgetedIds = progress.map { it.categoryId }.toSet()
        val unbudgeted = expenseCategories
            .filter { it.id !in budgetedIds && (spending[it.id] ?: 0L) > 0L }
            .map { UnbudgetedSpending(it, spending[it.id] ?: 0L) }
            .sortedByDescending { it.spent }
        val totalMonthExpense = transactions
            .filter { it.type == TYPE_EXPENSE && it.dateEpochDay in range }
            .sumOf { it.amount }
        BudgetUiState(
            loading = false,
            month = month,
            monthLabel = month.label(),
            isCurrentMonth = month == current,
            totalBudget = progress.sumOf { it.budget },
            totalBudgetedSpent = progress.sumOf { it.spent },
            totalMonthExpense = totalMonthExpense,
            budgets = progress,
            unbudgeted = unbudgeted,
            expenseCategories = expenseCategories,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BudgetUiState())

    fun previousMonth() {
        selectedMonth.value = selectedMonth.value.previous()
    }

    fun nextMonth() {
        val current = Jalali.currentMonth()
        if (selectedMonth.value < current) {
            selectedMonth.value = selectedMonth.value.next()
        }
    }

    fun goToCurrentMonth() {
        selectedMonth.value = Jalali.currentMonth()
    }

    fun setBudget(categoryId: Long, amount: Long) {
        viewModelScope.launch { repository.setBudget(categoryId, amount) }
    }

    fun removeBudget(categoryId: Long) {
        viewModelScope.launch { repository.removeBudget(categoryId) }
    }
}
