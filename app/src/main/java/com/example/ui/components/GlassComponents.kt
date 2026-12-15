package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalGlassTokens

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = LocalGlassTokens.current.cornerRadius,
    transparencyOverride: Float? = null,
    strong: Boolean = false,
    accentBorderColor: Color? = null,
    enableShadow: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalGlassTokens.current
    val shape = RoundedCornerShape(cornerRadius)
    val fillAlpha = transparencyOverride ?: tokens.config.glassTransparency
    val baseFill = if (tokens.isLight) {
        Color.White.copy(alpha = (fillAlpha + if (strong) 0.30f else 0.18f).coerceIn(0.32f, 0.94f))
    } else {
        val darkTone = if (strong) Color(0xFF101018) else Color(0xFF161622)
        darkTone.copy(alpha = (1f - fillAlpha * 1.25f).coerceIn(0.46f, 0.90f))
    }
    val highlightTop = Color.White.copy(alpha = if (tokens.isLight) 0.55f else 0.09f)
    val highlightBottom = Color.White.copy(alpha = if (tokens.isLight) 0.15f else 0.015f)

    val borderBrush = if (accentBorderColor != null) {
        Brush.linearGradient(
            listOf(
                accentBorderColor.copy(alpha = 0.55f),
                tokens.borderGlass
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                tokens.borderGlass.copy(alpha = (tokens.config.borderOpacity + 0.14f).coerceIn(0.12f, 0.7f)),
                tokens.borderGlass.copy(alpha = (tokens.config.borderOpacity * 0.45f).coerceIn(0.05f, 0.35f))
            )
        )
    }

    val elevation = if (enableShadow) (tokens.config.shadowIntensity * 10f).dp else 0.dp
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.975f else 1f,
        animationSpec = spring(stiffness = 600f),
        label = "glassPress"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(if (elevation > 0.dp) Modifier.shadow(elevation = elevation, shape = shape, clip = false) else Modifier)
            .clip(shape)
            .background(baseFill)
            .background(Brush.verticalGradient(listOf(highlightTop, highlightBottom)))
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = ripple(color = tokens.primaryAccent),
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            ),
        content = content
    )
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    active: Boolean = false,
    tint: Color? = null,
    testTag: String? = null
) {
    val tokens = LocalGlassTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(stiffness = 650f),
        label = "iconPress"
    )
    val bgColor = when {
        active -> tokens.primaryAccent.copy(alpha = 0.24f)
        tokens.isLight -> Color.White.copy(alpha = 0.65f)
        else -> Color.White.copy(alpha = 0.10f)
    }
    val borderColor = if (active) {
        tokens.primaryAccent.copy(alpha = 0.65f)
    } else {
        tokens.borderGlass
    }
    val resolvedTint = tint ?: if (active) tokens.primaryAccent else tokens.textPrimary

    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .minimumInteractiveComponentSize()
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = tokens.primaryAccent),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = resolvedTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun GlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    testTag: String? = null
) {
    val tokens = LocalGlassTokens.current
    val shape: Shape = RoundedCornerShape(100.dp)
    val bgTarget = if (selected) {
        tokens.primaryAccent.copy(alpha = if (tokens.isLight) 0.22f else 0.26f)
    } else {
        if (tokens.isLight) tokens.surfaceGlass else Color(0xFF141420).copy(alpha = 0.74f)
    }
    val borderTarget = if (selected) {
        tokens.primaryAccent.copy(alpha = 0.78f)
    } else {
        tokens.borderGlass.copy(alpha = if (tokens.isLight) 0.35f else 0.22f)
    }
    val contentTarget = if (selected) {
        if (tokens.isLight) tokens.primaryAccent else Color.White
    } else {
        tokens.textSecondary
    }
    val bg by androidx.compose.animation.animateColorAsState(targetValue = bgTarget, label = "chipBg")
    val border by androidx.compose.animation.animateColorAsState(targetValue = borderTarget, label = "chipBorder")
    val contentColor by androidx.compose.animation.animateColorAsState(targetValue = contentTarget, label = "chipContent")

    Surface(
        onClick = onClick,
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .defaultMinSize(minHeight = 36.dp),
        shape = shape,
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun GlassPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val tokens = LocalGlassTokens.current
    val bg = if (accent) {
        tokens.primaryAccent.copy(alpha = 0.28f)
    } else {
        tokens.surfaceGlassStrong
    }
    val border = if (accent) tokens.primaryAccent.copy(alpha = 0.8f) else tokens.borderGlass
    Surface(
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(100.dp),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content
        )
    }
}
