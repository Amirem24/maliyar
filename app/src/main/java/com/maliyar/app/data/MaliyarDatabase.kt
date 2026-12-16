package com.maliyar.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [AccountEntity::class, CategoryEntity::class, TransactionEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class MaliyarDatabase : RoomDatabase() {

    abstract fun financeDao(): FinanceDao

    companion object {
        fun build(context: Context): MaliyarDatabase =
            Room.databaseBuilder(context.applicationContext, MaliyarDatabase::class.java, "maliyar.db")
                .build()
    }
}
