package com.maliyar.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

const val TYPE_EXPENSE = "EXPENSE"
const val TYPE_INCOME = "INCOME"
const val TYPE_TRANSFER = "TRANSFER"

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val initialBalance: Long = 0,
    val color: Int = 0xFF0E7C6B.toInt(),
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String,
    val icon: String,
    val color: Int,
    val isFallback: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "transactions",
    indices = [Index("dateEpochDay"), Index("categoryId"), Index("accountId")],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val amount: Long,
    val categoryId: Long,
    val accountId: Long,
    val note: String = "",
    val dateEpochDay: Long,
    val createdAt: Long = System.currentTimeMillis(),
    /** Destination account for [TYPE_TRANSFER]; null for income/expense. */
    val transferAccountId: Long? = null,
)

/** A recurring monthly budget for an expense category (applies to every Jalali month). */
@Entity(
    tableName = "budgets",
    indices = [Index(value = ["categoryId"], unique = true)],
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    val amount: Long,
    val createdAt: Long = System.currentTimeMillis(),
)

/**
 * A monthly recurring transaction rule. [nextEpochDay] is the next occurrence that has
 * not been generated yet; [dayOfMonth] is the preferred Jalali day (clamped in short months).
 */
@Entity(
    tableName = "recurring",
    indices = [Index("nextEpochDay")],
)
data class RecurringEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val amount: Long,
    val categoryId: Long,
    val accountId: Long,
    val transferAccountId: Long? = null,
    val note: String = "",
    val dayOfMonth: Int,
    val nextEpochDay: Long,
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)
