package com.maliyar.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.maliyar.app.MaliyarApp
import com.maliyar.app.ui.settings.SettingsViewModel
import com.maliyar.app.ui.theme.MaliyarTheme

@Composable
fun MaliyarRoot() {
    val app = LocalContext.current.applicationContext as MaliyarApp
    val factory = remember { AppViewModelFactory(app.container) }
    val settingsVm: SettingsViewModel = viewModel(factory = factory)
    val themeMode by settingsVm.themeMode.collectAsStateWithLifecycle()

    MaliyarTheme(themeMode = themeMode) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            MainScreen(factory = factory)
        }
    }
}
