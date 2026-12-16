package com.maliyar.app.util

import kotlin.math.abs

/** Number formatting helpers for Persian UI (Persian digits, thousands separator). */
object Fmt {

    private val FA_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    private const val THOUSANDS = '٬'
    private const val MINUS = '−'

    fun fa(text: String): String = buildString(text.length) {
        for (ch in text) append(if (ch in '0'..'9') FA_DIGITS[ch - '0'] else ch)
    }

    fun fa(number: Long): String = fa(number.toString())

    fun fa(number: Int): String = fa(number.toString())

    /** Converts Persian and Arabic digits to Latin digits. */
    fun toEnglishDigits(input: String): String = buildString(input.length) {
        for (ch in input) {
            val mapped = when (ch) {
                in '۰'..'۹' -> '0' + (ch - '۰')
                in '٠'..'٩' -> '0' + (ch - '٠')
                else -> ch
            }
            append(mapped)
        }
    }

    /** Keeps only Latin digits from the input after converting Persian/Arabic digits. */
    fun digitsOnly(input: String): String =
        toEnglishDigits(input).filter { it in '0'..'9' }

    /** Groups digits with the Persian thousands separator and Persian digits, e.g. ۱۲۵۰۰۰۰ -> ۱٬۲۵۰٬۰۰۰ */
    fun group(value: Long): String {
        val negative = value < 0
        val digits = abs(value).toString()
        val sb = StringBuilder()
        for ((i, ch) in digits.withIndex()) {
            if (i > 0 && (digits.length - i) % 3 == 0) sb.append(THOUSANDS)
            sb.append(ch)
        }
        return fa((if (negative) MINUS.toString() else "") + sb)
    }

    fun group(value: Int): String = group(value.toLong())

    fun toman(amount: Long): String = "${group(amount)} تومان"

    fun signed(amount: Long, isIncome: Boolean): String =
        (if (isIncome) "+ " else "$MINUS ") + group(amount)
}
