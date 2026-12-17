package com.maliyar.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

private enum class SubScreen { SETTINGS, RECURRING }

private data class MainContent(
    val subScreen: SubScreen?,
    val tab: MainTab,
)

private fun AnimatedContentTransitionScope<MainContent>.mainContentTransition(): ContentTransform {
    val from = initialState
    val to = targetState
    val fromSub = from.subScreen
    val toSub = to.subScreen
    return if (fromSub != toSub) {
        val forward = when {
            fromSub == null && toSub != null -> true
            fromSub != null && toSub == null -> false
            fromSub != null && toSub != null -> toSub.ordinal > fromSub.ordinal
            else -> true
        }
        val enterOffset: (Int) -> Int = { if (forward) -it / 3 else it / 3 }
        val exitOffset: (Int) -> Int = { if (forward) it / 4 else -it / 4 }
        (
            fadeIn(tween(220, delayMillis = 30)) +
                slideInHorizontally(tween(300, easing = FastOutSlowInEasing), enterOffset)
            ).togetherWith(
            fadeOut(tween(150)) +
                slideOutHorizontally(tween(190, easing = FastOutSlowInEasing), exitOffset),
        )
    } else {
        val forward = to.tab.ordinal > from.tab.ordinal
        val enterOffset: (Int) -> Int = { if (forward) -it / 5 else it / 5 }
        val exitOffset: (Int) -> Int = { if (forward) it / 5 else -it / 5 }
        (
            fadeIn(tween(220)) +
                slideInHorizontally(tween(280, easing = FastOutSlowInEasing), enterOffset)
            ).togetherWith(
            fadeOut(tween(160)) +
                slideOutHorizontally(tween(200, easing = FastOutSlowInEasing), exitOffset),
        )
    }
}

