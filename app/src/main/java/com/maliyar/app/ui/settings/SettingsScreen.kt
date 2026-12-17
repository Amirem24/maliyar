package com.maliyar.app.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maliyar.app.BuildConfig
import com.maliyar.app.data.AccountEntity
import com.maliyar.app.data.CategoryEntity
import com.maliyar.app.data.TYPE_EXPENSE
import com.maliyar.app.data.TYPE_INCOME
import com.maliyar.app.data.ThemeMode
import com.maliyar.app.ui.components.CategoryBubble
import com.maliyar.app.ui.components.ConfirmDialog
import com.maliyar.app.ui.components.SectionCard
import com.maliyar.app.ui.components.SegmentedPills
import com.maliyar.app.ui.components.screenTopPadding
import com.maliyar.app.util.Fmt

@Composable
fun SettingsScreen(
    vm: SettingsViewModel,
    onMessage: (String) -> Unit,
    onOpenRecurring: () -> Unit,
) {
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        vm.messages.collect { onMessage(it) }
    }

    var showAccountDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var categoryTab by rememberSaveable { mutableStateOf(TYPE_EXPENSE) }
    var deleteAccountTarget by remember { mutableStateOf<AccountEntity?>(null) }
    var deleteCategoryTarget by remember { mutableStateOf<CategoryEntity?>(null) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let(vm::exportBackup) }
    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(vm::importBackup) }
    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri -> uri?.let(vm::exportCsv) }

    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val tabCategories = remember(categories, categoryTab) {
        categories.filter { it.type == categoryTab }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(top = screenTopPadding(), bottom = 24.dp),
    ) {
        // ---- Appearance ----
        item {
            SectionCard(title = "ظاهر") {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text(
                        text = "تم برنامه",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(8.dp))
                    SegmentedPills(
                        options = ThemeMode.entries,
                        selected = themeMode,
                        label = { it.label },
                        onSelect = vm::setThemeMode,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // ---- Accounts ----
        item {
            SectionCard(
                title = "حساب‌ها",
                action = {
                    TextButton(onClick = {
                        editingAccount = null
                        showAccountDialog = true
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("افزودن")
                    }
                },
            ) {
                if (accounts.isEmpty()) {
                    Text(
                        text = "حسابی ثبت نشده است",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                } else {
                    accounts.forEachIndexed { index, account ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(Color(account.color)),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = account.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "موجودی اولیه: ${Fmt.toman(account.initialBalance)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = {
                                editingAccount = account
                                showAccountDialog = true
                            }) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "ویرایش حساب",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(onClick = { deleteAccountTarget = account }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "حذف حساب",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        if (index != accounts.lastIndex) {
                            HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = dividerColor)
                        }
                    }
                }
            }
        }

        // ---- Categories ----
        item {
            SectionCard(
                title = "دسته‌بندی‌ها",
                action = {
                    TextButton(onClick = {
                        editingCategory = null
                        showCategoryDialog = true
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("افزودن")
                    }
                },
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    SegmentedPills(
                        options = listOf(TYPE_EXPENSE, TYPE_INCOME),
                        selected = categoryTab,
                        label = { if (it == TYPE_EXPENSE) "هزینه‌ها" else "درآمدها" },
                        onSelect = { categoryTab = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                tabCategories.forEachIndexed { index, category ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CategoryBubble(category.icon, category.color, size = 36.dp, iconSize = 18.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = category.name,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (category.isFallback) {
                            Text(
                                text = "پیش‌فرض",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                        } else {
                            IconButton(onClick = {
                                editingCategory = category
                                showCategoryDialog = true
                            }) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "ویرایش دسته",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(onClick = { deleteCategoryTarget = category }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "حذف دسته",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                    if (index != tabCategories.lastIndex) {
                        HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = dividerColor)
                    }
                }
            }
        }

        // ---- Automation ----
        item {
            SectionCard(title = "خودکارسازی") {
                ActionRow(
                    icon = Icons.Rounded.Repeat,
                    title = "تراکنش‌های تکرارشونده",
                    subtitle = "قوانین ماهانه برای درآمد، هزینه و انتقال",
                    onClick = onOpenRecurring,
                )
            }
        }

        // ---- Data ----
        item {
            SectionCard(title = "داده‌ها") {
                ActionRow(
                    icon = Icons.Rounded.Backup,
                    title = "پشتیبان‌گیری (JSON)",
                    subtitle = "ذخیره کامل حساب‌ها، دسته‌ها، تراکنش‌ها، بودجه‌ها و قوانین تکرارشونده",
                    onClick = { exportJsonLauncher.launch("maliyar-backup.json") },
                )
                HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = dividerColor)
                ActionRow(
                    icon = Icons.Rounded.Restore,
                    title = "بازیابی از پشتیبان",
                    subtitle = "جایگزینی داده‌های فعلی با فایل پشتیبان",
                    onClick = { importJsonLauncher.launch(arrayOf("*/*")) },
                )
                HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = dividerColor)
                ActionRow(
                    icon = Icons.Rounded.TableChart,
                    title = "خروجی CSV",
                    subtitle = "خروجی تراکنش‌ها برای اکسل",
                    onClick = { exportCsvLauncher.launch("maliyar-transactions.csv") },
                )
            }
        }

        // ---- About ----
        item {
            SectionCard(title = "درباره") {
                InfoRow(
                    icon = Icons.Rounded.Info,
                    title = "مالیار",
                    subtitle = "نسخه ${Fmt.fa(BuildConfig.VERSION_NAME)} — مدیریت مالی شخصی، کاملاً آفلاین",
                )
                HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = dividerColor)
                InfoRow(
                    icon = Icons.Rounded.Code,
                    title = "نرم‌افزار آزاد",
                    subtitle = "متن‌باز با لایسنس MIT؛ آزادانه استفاده کن و تغییر بده",
                )
                HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = dividerColor)
                InfoRow(
                    icon = Icons.Rounded.Layers,
                    title = "جلوه شیشه‌ای PrismalAGSL",
                    subtitle = "افکت شیشه مایع نوار بالا و پایین با کتابخانه PrismalAGSL — لایسنس MIT",
                )
                HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = dividerColor)
                InfoRow(
                    icon = Icons.Rounded.TextFields,
                    title = "فونت وزیرمتن",
                    subtitle = "طراحی توسط صابر راستی‌کردار — لایسنس OFL 1.1",
                )
            }
        }
    }

    if (showAccountDialog) {
        AccountDialog(
            editing = editingAccount,
            onDismiss = { showAccountDialog = false },
            onSave = { name, initialBalance, color ->
                vm.saveAccount(editingAccount, name, initialBalance, color)
                showAccountDialog = false
            },
        )
    }

    if (showCategoryDialog) {
        CategoryDialog(
            editing = editingCategory,
            type = editingCategory?.type ?: categoryTab,
            onDismiss = { showCategoryDialog = false },
            onSave = { name, type, icon, color ->
                vm.saveCategory(editingCategory, name, type, icon, color)
                showCategoryDialog = false
            },
        )
    }

    deleteAccountTarget?.let { account ->
        ConfirmDialog(
            title = "حذف حساب «${account.name}»؟",
            text = "اگر حساب تراکنش (مبدأ یا مقصد انتقال) یا قانون تکرارشونده داشته باشد یا تنها حساب باشد حذف نمی‌شود. با حذف حساب، موجودی اولیه آن هم از بین می‌رود.",
            confirmLabel = "حذف",
            onConfirm = { vm.deleteAccount(account) },
            onDismiss = { deleteAccountTarget = null },
        )
    }

    deleteCategoryTarget?.let { category ->
        ConfirmDialog(
            title = "حذف دسته «${category.name}»؟",
            text = "تراکنش‌ها و قوانین تکرارشونده این دسته به دسته «سایر» منتقل می‌شوند و بودجه ماهانه آن حذف می‌شود.",
            confirmLabel = "حذف",
            onConfirm = { vm.deleteCategory(category) },
            onDismiss = { deleteCategoryTarget = null },
        )
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronLeft,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun InfoRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
