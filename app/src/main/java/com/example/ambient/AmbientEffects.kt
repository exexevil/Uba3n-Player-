package com.example.ambient

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.AmbientColorMode
import com.example.domain.model.AmbientLightingConfig
import com.example.domain.model.AmbientPosition
import com.example.domain.model.GlassThemeConfig
import com.example.domain.model.MediaItemModel

@Composable
fun rememberMediaAmbientPalette(
    item: MediaItemModel?,
    engine: AmbientColorEngine,
    fallbackTheme: GlassThemeConfig
): AmbientPalette {
    val defaultPalette = remember(fallbackTheme.primaryAccentArgb, fallbackTheme.secondaryAccentArgb) {
        AmbientPalette(
            primary = Color(fallbackTheme.primaryAccentArgb),
            secondary = Color(fallbackTheme.secondaryAccentArgb),
            darkAccent = Color(fallbackTheme.backgroundArgb)
        )
    }
    var palette by remember(item?.mediaKey) {
        mutableStateOf(
            item?.let { engine.getCachedPalette(it.mediaKey) } ?: defaultPalette
        )
    }
    LaunchedEffect(item?.mediaKey) {
        if (item != null) {
            palette = engine.getOrExtractPalette(item)
        } else {
            palette = defaultPalette
        }
    }
    return palette
}

@Composable
fun rememberResolvedAmbientColors(
    extracted: AmbientPalette,
    ambientConfig: AmbientLightingConfig,
    themeConfig: GlassThemeConfig
): Pair<Color, Color> {
    val targetPrimary = when {
        !ambientConfig.enabled -> Color.Transparent
        ambientConfig.colorMode == AmbientColorMode.STATIC_CUSTOM || !ambientConfig.dynamicColorExtraction ->
            Color(ambientConfig.staticPrimaryArgb)
        ambientConfig.colorMode == AmbientColorMode.AUTOMATIC ->
            extracted.primary
        else -> extracted.primary
    }
    val targetSecondary = when {
        !ambientConfig.enabled -> Color.Transparent
        ambientConfig.colorMode == AmbientColorMode.STATIC_CUSTOM || !ambientConfig.dynamicColorExtraction ->
            Color(ambientConfig.staticSecondaryArgb)
        else -> extracted.secondary
    }

    val durationMs = (750f / ambientConfig.animationSpeed.coerceIn(0.3f, 2.5f)).toInt()
    val animPrimary by animateColorAsState(
        targetValue = targetPrimary,
        animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
        label = "ambientPrimary"
    )
    val animSecondary by animateColorAsState(
        targetValue = targetSecondary,
        animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
        label = "ambientSecondary"
    )
    return animPrimary to animSecondary
}

@Composable
fun AmbientLightingBackdrop(
    primaryColor: Color,
    secondaryColor: Color,
    config: AmbientLightingConfig,
    modifier: Modifier = Modifier,
    overridePosition: AmbientPosition? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier) {
        if (config.enabled && (primaryColor.alpha > 0.01f || secondaryColor.alpha > 0.01f)) {
            val pos = overridePosition ?: config.position
            val effectiveAlpha = (config.intensity * config.brightness).coerceIn(0.05f, 0.92f)
            val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && config.blurAmountDp > 4f) {
                Modifier.blur((config.blurAmountDp * 0.45f).coerceIn(0f, 36f).dp)
            } else {
                Modifier
            }
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurMod)
            ) {
                drawAmbientGlow(
                    primary = primaryColor,
                    secondary = secondaryColor,
                    alphaScale = effectiveAlpha,
                    spread = config.glowSpread.coerceIn(0.6f, 2.0f),
                    position = pos
                )
            }
        }
        content()
    }
}

private fun DrawScope.drawAmbientGlow(
    primary: Color,
    secondary: Color,
    alphaScale: Float,
    spread: Float,
    position: AmbientPosition
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    val baseRadius = maxOf(w, h) * 0.58f * spread
    val (c1, c2) = when (position) {
        AmbientPosition.TOP -> Offset(w * 0.25f, h * 0.08f) to Offset(w * 0.78f, h * 0.16f)
        AmbientPosition.BEHIND -> Offset(w * 0.35f, h * 0.45f) to Offset(w * 0.68f, h * 0.52f)
        AmbientPosition.SURROUND -> Offset(w * 0.20f, h * 0.25f) to Offset(w * 0.80f, h * 0.75f)
        AmbientPosition.BOTTOM -> Offset(w * 0.28f, h * 0.88f) to Offset(w * 0.76f, h * 0.82f)
    }

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                primary.copy(alpha = (0.42f * alphaScale).coerceIn(0f, 0.65f)),
                primary.copy(alpha = (0.14f * alphaScale).coerceIn(0f, 0.35f)),
                Color.Transparent
            ),
            center = c1,
            radius = baseRadius
        ),
        radius = baseRadius,
        center = c1
    )

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                secondary.copy(alpha = (0.36f * alphaScale).coerceIn(0f, 0.60f)),
                secondary.copy(alpha = (0.10f * alphaScale).coerceIn(0f, 0.30f)),
                Color.Transparent
            ),
            center = c2,
            radius = baseRadius * 0.92f
        ),
        radius = baseRadius * 0.92f,
        center = c2
    )
}

fun Modifier.ambientCardGlow(
    primaryColor: Color,
    secondaryColor: Color,
    enabled: Boolean,
    intensity: Float,
    cornerRadius: Dp
): Modifier = if (!enabled) {
    this
} else {
    this.drawBehind {
        val alpha = (0.34f * intensity).coerceIn(0.05f, 0.50f)
        val radiusPx = cornerRadius.toPx()
        val pad = 10.dp.toPx()
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    primaryColor.copy(alpha = alpha),
                    secondaryColor.copy(alpha = alpha * 0.85f)
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            ),
            topLeft = Offset(-pad * 0.35f, -pad * 0.25f),
            size = Size(size.width + pad * 0.7f, size.height + pad * 0.7f),
            cornerRadius = CornerRadius(radiusPx + pad * 0.5f, radiusPx + pad * 0.5f)
        )
    }
}
