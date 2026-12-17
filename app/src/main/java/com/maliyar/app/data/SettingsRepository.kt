package com.maliyar.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

enum class ThemeMode(val label: String) {
    SYSTEM("سیستم"),
    LIGHT("روشن"),
    DARK("تیره"),
}

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "maliyar_settings")

class SettingsRepository(context: Context) {

    private val appContext = context.applicationContext
    private val themeKey = stringPreferencesKey("theme_mode")

    /**
     * Synchronous mirror of the selected theme. It is read before the first Compose frame
     * (and before the Activity window is created) so restarting never flashes the wrong theme
     * while DataStore loads asynchronously.
     */
    private val themeCache: SharedPreferences = appContext.getSharedPreferences(THEME_CACHE_FILE, Context.MODE_PRIVATE)

    fun cachedThemeMode(): ThemeMode = parseThemeMode(themeCache.getString(THEME_CACHE_KEY, null))

    val themeMode: Flow<ThemeMode> = appContext.dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            // A valid cache value is always at least as fresh as DataStore (setThemeMode writes
            // it synchronously first), so prefer it to avoid flipping themes during a commit or
            // after an interrupted write. When upgrading from a version without the cache, seed
            // it from the DataStore value.
            val cached = parseThemeModeOrNull(themeCache.getString(THEME_CACHE_KEY, null))
            val mode = cached ?: parseThemeMode(prefs[themeKey])
            if (cached == null) {
                themeCache.edit().putString(THEME_CACHE_KEY, mode.name).apply()
            }
            mode
        }
        .distinctUntilChanged()

    suspend fun setThemeMode(mode: ThemeMode) {
        // Update the in-memory SharedPreferences cache synchronously so the selection survives
        // immediate recreation/restart, then persist the DataStore copy used by the app.
        themeCache.edit().putString(THEME_CACHE_KEY, mode.name).apply()
        appContext.dataStore.edit { it[themeKey] = mode.name }
    }

    private fun parseThemeMode(value: String?): ThemeMode =
        parseThemeModeOrNull(value) ?: ThemeMode.SYSTEM

    private fun parseThemeModeOrNull(value: String?): ThemeMode? =
        value?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }

    private companion object {
        const val THEME_CACHE_FILE = "maliyar_theme_cache"
        const val THEME_CACHE_KEY = "theme_mode"
    }
}
