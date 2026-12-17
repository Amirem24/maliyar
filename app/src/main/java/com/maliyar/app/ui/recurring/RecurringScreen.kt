package com.maliyar.app.ui.recurring

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maliyar.app.data.AccountEntity
import com.maliyar.app.data.CategoryEntity
import com.maliyar.app.data.RecurringEntity
import com.maliyar.app.data.TYPE_EXPENSE
import com.maliyar.app.data.TYPE_INCOME
import com.maliyar.app.data.TYPE_TRANSFER
import com.maliyar.app.ui.components.ConfirmDialog
import com.maliyar.app.ui.components.SegmentedPills
import com.maliyar.app.ui.components.SelectField
import com.maliyar.app.ui.components.screenTopPadding
import com.maliyar.app.ui.theme.extendedColors
import com.maliyar.app.util.Fmt
import com.maliyar.app.util.Jalali
import java.time.LocalDate

private val RECURRING_TYPES = listOf(TYPE_EXPENSE, TYPE_INCOME, TYPE_TRANSFER)

private fun recurringTypeLabel(type: String): String = when (type) {
    TYPE_INCOME -> "درآمد"
    TYPE_TRANSFER -> "انتقال"
    else -> "هزینه"
}

@Composable
fun RecurringScreen(vm: RecurringViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val ext = MaterialTheme.extendedColors

    var showEditor by remember { mutableStateOf(false) }
    var editingRuleId by remember { mutableStateOf<Long?>(null) }
    var deleteTarget by remember { mutableStateOf<RecurringEntity?>(null) }

    fun openAdd() {
        editingRuleId = null
        showEditor = true
    }

    fun openEdit(rule: RecurringEntity) {
        editingRuleId = rule.id
        showEditor = true
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(top = screenTopPadding(), bottom = 24.dp),
    ) {
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Repeat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "ثبت خودکار تراکنش‌های ماهانه",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "قوانین فعال هر ماه یک بار در روز تعیین‌شده (و در ماه‌های کوتاه‌تر در آخرین روز ماه) خودکار ثبت می‌شوند. با باز کردن برنامه، موعدهای گذشته جبران می‌شوند.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "قوانین من",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    if (state.rules.isNotEmpty()) {
                        Text(
                            text = "${Fmt.fa(state.rules.size)} قانون",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = ::openAdd, enabled = !state.loading) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("افزودن")
                    }
                }
            }
        }

        if (state.rules.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.93f),
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = BorderStroke(1.dp, ext.cardBorder),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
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
                                imageVector = Icons.Rounded.Repeat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "هنوز قانونی نساخته‌ای",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "برای حقوق، اجاره، اقساط یا پس‌انداز خودکار یک قانون ماهانه بساز تا هر ماه خودکار ثبت شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = ::openAdd, enabled = !state.loading, shape = RoundedCornerShape(14.dp)) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("افزودن قانون")
                        }
                    }
                }
            }
        } else {
            items(state.rules, key = { it.id }) { rule ->
                RecurringRuleCard(
                    rule = rule,
                    accounts = state.accounts,
                    categories = state.categories,
                    onToggle = { vm.setEnabled(rule, it) },
                    onEdit = { openEdit(rule) },
                    onDelete = { deleteTarget = rule },
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 5.dp)
                        .animateItem(),
                )
            }
        }
    }

    if (showEditor) {
        val editing = editingRuleId?.let { id -> state.rules.firstOrNull { it.id == id } }
        RecurringEditorDialog(
            editing = editing,
            accounts = state.accounts,
            categories = state.categories,
            onDismiss = { showEditor = false },
            onSave = { type, amount, categoryId, accountId, transferAccountId, note, day, enabled ->
                vm.save(editing, type, amount, categoryId, accountId, transferAccountId, note, day, enabled)
                showEditor = false
            },
        )
    }

    deleteTarget?.let { rule ->
        ConfirmDialog(
            title = "حذف قانون تکرارشونده؟",
            text = "تراکنش‌های قبلی که ساخته شده‌اند باقی می‌مانند، اما دیگر تراکنش جدیدی به‌طور خودکار ثبت نمی‌شود.",
            confirmLabel = "حذف",
            onConfirm = { vm.delete(rule) },
            onDismiss = { deleteTarget = null },
        )
    }
}

