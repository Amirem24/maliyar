package com.maliyar.app.di

import android.content.Context
import com.maliyar.app.data.BackupManager
import com.maliyar.app.data.FinanceRepository
import com.maliyar.app.data.MaliyarDatabase
import com.maliyar.app.data.SettingsRepository
import com.maliyar.app.ui.reports.ReportPdfExporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Manual dependency injection container (kept intentionally small). */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: MaliyarDatabase = MaliyarDatabase.build(appContext)
    val repository: FinanceRepository = FinanceRepository(database)
    val settings: SettingsRepository = SettingsRepository(appContext)
    val backup: BackupManager = BackupManager(appContext, repository)
    val reportExporter: ReportPdfExporter = ReportPdfExporter(appContext)
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
}
