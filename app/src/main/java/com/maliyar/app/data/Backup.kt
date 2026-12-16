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
)

@Serializable
data class BackupFile(
    val app: String = "maliyar",
    val version: Int = 1,
    val exportedAt: Long = 0,
    val accounts: List<BackupAccount> = emptyList(),
    val categories: List<BackupCategory> = emptyList(),
    val transactions: List<BackupTransaction> = emptyList(),
)

class BackupManager(
    private val context: Context,
    private val repository: FinanceRepository,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    suspend fun exportJson(uri: Uri) = withContext(Dispatchers.IO) {
        val file = BackupFile(
            exportedAt = System.currentTimeMillis(),
            accounts = repository.getAccounts().map {
                BackupAccount(it.id, it.name, it.initialBalance, it.color, it.createdAt)
            },
            categories = repository.getCategories().map {
                BackupCategory(it.id, it.name, it.type, it.icon, it.color, it.isFallback, it.createdAt)
            },
            transactions = repository.getTransactions().map {
                BackupTransaction(it.id, it.type, it.amount, it.categoryId, it.accountId, it.note, it.dateEpochDay, it.createdAt)
            },
        )
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: error("Cannot open output file")
        out.use { it.write(json.encodeToString(file).toByteArray(Charsets.UTF_8)) }
    }

    suspend fun importJson(uri: Uri) = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri) ?: error("Cannot open input file")
        val text = input.use { it.readBytes().toString(Charsets.UTF_8) }
        val file = json.decodeFromString<BackupFile>(text)
        require(file.app == "maliyar") { "Unknown backup format" }
        require(file.accounts.isNotEmpty()) { "Backup has no accounts" }
        require(file.accounts.all { it.id > 0 && it.name.isNotBlank() }) { "Invalid accounts" }
        require(file.categories.all { it.id > 0 && it.name.isNotBlank() && (it.type == TYPE_INCOME || it.type == TYPE_EXPENSE) }) { "Invalid categories" }
        repository.replaceAll(
            accounts = file.accounts.map { AccountEntity(it.id, it.name.trim(), it.initialBalance, it.color, it.createdAt) },
            categories = file.categories.map {
                CategoryEntity(it.id, it.name.trim(), it.type, it.icon, it.color, it.isFallback, it.createdAt)
            },
            transactions = file.transactions.map {
                TransactionEntity(it.id, it.type, it.amount, it.categoryId, it.accountId, it.note, it.dateEpochDay, it.createdAt)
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
            val type = if (tx.type == TYPE_INCOME) "درآمد" else "هزینه"
            sb.append(csv(date)).append(',')
                .append(csv(type)).append(',')
                .append(csv(categories[tx.categoryId]?.name ?: "")).append(',')
                .append(csv(accounts[tx.accountId]?.name ?: "")).append(',')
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
