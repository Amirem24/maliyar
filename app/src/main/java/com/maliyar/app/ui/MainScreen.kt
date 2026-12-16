package com.maliyar.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.maliyar.app.ui.dashboard.DashboardScreen
import com.maliyar.app.ui.dashboard.DashboardViewModel
import com.maliyar.app.ui.editor.EditorViewModel
import com.maliyar.app.ui.editor.TransactionEditorSheet
import com.maliyar.app.ui.settings.SettingsScreen
import com.maliyar.app.ui.settings.SettingsViewModel
import com.maliyar.app.ui.transactions.TransactionsScreen
import com.maliyar.app.ui.transactions.TransactionsViewModel
import kotlinx.coroutines.launch

enum class MainTab(val label: String, val icon: ImageVector) {
    DASHBOARD("داشبورد", Icons.Rounded.Home),
    TRANSACTIONS("تراکنش‌ها", Icons.AutoMirrored.Rounded.ReceiptLong),
    SETTINGS("تنظیمات", Icons.Rounded.Settings),
}

@Composable
fun MainScreen(factory: ViewModelProvider.Factory) {
    val dashboardVm: DashboardViewModel = viewModel(factory = factory)
    val transactionsVm: TransactionsViewModel = viewModel(factory = factory)
    val editorVm: EditorViewModel = viewModel(factory = factory)
    val settingsVm: SettingsViewModel = viewModel(factory = factory)

    val dashboardState by dashboardVm.state.collectAsStateWithLifecycle()
    val transactionsState by transactionsVm.state.collectAsStateWithLifecycle()
    val editorAccounts by editorVm.accounts.collectAsStateWithLifecycle()
    val editorCategories by editorVm.categories.collectAsStateWithLifecycle()
    val transactionsById by editorVm.transactionsById.collectAsStateWithLifecycle()

    var tab by rememberSaveable { mutableStateOf(MainTab.DASHBOARD) }
    var editorOpen by rememberSaveable { mutableStateOf(false) }
    var editingTxId by rememberSaveable { mutableLongStateOf(-1L) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun showMessage(text: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = text,
                actionLabel = actionLabel,
                duration = if (actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) onAction?.invoke()
        }
    }

    fun openAdd() {
        editingTxId = -1L
        editorOpen = true
    }

    fun openEdit(id: Long) {
        editingTxId = id
        editorOpen = true
    }

    BackHandler(enabled = tab != MainTab.DASHBOARD) {
        tab = MainTab.DASHBOARD
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
            ) {
                MainTab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        },
        floatingActionButtonPosition = FabPosition.Center,
        floatingActionButton = {
            if (tab != MainTab.SETTINGS) {
                FloatingActionButton(
                    onClick = ::openAdd,
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp, pressedElevation = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "ثبت تراکنش جدید",
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when (tab) {
                MainTab.DASHBOARD -> DashboardScreen(
                    state = dashboardState,
                    onSeeAll = { tab = MainTab.TRANSACTIONS },
                    onAdd = ::openAdd,
                    onEditTransaction = ::openEdit,
                )

                MainTab.TRANSACTIONS -> TransactionsScreen(
                    state = transactionsState,
                    onQueryChange = transactionsVm::setQuery,
                    onFilterChange = transactionsVm::setFilter,
                    onEdit = ::openEdit,
                    onAdd = ::openAdd,
                )

                MainTab.SETTINGS -> SettingsScreen(
                    vm = settingsVm,
                    onMessage = { showMessage(it) },
                )
            }
        }
    }

    if (editorOpen) {
        val editing = transactionsById[editingTxId]
        // Recreate the editor content once the edited transaction has been resolved from the database.
        key(editingTxId, editing == null) {
            TransactionEditorSheet(
                editing = editing,
                accounts = editorAccounts,
                categories = editorCategories,
                onDismiss = { editorOpen = false },
                onSave = { tx ->
                    val isEdit = tx.id != 0L
                    editorVm.save(tx)
                    editorOpen = false
                    showMessage(if (isEdit) "تراکنش ویرایش شد" else "تراکنش ثبت شد")
                },
                onDelete = { tx ->
                    editorVm.delete(tx)
                    editorOpen = false
                    showMessage("تراکنش حذف شد", actionLabel = "بازگردانی") {
                        editorVm.restore(tx)
                    }
                },
            )
        }
    }
}