@Composable
private fun RecurringRuleCard(
    rule: RecurringEntity,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = MaterialTheme.extendedColors
    val accountsById = remember(accounts) { accounts.associateBy { it.id } }
    val category = remember(categories, rule.categoryId) { categories.firstOrNull { it.id == rule.categoryId } }
    val isTransfer = rule.type == TYPE_TRANSFER
    val isIncome = rule.type == TYPE_INCOME
    val accent = when {
        isTransfer -> ext.transfer
        isIncome -> ext.income
        else -> ext.expense
    }
    val icon = when {
        isTransfer -> Icons.Rounded.SwapHoriz
        isIncome -> Icons.Rounded.ArrowDownward
        else -> Icons.Rounded.ArrowUpward
    }
    val title = if (isTransfer) "انتقال" else category?.name ?: "سایر"
    val accountText = if (isTransfer) {
        val source = accountsById[rule.accountId]?.name ?: "—"
        val destination = accountsById[rule.transferAccountId]?.name ?: "—"
        "از $source به $destination"
    } else {
        accountsById[rule.accountId]?.name ?: "—"
    }
    val amountText = if (isTransfer) Fmt.group(rule.amount) else Fmt.signed(rule.amount, isIncome)
    val today = LocalDate.now()
    val nextDate = LocalDate.ofEpochDay(rule.nextEpochDay)
    val nextText = when {
        !rule.enabled -> "غیرفعال است؛ با روشن کردن، دوباره ثبت می‌شود"
        rule.nextEpochDay < today.toEpochDay() -> "موعد بعدی: ${Jalali.formatLong(nextDate)} (در انتظار ثبت)"
        rule.nextEpochDay == today.toEpochDay() -> "موعد بعدی: امروز"
        else -> "موعد بعدی: ${Jalali.formatLong(nextDate)}"
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.93f),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, ext.cardBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = amountText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = accent,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = accountText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(4.dp))
                Switch(
                    checked = rule.enabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier.scale(0.9f),
                )
            }
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 6.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = if (rule.enabled) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "روز ${Fmt.fa(rule.dayOfMonth)} هر ماه",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = nextText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!rule.enabled) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f),
                        ) {
                            Text(
                                text = "غیرفعال",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
            if (rule.note.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = rule.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("ویرایش")
                }
            }
        }
    }
}

