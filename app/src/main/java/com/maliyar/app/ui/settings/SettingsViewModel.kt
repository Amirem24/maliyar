package com.maliyar.app.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maliyar.app.data.AccountEntity
import com.maliyar.app.data.BackupManager
import com.maliyar.app.data.CategoryEntity
import com.maliyar.app.data.FinanceRepository
import com.maliyar.app.data.SettingsRepository
import com.maliyar.app.data.ThemeMode
import com.maliyar.app.util.Fmt
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: FinanceRepository,
    private val settings: SettingsRepository,
    private val backup: BackupManager,
) : ViewModel() {

    val themeMode = settings.themeMode.stateIn(viewModelScope, SharingStarted.Eagerly, settings.cachedThemeMode())

    val accounts = repository.accounts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val categories = repository.categories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    private fun notify(message: String) {
        _messages.tryEmit(message)
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    // ---- Accounts ----

    fun saveAccount(editing: AccountEntity?, name: String, initialBalance: Long, color: Int) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            if (editing == null) {
                repository.addAccount(trimmed, initialBalance, color)
                notify("حساب «$trimmed» اضافه شد")
            } else {
                repository.updateAccount(editing.copy(name = trimmed, initialBalance = initialBalance, color = color))
                notify("حساب ویرایش شد")
            }
        }
    }

    fun deleteAccount(account: AccountEntity) {
        viewModelScope.launch {
            val ok = repository.deleteAccount(account)
            notify(
                if (ok) "حساب «${account.name}» حذف شد"
                else "این حساب تراکنش یا قانون تکرارشونده دارد یا تنها حساب است و حذف نشد",
            )
        }
    }

    // ---- Categories ----

    fun saveCategory(editing: CategoryEntity?, name: String, type: String, icon: String, color: Int) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            if (editing == null) {
                repository.addCategory(trimmed, type, icon, color)
                notify("دسته «$trimmed» اضافه شد")
            } else {
                repository.updateCategory(editing.copy(name = trimmed, icon = icon, color = color))
                notify("دسته ویرایش شد")
            }
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            if (category.isFallback) {
                notify("دسته «سایر» قابل حذف نیست")
                return@launch
            }
            val ok = repository.deleteCategory(category)
            notify(
                if (ok) "دسته حذف شد و تراکنش‌ها و قوانین تکرارشونده‌اش به «سایر» منتقل شد"
                else "حذف دسته ممکن نشد",
            )
        }
    }

    // ---- Backup / export ----

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            runCatching { backup.exportJson(uri) }
                .onSuccess { notify("پشتیبان با موفقیت ذخیره شد") }
                .onFailure { notify("خطا در ذخیره پشتیبان") }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                backup.importJson(uri)
                repository.generateDueRecurring()
            }.onSuccess { generated ->
                notify(
                    if (generated > 0) {
                        "پشتیبان بازیابی شد و ${Fmt.fa(generated)} تراکنش تکرارشونده ساخته شد"
                    } else {
                        "پشتیبان با موفقیت بازیابی شد"
                    },
                )
            }.onFailure { notify("فایل پشتیبان معتبر نیست") }
        }
    }

    fun exportCsv(uri: Uri) {
        viewModelScope.launch {
            runCatching { backup.exportCsv(uri) }
                .onSuccess { notify("فایل CSV با موفقیت ذخیره شد") }
                .onFailure { notify("خطا در ذخیره فایل CSV") }
        }
    }
}
