package com.maliyar.app.ui.transactions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maliyar.app.data.AccountEntity
import com.maliyar.app.data.CategoryEntity
import com.maliyar.app.data.TYPE_EXPENSE
import com.maliyar.app.data.TYPE_INCOME
import com.maliyar.app.ui.components.EmptyState
import com.maliyar.app.ui.components.JalaliDatePickerDialog
import com.maliyar.app.ui.components.SegmentedPills
import com.maliyar.app.ui.components.SelectField
import com.maliyar.app.ui.components.StatColumn
import com.maliyar.app.ui.components.TransactionRow
import com.maliyar.app.ui.components.screenTopPadding
import com.maliyar.app.ui.theme.extendedColors
import com.maliyar.app.util.Fmt
import com.maliyar.app.util.Jalali
import java.time.LocalDate

@Composable
fun TransactionsScreen(
    state: TransactionsUiState,
    onQueryChange: (String) -> Unit,
    onTypeChange: (TxTypeFilter) -> Unit,
    onApplyFilters: (TransactionFilters) -> Unit,
    onClearExtraFilters: () -> Unit,
    onEdit: (Long) -> Unit,
    onAdd: () -> Unit,
) {
    var showFilterSheet by remember { mutableStateOf(false) }
    val ext = MaterialTheme.extendedColors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = screenTopPadding()),
    ) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "تراکنش‌ها",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                if (state.totalCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    ) {
                        Text(
                            text = "${Fmt.fa(state.totalCount)} تراکنش",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                placeholder = { Text("جستجو در دسته، حساب، مبلغ یا توضیح") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "پاک کردن جستجو")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SegmentedPills(
                    options = TxTypeFilter.entries,
                    selected = state.filters.type,
                    label = { it.label },
                    onSelect = onTypeChange,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                FilterButton(
                    activeCount = state.filters.extraFilterCount,
                    onClick = { showFilterSheet = true },
                )
            }

            if (state.filters.hasExtraFilters) {
                Spacer(Modifier.height(8.dp))
                ActiveFilterChips(
                    filters = state.filters,
                    accounts = state.accounts,
                    categories = state.categories,
                    onFiltersChange = onApplyFilters,
                    onClearAll = onClearExtraFilters,
                )
            }

            if (state.totalCount > 0) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "خلاصه نتایج (تومان)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${Fmt.fa(state.summary.count)} مورد",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(Modifier.fillMaxWidth()) {
                            StatColumn(
                                label = "درآمد",
                                value = Fmt.group(state.summary.income),
                                color = ext.income,
                                modifier = Modifier.weight(1f),
                            )
                            StatColumn(
                                label = "هزینه",
                                value = Fmt.group(state.summary.expense),
                                color = ext.expense,
                                modifier = Modifier.weight(1f),
                            )
                            StatColumn(
                                label = "انتقال",
                                value = Fmt.group(state.summary.transfer),
                                color = ext.transfer,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        if (state.groups.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 90.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (state.hasAnyTransaction) {
                    val hasActiveFilter = state.filters.hasExtraFilters ||
                        state.filters.type != TxTypeFilter.ALL ||
                        state.query.isNotBlank()
                    EmptyState(
                        icon = Icons.Rounded.SearchOff,
                        title = "تراکنشی پیدا نشد",
                        subtitle = "عبارت جستجو یا فیلترها را تغییر بده.",
                        action = if (hasActiveFilter) {
                            {
                                OutlinedButton(
                                    onClick = {
                                        onQueryChange("")
                                        onApplyFilters(TransactionFilters())
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Text("پاک کردن جستجو و فیلترها")
                                }
                            }
                        } else {
                            null
                        },
                    )
                } else {
                    EmptyState(
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        title = "هنوز تراکنشی نداری",
                        subtitle = "اولین درآمد یا هزینه‌ات را ثبت کن تا اینجا نمایش داده شود.",
                        action = {
                            Button(onClick = onAdd, shape = RoundedCornerShape(14.dp)) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("ثبت اولین تراکنش")
                            }
                        },
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 190.dp),
            ) {
                items(state.groups, key = { it.epochDay }) { group ->
                    Column(Modifier.animateItem()) {
                        Text(
                            text = group.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 6.dp),
                        )
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.93f),
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            border = BorderStroke(1.dp, ext.cardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(vertical = 4.dp)) {
                                group.items.forEachIndexed { index, item ->
                                    TransactionRow(item, onClick = { onEdit(item.tx.id) })
                                    if (index != group.items.lastIndex) {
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
        }
    }

    if (showFilterSheet) {
        TransactionsFilterSheet(
            initial = state.filters,
            accounts = state.accounts,
            categories = state.categories,
            onApply = onApplyFilters,
            onDismiss = { showFilterSheet = false },
        )
    }
}

@Composable
private fun FilterButton(activeCount: Int, onClick: () -> Unit) {
    val active = activeCount > 0
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (active) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                },
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.FilterList,
            contentDescription = if (active) "فیلترهای پیشرفته ($activeCount فعال)" else "فیلترهای پیشرفته",
            tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        if (activeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(17.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = Fmt.fa(activeCount),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }
}

@Composable
private fun ActiveFilterChips(
    filters: TransactionFilters,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    onFiltersChange: (TransactionFilters) -> Unit,
    onClearAll: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        filters.categoryId?.let { id ->
            val name = categories.firstOrNull { it.id == id }?.name ?: "دسته"
            ActiveChip(label = "دسته: $name") {
                onFiltersChange(filters.copy(categoryId = null))
            }
        }
        filters.accountId?.let { id ->
            val name = accounts.firstOrNull { it.id == id }?.name ?: "حساب"
            ActiveChip(label = "حساب: $name") {
                onFiltersChange(filters.copy(accountId = null))
            }
        }
        filters.startEpochDay?.let { day ->
            ActiveChip(label = "از ${Jalali.formatShort(LocalDate.ofEpochDay(day))}") {
                onFiltersChange(filters.copy(startEpochDay = null))
            }
        }
        filters.endEpochDay?.let { day ->
            ActiveChip(label = "تا ${Jalali.formatShort(LocalDate.ofEpochDay(day))}") {
                onFiltersChange(filters.copy(endEpochDay = null))
            }
        }
        Text(
            text = "پاک کردن",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onClearAll)
                .padding(horizontal = 8.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun ActiveChip(label: String, onRemove: () -> Unit) {
    Surface(
        onClick = onRemove,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "حذف فیلتر",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

private enum class DateTarget { START, END }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionsFilterSheet(
    initial: TransactionFilters,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    onApply: (TransactionFilters) -> Unit,
    onDismiss: () -> Unit,
) {
    var local by remember(initial) { mutableStateOf(initial) }
    var dateTarget by remember { mutableStateOf<DateTarget?>(null) }
    val today = remember { LocalDate.now() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    fun updateType(type: TxTypeFilter) {
        var next = local.copy(type = type)
        if (type == TxTypeFilter.TRANSFER) {
            next = next.copy(categoryId = null)
        } else if (next.categoryId != null) {
            val category = categories.firstOrNull { it.id == next.categoryId }
            val valid = when (type) {
                TxTypeFilter.EXPENSE -> category?.type == TYPE_EXPENSE
                TxTypeFilter.INCOME -> category?.type == TYPE_INCOME
                TxTypeFilter.ALL -> category != null
                TxTypeFilter.TRANSFER -> false
            }
            if (!valid) next = next.copy(categoryId = null)
        }
        local = next
    }

    val categoryOptions: List<CategoryEntity?> = remember(categories, local.type) {
        val filtered = when (local.type) {
            TxTypeFilter.EXPENSE -> categories.filter { it.type == TYPE_EXPENSE }
            TxTypeFilter.INCOME -> categories.filter { it.type == TYPE_INCOME }
            TxTypeFilter.ALL -> categories
            TxTypeFilter.TRANSFER -> emptyList()
        }
        listOf<CategoryEntity?>(null) + filtered
    }
    val accountOptions: List<AccountEntity?> = remember(accounts) {
        listOf<AccountEntity?>(null) + accounts
    }

    val thisMonthRange = remember(today) {
        val range = Jalali.currentMonth(today).range()
        range.start to (range.endExclusive - 1)
    }
    val lastMonthRange = remember(today) {
        val range = Jalali.currentMonth(today).previous().range()
        range.start to (range.endExclusive - 1)
    }
    val last7Range = remember(today) {
        today.minusDays(6).toEpochDay() to today.toEpochDay()
    }
    val last30Range = remember(today) {
        today.minusDays(29).toEpochDay() to today.toEpochDay()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
        ) {
            Text(
                text = "فیلتر تراکنش‌ها",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(12.dp))

            Text(
                text = "نوع تراکنش",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            SegmentedPills(
                options = TxTypeFilter.entries,
                selected = local.type,
                label = { it.label },
                onSelect = { updateType(it) },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))

            val categoryText = when {
                local.type == TxTypeFilter.TRANSFER -> "برای انتقال کاربردی ندارد"
                local.categoryId == null -> "همه دسته‌ها"
                else -> categories.firstOrNull { it.id == local.categoryId }?.name ?: "همه دسته‌ها"
            }
            SelectField(
                label = "دسته‌بندی",
                selectedText = categoryText,
                options = categoryOptions,
                optionLabel = { it?.name ?: "همه دسته‌ها" },
                onSelect = { local = local.copy(categoryId = it?.id) },
                enabled = local.type != TxTypeFilter.TRANSFER,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))

            val accountText = local.accountId?.let { id ->
                accounts.firstOrNull { it.id == id }?.name
            } ?: "همه حساب‌ها"
            SelectField(
                label = "حساب",
                selectedText = accountText,
                options = accountOptions,
                optionLabel = { it?.name ?: "همه حساب‌ها" },
                onSelect = { local = local.copy(accountId = it?.id) },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "در تراکنش‌های انتقال، حساب مبدأ و مقصد بررسی می‌شود.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DateFilterField(
                    label = "از تاریخ",
                    date = local.startEpochDay?.let { LocalDate.ofEpochDay(it) },
                    onClick = { dateTarget = DateTarget.START },
                    onClear = { local = local.copy(startEpochDay = null) },
                    modifier = Modifier.weight(1f),
                )
                DateFilterField(
                    label = "تا تاریخ",
                    date = local.endEpochDay?.let { LocalDate.ofEpochDay(it) },
                    onClick = { dateTarget = DateTarget.END },
                    onClear = { local = local.copy(endEpochDay = null) },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(12.dp))

            Text(
                text = "بازه‌های سریع",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DatePresetChip(
                    label = "این ماه",
                    selected = local.startEpochDay == thisMonthRange.first && local.endEpochDay == thisMonthRange.second,
                    onClick = { local = local.copy(startEpochDay = thisMonthRange.first, endEpochDay = thisMonthRange.second) },
                )
                DatePresetChip(
                    label = "ماه قبل",
                    selected = local.startEpochDay == lastMonthRange.first && local.endEpochDay == lastMonthRange.second,
                    onClick = { local = local.copy(startEpochDay = lastMonthRange.first, endEpochDay = lastMonthRange.second) },
                )
                DatePresetChip(
                    label = "۷ روز اخیر",
                    selected = local.startEpochDay == last7Range.first && local.endEpochDay == last7Range.second,
                    onClick = { local = local.copy(startEpochDay = last7Range.first, endEpochDay = last7Range.second) },
                )
                DatePresetChip(
                    label = "۳۰ روز اخیر",
                    selected = local.startEpochDay == last30Range.first && local.endEpochDay == last30Range.second,
                    onClick = { local = local.copy(startEpochDay = last30Range.first, endEpochDay = last30Range.second) },
                )
            }
            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { local = TransactionFilters() },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("پاک کردن")
                }
                Button(
                    onClick = {
                        onApply(local)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("اعمال فیلتر")
                }
            }
        }
    }

    val target = dateTarget
    if (target != null) {
        val initialDate = when (target) {
            DateTarget.START -> local.startEpochDay?.let { LocalDate.ofEpochDay(it) }
                ?: local.endEpochDay?.let { LocalDate.ofEpochDay(it) }
                ?: today
            DateTarget.END -> local.endEpochDay?.let { LocalDate.ofEpochDay(it) }
                ?: local.startEpochDay?.let { LocalDate.ofEpochDay(it) }
                ?: today
        }
        JalaliDatePickerDialog(
            initialDate = initialDate,
            onDismiss = { dateTarget = null },
            onConfirm = { picked ->
                val day = picked.toEpochDay()
                local = when (target) {
                    DateTarget.START -> {
                        val end = local.endEpochDay
                        local.copy(
                            startEpochDay = day,
                            endEpochDay = if (end != null && end < day) day else end,
                        )
                    }
                    DateTarget.END -> {
                        val start = local.startEpochDay
                        local.copy(
                            endEpochDay = day,
                            startEpochDay = if (start != null && start > day) day else start,
                        )
                    }
                }
                dateTarget = null
            },
        )
    }
}

@Composable
private fun DateFilterField(
    label: String,
    date: LocalDate?,
    onClick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = date?.let { Jalali.formatShort(it) } ?: "بدون محدودیت",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (date != null) FontWeight.Medium else FontWeight.Normal,
                    color = if (date != null) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                )
            }
            if (date != null) {
                IconButton(onClick = onClear, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "حذف تاریخ",
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Rounded.DateRange,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun DatePresetChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
        },
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}
