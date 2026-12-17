package com.maliyar.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.maliyar.app.data.ThemeMode

/** Extra colors that are not part of Material 3's ColorScheme. */
data class ExtendedColors(
    val income: Color,
    val expense: Color,
    val transfer: Color,
    val incomeContainer: Color,
    val expenseContainer: Color,
    val transferContainer: Color,
    val balanceGradient: List<Color>,
    val cardBorder: Color,
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0E7C6B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC9F3EA),
    onPrimaryContainer = Color(0xFF00201B),
    secondary = Color(0xFF4B635C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFE9E0),
    onSecondaryContainer = Color(0xFF08201A),
    tertiary = Color(0xFF446177),
    tertiaryContainer = Color(0xFFC9E6FF),
    onTertiaryContainer = Color(0xFF001E2E),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF6F8F5),
    onBackground = Color(0xFF181D1B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF181D1B),
    surfaceVariant = Color(0xFFE9EFEC),
    onSurfaceVariant = Color(0xFF414945),
    outline = Color(0xFF717975),
    outlineVariant = Color(0xFFDCE4E0),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF9FBF9),
    surfaceContainer = Color(0xFFF1F4F1),
    surfaceContainerHigh = Color(0xFFEBEFEC),
    surfaceContainerHighest = Color(0xFFE5EAE7),
    inverseSurface = Color(0xFF2D3230),
    inverseOnSurface = Color(0xFFEFF1EE),
    inversePrimary = Color(0xFF7FD8C8),
    scrim = Color(0xFF000000),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7FD8C8),
    onPrimary = Color(0xFF00382F),
    primaryContainer = Color(0xFF0B5548),
    onPrimaryContainer = Color(0xFFA6F2E3),
    secondary = Color(0xFFB3CCC4),
    onSecondary = Color(0xFF1E352F),
    secondaryContainer = Color(0xFF344B45),
    onSecondaryContainer = Color(0xFFCFE9E0),
    tertiary = Color(0xFFACCAE3),
    tertiaryContainer = Color(0xFF2B485E),
    onTertiaryContainer = Color(0xFFC9E6FF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF101413),
    onBackground = Color(0xFFE0E3E0),
    surface = Color(0xFF171C1A),
    onSurface = Color(0xFFE0E3E0),
    surfaceVariant = Color(0xFF26302C),
    onSurfaceVariant = Color(0xFFBFC9C3),
    outline = Color(0xFF89938E),
    outlineVariant = Color(0xFF2A322F),
    surfaceContainerLowest = Color(0xFF0B0F0E),
    surfaceContainerLow = Color(0xFF151A18),
    surfaceContainer = Color(0xFF1A201E),
    surfaceContainerHigh = Color(0xFF202725),
    surfaceContainerHighest = Color(0xFF272F2C),
    inverseSurface = Color(0xFFE0E3E0),
    inverseOnSurface = Color(0xFF2D3230),
    inversePrimary = Color(0xFF0E7C6B),
    scrim = Color(0xFF000000),
)

private val LightExtended = ExtendedColors(
    income = Color(0xFF0E7C6B),
    expense = Color(0xFFD1483F),
    transfer = Color(0xFF2F6FED),
    incomeContainer = Color(0xFFDDF4EE),
    expenseContainer = Color(0xFFFBE5E2),
    transferContainer = Color(0xFFE3ECFF),
    balanceGradient = listOf(Color(0xFF0F8573), Color(0xFF0A5B4F)),
    cardBorder = Color(0xFFE3E8E4),
)

private val DarkExtended = ExtendedColors(
    income = Color(0xFF5FD3B2),
    expense = Color(0xFFFF8A80),
    transfer = Color(0xFF8CB4FF),
    incomeContainer = Color(0xFF123B33),
    expenseContainer = Color(0xFF43201E),
    transferContainer = Color(0xFF1C2F57),
    balanceGradient = listOf(Color(0xFF12695B), Color(0xFF0A3F37)),
    cardBorder = Color(0xFF252C2A),
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtended }

/** True when the app's selected theme is dark, independent of the system night mode. */
val LocalMaliyarDark = staticCompositionLocalOf { false }

val MaterialTheme.extendedColors: ExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalExtendedColors.current

@Composable
fun MaliyarTheme(themeMode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    val colorScheme = if (dark) DarkColors else LightColors

    CompositionLocalProvider(
        LocalExtendedColors provides if (dark) DarkExtended else LightExtended,
        LocalMaliyarDark provides dark,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
        ) {
            // The root of the app is not a Material Surface, so provide the default content
            // color explicitly. Without this, unstyled Text/Icon nodes default to black and
            // become unreadable in dark mode (especially section titles outside cards).
            CompositionLocalProvider(LocalContentColor provides colorScheme.onBackground) {
                content()
            }
        }
    }
}