@Composable
private fun RecurringEditorDialog(
    editing: RecurringEntity?,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (
        type: String,
        amount: Long,
        categoryId: Long,
        accountId: Long,
        transferAccountId: Long?,
        note: String,
        dayOfMonth: Int,
        enabled: Boolean,
    ) -> Unit,
) {
    val today = remember { LocalDate.now() }
    var type by remember { mutableStateOf(editing?.type ?: TYPE_EXPENSE) }
    var amountText by remember { mutableStateOf(editing?.amount?.toString() ?: "") }
    var categoryId by remember { mutableLongStateOf(editing?.categoryId ?: -1L) }
    var accountId by remember { mutableLongStateOf(editing?.accountId ?: -1L) }
    var transferAccountId by remember { mutableLongStateOf(editing?.transferAccountId ?: -1L) }
    var dayOfMonth by remember { mutableIntStateOf(editing?.dayOfMonth ?: Jalali.fromGregorian(today).day) }
    var note by remember { mutableStateOf(editing?.note ?: "") }
    var enabled by remember { mutableStateOf(editing?.enabled ?: true) }

    val isTransfer = type == TYPE_TRANSFER
    val typeCategories = remember(categories, type) {
        if (type == TYPE_TRANSFER) emptyList() else categories.filter { it.type == type }
    }

    LaunchedEffect(type, typeCategories, accounts) {
        val sourceId = if (accountId > 0L && accounts.any { it.id == accountId }) {
            accountId
        } else {
            accounts.firstOrNull()?.id ?: -1L
        }
        if (sourceId != accountId) accountId = sourceId
        if (type == TYPE_TRANSFER) {
            if (transferAccountId <= 0L || transferAccountId == sourceId || accounts.none { it.id == transferAccountId }) {
                transferAccountId = accounts.firstOrNull { it.id != sourceId }?.id ?: -1L
            }
        } else if (typeCategories.none { it.id == categoryId }) {
            categoryId = typeCategories.firstOrNull()?.id ?: -1L
        }
    }

    val amount = amountText.toLongOrNull() ?: 0L
    val transferReady = accounts.size >= 2 && transferAccountId > 0L && transferAccountId != accountId
    val canSave = amount > 0L && accountId > 0L && (
        if (isTransfer) {
            transferReady
        } else {
            categoryId > 0L && typeCategories.any { it.id == categoryId }
        }
        )

    val selectedCategoryName = typeCategories.firstOrNull { it.id == categoryId }?.name ?: ""
    val selectedSourceName = accounts.firstOrNull { it.id == accountId }?.name ?: ""
    val selectedDestinationName = accounts.firstOrNull { it.id == transferAccountId }?.name ?: ""

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        // Guarantee RTL inside the Dialog window from its first composition/measure.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (editing == null) "قانون تکرارشونده جدید" else "ویرایش قانون تکرارشونده",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "بستن")
                        }
                    }
                    Text(
                        text = "تراکنش‌های دوره‌ای هر ماه به‌طور خودکار در روز انتخابی ثبت می‌شوند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))

                    SegmentedPills(
                        options = RECURRING_TYPES,
                        selected = type,
                        label = { recurringTypeLabel(it) },
                        onSelect = { type = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (isTransfer) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "مبلغ از حساب مبدأ کم و به حساب مقصد اضافه می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = Fmt.digitsOnly(it).take(12) },
                        label = { Text("مبلغ (تومان)") },
                        supportingText = {
                            Text(if (amount > 0L) Fmt.toman(amount) else "مبلغ را به تومان وارد کن")
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))

                    if (isTransfer) {
                        SelectField(
                            label = "از حساب (مبدأ)",
                            selectedText = selectedSourceName,
                            options = accounts,
                            optionLabel = { it.name },
                            onSelect = { account ->
                                if (account.id == transferAccountId) {
                                    transferAccountId = accountId
                                }
                                accountId = account.id
                            },
                            placeholder = "انتخاب حساب",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (accounts.size < 2) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "برای ثبت انتقال حداقل دو حساب لازم است. از تنظیمات حساب جدید بساز.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        SelectField(
                            label = "به حساب (مقصد)",
                            selectedText = selectedDestinationName,
                            options = accounts,
                            optionLabel = { it.name },
                            onSelect = { account ->
                                if (account.id == accountId) {
                                    val oldDestination = transferAccountId
                                    if (oldDestination > 0L && accounts.any { it.id == oldDestination }) {
                                        accountId = oldDestination
                                        transferAccountId = account.id
                                    }
                                } else {
                                    transferAccountId = account.id
                                }
                            },
                            placeholder = "انتخاب حساب",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        SelectField(
                            label = "دسته‌بندی",
                            selectedText = selectedCategoryName,
                            options = typeCategories,
                            optionLabel = { it.name },
                            onSelect = { categoryId = it.id },
                            placeholder = "انتخاب دسته",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (typeCategories.isEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "دسته‌ای برای این نوع وجود ندارد؛ از تنظیمات اضافه کن.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        SelectField(
                            label = "حساب",
                            selectedText = selectedSourceName,
                            options = accounts,
                            optionLabel = { it.name },
                            onSelect = { accountId = it.id },
                            placeholder = "انتخاب حساب",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.height(14.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "روز ماه",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "روز ${Fmt.fa(dayOfMonth)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items((1..31).toList(), key = { it }) { day ->
                            DayChip(
                                day = day,
                                selected = day == dayOfMonth,
                                onClick = { dayOfMonth = day },
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "اگر ماه کمتر از این روز باشد، تراکنش در آخرین روز ماه ثبت می‌شود.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = note,
                        onValueChange = { if (it.length <= 120) note = it },
                        label = { Text("توضیح (اختیاری)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "فعال باشد",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = "اگر غیرفعال باشد تراکنشی ثبت نمی‌شود.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(checked = enabled, onCheckedChange = { enabled = it })
                        }
                    }
                    Spacer(Modifier.height(14.dp))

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
                                if (canSave) {
                                    onSave(
                                        type,
                                        amount,
                                        categoryId,
                                        accountId,
                                        if (isTransfer) transferAccountId else null,
                                        note,
                                        dayOfMonth,
                                        enabled,
                                    )
                                }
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
}

@Composable
private fun DayChip(day: Int, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        },
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.extendedColors.cardBorder),
    ) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            Text(
                text = Fmt.fa(day),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
