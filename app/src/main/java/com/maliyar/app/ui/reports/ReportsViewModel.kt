package com.maliyar.app.ui.reports

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maliyar.app.data.FinanceRepository
import com.maliyar.app.data.TYPE_TRANSFER
import com.maliyar.app.data.TransactionEntity
import com.maliyar.app.util.CategoryExpense
import com.maliyar.app.util.EpochRange
import com.maliyar.app.util.FinanceCalc
import com.maliyar.app.util.JMonth
import com.maliyar.app.util.Jalali
import com.maliyar.app.util.MonthBreakdown
import com.maliyar.app.util.TransactionUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

enum class ReportPreset(val label: String) {
    THIS_MONTH("این ماه"),
    LAST_MONTH("ماه قبل"),
    LAST_3_MONTHS("۳ ماه اخیر"),
    LAST_6_MONTHS("۶ ماه اخیر"),
    THIS_YEAR("امسال"),
    CUSTOM("بازه دلخواه"),
}

/** Inclusive epoch-day start and end. */
data class ReportDateRange(
    val startEpochDay: Long,
    val endEpochDay: Long,
)

object ReportRanges {

    fun preset(preset: ReportPreset, today: LocalDate): ReportDateRange {
        val current = Jalali.currentMonth(today)
        return when (preset) {
            ReportPreset.THIS_MONTH -> current.inclusiveRange()
            ReportPreset.LAST_MONTH -> current.previous().inclusiveRange()
            ReportPreset.LAST_3_MONTHS -> monthsBackIncludingCurrent(current, 3, today)
            ReportPreset.LAST_6_MONTHS -> monthsBackIncludingCurrent(current, 6, today)
            ReportPreset.THIS_YEAR -> {
                val j = Jalali.fromGregorian(today)
                val yearStart = Jalali.toGregorian(j.year, 1, 1).toEpochDay()
                ReportDateRange(yearStart, maxOf(yearStart, today.toEpochDay()))
            }
            ReportPreset.CUSTOM -> current.inclusiveRange()
        }
    }

    private fun JMonth.inclusiveRange(): ReportDateRange {
        val range = range()
        return ReportDateRange(range.start, range.endExclusive - 1)
    }

    private fun monthsBackIncludingCurrent(
        current: JMonth,
        count: Int,
        today: LocalDate,
    ): ReportDateRange {
        var startMonth = current
        repeat((count - 1).coerceAtLeast(0)) { startMonth = startMonth.previous() }
        val start = startMonth.range().start
        return ReportDateRange(start, maxOf(start, today.toEpochDay()))
    }
}

data class ReportsUiState(
    val loading: Boolean = true,
    val preset: ReportPreset = ReportPreset.THIS_MONTH,
    val startEpochDay: Long = 0,
    val endEpochDay: Long = 0,
    val rangeLabel: String = "",
    val income: Long = 0,
    val expense: Long = 0,
    val transferTotal: Long = 0,
    val transactionCount: Int = 0,
    val categories: List<CategoryExpense> = emptyList(),
    val months: List<MonthBreakdown> = emptyList(),
    val details: List<TransactionUi> = emptyList(),
    val exporting: Boolean = false,
) {
    val net: Long get() = income - expense
}

class ReportsViewModel(
    repository: FinanceRepository,
    private val exporter: ReportPdfExporter,
) : ViewModel() {

    private data class Controls(
        val preset: ReportPreset,
        val range: ReportDateRange,
        val exporting: Boolean,
    )

    private val initialRange = ReportRanges.preset(ReportPreset.THIS_MONTH, LocalDate.now())
    private val controls = MutableStateFlow(
        Controls(
            preset = ReportPreset.THIS_MONTH,
            range = initialRange,
            exporting = false,
        ),
    )

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    val state: StateFlow<ReportsUiState> = combine(
        repository.transactions,
        repository.categories,
        repository.accounts,
        controls,
    ) { transactions, categories, accounts, c ->
        val start = minOf(c.range.startEpochDay, c.range.endEpochDay)
        val end = maxOf(c.range.startEpochDay, c.range.endEpochDay)
        val range = EpochRange(start, end + 1)
        val summary = FinanceCalc.summarize(transactions, range)
        val transactionsInRange = transactions.filter { it.dateEpochDay in range }
        val transferTotal = transactionsInRange
            .filter { it.type == TYPE_TRANSFER }
            .sumOf { it.amount }
        val sortedForPdf = transactionsInRange.sortedWith(
            compareBy<TransactionEntity> { it.dateEpochDay }
                .thenBy { it.createdAt }
                .thenBy { it.id },
        )
        ReportsUiState(
            loading = false,
            preset = c.preset,
            startEpochDay = start,
            endEpochDay = end,
            rangeLabel = Jalali.formatRange(start, end),
            income = summary.income,
            expense = summary.expense,
            transferTotal = transferTotal,
            transactionCount = transactionsInRange.size,
            categories = FinanceCalc.expensesByCategory(transactions, categories, range),
            months = FinanceCalc.monthlyBreakdown(transactions, start, end),
            details = FinanceCalc.toUi(sortedForPdf, categories, accounts),
            exporting = c.exporting,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportsUiState())

    fun selectPreset(preset: ReportPreset) {
        controls.update { c ->
            if (preset == ReportPreset.CUSTOM) {
                c.copy(preset = preset)
            } else {
                c.copy(
                    preset = preset,
                    range = ReportRanges.preset(preset, LocalDate.now()),
                )
            }
        }
    }

    fun setStartDate(epochDay: Long) {
        controls.update { c ->
            val end = c.range.endEpochDay
            c.copy(
                preset = ReportPreset.CUSTOM,
                range = ReportDateRange(epochDay, if (end < epochDay) epochDay else end),
            )
        }
    }

    fun setEndDate(epochDay: Long) {
        controls.update { c ->
            val start = c.range.startEpochDay
            c.copy(
                preset = ReportPreset.CUSTOM,
                range = ReportDateRange(if (start > epochDay) epochDay else start, epochDay),
            )
        }
    }

    fun exportPdf(uri: Uri) {
        val snapshot = state.value
        if (snapshot.loading || snapshot.exporting) return
        viewModelScope.launch {
            controls.update { it.copy(exporting = true) }
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    exporter.export(uri, snapshot.copy(exporting = false))
                }
            }
            controls.update { it.copy(exporting = false) }
            result.onSuccess {
                _messages.tryEmit("گزارش PDF با موفقیت ذخیره شد")
            }.onFailure {
                _messages.tryEmit("ذخیره گزارش ناموفق بود. دوباره تلاش کن.")
            }
        }
    }
}
