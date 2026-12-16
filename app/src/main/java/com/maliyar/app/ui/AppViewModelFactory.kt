package com.maliyar.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.maliyar.app.di.AppContainer
import com.maliyar.app.ui.dashboard.DashboardViewModel
import com.maliyar.app.ui.editor.EditorViewModel
import com.maliyar.app.ui.settings.SettingsViewModel
import com.maliyar.app.ui.transactions.TransactionsViewModel

class AppViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(DashboardViewModel::class.java) ->
            DashboardViewModel(container.repository) as T
        modelClass.isAssignableFrom(TransactionsViewModel::class.java) ->
            TransactionsViewModel(container.repository) as T
        modelClass.isAssignableFrom(EditorViewModel::class.java) ->
            EditorViewModel(container.repository) as T
        modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
            SettingsViewModel(container.repository, container.settings, container.backup) as T
        else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
