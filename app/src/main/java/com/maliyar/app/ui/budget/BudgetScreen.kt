package com.maliyar.app.ui.budget

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.maliyar.app.data.CategoryEntity
import com.maliyar.app.ui.components.CategoryBubble
import com.maliyar.app.ui.components.MonthSwitcher
import com.maliyar.app.ui.components.ProgressBar
import com.maliyar.app.ui.components.SectionCard
import com.maliyar.app.ui.components.SelectField
import com.maliyar.app.ui.components.screenTopPadding
import com.maliyar.app.ui.theme.extendedColors
import com.maliyar.app.util.BudgetProgress
import com.maliyar.app.util.Fmt
import kotlin.math.roundToInt

@Composable
fun BudgetScreen(
    state: BudgetUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onCurrentMonth: () -> Unit,
    onSetBudget: (Long, Long) -> Unit,
    onRemoveBudget: (Long) -> Unit,
) {
    var dialogOpen by remember { mutableStateOf(false) }
    var editingCategoryId by remember { mutableStateOf<Long?>(null) }
    var preselectedCategoryId by remember { mutableStateOf<Long?>(null) }

    fun openAdd(preselect: Long? = null) {
        editingCategoryId = null
        preselectedCategoryId = preselect
        dialogOpen = true
    }

    fun openEdit(categoryId: Long) {
        editingCategoryId = categoryId
        preselectedCategoryId = null
        dialogOpen = true
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = screenTopPadding(), bottom = 190.dp),
    ) {
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "بودجه ماهانه",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        onClick = { openAdd() },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "بودجه جدید",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                MonthSwitcher(
                    monthLabel = state.monthLabel,
                    isCurrentMonth = state.isCurrentMonth,
                    onPrevious = onPreviousMonth,
                    onNext = onNextMonth,
                    onCurrent = onCurrentMonth,
                )
                Spacer(Modifier.height(12.dp))
                BudgetSummaryCard(state = state)
            }
        }

        item {
            Spacer(Modifier.height(12.dp))
            SectionCard(
                title = "بودجه دسته‌ها",
                action = if (state.budgets.isNotEmpty()) {
                    {
                        TextButton(onClick = { openAdd() }) { Text("افزودن") }
                    }
                } else {
                    null
                },
            ) {
                if (state.budgets.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PieChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "هنوز بودجه‌ای تعیین نشده",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "برای دسته‌های هزینه سقف ماهانه تعیین کن تا پیشرفت خرج‌کرد را ببینی. بودجه هر ماه تکرار می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { openAdd() },
                            enabled = state.expenseCategories.isNotEmpty(),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("افزودن بودجه")
                        }
                    }
                } else {
                    state.budgets.forEachIndexed { index, item ->
                        BudgetRow(item = item, onClick = { openEdit(item.categoryId) })
                        if (index != state.budgets.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            )
                        }
                    }
                }
            }
        }

        if (state.unbudgeted.isNotEmpty()) {
            item {
                Spacer(Modifier.height(10.dp))
                SectionCard(title = "بدون بودجه در ${state.monthLabel}") {
                    state.unbudgeted.forEachIndexed { index, item ->
                        UnbudgetedRow(item = item, onClick = { openAdd(item.category.id) })
                        if (index != state.unbudgeted.lastIndex) {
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

    if (dialogOpen) {
        val editingBudget = state.budgets.firstOrNull { it.categoryId == editingCategoryId }
        BudgetEditorDialog(
            categories = state.expenseCategories,
            editingBudget = editingBudget,
            preselectedCategoryId = preselectedCategoryId,
            onDismiss = { dialogOpen = false },
            onSave = { categoryId, amount ->
                onSetBudget(categoryId, amount)
                dialogOpen = false
            },
            onDelete = { categoryId ->
                onRemoveBudget(categoryId)
                dialogOpen = false
            },
        )
    }
}

@Composable
private fun BudgetSummaryCard(state: BudgetUiState) {
    val gradient = MaterialTheme.extendedColors.balanceGradient
    val totalBudget = state.totalBudget
    val spent = state.totalBudgetedSpent
    val remaining = totalBudget - spent
    val progress = if (totalBudget > 0L) spent.toFloat() / totalBudget else 0f
    val over = totalBudget > 0L && spent > totalBudget
    val percent = (progress * 100).roundToInt()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(gradient)),
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "بودجه کل ماه",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = Fmt.group(totalBudget),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "تومان",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.padding(bottom = 3.dp),
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = 0.18f)) {
                    Text(
                        text = if (totalBudget > 0L) "${Fmt.fa(percent)}٪ مصرف‌شده" else "تعیین نشده",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            if (totalBudget > 0L) {
                ProgressBar(
                    progress = progress,
                    color = if (over) Color(0xFFFFC9C4) else Color.White,
                    trackColor = Color.White.copy(alpha = 0.22f),
                    height = 8.dp,
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "خرج‌شده: ${Fmt.group(spent)} تومان",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (remaining >= 0L) {
                            "باقیمانده: ${Fmt.group(remaining)} تومان"
                        } else {
                            "بیشتر از بودجه: ${Fmt.group(-remaining)} تومان"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                    )
                }
                val unbudgetedSpend = state.totalMonthExpense - spent
                if (unbudgetedSpend > 0L) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = "هزینه بدون بودجه در این ماه: ${Fmt.group(unbudgetedSpend)} تومان",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                    )
                }
            } else {
                Text(
                    text = "کل هزینه‌های ${state.monthLabel}: ${Fmt.group(state.totalMonthExpense)} تومان",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "با تعیین بودجه برای دسته‌ها، پیشرفت ماه را همین‌جا ببین.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.75f),
                )
            }
        }
    }
}

