package com.maliyar.app

import com.maliyar.app.data.BackupAccount
import com.maliyar.app.data.BackupBudget
import com.maliyar.app.data.BackupCategory
import com.maliyar.app.data.BackupCodec
import com.maliyar.app.data.BackupFile
import com.maliyar.app.data.BackupRecurring
import com.maliyar.app.data.BackupTransaction
import com.maliyar.app.data.TYPE_EXPENSE
import com.maliyar.app.data.TYPE_INCOME
import com.maliyar.app.data.TYPE_TRANSFER
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class BackupCodecTest {

    private val v1Json = """
        {
          "app": "maliyar",
          "version": 1,
          "exportedAt": 1700000000000,
          "accounts": [
            {"id": 1, "name": "نقدی", "initialBalance": 100000, "color": -1, "createdAt": 10}
          ],
          "categories": [
            {"id": 10, "name": "خوراک", "type": "EXPENSE", "icon": "restaurant", "color": 1, "isFallback": false, "createdAt": 11},
            {"id": 11, "name": "سایر", "type": "EXPENSE", "icon": "other", "color": 2, "isFallback": true, "createdAt": 12},
            {"id": 20, "name": "حقوق", "type": "INCOME", "icon": "salary", "color": 3, "isFallback": false, "createdAt": 13},
            {"id": 21, "name": "سایر", "type": "INCOME", "icon": "other", "color": 4, "isFallback": true, "createdAt": 14}
          ],
          "transactions": [
            {"id": 1, "type": "EXPENSE", "amount": 12000, "categoryId": 10, "accountId": 1, "note": "ناهار", "dateEpochDay": 20000, "createdAt": 20}
          ]
        }
    """.trimIndent()

    private fun validFile() = BackupFile(
        version = 2,
        exportedAt = 1_700_000_000_000,
        accounts = listOf(BackupAccount(id = 1, name = "نقدی")),
        categories = listOf(BackupCategory(id = 10, name = "خوراک", type = TYPE_EXPENSE)),
    )

    private fun assertInvalid(file: BackupFile) {
        try {
            BackupCodec.validate(file)
            fail("Expected backup validation to fail: $file")
        } catch (_: IllegalArgumentException) {
            // expected
        }
    }

    @Test
    fun decodesV1BackupWithDefaultsForV2Fields() {
        val file = BackupCodec.decode(v1Json)
        BackupCodec.validate(file)

        assertEquals(1, file.version)
        assertEquals(1, file.accounts.size)
        assertEquals("نقدی", file.accounts.first().name)
        assertEquals(1, file.transactions.size)
        assertNull(file.transactions.first().transferAccountId)
        assertTrue(file.budgets.isEmpty())
        assertTrue(file.recurring.isEmpty())
    }

    @Test
    fun roundTripsV2BackupWithBudgetsRecurringAndTransfers() {
        val file = BackupFile(
            version = 2,
            exportedAt = 1_700_000_000_123,
            accounts = listOf(
                BackupAccount(id = 1, name = "نقدی", initialBalance = 50_000, color = 1, createdAt = 10),
                BackupAccount(id = 2, name = "کارت", initialBalance = 200_000, color = 2, createdAt = 11),
            ),
            categories = listOf(
                BackupCategory(id = 10, name = "خوراک", type = TYPE_EXPENSE, icon = "restaurant", color = 3, isFallback = false, createdAt = 12),
                BackupCategory(id = 20, name = "حقوق", type = TYPE_INCOME, icon = "salary", color = 4, isFallback = false, createdAt = 13),
            ),
            transactions = listOf(
                BackupTransaction(
                    id = 5,
                    type = TYPE_TRANSFER,
                    amount = 30_000,
                    categoryId = 0,
                    accountId = 2,
                    note = "انتقال",
                    dateEpochDay = 20_000,
                    createdAt = 14,
                    transferAccountId = 1,
                ),
            ),
            budgets = listOf(BackupBudget(categoryId = 10, amount = 500_000, createdAt = 15)),
            recurring = listOf(
                BackupRecurring(
                    type = TYPE_EXPENSE,
                    amount = 100_000,
                    categoryId = 10,
                    accountId = 1,
                    note = "خرید ماهانه",
                    dayOfMonth = 25,
                    nextEpochDay = 20_010,
                    enabled = true,
                    createdAt = 16,
                ),
            ),
        )

        val json = BackupCodec.encode(file)
        val decoded = BackupCodec.decode(json)
        assertEquals(file, decoded)
        BackupCodec.validate(decoded)

        val budget = decoded.budgets.single()
        assertEquals(10L, budget.categoryId)
        assertEquals(500_000L, budget.amount)

        val rule = decoded.recurring.single()
        assertEquals(TYPE_EXPENSE, rule.type)
        assertEquals(25, rule.dayOfMonth)
        assertEquals(20_010L, rule.nextEpochDay)
        assertTrue(rule.enabled)

        val transfer = decoded.transactions.single()
        assertEquals(TYPE_TRANSFER, transfer.type)
        assertEquals(1L, transfer.transferAccountId)
    }

    @Test
    fun validatesRequiredFieldsAndVersionRange() {
        assertEquals(validFile(), BackupCodec.decode(BackupCodec.encode(validFile())))
        BackupCodec.validate(validFile())

        assertInvalid(validFile().copy(app = "other"))
        assertInvalid(validFile().copy(version = 0))
        assertInvalid(validFile().copy(version = 3))
        assertInvalid(validFile().copy(accounts = emptyList()))
        assertInvalid(validFile().copy(accounts = listOf(BackupAccount(id = 0, name = "نقدی"))))
        assertInvalid(validFile().copy(accounts = listOf(BackupAccount(id = 1, name = "  "))))
        assertInvalid(
            validFile().copy(
                categories = listOf(BackupCategory(id = 10, name = "انتقال", type = TYPE_TRANSFER)),
            ),
        )
        assertInvalid(
            validFile().copy(
                categories = listOf(BackupCategory(id = 0, name = "خوراک", type = TYPE_EXPENSE)),
            ),
        )
        assertInvalid(validFile().copy(budgets = listOf(BackupBudget(categoryId = 0, amount = 100))))
        assertInvalid(validFile().copy(budgets = listOf(BackupBudget(categoryId = 10, amount = 0))))
        assertInvalid(
            validFile().copy(
                recurring = listOf(
                    BackupRecurring(type = TYPE_EXPENSE, amount = 0, accountId = 1, dayOfMonth = 1, nextEpochDay = 1),
                ),
            ),
        )
        assertInvalid(
            validFile().copy(
                recurring = listOf(
                    BackupRecurring(type = TYPE_EXPENSE, amount = 100, accountId = 0, dayOfMonth = 1, nextEpochDay = 1),
                ),
            ),
        )
        assertInvalid(
            validFile().copy(
                recurring = listOf(
                    BackupRecurring(type = TYPE_EXPENSE, amount = 100, accountId = 1, dayOfMonth = 0, nextEpochDay = 1),
                ),
            ),
        )
        assertInvalid(
            validFile().copy(
                recurring = listOf(
                    BackupRecurring(type = TYPE_EXPENSE, amount = 100, accountId = 1, dayOfMonth = 32, nextEpochDay = 1),
                ),
            ),
        )
        assertInvalid(
            validFile().copy(
                recurring = listOf(
                    BackupRecurring(type = TYPE_EXPENSE, amount = 100, accountId = 1, dayOfMonth = 1, nextEpochDay = 0),
                ),
            ),
        )
        assertInvalid(
            validFile().copy(
                recurring = listOf(
                    BackupRecurring(type = "BOGUS", amount = 100, accountId = 1, dayOfMonth = 1, nextEpochDay = 1),
                ),
            ),
        )
    }
}
