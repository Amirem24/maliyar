package com.maliyar.app.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maliyar.app.ui.theme.LocalMaliyarDark
import com.styropyr0.prismal.PrismalBackdrop
import com.styropyr0.prismal.PrismalGlassSurface
import com.styropyr0.prismal.components.LocalPrismalBottomTabHighlightedIndex
import com.styropyr0.prismal.components.PrismalGlassBottomTab
import com.styropyr0.prismal.components.PrismalGlassBottomTabs
import com.styropyr0.prismal.shapes.PrismalCapsule
import com.styropyr0.prismal.shapes.PrismalRoundedRectangle
import kotlin.random.Random

/** Main destinations shown in the glass bottom tab bar. */
enum class MainTab(val label: String, val icon: ImageVector) {
    DASHBOARD("داشبورد", Icons.Rounded.Home),
    TRANSACTIONS("تراکنش‌ها", Icons.AutoMirrored.Rounded.ReceiptLong),
    BUDGET("بودجه", Icons.Rounded.PieChart),
    REPORTS("گزارش", Icons.Rounded.Description),
}

/**
 * Full-screen aurora/mesh backdrop with high-frequency details (fine dots, rings and light
 * streaks). The texture and contrast give the Prismal lens/refraction something visible to
 * distort, so the chrome reads as liquid glass instead of a flat translucent rectangle.
 */
@Composable
fun MaliyarGlassBackground(modifier: Modifier = Modifier) {
    val dark = LocalMaliyarDark.current
    val baseColors = if (dark) {
        listOf(Color(0xFF05130F), Color(0xFF081223), Color(0xFF140E26))
    } else {
        listOf(Color(0xFFE3F8F1), Color(0xFFE8F0FF), Color(0xFFFDF0E5))
    }
    Canvas(modifier) {
        drawRect(
            brush = Brush.linearGradient(
                colors = baseColors,
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            ),
        )

        if (dark) {
            drawOrb(0.92f, 0.09f, 0.66f, Color(0xFF00D9B5), 0.52f)
            drawOrb(0.02f, 0.24f, 0.60f, Color(0xFF3D63FF), 0.52f)
            drawOrb(0.08f, 0.94f, 0.62f, Color(0xFFFF7A3D), 0.32f)
            drawOrb(0.96f, 0.84f, 0.60f, Color(0xFFC83CFF), 0.38f)
            drawOrb(0.50f, 0.52f, 0.48f, Color(0xFF18B99A), 0.28f)
        } else {
            drawOrb(0.92f, 0.09f, 0.66f, Color(0xFF16B99C), 0.56f)
            drawOrb(0.02f, 0.24f, 0.60f, Color(0xFF4F7CFF), 0.46f)
            drawOrb(0.08f, 0.94f, 0.62f, Color(0xFFFF9440), 0.44f)
            drawOrb(0.96f, 0.84f, 0.60f, Color(0xFF9B5BF0), 0.36f)
            drawOrb(0.50f, 0.52f, 0.48f, Color(0xFF63D9C2), 0.34f)
        }

        // Fine deterministic speckle: adds real frosted texture behind the glass blur.
        val random = Random(if (dark) 17 else 29)
        repeat(170) {
            val x = random.nextFloat() * size.width
            val y = random.nextFloat() * size.height
            val radius = (random.nextFloat() * 1.5f + 0.4f).dp.toPx()
            val alpha = random.nextFloat() * (if (dark) 0.11f else 0.24f) + 0.02f
            drawCircle(
                color = Color.White.copy(alpha = alpha),
                radius = radius,
                center = Offset(x, y),
            )
        }

        // Luminous streaks crossing the top/bottom bar zones make refraction and dispersion visible.
        val streakColor = if (dark) Color.White.copy(alpha = 0.075f) else Color.White.copy(alpha = 0.42f)
        val streakStroke = 2.0.dp.toPx()
        drawLine(
            color = streakColor,
            start = Offset(-size.width * 0.05f, size.height * 0.075f),
            end = Offset(size.width * 1.05f, size.height * 0.025f),
            strokeWidth = streakStroke,
        )
        drawLine(
            color = streakColor.copy(alpha = streakColor.alpha * 0.65f),
            start = Offset(-size.width * 0.05f, size.height * 0.115f),
            end = Offset(size.width * 1.05f, size.height * 0.060f),
            strokeWidth = streakStroke * 0.7f,
        )
        drawLine(
            color = streakColor,
            start = Offset(-size.width * 0.05f, size.height * 0.905f),
            end = Offset(size.width * 1.05f, size.height * 0.955f),
            strokeWidth = streakStroke,
        )

        val ringColor = if (dark) Color.White.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.58f)
        val ringStroke = 1.4.dp.toPx()
        drawCircle(ringColor, radius = size.width * 0.20f, center = Offset(size.width * 0.86f, size.height * 0.16f), style = Stroke(ringStroke))
        drawCircle(ringColor.copy(alpha = ringColor.alpha * 0.7f), radius = size.width * 0.27f, center = Offset(size.width * 0.86f, size.height * 0.16f), style = Stroke(ringStroke))
        drawCircle(ringColor, radius = size.width * 0.24f, center = Offset(size.width * 0.14f, size.height * 0.62f), style = Stroke(ringStroke))
        drawCircle(ringColor, radius = size.width * 0.18f, center = Offset(size.width * 0.78f, size.height * 0.90f), style = Stroke(ringStroke))

        val dotColor = if (dark) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.68f)
        drawCircle(dotColor, radius = 2.4.dp.toPx(), center = Offset(size.width * 0.24f, size.height * 0.13f))
        drawCircle(dotColor, radius = 1.8.dp.toPx(), center = Offset(size.width * 0.66f, size.height * 0.30f))
        drawCircle(dotColor, radius = 2.2.dp.toPx(), center = Offset(size.width * 0.90f, size.height * 0.56f))
        drawCircle(dotColor, radius = 2.0.dp.toPx(), center = Offset(size.width * 0.38f, size.height * 0.78f))
    }
}

