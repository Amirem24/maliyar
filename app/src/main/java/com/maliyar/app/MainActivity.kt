package com.maliyar.app

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.maliyar.app.data.ThemeMode
import com.maliyar.app.ui.MaliyarRoot
import java.util.Locale

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        // The app is Persian-only and right-to-left. Forcing the locale/layout direction on the
        // Activity context makes Compose and every Dialog window (including the recurring-rule
        // editor) start in RTL from their very first measure, instead of flipping after the
        // first composition.
        val locale = Locale.forLanguageTag("fa-IR")
        val configuration = Configuration(newBase.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        super.attachBaseContext(newBase.createConfigurationContext(configuration))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Read the synchronously cached theme before the window is created so the window
        // background and system-bar appearance already match the user's selection.
        val themeMode = (application as MaliyarApp).container.settings.cachedThemeMode()
        val dark = when (themeMode) {
            ThemeMode.SYSTEM -> isSystemNightMode()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
        setTheme(if (dark) R.style.Theme_Maliyar_Dark else R.style.Theme_Maliyar)

        val barStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { _ -> dark }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)

        super.onCreate(savedInstanceState)
        setContent {
            MaliyarRoot()
        }
    }

    private fun isSystemNightMode(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
}
