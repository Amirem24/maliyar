package com.maliyar.app.ui.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maliyar.app.data.AccountEntity
import com.maliyar.app.data.CategoryEntity
import com.maliyar.app.data.TYPE_EXPENSE
import com.maliyar.app.data.TYPE_INCOME
import com.maliyar.app.data.TYPE_TRANSFER
import com.maliyar.app.data.TransactionEntity
import com.maliyar.app.ui.components.CategoryBubble
import com.maliyar.app.ui.components.ConfirmDialog
import com.maliyar.app.ui.components.JalaliDatePickerDialog
import com.maliyar.app.ui.components.SegmentedPills
import com.maliyar.app.ui.theme.extendedColors
import com.maliyar.app.util.Fmt
import com.maliyar.app.util.Jalali
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionEditorSheet(
    editing: TransactionEntity?,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (TransactionEntity) -> Unit,
    onDelete: (TransactionEntity) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        EditorContent(
            editing = editing,
            accounts = accounts,
            categories = categories,
            onDismiss = onDismiss,
            onSave = onSave,
            onDelete = onDelete,
        )
    }
}

private val KEYPAD_KEYS = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "000", "0", "back")
private val EDITOR_TYPES = listOf(TYPE_EXPENSE, TYPE_INCOME, TYPE_TRANSFER)

private fun typeLabel(type: String): String = when (type) {
    TYPE_INCOME -> "درآمد"
    TYPE_TRANSFER -> "انتقال"
    else -> "هزینه"
}

