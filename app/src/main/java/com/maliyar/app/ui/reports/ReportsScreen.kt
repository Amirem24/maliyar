package com.maliyar.app.ui.reports

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maliyar.app.ui.components.CategoryBubble
import com.maliyar.app.ui.components.JalaliDatePickerDialog
import com.maliyar.app.ui.components.ProgressBar
import com.maliyar.app.ui.components.screenTopPadding
import com.maliyar.app.ui.theme.extendedColors
import com.maliyar.app.util.CategoryExpense
import com.maliyar.app.util.Fmt
import com.maliyar.app.util.Jalali
import com.maliyar.app.util.MonthBreakdown
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import kotlin.math.roundToInt

private enum class ReportDateTarget { START, END }

@Composable
fun ReportsScreen(
    state: ReportsUiState,
    messages: Flow<String>,
    onPresetSelect: (ReportPreset) -> Unit,
    onStartDateChange: (Long) -> Unit,
    onEndDateChange: (Long) -> Unit,
    onExportPdf: (Uri) -> Unit,
    onMessage: (String) -> Unit,
) {
    val ext = MaterialTheme.extendedColors
    var dateTarget by remember { mutableStateOf<ReportDateTarget?>(null) }

    LaunchedEffect(Unit) {
        messages.collect { onMessage(it) }
    }

    val createPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri -> uri?.let(onExportPdf) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = screenTopPadding(), bottom = 190.dp),
    ) {
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "گزارش مالی",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "خلاصه درآمد، هزینه و انتقال‌ها در بازه دلخواه",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (!state.exporting && !state.loading) {
                                createPdfLauncher.launch(reportFileName())
                            }
                        },
                        enabled = !state.loading && !state.exporting,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                    ) {
                        if (state.exporting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (state.exporting) "در حال ساخت" else "خروجی PDF",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ReportPreset.entries.forEach { preset ->
                        PresetChip(
                            label = preset.label,
                            selected = state.preset == preset,
                            onClick = { onPresetSelect(preset) },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            text = "بازه گزارش",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            DateBox(
                                label = "از تاریخ",
                                date = LocalDate.ofEpochDay(state.startEpochDay),
                                enabled = !state.loading,
                                onClick = { dateTarget = ReportDateTarget.START },
                                modifier = Modifier.weight(1f),
                            )
                            DateBox(
                                label = "تا تاریخ",
                                date = LocalDate.ofEpochDay(state.endEpochDay),
                                enabled = !state.loading,
                                onClick = { dateTarget = ReportDateTarget.END },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = state.rangeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }

        // ---- Summary ----
        item {
            Spacer(Modifier.height(14.dp))
            ReportSectionTitle("خلاصه مالی")
            Column(Modifier.padding(horizontal = 20.dp)) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.93f),
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(12.dp)) {
                        val netAccent = if (state.net >= 0L) ext.income else ext.expense
                        val netContainer = if (state.net >= 0L) ext.incomeContainer else ext.expenseContainer
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ReportStatTile(
                                title = "درآمد کل",
                                amount = Fmt.group(state.income),
                                unit = "تومان",
                                accent = ext.income,
                                container = ext.incomeContainer,
                                modifier = Modifier.weight(1f),
                            )
                            ReportStatTile(
                                title = "هزینه کل",
                                amount = Fmt.group(state.expense),
                                unit = "تومان",
                                accent = ext.expense,
                                container = ext.expenseContainer,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ReportStatTile(
                                title = "مانده خالص",
                                amount = Fmt.group(state.net),
                                unit = "تومان",
                                accent = netAccent,
                                container = netContainer,
                                modifier = Modifier.weight(1f),
                            )
                            ReportStatTile(
                                title = "انتقال‌ها",
                                amount = Fmt.group(state.transferTotal),
                                unit = "تومان",
                                accent = ext.transfer,
                                container = ext.transferContainer,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${Fmt.fa(state.transactionCount)} تراکنش در این بازه",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "انتقال بین حساب‌ها در جمع درآمد و هزینه لحاظ نمی‌شود.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // ---- Category breakdown ----
        item {
            Spacer(Modifier.height(12.dp))
            ReportSectionTitle("هزینه به تفکیک دسته‌بندی")
            Column(Modifier.padding(horizontal = 20.dp)) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.93f),
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (state.categories.isEmpty()) {
                        Text(
                            text = "در این بازه هزینه‌ای ثبت نشده است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    } else {
                        Column(Modifier.padding(vertical = 4.dp)) {
                            state.categories.forEachIndexed { index, item ->
                                CategoryReportRow(item)
                                if (index != state.categories.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ---- Monthly breakdown ----
        item {
            Spacer(Modifier.height(12.dp))
            ReportSectionTitle("روند ماهانه")
            Column(Modifier.padding(horizontal = 20.dp)) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.93f),
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (state.months.isEmpty()) {
                        Text(
                            text = "ماهی در این بازه وجود ندارد.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    } else {
                        Column(Modifier.padding(vertical = 4.dp)) {
                            state.months.forEachIndexed { index, item ->
                                MonthReportRow(item)
                                if (index != state.months.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(14.dp))
            Text(
                text = "خروجی PDF شامل خلاصه مالی، جدول دسته‌بندی‌ها، روند ماهانه و فهرست کامل تراکنش‌های این بازه است. مبالغ به تومان هستند.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    val target = dateTarget
    if (target != null) {
        val initialDate = when (target) {
            ReportDateTarget.START -> LocalDate.ofEpochDay(state.startEpochDay)
            ReportDateTarget.END -> LocalDate.ofEpochDay(state.endEpochDay)
        }
        JalaliDatePickerDialog(
            initialDate = initialDate,
            onDismiss = { dateTarget = null },
            onConfirm = { picked ->
                when (target) {
                    ReportDateTarget.START -> onStartDateChange(picked.toEpochDay())
                    ReportDateTarget.END -> onEndDateChange(picked.toEpochDay())
                }
                dateTarget = null
            },
        )
    }
}

private fun reportFileName(): String {
    val j = Jalali.fromGregorian(LocalDate.now())
    val stamp = Fmt.fa(
        "${j.year}-${j.month.toString().padStart(2, '0')}-${j.day.toString().padStart(2, '0')}",
    )
    return "گزارش-مالیار-$stamp.pdf"
}

@Composable
private fun ReportSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 6.dp),
    )
}

@Composable
private fun PresetChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
        },
        border = if (selected) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.extendedColors.cardBorder)
        },
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun DateBox(
    label: String,
    date: LocalDate,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = Jalali.formatLong(date),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ReportStatTile(
    title: String,
    amount: String,
    unit: String,
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(container.copy(alpha = 0.65f))
            .padding(12.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = amount,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = unit,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CategoryReportRow(item: CategoryExpense) {
    val percent = (item.share * 100).roundToInt()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryBubble(iconKey = item.icon, color = item.color, size = 36.dp, iconSize = 19.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${Fmt.group(item.amount)} تومان",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressBar(
                    progress = item.share,
                    color = Color(item.color),
                    height = 6.dp,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "${Fmt.fa(percent)}٪",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(36.dp),
                )
            }
        }
    }
}

@Composable
private fun MonthReportRow(item: MonthBreakdown) {
    val ext = MaterialTheme.extendedColors
    val net = item.net
    val netColor = when {
        net > 0L -> ext.income
        net < 0L -> ext.expense
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val netText = if (net > 0L) "+ ${Fmt.group(net)}" else Fmt.group(net)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = item.month.label(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "مانده: $netText",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = netColor,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(5.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "درآمد: ${Fmt.group(item.income)}",
                style = MaterialTheme.typography.labelSmall,
                color = ext.income,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "هزینه: ${Fmt.group(item.expense)}",
                style = MaterialTheme.typography.labelSmall,
                color = ext.expense,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