@Composable
private fun BudgetRow(item: BudgetProgress, onClick: () -> Unit) {
    val ext = MaterialTheme.extendedColors
    val accent = if (item.isOver) ext.expense else MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryBubble(iconKey = item.icon, color = item.color, size = 40.dp, iconSize = 21.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (item.isOver) ext.expenseContainer else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                ) {
                    Text(
                        text = "${Fmt.fa(item.percent)}٪",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = "بودجه ماهانه: ${Fmt.group(item.budget)} تومان",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            ProgressBar(
                progress = item.progress,
                color = accent,
                trackColor = if (item.isOver) ext.expenseContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.surfaceVariant,
                height = 8.dp,
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "خرج‌شده: ${Fmt.group(item.spent)} تومان",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (item.remaining >= 0L) {
                        "باقیمانده: ${Fmt.group(item.remaining)} تومان"
                    } else {
                        "بیشتر: ${Fmt.group(-item.remaining)} تومان"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun UnbudgetedRow(item: UnbudgetedSpending, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryBubble(iconKey = item.category.icon, color = item.category.color, size = 38.dp, iconSize = 20.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = item.category.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "خرج‌شده در این ماه",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${Fmt.group(item.spent)} تومان",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = "تعیین بودجه",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun BudgetEditorDialog(
    categories: List<CategoryEntity>,
    editingBudget: BudgetProgress?,
    preselectedCategoryId: Long?,
    onDismiss: () -> Unit,
    onSave: (categoryId: Long, amount: Long) -> Unit,
    onDelete: (categoryId: Long) -> Unit,
) {
    val locked = editingBudget != null
    var selectedCategoryId by remember {
        mutableLongStateOf(editingBudget?.categoryId ?: preselectedCategoryId ?: -1L)
    }
    var amountText by remember {
        mutableStateOf(editingBudget?.budget?.toString() ?: "")
    }
    val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }
    val options = if (locked) {
        listOfNotNull(selectedCategory)
    } else {
        categories
    }
    val amount = amountText.toLongOrNull() ?: 0L
    val canSave = selectedCategory != null && amount > 0L

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding()
                        .padding(20.dp),
                ) {
                    Text(
                        text = if (editingBudget == null) "تعیین بودجه ماهانه" else "ویرایش بودجه",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "این سقف برای همه ماه‌ها اعمال می‌شود و در ابتدای هر ماه از صفر شروع می‌کند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(14.dp))
                    SelectField(
                        label = "دسته‌بندی هزینه",
                        selectedText = selectedCategory?.name ?: "",
                        options = options,
                        optionLabel = { it.name },
                        onSelect = { selectedCategoryId = it.id },
                        placeholder = "انتخاب دسته",
                        enabled = !locked && options.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (locked) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "برای تغییر دسته، این بودجه را حذف و بودجه جدید بساز.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (categories.isEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "دسته هزینه‌ای وجود ندارد؛ ابتدا از تنظیمات دسته اضافه کن.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = Fmt.digitsOnly(it).take(12) },
                        label = { Text("سقف بودجه (تومان)") },
                        supportingText = {
                            Text(if (amount > 0L) Fmt.toman(amount) else "مبلغ را به تومان وارد کن")
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (editingBudget != null) {
                        Spacer(Modifier.height(4.dp))
                        TextButton(
                            onClick = { onDelete(editingBudget.categoryId) },
                            modifier = Modifier.align(Alignment.Start),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "حذف بودجه",
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("انصراف")
                        }
                        Button(
                            onClick = {
                                if (canSave) onSave(selectedCategoryId, amount)
                            },
                            enabled = canSave,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("ذخیره")
                        }
                    }
                }
            }
        }
    }
}