private fun DrawScope.drawOrb(
    fractionX: Float,
    fractionY: Float,
    radiusFraction: Float,
    color: Color,
    alpha: Float,
) {
    val center = Offset(size.width * fractionX, size.height * fractionY)
    val radius = size.minDimension * radiusFraction
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0f to color.copy(alpha = alpha),
                0.55f to color.copy(alpha = alpha * 0.45f),
                1f to Color.Transparent,
            ),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}

/** Floating liquid-glass top bar: brand + date on main tabs, back + title on sub-screens. */
@Composable
fun GlassTopBar(
    backdrop: PrismalBackdrop,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    onSettings: (() -> Unit)? = null,
) {
    // Follow the app's selected theme, never the system night mode.
    val dark = LocalMaliyarDark.current
    val shape = remember { PrismalRoundedRectangle(29.dp) }
    val density = LocalDensity.current
    val edgeColor = if (dark) Color.White.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.78f)
    val tint = if (dark) Color(0xFF0E2E28) else Color(0xFFF7FFFC)
    val surface = if (dark) {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.50f)
    } else {
        Color.White.copy(alpha = 0.44f)
    }

    PrismalGlassSurface(
        backdrop = backdrop,
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .shadow(
                elevation = 12.dp,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = if (dark) 0.35f else 0.12f),
                spotColor = Color.Black.copy(alpha = if (dark) 0.40f else 0.16f),
            )
            .border(BorderStroke(1.dp, edgeColor), shape),
        shape = { shape },
        blurRadius = 18.dp,
        tint = tint,
        tintAlpha = 0.20f,
        surfaceColor = surface,
        brightness = if (dark) 0.02f else 0.0f,
        saturation = 1.85f,
        refractionHeightPx = with(density) { 22.dp.toPx() },
        refractionAmountPx = with(density) { 38.dp.toPx() },
        depthEffect = true,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "بازگشت",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            } else {
                BrandMark()
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (onSettings != null) {
                IconButton(
                    onClick = onSettings,
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "تنظیمات",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandMark() {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.tertiary,
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.AccountBalanceWallet,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(21.dp),
        )
    }
}

/**
 * Four-tab liquid-glass bottom bar with draggable droplet. Prismal's tab component reads
 * [androidx.compose.foundation.isSystemInDarkTheme] internally, so the configuration is
 * scoped to the app's selected theme to keep its tint/contrast correct in every combination.
 */
@Composable
fun GlassBottomBar(
    backdrop: PrismalBackdrop,
    selectedTab: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = LocalMaliyarDark.current
    val configuration = LocalConfiguration.current
    val appConfiguration = remember(configuration, dark) {
        Configuration(configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        }
    }
    val currentTab = rememberUpdatedState(selectedTab)
    // Stable lambda identity: Prismal keys its remember/LaunchedEffect on this parameter.
    val selectedTabIndex = remember { { currentTab.value.ordinal } }

    CompositionLocalProvider(LocalConfiguration provides appConfiguration) {
        PrismalGlassBottomTabs(
            selectedTabIndex = selectedTabIndex,
            onTabSelected = { index ->
                MainTab.entries.getOrNull(index)?.let(onSelect)
            },
            backdrop = backdrop,
            tabsCount = MainTab.entries.size,
            modifier = modifier.fillMaxWidth(),
            tintDropletContent = false,
            blurRadius = 14.dp,
            refractionHeight = 20.dp,
            refractionAmount = 34.dp,
            dropletChromaticAberration = 0.45f,
        ) {
            MainTab.entries.forEachIndexed { index, tab ->
                PrismalGlassBottomTab(onClick = { onSelect(tab) }) {
                    val highlightedIndex = LocalPrismalBottomTabHighlightedIndex.current()
                    val isSelected = highlightedIndex == index
                    val tint = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(23.dp),
                    )
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = tint,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Separate liquid-glass floating action button for adding a transaction. */
@Composable
fun GlassFab(
    backdrop: PrismalBackdrop,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = LocalMaliyarDark.current
    val shape: Shape = remember { PrismalCapsule() }
    val density = LocalDensity.current
    PrismalGlassSurface(
        backdrop = backdrop,
        onClick = onClick,
        modifier = modifier
            .size(60.dp)
            .shadow(
                elevation = 10.dp,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = if (dark) 0.40f else 0.18f),
                spotColor = Color.Black.copy(alpha = if (dark) 0.45f else 0.22f),
            )
            .border(1.dp, Color.White.copy(alpha = if (dark) 0.32f else 0.55f), shape),
        shape = { shape },
        blurRadius = 12.dp,
        tint = MaterialTheme.colorScheme.primary,
        tintAlpha = 0.30f,
        surfaceColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
        saturation = 1.8f,
        refractionHeightPx = with(density) { 22.dp.toPx() },
        refractionAmountPx = with(density) { 34.dp.toPx() },
        depthEffect = true,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "تراکنش جدید",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}
