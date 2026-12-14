package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.GlassThemeConfig

@Immutable
data class GlassTokens(
    val config: GlassThemeConfig,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val background: Color,
    val surfaceGlass: Color,
    val surfaceGlassStrong: Color,
    val borderGlass: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val cornerRadius: Dp,
    val isLight: Boolean
)

val LocalGlassTokens = staticCompositionLocalOf {
    buildGlassTokens(GlassThemeConfig(), Color(0xFF38BDF8), Color(0xFFA855F7))
}

fun buildGlassTokens(
    config: GlassThemeConfig,
    ambientPrimary: Color,
    ambientSecondary: Color
): GlassTokens {
    val bg = Color(config.backgroundArgb)
    val isLight = config.isLight || bg.luminance() > 0.55f
    val primary = Color(config.primaryAccentArgb)
    val secondary = Color(config.secondaryAccentArgb)
    val alpha = config.glassTransparency.coerceIn(0.05f, 0.85f)

    val glassBase = if (isLight) {
        Color.White.copy(alpha = (alpha + 0.18f).coerceIn(0.35f, 0.88f))
    } else {
        Color.White.copy(alpha = alpha)
    }
    val glassStrong = if (isLight) {
        Color.White.copy(alpha = (alpha + 0.30f).coerceIn(0.55f, 0.94f))
    } else {
        Color(0xFF13192B).copy(alpha = (0.72f - alpha * 0.4f).coerceIn(0.45f, 0.88f))
    }
    val border = if (isLight) {
        Color.White.copy(alpha = (config.borderOpacity + 0.25f).coerceIn(0.25f, 0.85f))
    } else {
        Color.White.copy(alpha = config.borderOpacity.coerceIn(0.08f, 0.55f))
    }

    return GlassTokens(
        config = config,
        primaryAccent = primary,
        secondaryAccent = secondary,
        background = bg,
        surfaceGlass = glassBase,
        surfaceGlassStrong = glassStrong,
        borderGlass = border,
        textPrimary = if (isLight) Color(0xFF0F172A) else Color(0xFFF8FAFC),
        textSecondary = if (isLight) Color(0xFF475569) else Color(0xFF94A3B8),
        cornerRadius = config.cornerRadiusDp.coerceIn(8f, 34f).dp,
        isLight = isLight
    )
}

@Composable
fun LuminaTheme(
    themeConfig: GlassThemeConfig,
    ambientPrimary: Color = Color(themeConfig.primaryAccentArgb),
    ambientSecondary: Color = Color(themeConfig.secondaryAccentArgb),
    content: @Composable () -> Unit
) {
    val tokens = buildGlassTokens(themeConfig, ambientPrimary, ambientSecondary)
    val colorScheme = if (tokens.isLight) {
        lightColorScheme(
            primary = tokens.primaryAccent,
            secondary = tokens.secondaryAccent,
            tertiary = ambientPrimary,
            background = tokens.background,
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFE2E8F0),
            onPrimary = Color.White,
            onSecondary = Color.White,
            onBackground = tokens.textPrimary,
            onSurface = tokens.textPrimary,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.borderGlass
        )
    } else {
        darkColorScheme(
            primary = tokens.primaryAccent,
            secondary = tokens.secondaryAccent,
            tertiary = ambientPrimary,
            background = tokens.background,
            surface = Color(0xFF0E1322),
            surfaceVariant = Color(0xFF171E33),
            onPrimary = Color(0xFF04101B),
            onSecondary = Color.White,
            onBackground = tokens.textPrimary,
            onSurface = tokens.textPrimary,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.borderGlass
        )
    }

    CompositionLocalProvider(LocalGlassTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LuminaTypography,
            content = content
        )
    }
}
