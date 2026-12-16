package com.maliyar.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.maliyar.app.ui.budget.BudgetScreen
import com.maliyar.app.ui.budget.BudgetViewModel
import com.maliyar.app.ui.components.GlassBottomBar
import com.maliyar.app.ui.components.GlassFab
import com.maliyar.app.ui.components.GlassTopBar
import com.maliyar.app.ui.components.MainTab
import com.maliyar.app.ui.components.MaliyarGlassBackground
import com.maliyar.app.ui.dashboard.DashboardScreen
import com.maliyar.app.ui.dashboard.DashboardViewModel
import com.maliyar.app.ui.editor.EditorViewModel
import com.maliyar.app.ui.editor.TransactionEditorSheet
import com.maliyar.app.ui.recurring.RecurringScreen
import com.maliyar.app.ui.recurring.RecurringViewModel
import com.maliyar.app.ui.reports.ReportsScreen
import com.maliyar.app.ui.reports.ReportsViewModel
import com.maliyar.app.ui.settings.SettingsScreen
import com.maliyar.app.ui.settings.SettingsViewModel
import com.maliyar.app.ui.transactions.TransactionsScreen
import com.maliyar.app.ui.transactions.TransactionsViewModel
import com.maliyar.app.util.Jalali
import com.styropyr0.prismal.sources.prismalGlassLayer
import com.styropyr0.prismal.sources.rememberPrismalGlassLayer
import kotlinx.coroutines.launch
import java.time.LocalDate

private enum class SubScreen { SETTINGS, RECURRING }

@Composable
fun MainScreen(factory: ViewModelProvider.Factory) {
    val dashboardVm: DashboardViewModel = viewModel(factory = factory)
    val transactionsVm: TransactionsViewModel = viewModel(factory = factory)
    val budgetVm: BudgetViewModel = viewModel(factory = factory)
    val reportsVm: ReportsViewModel = viewModel(factory = factory)
    val recurringVm: RecurringViewModel = viewModel(factory = factory)
    val editorVm: EditorViewModel = viewModel(factory = factory)
    val settingsVm: SettingsViewModel = viewModel(factory = factory)

    val dashboardState by dashboardVm.state.collectAsStateWithLifecycle()
    val transactionsState by transactionsVm.state.collectAsStateWithLifecycle()
    val budgetState by budgetVm.state.collectAsStateWithLifecycle()
    val reportsState by reportsVm.state.collectAsStateWithLifecycle()
    val editorAccounts by editorVm.accounts.collectAsStateWithLifecycle()
    val editorCategories by editorVm.categories.collectAsStateWithLifecycle()
    val transactionsById by editorVm.transactionsById.collectAsStateWithLifecycle()

    var tab by rememberSaveable { mutableStateOf(MainTab.DASHBOARD) }
    var subScreen by rememberSaveable { mutableStateOf<SubScreen?>(null) }
    var editorOpen by rememberSaveable { mutableStateOf(false) }
    var editingTxId by rememberSaveable { mutableLongStateOf(-1L) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val backdrop = rememberPrismalGlassLayer()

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

    // Collected globally so automatic recurring generation on resume reports its count on any screen.
    LaunchedEffect(recurringVm) {
        recurringVm.messages.collect { showMessage(it) }
    }

    // Generate due recurring transactions whenever the app comes to the foreground.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, recurringVm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                recurringVm.generateDue()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = subScreen != null || tab != MainTab.DASHBOARD) {
        when (subScreen) {
            SubScreen.RECURRING -> subScreen = SubScreen.SETTINGS
            SubScreen.SETTINGS -> subScreen = null
            null -> tab = MainTab.DASHBOARD
        }
    }

    val topTitle: String
    val topSubtitle: String?
    val topBack: (() -> Unit)?
    val topSettings: (() -> Unit)?
    when (subScreen) {
        SubScreen.SETTINGS -> {
            topTitle = "تنظیمات"
            topSubtitle = "ظاهر، حساب‌ها، دسته‌بندی‌ها و پشتیبان‌گیری"
            topBack = { subScreen = null }
            topSettings = null
        }
        SubScreen.RECURRING -> {
            topTitle = "تراکنش‌های تکرارشونده"
            topSubtitle = "ثبت خودکار ماهانه"
            topBack = { subScreen = SubScreen.SETTINGS }
            topSettings = null
        }
        null -> {
            topTitle = "مالیار"
            topSubtitle = Jalali.formatFull(LocalDate.now())
            topBack = null
            topSettings = { subScreen = SubScreen.SETTINGS }
        }
    }

    Box(Modifier.fillMaxSize()) {
        // Full-screen aurora backdrop recorded as the Prismal glass layer sampled by the chrome.
        MaliyarGlassBackground(
            modifier = Modifier
                .fillMaxSize()
                .prismalGlassLayer(backdrop),
        )

        // Screen content sits above the backdrop but is not recorded into it.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 70.dp),
        ) {
            when (subScreen) {
                SubScreen.SETTINGS -> SettingsScreen(
                    vm = settingsVm,
                    onMessage = { showMessage(it) },
                    onOpenRecurring = { subScreen = SubScreen.RECURRING },
                )
                SubScreen.RECURRING -> RecurringScreen(vm = recurringVm)
                null -> when (tab) {
                    MainTab.DASHBOARD -> DashboardScreen(
                        state = dashboardState,
                        onSeeAll = { tab = MainTab.TRANSACTIONS },
                        onAdd = ::openAdd,
                        onEditTransaction = ::openEdit,
                        onOpenBudget = { tab = MainTab.BUDGET },
                        onPreviousMonth = dashboardVm::previousMonth,
                        onNextMonth = dashboardVm::nextMonth,
                        onCurrentMonth = dashboardVm::goToCurrentMonth,
                    )
                    MainTab.TRANSACTIONS -> TransactionsScreen(
                        state = transactionsState,
                        onQueryChange = transactionsVm::setQuery,
                        onTypeChange = transactionsVm::setType,
                        onApplyFilters = transactionsVm::applyFilters,
                        onClearExtraFilters = transactionsVm::clearExtraFilters,
                        onEdit = ::openEdit,
                        onAdd = ::openAdd,
                    )
                    MainTab.BUDGET -> BudgetScreen(
                        state = budgetState,
                        onPreviousMonth = budgetVm::previousMonth,
                        onNextMonth = budgetVm::nextMonth,
                        onCurrentMonth = budgetVm::goToCurrentMonth,
                        onSetBudget = budgetVm::setBudget,
                        onRemoveBudget = budgetVm::removeBudget,
                    )
                    MainTab.REPORTS -> ReportsScreen(
                        state = reportsState,
                        messages = reportsVm.messages,
                        onPresetSelect = reportsVm::selectPreset,
                        onStartDateChange = reportsVm::setStartDate,
                        onEndDateChange = reportsVm::setEndDate,
                        onExportPdf = reportsVm::exportPdf,
                        onMessage = { showMessage(it) },
                    )
                }
            }
        }

        GlassTopBar(
            backdrop = backdrop,
            title = topTitle,
            subtitle = topSubtitle,
            onBack = topBack,
            onSettings = topSettings,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(start = 12.dp, end = 12.dp, top = 6.dp),
        )

        if (subScreen == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 12.dp, end = 12.dp, bottom = 6.dp),
            ) {
                GlassBottomBar(
                    backdrop = backdrop,
                    selectedTab = tab,
                    onSelect = { tab = it },
                )
            }
            GlassFab(
                backdrop = backdrop,
                onClick = ::openAdd,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 20.dp, bottom = 90.dp),
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = if (subScreen == null) 80.dp else 16.dp,
                ),
        )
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
