package com.maliyar.app.data

import android.content.Context
import android.net.Uri
import com.maliyar.app.util.Jalali
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

@Serializable
data class BackupAccount(
    val id: Long,
    val name: String,
    val initialBalance: Long = 0,
    val color: Int = 0,
    val createdAt: Long = 0,
)

@Serializable
data class BackupCategory(
    val id: Long,
    val name: String,
    val type: String,
    val icon: String = "other",
    val color: Int = 0,
    val isFallback: Boolean = false,
    val createdAt: Long = 0,
)

@Serializable
data class BackupTransaction(
    val id: Long,
    val type: String,
    val amount: Long,
    val categoryId: Long,
    val accountId: Long,
    val note: String = "",
    val dateEpochDay: Long,
    val createdAt: Long = 0,
    val transferAccountId: Long? = null,
)

@Serializable
data class BackupBudget(
    val categoryId: Long,
    val amount: Long,
    val createdAt: Long = 0,
)

@Serializable
data class BackupRecurring(
    val type: String,
    val amount: Long,
    val categoryId: Long = 0,
    val accountId: Long,
    val transferAccountId: Long? = null,
    val note: String = "",
    val dayOfMonth: Int,
    val nextEpochDay: Long,
    val enabled: Boolean = true,
    val createdAt: Long = 0,
)

@Serializable
data class BackupFile(
    val app: String = "maliyar",
    val version: Int = 2,
    val exportedAt: Long = 0,
    val accounts: List<BackupAccount> = emptyList(),
    val categories: List<BackupCategory> = emptyList(),
    val transactions: List<BackupTransaction> = emptyList(),
    val budgets: List<BackupBudget> = emptyList(),
    val recurring: List<BackupRecurring> = emptyList(),
)

/** Pure JSON codec/validator for backup files (unit tested without Android). */
object BackupCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    fun encode(file: BackupFile): String = json.encodeToString(file)

    fun decode(text: String): BackupFile = json.decodeFromString(text)

    /** Accepts versions 1 and 2; missing v2 fields are filled with defaults while decoding. */
    fun validate(file: BackupFile) {
        require(file.app == "maliyar") { "Unknown backup format" }
        require(file.version in 1..2) { "Unsupported backup version" }
        require(file.accounts.isNotEmpty()) { "Backup has no accounts" }
        require(file.accounts.all { it.id > 0 && it.name.isNotBlank() }) { "Invalid accounts" }
        require(file.categories.all { it.id > 0 && it.name.isNotBlank() && (it.type == TYPE_INCOME || it.type == TYPE_EXPENSE) }) { "Invalid categories" }
        require(file.budgets.all { it.categoryId > 0 && it.amount > 0 }) { "Invalid budgets" }
        require(
            file.recurring.all {
                it.amount > 0 &&
                    it.accountId > 0 &&
                    it.dayOfMonth in 1..31 &&
                    it.nextEpochDay > 0 &&
                    (it.type == TYPE_INCOME || it.type == TYPE_EXPENSE || it.type == TYPE_TRANSFER)
            },
        ) { "Invalid recurring rules" }
    }
}

