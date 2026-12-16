package com.maliyar.app.ui.recurring

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maliyar.app.data.AccountEntity
import com.maliyar.app.data.CategoryEntity
import com.maliyar.app.data.FinanceRepository
import com.maliyar.app.data.RecurringEntity
import com.maliyar.app.data.TYPE_EXPENSE
import com.maliyar.app.data.TYPE_INCOME
import com.maliyar.app.data.TYPE_TRANSFER
import com.maliyar.app.util.Fmt
import com.maliyar.app.util.Jalali
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class RecurringUiState(
    val loading: Boolean = true,
    val rules: List<RecurringEntity> = emptyList(),
    val accounts: List<AccountEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
)

class RecurringViewModel(private val repository: FinanceRepository) : ViewModel() {

    val state: StateFlow<RecurringUiState> = combine(
        repository.recurring,
        repository.accounts,
        repository.categories,
    ) { rules, accounts, categories ->
        RecurringUiState(
            loading = false,
            rules = rules,
            accounts = accounts,
            categories = categories,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecurringUiState())

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    private fun notify(message: String) {
        _messages.tryEmit(message)
    }

    fun save(
        editing: RecurringEntity?,
        type: String,
        amount: Long,
        categoryId: Long,
        accountId: Long,
        transferAccountId: Long?,
        note: String,
        dayOfMonth: Int,
        enabled: Boolean,
    ) {
        viewModelScope.launch {
            val snapshot = state.value
            val day = dayOfMonth.coerceIn(1, 31)
            if (amount <= 0L) {
                notify("مبلغ باید بیشتر از صفر باشد")
                return@launch
            }
            if (snapshot.accounts.none { it.id == accountId }) {
                notify("حساب را انتخاب کن")
                return@launch
            }
            when (type) {
                TYPE_TRANSFER -> {
                    if (
                        transferAccountId == null ||
                        transferAccountId == accountId ||
                        snapshot.accounts.none { it.id == transferAccountId }
                    ) {
                        notify("حساب مبدأ و مقصد باید متفاوت باشند")
                        return@launch
                    }
                }
                TYPE_EXPENSE, TYPE_INCOME -> {
                    if (snapshot.categories.none { it.id == categoryId && it.type == type }) {
                        notify("دسته‌بندی را انتخاب کن")
                        return@launch
                    }
                }
                else -> return@launch
            }

            val today = LocalDate.now()
            val rawNext = if (editing != null && editing.dayOfMonth == day) {
                editing.nextEpochDay
            } else {
                Jalali.nextOccurrence(day, today).toEpochDay()
            }
            // Re-enabling a previously disabled rule should not backfill months it was paused.
            val nextEpochDay = if (enabled && editing != null && !editing.enabled && rawNext < today.toEpochDay()) {
                Jalali.nextOccurrence(day, today).toEpochDay()
            } else {
                rawNext
            }
            val rule = RecurringEntity(
                id = editing?.id ?: 0L,
                type = type,
                amount = amount,
                categoryId = if (type == TYPE_TRANSFER) 0L else categoryId,
                accountId = accountId,
                transferAccountId = if (type == TYPE_TRANSFER) transferAccountId else null,
                note = note.trim().take(200),
                dayOfMonth = day,
                nextEpochDay = nextEpochDay,
                enabled = enabled,
                createdAt = editing?.createdAt ?: System.currentTimeMillis(),
            )
            repository.saveRecurring(rule)
            val generated = if (enabled) repository.generateDueRecurring(today) else 0
            notify(
                buildString {
                    append(if (editing == null) "قانون تکرارشونده ثبت شد" else "قانون تکرارشونده ویرایش شد")
                    if (generated > 0) append(" و ${Fmt.fa(generated)} تراکنش ساخته شد")
                },
            )
        }
    }

    fun setEnabled(rule: RecurringEntity, enabled: Boolean) {
        viewModelScope.launch {
            val today = LocalDate.now()
            val nextEpochDay = if (enabled && !rule.enabled && rule.nextEpochDay < today.toEpochDay()) {
                Jalali.nextOccurrence(rule.dayOfMonth, today).toEpochDay()
            } else {
                rule.nextEpochDay
            }
            repository.saveRecurring(rule.copy(enabled = enabled, nextEpochDay = nextEpochDay))
            val generated = if (enabled) repository.generateDueRecurring(today) else 0
            notify(
                when {
                    enabled && generated > 0 -> "قانون فعال شد و ${Fmt.fa(generated)} تراکنش ساخته شد"
                    enabled -> "قانون تکرارشونده فعال شد"
                    else -> "قانون تکرارشونده غیرفعال شد"
                },
            )
        }
    }

    fun delete(rule: RecurringEntity) {
        viewModelScope.launch {
            repository.deleteRecurring(rule)
            notify("قانون تکرارشونده حذف شد")
        }
    }

    /** Generates all due occurrences (called on app resume and after backup import). */
    fun generateDue() {
        viewModelScope.launch {
            val count = runCatching { repository.generateDueRecurring(LocalDate.now()) }.getOrElse { 0 }
            if (count > 0) {
                notify("${Fmt.fa(count)} تراکنش تکرارشونده به‌طور خودکار ثبت شد")
            }
        }
    }
}
