package com.maliyar.app.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maliyar.app.data.FinanceRepository
import com.maliyar.app.data.TransactionEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Shared between MainScreen and the add/edit sheet. */
class EditorViewModel(private val repository: FinanceRepository) : ViewModel() {

    val accounts = repository.accounts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val categories = repository.categories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val transactionsById = repository.transactions
        .map { list -> list.associateBy { it.id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun save(transaction: TransactionEntity) {
        viewModelScope.launch { repository.saveTransaction(transaction) }
    }

    fun delete(transaction: TransactionEntity) {
        viewModelScope.launch { repository.deleteTransaction(transaction) }
    }

    fun restore(transaction: TransactionEntity) {
        viewModelScope.launch { repository.restoreTransaction(transaction) }
    }
}