class BackupManager(
    private val context: Context,
    private val repository: FinanceRepository,
) {

    suspend fun exportJson(uri: Uri) = withContext(Dispatchers.IO) {
        val file = BackupFile(
            version = 2,
            exportedAt = System.currentTimeMillis(),
            accounts = repository.getAccounts().map {
                BackupAccount(it.id, it.name, it.initialBalance, it.color, it.createdAt)
            },
            categories = repository.getCategories().map {
                BackupCategory(it.id, it.name, it.type, it.icon, it.color, it.isFallback, it.createdAt)
            },
            transactions = repository.getTransactions().map {
                BackupTransaction(
                    id = it.id,
                    type = it.type,
                    amount = it.amount,
                    categoryId = it.categoryId,
                    accountId = it.accountId,
                    note = it.note,
                    dateEpochDay = it.dateEpochDay,
                    createdAt = it.createdAt,
                    transferAccountId = it.transferAccountId,
                )
            },
            budgets = repository.getBudgets().map {
                BackupBudget(categoryId = it.categoryId, amount = it.amount, createdAt = it.createdAt)
            },
            recurring = repository.getRecurring().map {
                BackupRecurring(
                    type = it.type,
                    amount = it.amount,
                    categoryId = it.categoryId,
                    accountId = it.accountId,
                    transferAccountId = it.transferAccountId,
                    note = it.note,
                    dayOfMonth = it.dayOfMonth,
                    nextEpochDay = it.nextEpochDay,
                    enabled = it.enabled,
                    createdAt = it.createdAt,
                )
            },
        )
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: error("Cannot open output file")
        out.use { it.write(BackupCodec.encode(file).toByteArray(Charsets.UTF_8)) }
    }

    suspend fun importJson(uri: Uri) = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri) ?: error("Cannot open input file")
        val text = input.use { it.readBytes().toString(Charsets.UTF_8) }
        val file = BackupCodec.decode(text)
        BackupCodec.validate(file)
        repository.replaceAll(
            accounts = file.accounts.map { AccountEntity(it.id, it.name.trim(), it.initialBalance, it.color, it.createdAt) },
            categories = file.categories.map {
                CategoryEntity(it.id, it.name.trim(), it.type, it.icon, it.color, it.isFallback, it.createdAt)
            },
            transactions = file.transactions.map {
                TransactionEntity(
                    id = it.id,
                    type = it.type,
                    amount = it.amount,
                    categoryId = it.categoryId,
                    accountId = it.accountId,
                    note = it.note,
                    dateEpochDay = it.dateEpochDay,
                    createdAt = it.createdAt,
                    transferAccountId = it.transferAccountId,
                )
            },
            budgets = file.budgets.map {
                BudgetEntity(
                    categoryId = it.categoryId,
                    amount = it.amount,
                    createdAt = it.createdAt,
                )
            },
            recurring = file.recurring.map {
                RecurringEntity(
                    type = it.type,
                    amount = it.amount,
                    categoryId = it.categoryId,
                    accountId = it.accountId,
                    transferAccountId = it.transferAccountId,
                    note = it.note,
                    dayOfMonth = it.dayOfMonth,
                    nextEpochDay = it.nextEpochDay,
                    enabled = it.enabled,
                    createdAt = it.createdAt,
                )
            },
        )
    }

    suspend fun exportCsv(uri: Uri) = withContext(Dispatchers.IO) {
        val accounts = repository.getAccounts().associateBy { it.id }
        val categories = repository.getCategories().associateBy { it.id }
        val transactions = repository.getTransactions()
            .sortedWith(compareBy({ it.dateEpochDay }, { it.createdAt }))

        val sb = StringBuilder("\uFEFF")
        sb.append("تاریخ,نوع,دسته‌بندی,حساب,مبلغ (تومان),توضیح\n")
        for (tx in transactions) {
            val date = Jalali.formatShort(LocalDate.ofEpochDay(tx.dateEpochDay))
            val typeLabel: String
            val categoryLabel: String
            val accountLabel: String
            when (tx.type) {
                TYPE_TRANSFER -> {
                    typeLabel = "انتقال"
                    categoryLabel = "انتقال"
                    val source = accounts[tx.accountId]?.name ?: ""
                    val destination = accounts[tx.transferAccountId]?.name ?: ""
                    accountLabel = "از $source به $destination"
                }
                TYPE_INCOME -> {
                    typeLabel = "درآمد"
                    categoryLabel = categories[tx.categoryId]?.name ?: ""
                    accountLabel = accounts[tx.accountId]?.name ?: ""
                }
                else -> {
                    typeLabel = "هزینه"
                    categoryLabel = categories[tx.categoryId]?.name ?: ""
                    accountLabel = accounts[tx.accountId]?.name ?: ""
                }
            }
            sb.append(csv(date)).append(',')
                .append(csv(typeLabel)).append(',')
                .append(csv(categoryLabel)).append(',')
                .append(csv(accountLabel)).append(',')
                .append(tx.amount).append(',')
                .append(csv(tx.note)).append('\n')
        }
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: error("Cannot open output file")
        out.use { it.write(sb.toString().toByteArray(Charsets.UTF_8)) }
    }

    private fun csv(value: String): String =
        if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
}