@Composable
private fun EditorContent(
    editing: TransactionEntity?,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (TransactionEntity) -> Unit,
    onDelete: (TransactionEntity) -> Unit,
) {
    val ext = MaterialTheme.extendedColors

    var type by rememberSaveable { mutableStateOf(editing?.type ?: TYPE_EXPENSE) }
    var amountText by rememberSaveable { mutableStateOf(editing?.amount?.toString() ?: "") }
    var categoryId by rememberSaveable { mutableLongStateOf(editing?.categoryId ?: -1L) }
    var accountId by rememberSaveable { mutableLongStateOf(editing?.accountId ?: -1L) }
    var transferAccountId by rememberSaveable { mutableLongStateOf(editing?.transferAccountId ?: -1L) }
    var dateEpochDay by rememberSaveable { mutableLongStateOf(editing?.dateEpochDay ?: LocalDate.now().toEpochDay()) }
    var note by rememberSaveable { mutableStateOf(editing?.note ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val isTransfer = type == TYPE_TRANSFER
    val typeCategories = remember(categories, type) {
        if (type == TYPE_TRANSFER) emptyList() else categories.filter { it.type == type }
    }

    // Keep selections valid when the type changes or data arrives asynchronously.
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
        } else if (categoryId <= 0L || typeCategories.none { it.id == categoryId }) {
            categoryId = typeCategories.firstOrNull()?.id ?: -1L
        }
    }

    val amount = amountText.toLongOrNull() ?: 0L
    val transferReady = accounts.size >= 2 && transferAccountId > 0L && transferAccountId != accountId
    val canSave = amount > 0L && accountId > 0L && if (isTransfer) transferReady else categoryId > 0L

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .navigationBarsPadding()
            .imePadding()
            .padding(bottom = 16.dp),
    ) {
        // Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (editing == null) "تراکنش جدید" else "ویرایش تراکنش",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            if (editing != null) {
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "حذف تراکنش",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "بستن")
            }
        }
        Spacer(Modifier.height(4.dp))

        SegmentedPills(
            options = EDITOR_TYPES,
            selected = type,
            label = { typeLabel(it) },
            onSelect = { type = it },
            modifier = Modifier.fillMaxWidth(),
        )
        if (isTransfer) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "مبلغ از حساب مبدأ کم و به حساب مقصد اضافه می‌شود.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(14.dp))

        // Amount
        Text(
            text = if (isTransfer) "مبلغ انتقال (تومان)" else "مبلغ (تومان)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = if (amountText.isEmpty()) "۰" else Fmt.group(amount),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = when {
                amountText.isEmpty() -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                type == TYPE_INCOME -> ext.income
                type == TYPE_TRANSFER -> ext.transfer
                else -> MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
        )
        Spacer(Modifier.height(12.dp))

        if (isTransfer) {
            AccountChips(
                title = "از حساب (مبدأ)",
                accounts = accounts,
                selectedId = accountId,
                onSelect = { id ->
                    if (id == transferAccountId) {
                        // Swapping when the destination is chosen as source keeps both distinct.
                        transferAccountId = accountId
                    }
                    accountId = id
                },
            )
            Spacer(Modifier.height(12.dp))
            if (accounts.size < 2) {
                Text(
                    text = "برای ثبت انتقال حداقل دو حساب لازم است. از تنظیمات حساب جدید بساز.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.height(8.dp))
            }
            AccountChips(
                title = "به حساب (مقصد)",
                accounts = accounts,
                selectedId = transferAccountId,
                onSelect = { id ->
                    if (id == accountId) {
                        val oldDestination = transferAccountId
                        if (oldDestination > 0L && accounts.any { it.id == oldDestination }) {
                            accountId = oldDestination
                            transferAccountId = id
                        }
                    } else {
                        transferAccountId = id
                    }
                },
            )
            Spacer(Modifier.height(12.dp))
        } else {
            // Categories
            Text(
                text = "دسته‌بندی",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            if (typeCategories.isEmpty()) {
                Text(
                    text = "دسته‌ای برای این نوع وجود ندارد؛ از تنظیمات اضافه کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(typeCategories, key = { it.id }) { category ->
                        val selected = category.id == categoryId
                        Surface(
                            onClick = { categoryId = category.id },
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            },
                            border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(78.dp)
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                CategoryBubble(category.icon, category.color, size = 38.dp, iconSize = 20.dp)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = category.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            AccountChips(
                title = "حساب",
                accounts = accounts,
                selectedId = accountId,
                onSelect = { accountId = it },
            )
            Spacer(Modifier.height(12.dp))
        }

        // Date
        Surface(
            onClick = { showDatePicker = true },
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "تاریخ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = Jalali.formatFull(LocalDate.ofEpochDay(dateEpochDay)),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        // Note
        OutlinedTextField(
            value = note,
            onValueChange = { if (it.length <= 120) note = it },
            placeholder = { Text(if (isTransfer) "توضیح انتقال (اختیاری)" else "توضیح (اختیاری)") },
            leadingIcon = {
                Icon(Icons.AutoMirrored.Rounded.Notes, contentDescription = null, modifier = Modifier.size(20.dp))
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
            textStyle = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(14.dp))

        // Keypad
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            KEYPAD_KEYS.chunked(3).forEach { rowKeys ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowKeys.forEach { key ->
                        Surface(
                            onClick = {
                                when (key) {
                                    "back" -> amountText = amountText.dropLast(1)
                                    "000" -> if (amountText.isNotEmpty() && amountText.length < 12) {
                                        amountText = (amountText + "000").take(12)
                                    }
                                    else -> if (amountText.length < 12) {
                                        amountText = if (amountText == "0") key else amountText + key
                                    }
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (key == "back") {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                        contentDescription = "پاک کردن",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp),
                                    )
                                } else {
                                    Text(
                                        text = Fmt.fa(key),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        Button(
            onClick = {
                if (!canSave) return@Button
                onSave(
                    TransactionEntity(
                        id = editing?.id ?: 0L,
                        type = type,
                        amount = amount,
                        categoryId = if (isTransfer) 0L else categoryId,
                        accountId = accountId,
                        note = note.trim(),
                        dateEpochDay = dateEpochDay,
                        createdAt = editing?.createdAt ?: System.currentTimeMillis(),
                        transferAccountId = if (isTransfer) transferAccountId else null,
                    ),
                )
            },
            enabled = canSave,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
        ) {
            Text(
                text = if (editing == null) "ثبت تراکنش" else "ذخیره تغییرات",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }

    if (showDatePicker) {
        JalaliDatePickerDialog(
            initialDate = LocalDate.ofEpochDay(dateEpochDay),
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                dateEpochDay = picked.toEpochDay()
                showDatePicker = false
            },
        )
    }

    if (showDeleteConfirm && editing != null) {
        ConfirmDialog(
            title = if (editing.type == TYPE_TRANSFER) "حذف انتقال؟" else "حذف تراکنش؟",
            text = if (editing.type == TYPE_TRANSFER) {
                "این انتقال حذف می‌شود و موجودی هر دو حساب به حالت قبل برمی‌گردد."
            } else {
                "این تراکنش حذف می‌شود. بعد از حذف می‌توانید آن را بازگردانید."
            },
            confirmLabel = "حذف",
            onConfirm = { onDelete(editing) },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}

@Composable
private fun AccountChips(
    title: String,
    accounts: List<AccountEntity>,
    selectedId: Long,
    onSelect: (Long) -> Unit,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(6.dp))
    if (accounts.isEmpty()) {
        Text(
            text = "حسابی وجود ندارد؛ از تنظیمات اضافه کنید.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(accounts, key = { it.id }) { account ->
            val selected = account.id == selectedId
            Surface(
                onClick = { onSelect(account.id) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                },
                border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(account.color)),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = account.name,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}