@Composable
fun MainScreen(factory: ViewModelProvider.Factory) {
    // Only lightweight, globally-needed state is created eagerly. Tab ViewModels are created on
    // first visit and their flows are collected only while that tab is on screen.
    val recurringVm: RecurringViewModel = viewModel(factory = factory)
    val settingsVm: SettingsViewModel = viewModel(factory = factory)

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
        // Background + screen content are recorded together into one full-page Prismal layer.
        // The chrome below samples both, so glass bars genuinely refract scrolling content.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .prismalGlassLayer(backdrop),
        ) {
            MaliyarGlassBackground(Modifier.fillMaxSize())

            AnimatedContent(
                targetState = MainContent(subScreen = subScreen, tab = tab),
                transitionSpec = { mainContentTransition() },
                label = "main-content",
                modifier = Modifier.fillMaxSize(),
            ) { target ->
                Box(Modifier.fillMaxSize()) {
                    when (target.subScreen) {
                        SubScreen.SETTINGS -> SettingsScreen(
                            vm = settingsVm,
                            onMessage = { showMessage(it) },
                            onOpenRecurring = { subScreen = SubScreen.RECURRING },
                        )
                        SubScreen.RECURRING -> RecurringScreen(vm = recurringVm)
                        null -> when (target.tab) {
                            MainTab.DASHBOARD -> DashboardTab(
                                factory = factory,
                                onSeeAll = { tab = MainTab.TRANSACTIONS },
                                onAdd = ::openAdd,
                                onEditTransaction = ::openEdit,
                                onOpenBudget = { tab = MainTab.BUDGET },
                            )
                            MainTab.TRANSACTIONS -> TransactionsTab(
                                factory = factory,
                                onEdit = ::openEdit,
                                onAdd = ::openAdd,
                            )
                            MainTab.BUDGET -> BudgetTab(factory = factory)
                            MainTab.REPORTS -> ReportsTab(
                                factory = factory,
                                onMessage = { showMessage(it) },
                            )
                        }
                    }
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

        AnimatedVisibility(
            visible = subScreen == null,
            enter = fadeIn(tween(200)) +
                slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it / 2 },
            exit = fadeOut(tween(140)) +
                slideOutVertically(tween(180, easing = FastOutSlowInEasing)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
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
        }

        AnimatedVisibility(
            visible = subScreen == null,
            enter = fadeIn(tween(200)) +
                scaleIn(tween(280, easing = FastOutSlowInEasing), initialScale = 0.82f),
            exit = fadeOut(tween(140)) +
                scaleOut(tween(180, easing = FastOutSlowInEasing), targetScale = 0.82f),
            modifier = Modifier.align(Alignment.BottomEnd),
        ) {
            Box(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(end = 20.dp, bottom = 90.dp),
            ) {
                GlassFab(
                    backdrop = backdrop,
                    onClick = ::openAdd,
                )
            }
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
        val editorVm: EditorViewModel = viewModel(factory = factory)
        val editorAccounts by editorVm.accounts.collectAsStateWithLifecycle()
        val editorCategories by editorVm.categories.collectAsStateWithLifecycle()
        val transactionsById by editorVm.transactionsById.collectAsStateWithLifecycle()
        val loadingEditTarget = editingTxId > 0L && transactionsById == null
        val editing = transactionsById?.get(editingTxId)
        if (loadingEditTarget) {
            BackHandler {
                editorOpen = false
                editingTxId = -1L
            }
            // Avoid flashing the "add transaction" form before the edit target is resolved.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.28f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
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
}

@Composable
private fun DashboardTab(
    factory: ViewModelProvider.Factory,
    onSeeAll: () -> Unit,
    onAdd: () -> Unit,
    onEditTransaction: (Long) -> Unit,
    onOpenBudget: () -> Unit,
) {
    val vm: DashboardViewModel = viewModel(factory = factory)
    val state by vm.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, vm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.refreshCurrentMonth()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        vm.refreshCurrentMonth()
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // Roll the dashboard over to the new Jalali month if the app stays open past midnight.
    LaunchedEffect(vm) {
        while (true) {
            delay(60_000L)
            vm.refreshCurrentMonth()
        }
    }
    DashboardScreen(
        state = state,
        onSeeAll = onSeeAll,
        onAdd = onAdd,
        onEditTransaction = onEditTransaction,
        onOpenBudget = onOpenBudget,
    )
}

@Composable
private fun TransactionsTab(
    factory: ViewModelProvider.Factory,
    onEdit: (Long) -> Unit,
    onAdd: () -> Unit,
) {
    val vm: TransactionsViewModel = viewModel(factory = factory)
    val state by vm.state.collectAsStateWithLifecycle()
    TransactionsScreen(
        state = state,
        onQueryChange = vm::setQuery,
        onTypeChange = vm::setType,
        onApplyFilters = vm::applyFilters,
        onClearExtraFilters = vm::clearExtraFilters,
        onEdit = onEdit,
        onAdd = onAdd,
    )
}

@Composable
private fun BudgetTab(factory: ViewModelProvider.Factory) {
    val vm: BudgetViewModel = viewModel(factory = factory)
    val state by vm.state.collectAsStateWithLifecycle()
    BudgetScreen(
        state = state,
        onPreviousMonth = vm::previousMonth,
        onNextMonth = vm::nextMonth,
        onCurrentMonth = vm::goToCurrentMonth,
        onSetBudget = vm::setBudget,
        onRemoveBudget = vm::removeBudget,
    )
}

@Composable
private fun ReportsTab(
    factory: ViewModelProvider.Factory,
    onMessage: (String) -> Unit,
) {
    val vm: ReportsViewModel = viewModel(factory = factory)
    val state by vm.state.collectAsStateWithLifecycle()
    ReportsScreen(
        state = state,
        messages = vm.messages,
        onPresetSelect = vm::selectPreset,
        onStartDateChange = vm::setStartDate,
        onEndDateChange = vm::setEndDate,
        onExportPdf = vm::exportPdf,
        onMessage = onMessage,
    )
}
