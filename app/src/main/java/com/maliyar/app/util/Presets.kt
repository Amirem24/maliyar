package com.maliyar.app.util

import com.maliyar.app.data.CategoryEntity
import com.maliyar.app.data.TYPE_EXPENSE
import com.maliyar.app.data.TYPE_INCOME

data class CategoryPreset(
    val name: String,
    val icon: String,
    val color: Int,
    val isFallback: Boolean = false,
)

object Presets {

    /** Colors offered in pickers (as ARGB ints). */
    val colors: List<Int> = listOf(
        0xFF0E7C6B, 0xFF2F6FED, 0xFF6E56CF, 0xFFD6409F, 0xFFE5484D, 0xFFF76B15,
        0xFFE0A100, 0xFF30A46C, 0xFF0091FF, 0xFF8E4EC6, 0xFF8B8D98, 0xFFB5654A,
    ).map { it.toInt() }

    val accountColors: List<Int> = listOf(
        0xFF0E7C6B, 0xFF2F6FED, 0xFF6E56CF, 0xFFF76B15, 0xFFD6409F, 0xFF30A46C,
    ).map { it.toInt() }

    val expensePresets: List<CategoryPreset> = listOf(
        CategoryPreset("خوراک", "restaurant", 0xFFE07A5F.toInt()),
        CategoryPreset("خرید", "cart", 0xFF3D8BFD.toInt()),
        CategoryPreset("حمل‌ونقل", "car", 0xFFF2A93B.toInt()),
        CategoryPreset("خانه", "home", 0xFF7A5AF8.toInt()),
        CategoryPreset("سلامتی", "health", 0xFFE5484D.toInt()),
        CategoryPreset("سرگرمی", "fun", 0xFFD6409F.toInt()),
        CategoryPreset("آموزش", "education", 0xFF12A594.toInt()),
        CategoryPreset("قبوض", "bills", 0xFFF76B15.toInt()),
        CategoryPreset("پوشاک", "clothes", 0xFF8E4EC6.toInt()),
        CategoryPreset("سفر", "travel", 0xFF0091FF.toInt()),
        CategoryPreset("قهوه", "coffee", 0xFFB5654A.toInt()),
        CategoryPreset("سایر", "other", 0xFF8B8D98.toInt(), isFallback = true),
    )

    val incomePresets: List<CategoryPreset> = listOf(
        CategoryPreset("حقوق", "salary", 0xFF12A594.toInt()),
        CategoryPreset("فروش", "store", 0xFF3D8BFD.toInt()),
        CategoryPreset("هدیه", "gift", 0xFFD6409F.toInt()),
        CategoryPreset("سرمایه‌گذاری", "investment", 0xFFF76B15.toInt()),
        CategoryPreset("سایر", "other", 0xFF8B8D98.toInt(), isFallback = true),
    )

    fun defaultCategories(): List<CategoryEntity> {
        var order = 1L
        val expenses = expensePresets.map {
            CategoryEntity(
                name = it.name,
                type = TYPE_EXPENSE,
                icon = it.icon,
                color = it.color,
                isFallback = it.isFallback,
                createdAt = order++,
            )
        }
        val incomes = incomePresets.map {
            CategoryEntity(
                name = it.name,
                type = TYPE_INCOME,
                icon = it.icon,
                color = it.color,
                isFallback = it.isFallback,
                createdAt = order++,
            )
        }
        return expenses + incomes
    }
}
