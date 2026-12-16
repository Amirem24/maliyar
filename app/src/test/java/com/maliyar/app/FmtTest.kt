package com.maliyar.app

import com.maliyar.app.util.Fmt
import org.junit.Assert.assertEquals
import org.junit.Test

class FmtTest {

    @Test
    fun convertsDigits() {
        assertEquals("۱۲۳۴۵۶۷۸۹۰", Fmt.fa("1234567890"))
        assertEquals("1234567890", Fmt.toEnglishDigits("۱۲۳۴۵۶۷۸۹۰"))
        assertEquals("1234567890", Fmt.toEnglishDigits("١٢٣٤٥٦٧٨٩٠"))
        assertEquals("12345", Fmt.digitsOnly("۱۲a۳۴ 5"))
    }

    @Test
    fun groupsThousandsWithPersianSeparator() {
        assertEquals("۰", Fmt.group(0))
        assertEquals("۹۹۹", Fmt.group(999))
        assertEquals("۱٬۰۰۰", Fmt.group(1000))
        assertEquals("۱٬۲۵۰٬۰۰۰", Fmt.group(1250000))
        assertEquals("۱۲٬۳۴۵٬۶۷۸٬۹۰۱", Fmt.group(12345678901L))
        assertEquals("−۱٬۵۰۰", Fmt.group(-1500))
    }

    @Test
    fun formatsTomanAndSignedAmounts() {
        assertEquals("۲٬۵۰۰ تومان", Fmt.toman(2500))
        assertEquals("+ ۱٬۰۰۰", Fmt.signed(1000, isIncome = true))
        assertEquals("− ۱٬۰۰۰", Fmt.signed(1000, isIncome = false))
    }
}
