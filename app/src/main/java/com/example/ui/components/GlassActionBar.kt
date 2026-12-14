package com.example.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.GestureAction
import com.example.domain.model.GestureId
import com.example.domain.model.GesturePreferencesConfig
import com.example.domain.model.MediaItemModel
import com.example.domain.model.PlaybackActionBarConfig
import com.example.domain.model.PlaybackActionId
import com.example.ui.theme.LocalGlassTokens

@Composable
fun GlassPlaybackActionBar(
    item: MediaItemModel,
    config: PlaybackActionBarConfig,
    ambientPrimary: Color,
    onAction: (PlaybackActionId) -> Unit,
    modifier: Modifier = Modifier,
    gesturesConfig: GesturePreferencesConfig = GesturePreferencesConfig(),
    onLongPressCustomize: (() -> Unit)? = null
) {
    val visibleActions = remember(config.actionOrder, config.disabledActions) {
        config.resolvedVisibleActions()
    }
    if (visibleActions.isEmpty()) return

    val haptics = LocalHapticFeedback.current
    val longPressRule = gesturesConfig.ruleFor(GestureId.ACTION_BAR_LONG_PRESS_CUSTOMIZE)
    val longPressHandler: (() -> Unit)? = if (
        gesturesConfig.masterEnabled &&
        longPressRule.enabled &&
        longPressRule.action != GestureAction.NONE &&
        onLongPressCustomize != null
    ) {
        {
            if (longPressRule.hapticFeedback) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            onLongPressCustomize()
        }
    } else null

    val spacing = config.itemSpacingDp.coerceIn(4f, 18f).dp
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        visibleActions.forEach { actionId ->
            val (label, icon, selected) = resolveActionPresentation(actionId, item)
            GlassActionBarPill(
                label = label,
                icon = icon,
                selected = selected,
                config = config,
                ambientPrimary = ambientPrimary,
                testTag = "player_action_${actionId.name.lowercase()}",
                onClick = { onAction(actionId) },
                onLongClick = longPressHandler
            )
        }
    }
}

private fun resolveActionPresentation(
    actionId: PlaybackActionId,
    item: MediaItemModel
): Triple<String, ImageVector, Boolean> = when (actionId) {
    PlaybackActionId.LIKE -> Triple(
        "Like",
        if (item.isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
        item.isLiked
    )
    PlaybackActionId.DISLIKE -> Triple(
        "Dislike",
        if (item.isDisliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
        item.isDisliked
    )
    PlaybackActionId.SAVE -> Triple(
        if (item.isFavorite) "Saved" else "Save",
        if (item.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
        item.isFavorite
    )
    PlaybackActionId.PLAYLIST -> Triple(
        "Playlist",
        Icons.AutoMirrored.Rounded.PlaylistAdd,
        false
    )
    PlaybackActionId.SHARE -> Triple(
        "Share",
        Icons.Rounded.Share,
        false
    )
    PlaybackActionId.HIDE -> Triple(
        "Hide",
        Icons.Rounded.VisibilityOff,
        false
    )
    PlaybackActionId.AUDIO_MODE -> Triple(
        "Audio Mode",
        Icons.Rounded.Headphones,
        false
    )
    PlaybackActionId.INFO -> Triple(
        "Info",
        Icons.Rounded.Info,
        false
    )
}

@kotlin.OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GlassActionBarPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    config: PlaybackActionBarConfig,
    ambientPrimary: Color,
    testTag: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val tokens = LocalGlassTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = 620f),
        label = "actionPillScale"
    )

    val buttonHeight = config.buttonHeightDp.coerceIn(32f, 56f).dp
    val iconSize = config.iconSizeDp.coerceIn(14f, 26f).dp
    val shape = RoundedCornerShape(100.dp)

    val resolvedBorderBase = if (config.useAmbientBorder) {
        ambientPrimary
    } else {
        Color(config.borderColorArgb)
    }

    val fillColor by animateColorAsState(
        targetValue = when {
            selected -> ambientPrimary.copy(alpha = (config.glassTransparency + 0.14f).coerceIn(0.18f, 0.55f))
            tokens.isLight -> Color.White.copy(alpha = (0.55f + config.glassTransparency * 0.45f).coerceIn(0.45f, 0.92f))
            else -> Color(0xFF141D33).copy(alpha = (1f - config.glassTransparency * 1.15f).coerceIn(0.32f, 0.86f))
        },
        label = "actionFillColor"
    )

    val glowAlpha = if (selected) {
        (0.45f + config.glowIntensity * 0.45f).coerceIn(0.25f, 0.95f)
    } else {
        (0.18f + config.glowIntensity * 0.32f).coerceIn(0.10f, 0.65f)
    }

    val contentColor = when {
        selected && tokens.isLight -> ambientPrimary
        selected -> Color.White
        else -> tokens.textPrimary
    }

    val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && config.blurAmountDp > 4f) {
        Modifier.blur((config.blurAmountDp * 0.30f).coerceIn(0f, 12f).dp)
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .testTag(testTag)
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = buttonHeight)
            .height(buttonHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (config.glowIntensity > 0.15f) (4f + config.glowIntensity * 8f).dp else 0.dp,
                shape = shape,
                ambientColor = resolvedBorderBase.copy(alpha = glowAlpha),
                spotColor = resolvedBorderBase.copy(alpha = glowAlpha),
                clip = false
            )
            .clip(shape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(color = ambientPrimary),
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(blurMod)
                .background(fillColor)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (tokens.isLight) 0.45f else 0.14f),
                            Color.Transparent
                        )
                    )
                )
        )
        Row(
            modifier = Modifier
                .matchParentSize()
                .border(
                    width = if (selected) 1.25.dp else 1.dp,
                    brush = Brush.horizontalGradient(
                        listOf(
                            resolvedBorderBase.copy(alpha = glowAlpha),
                            resolvedBorderBase.copy(alpha = (glowAlpha * 0.55f).coerceAtLeast(0.12f))
                        )
                    ),
                    shape = shape
                )
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) ambientPrimary else contentColor,
                modifier = Modifier.size(iconSize)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}
