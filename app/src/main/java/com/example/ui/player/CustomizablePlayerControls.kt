package com.example.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.example.domain.model.PlayerButtonShape
import com.example.domain.model.PlayerButtonStyleConfig
import com.example.domain.model.PlayerControlActionItem
import com.example.domain.model.PlayerControlZone
import com.example.domain.model.PlayerOrientationMode
import com.example.domain.model.PlayerSeekBarStyleConfig
import com.example.domain.model.SeekBarTimePosition
import com.example.domain.model.SeekBarTrackShape
import com.example.domain.model.VideoAspectRatioMode
import com.example.domain.model.VideoPlayerActionId
import com.example.domain.model.VideoPlayerCustomizationConfig
import com.example.domain.model.formatDurationMs
import com.example.playback.PlaybackProgressState
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

data class PlayerOverlayStateSnapshot(
    val isLocked: Boolean = false,
    val isFullscreen: Boolean = false,
    val orientationMode: PlayerOrientationMode = PlayerOrientationMode.PORTRAIT,
    val isPlaying: Boolean = true,
    val pipSupported: Boolean = true,
    val title: String = "Video",
    val speed: Float = 1.0f,
    val aspectRatio: VideoAspectRatioMode = VideoAspectRatioMode.FIT,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val shuffleEnabled: Boolean = true,
    val hasActiveSubtitles: Boolean = false
)

@Composable
fun CustomizablePlayerControls(
    visible: Boolean,
    config: VideoPlayerCustomizationConfig,
    overlayState: PlayerOverlayStateSnapshot,
    progressStateFlow: StateFlow<PlaybackProgressState>,
    fallbackDurationMs: Long,
    glowPrimary: Color,
    onAction: (VideoPlayerActionId) -> Unit,
    onSeekPreviewFraction: (Float) -> Unit,
    onSeekCommitFraction: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val fadeInMs = config.autoHide.fadeInMs.coerceIn(60, 500)
    val fadeOutMs = config.autoHide.fadeOutMs.coerceIn(60, 500)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(fadeInMs)),
        exit = fadeOut(tween(fadeOutMs)),
        modifier = modifier
    ) {
        if (overlayState.isLocked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                PlayerActionControlButton(
                    action = PlayerControlActionItem(VideoPlayerActionId.LOCK, PlayerControlZone.TOP_RIGHT),
                    overlayState = overlayState,
                    style = config.buttonStyle,
                    glowPrimary = glowPrimary,
                    isActiveOverride = true,
                    onClick = { onAction(VideoPlayerActionId.LOCK) },
                    modifier = Modifier.align(Alignment.TopEnd)
                )
            }
        } else {
            CustomizablePlayerOverlayContent(
                config = config,
                overlayState = overlayState,
                glowPrimary = glowPrimary,
                onAction = onAction,
                seekBarSlot = {
                    val progress by progressStateFlow.collectAsStateWithLifecycle()
                    var dragging by remember { mutableStateOf(false) }
                    var dragFraction by remember { mutableFloatStateOf(0f) }
                    val dur = progress.durationMs.takeIf { it > 0L } ?: fallbackDurationMs.coerceAtLeast(1L)
                    val liveFraction = (progress.currentPositionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                    val bufferedFraction = (progress.bufferedPositionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                    val shownFraction = if (dragging) dragFraction else liveFraction
                    val shownPositionMs = if (dragging) (dragFraction * dur).toLong() else progress.currentPositionMs

                    CustomizableSeekBarSection(
                        style = config.seekBarStyle,
                        progressFraction = shownFraction,
                        bufferedFraction = bufferedFraction,
                        positionMs = shownPositionMs,
                        durationMs = dur,
                        glowPrimary = glowPrimary,
                        onScrubFraction = { frac ->
                            dragging = true
                            dragFraction = frac
                            onSeekPreviewFraction(frac)
                        },
                        onCommitFraction = { frac ->
                            dragging = false
                            onSeekCommitFraction(frac)
                        }
                    )
                }
            )
        }
    }
}

@Composable
fun CustomizablePlayerOverlayContent(
    config: VideoPlayerCustomizationConfig,
    overlayState: PlayerOverlayStateSnapshot,
    glowPrimary: Color,
    onAction: (VideoPlayerActionId) -> Unit,
    seekBarSlot: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val norm = remember(config) { config.normalized() }
    val btnStyle = norm.buttonStyle
    val spacing = btnStyle.buttonSpacingDp.coerceIn(2f, 22f).dp
    val rowGap = btnStyle.rowSpacingDp.coerceIn(2f, 22f).dp

    val topLeft = remember(norm, overlayState.isFullscreen, overlayState.pipSupported) {
        norm.actionsFor(PlayerControlZone.TOP_LEFT, overlayState.isFullscreen)
            .filter { it.id != VideoPlayerActionId.PIP || overlayState.pipSupported }
    }
    val topRight = remember(norm, overlayState.isFullscreen, overlayState.pipSupported) {
        norm.actionsFor(PlayerControlZone.TOP_RIGHT, overlayState.isFullscreen)
            .filter { it.id != VideoPlayerActionId.PIP || overlayState.pipSupported }
    }
    val centerActions = remember(norm, overlayState.isFullscreen, overlayState.pipSupported) {
        norm.actionsFor(PlayerControlZone.CENTER, overlayState.isFullscreen)
            .filter { it.id != VideoPlayerActionId.PIP || overlayState.pipSupported }
    }
    val secondaryActions = remember(norm, overlayState.isFullscreen, overlayState.pipSupported) {
        norm.actionsFor(PlayerControlZone.SECONDARY, overlayState.isFullscreen)
            .filter { it.id != VideoPlayerActionId.PIP || overlayState.pipSupported }
    }
    val bottomLeft = remember(norm, overlayState.isFullscreen, overlayState.pipSupported) {
        norm.actionsFor(PlayerControlZone.BOTTOM_LEFT, overlayState.isFullscreen)
            .filter { it.id != VideoPlayerActionId.PIP || overlayState.pipSupported }
    }
    val bottomRight = remember(norm, overlayState.isFullscreen, overlayState.pipSupported) {
        norm.actionsFor(PlayerControlZone.BOTTOM_RIGHT, overlayState.isFullscreen)
            .filter { it.id != VideoPlayerActionId.PIP || overlayState.pipSupported }
    }
    val leftSide = remember(norm, overlayState.isFullscreen, overlayState.pipSupported) {
        norm.actionsFor(PlayerControlZone.LEFT_SIDE, overlayState.isFullscreen)
            .filter { it.id != VideoPlayerActionId.PIP || overlayState.pipSupported }
    }
    val rightSide = remember(norm, overlayState.isFullscreen, overlayState.pipSupported) {
        norm.actionsFor(PlayerControlZone.RIGHT_SIDE, overlayState.isFullscreen)
            .filter { it.id != VideoPlayerActionId.PIP || overlayState.pipSupported }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.Black.copy(alpha = 0.62f),
                        Color.Black.copy(alpha = 0.14f),
                        Color.Black.copy(alpha = 0.72f)
                    )
                )
            )
            .padding(
                horizontal = 12.dp,
                vertical = if (overlayState.isFullscreen) 18.dp else 10.dp
            )
    ) {
        // Top Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing),
                modifier = Modifier.weight(1f)
            ) {
                topLeft.forEach { item ->
                    PlayerActionControlButton(
                        action = item,
                        overlayState = overlayState,
                        style = btnStyle,
                        glowPrimary = glowPrimary,
                        onClick = { onAction(item.id) }
                    )
                }
                if (norm.showVideoTitleInTopBar) {
                    Text(
                        text = overlayState.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 4.dp, end = 6.dp)
                    )
                }
            }
            if (topRight.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    topRight.forEach { item ->
                        PlayerActionControlButton(
                            action = item,
                            overlayState = overlayState,
                            style = btnStyle,
                            glowPrimary = glowPrimary,
                            onClick = { onAction(item.id) }
                        )
                    }
                }
            }
        }

        // Left / Right Side Zones
        if (leftSide.isNotEmpty()) {
            Column(
                modifier = Modifier.align(Alignment.CenterStart),
                verticalArrangement = Arrangement.spacedBy(rowGap),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                leftSide.forEach { item ->
                    PlayerActionControlButton(
                        action = item,
                        overlayState = overlayState,
                        style = btnStyle,
                        glowPrimary = glowPrimary,
                        onClick = { onAction(item.id) }
                    )
                }
            }
        }

        if (rightSide.isNotEmpty()) {
            Column(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalArrangement = Arrangement.spacedBy(rowGap),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                rightSide.forEach { item ->
                    PlayerActionControlButton(
                        action = item,
                        overlayState = overlayState,
                        style = btnStyle,
                        glowPrimary = glowPrimary,
                        onClick = { onAction(item.id) }
                    )
                }
            }
        }

        // Center Transport + Optional Secondary Row
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(rowGap)
        ) {
            if (centerActions.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy((spacing.value + 4f).coerceAtMost(24f).dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    centerActions.forEach { item ->
                        val isCenterPlay = item.id == VideoPlayerActionId.PLAY_PAUSE
                        PlayerActionControlButton(
                            action = item,
                            overlayState = overlayState,
                            style = btnStyle,
                            glowPrimary = glowPrimary,
                            isPrimaryCenter = isCenterPlay,
                            onClick = { onAction(item.id) }
                        )
                    }
                }
            }
            if (secondaryActions.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    secondaryActions.forEach { item ->
                        PlayerActionControlButton(
                            action = item,
                            overlayState = overlayState,
                            style = btnStyle,
                            glowPrimary = glowPrimary,
                            onClick = { onAction(item.id) }
                        )
                    }
                }
            }
        }

        // Bottom Bar (Seek Bar + Bottom Left & Bottom Right Actions)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            verticalArrangement = Arrangement.spacedBy((rowGap.value * 0.5f).coerceIn(2f, 10f).dp)
        ) {
            if (norm.seekBarStyle.visible) {
                seekBarSlot()
            }

            if (bottomLeft.isNotEmpty() || bottomRight.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        bottomLeft.forEach { item ->
                            PlayerActionControlButton(
                                action = item,
                                overlayState = overlayState,
                                style = btnStyle,
                                glowPrimary = glowPrimary,
                                onClick = { onAction(item.id) }
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        bottomRight.forEach { item ->
                            PlayerActionControlButton(
                                action = item,
                                overlayState = overlayState,
                                style = btnStyle,
                                glowPrimary = glowPrimary,
                                onClick = { onAction(item.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomizableSeekBarSection(
    style: PlayerSeekBarStyleConfig,
    progressFraction: Float,
    bufferedFraction: Float,
    positionMs: Long,
    durationMs: Long,
    glowPrimary: Color,
    onScrubFraction: (Float) -> Unit,
    onCommitFraction: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = if (style.useThemeAccent) glowPrimary else Color(style.activeTrackColorArgb)
    val inactiveColor = Color(style.inactiveTrackColorArgb).copy(alpha = style.inactiveTrackOpacity.coerceIn(0.08f, 0.85f))
    val bufferedColor = Color(style.inactiveTrackColorArgb).copy(alpha = style.bufferedTrackOpacity.coerceIn(0.10f, 0.90f))
    val thumbColor = Color(style.thumbColorArgb)
    val trackHeight = style.trackThicknessDp.coerceIn(2f, 12f).dp
    val thumbSize = style.thumbSizeDp.coerceIn(8f, 24f).dp
    val trackShape: Shape = when (style.trackShape) {
        SeekBarTrackShape.CAPSULE -> CircleShape
        SeekBarTrackShape.ROUNDED -> RoundedCornerShape(4.dp)
        SeekBarTrackShape.FLAT -> RoundedCornerShape(0.dp)
    }

    val currentTimeLabel = formatDurationMs(positionMs.coerceAtLeast(0L))
    val totalTimeLabel = formatDurationMs(durationMs.coerceAtLeast(0L))

    @Composable
    fun TimeLabelsRow() {
        if (style.showTimeLabels && (style.showCurrentTime || style.showTotalDuration)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (style.showCurrentTime) {
                    Text(currentTimeLabel, style = MaterialTheme.typography.labelSmall, color = Color.White)
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                if (style.showTotalDuration) {
                    Text(totalTimeLabel, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.86f))
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (style.timePosition == SeekBarTimePosition.ABOVE) {
            TimeLabelsRow()
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (style.timePosition == SeekBarTimePosition.INLINE && style.showTimeLabels && style.showCurrentTime) {
                Text(
                    text = currentTimeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
                Spacer(modifier = Modifier.width(8.dp))
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .height(30.dp)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val w = size.width.coerceAtLeast(1).toFloat()
                            val f = (offset.x / w).coerceIn(0f, 1f)
                            onScrubFraction(f)
                            onCommitFraction(f)
                        }
                    }
                    .pointerInput(Unit) {
                        var currentFrac = progressFraction
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                val w = size.width.coerceAtLeast(1).toFloat()
                                currentFrac = (offset.x / w).coerceIn(0f, 1f)
                                onScrubFraction(currentFrac)
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val w = size.width.coerceAtLeast(1).toFloat()
                                currentFrac = (change.position.x / w).coerceIn(0f, 1f)
                                onScrubFraction(currentFrac)
                            },
                            onDragEnd = { onCommitFraction(currentFrac) },
                            onDragCancel = { onCommitFraction(currentFrac) }
                        )
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                val widthPx = with(LocalDensity.current) { maxWidth.toPx() }.coerceAtLeast(1f)
                val thumbPx = with(LocalDensity.current) { thumbSize.toPx() }
                val clampedProgress = progressFraction.coerceIn(0f, 1f)
                val clampedBuffer = bufferedFraction.coerceIn(clampedProgress, 1f)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(trackHeight)
                        .clip(trackShape)
                        .background(inactiveColor)
                ) {
                    if (clampedBuffer > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(clampedBuffer)
                                .background(bufferedColor)
                        )
                    }
                    if (clampedProgress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(clampedProgress)
                                .background(activeColor)
                        )
                    }
                }

                val offsetX = ((widthPx - thumbPx) * clampedProgress).roundToInt()
                Box(
                    modifier = Modifier
                        .offset { IntOffset(offsetX, 0) }
                        .size(thumbSize)
                        .then(
                            if (style.glowEnabled) {
                                Modifier.shadow(6.dp, CircleShape, spotColor = activeColor, ambientColor = activeColor)
                            } else Modifier
                        )
                        .clip(CircleShape)
                        .background(thumbColor)
                        .border(1.5.dp, activeColor, CircleShape)
                )
            }

            if (style.timePosition == SeekBarTimePosition.INLINE && style.showTimeLabels && style.showTotalDuration) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = totalTimeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }
        }

        if (style.timePosition == SeekBarTimePosition.BELOW) {
            TimeLabelsRow()
        }
    }
}

@Composable
fun PlayerActionControlButton(
    action: PlayerControlActionItem,
    overlayState: PlayerOverlayStateSnapshot,
    style: PlayerButtonStyleConfig,
    glowPrimary: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimaryCenter: Boolean = false,
    isActiveOverride: Boolean? = null
) {
    val active = isActiveOverride ?: when (action.id) {
        VideoPlayerActionId.LOCK -> overlayState.isLocked
        VideoPlayerActionId.ROTATE_ORIENTATION -> overlayState.orientationMode == PlayerOrientationMode.LANDSCAPE
        VideoPlayerActionId.FULLSCREEN -> overlayState.isFullscreen
        VideoPlayerActionId.REPEAT_MODE -> overlayState.repeatMode != Player.REPEAT_MODE_OFF
        VideoPlayerActionId.SHUFFLE -> overlayState.shuffleEnabled
        VideoPlayerActionId.SUBTITLES -> overlayState.hasActiveSubtitles
        VideoPlayerActionId.PLAY_PAUSE -> true
        else -> false
    }

    val pillLabel: String? = when (action.id) {
        VideoPlayerActionId.SPEED -> "${overlayState.speed}x"
        VideoPlayerActionId.ASPECT_RATIO -> overlayState.aspectRatio.displayName
        else -> if (style.shape == PlayerButtonShape.PILL) action.id.displayName.substringBefore(" /") else null
    }

    val icon = actionIconFor(action.id, overlayState)
    val contentDesc = when (action.id) {
        VideoPlayerActionId.EXIT_PLAYER -> "Exit video player"
        VideoPlayerActionId.PLAY_PAUSE -> if (overlayState.isPlaying) "Pause" else "Play"
        VideoPlayerActionId.ROTATE_ORIENTATION ->
            if (overlayState.orientationMode == PlayerOrientationMode.PORTRAIT) "Switch to Landscape" else "Switch to Portrait"
        VideoPlayerActionId.FULLSCREEN ->
            if (overlayState.isFullscreen) "Exit fullscreen" else "Enter fullscreen"
        VideoPlayerActionId.LOCK ->
            if (overlayState.isLocked) "Unlock controls" else "Lock controls"
        else -> action.id.displayName
    }

    val testTag = when (action.id) {
        VideoPlayerActionId.EXIT_PLAYER -> "player_minimize_button"
        VideoPlayerActionId.PLAY_PAUSE -> "player_play_pause_button"
        VideoPlayerActionId.LOCK -> if (overlayState.isLocked) "player_unlock_button" else "player_lock_button"
        VideoPlayerActionId.PIP -> "player_top_pip_button"
        VideoPlayerActionId.ROTATE_ORIENTATION -> "player_orientation_button"
        VideoPlayerActionId.FULLSCREEN -> "player_fullscreen_button"
        else -> "player_action_${action.id.name.lowercase()}"
    }

    val targetButtonSize = if (isPrimaryCenter) {
        style.centerPlaySizeDp.coerceIn(44f, 76f).dp
    } else {
        style.buttonSizeDp.coerceIn(30f, 56f).dp
    }
    val targetIconSize = if (isPrimaryCenter) {
        (style.iconSizeDp * 1.45f).coerceIn(22f, 40f).dp
    } else {
        style.iconSizeDp.coerceIn(14f, 30f).dp
    }

    val shape: Shape = when {
        pillLabel != null -> CircleShape
        style.shape == PlayerButtonShape.CIRCLE -> CircleShape
        style.shape == PlayerButtonShape.ROUNDED_SQUARE -> RoundedCornerShape(style.cornerRadiusDp.coerceIn(4f, 24f).dp)
        style.shape == PlayerButtonShape.PILL -> CircleShape
        style.shape == PlayerButtonShape.MINIMAL_ICON -> CircleShape
        else -> CircleShape
    }

    val accentColor = if (style.useThemeAccentForActive) glowPrimary else Color(style.activeTintColorArgb)
    val bgColor = when {
        style.shape == PlayerButtonShape.MINIMAL_ICON && !isPrimaryCenter -> Color.Transparent
        active -> accentColor.copy(alpha = (style.backgroundOpacity + 0.14f).coerceIn(0.24f, 0.85f))
        else -> Color(style.backgroundColorArgb).copy(alpha = style.backgroundOpacity.coerceIn(0.08f, 0.90f))
    }
    val borderColor = when {
        style.shape == PlayerButtonShape.MINIMAL_ICON && !isPrimaryCenter -> Color.Transparent
        active -> accentColor.copy(alpha = (style.borderOpacity + 0.42f).coerceIn(0.35f, 0.95f))
        else -> Color(style.borderColorArgb).copy(alpha = style.borderOpacity.coerceIn(0f, 0.85f))
    }
    val tint = if (active && !isPrimaryCenter && style.shape == PlayerButtonShape.MINIMAL_ICON) {
        accentColor
    } else {
        Color(style.iconColorArgb)
    }

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) style.pressedScale.coerceIn(0.80f, 0.98f) else 1f,
        animationSpec = spring(stiffness = 650f),
        label = "playerBtnScale"
    )
    val latestClick by rememberUpdatedState(onClick)

    val glowModifier = if (style.useGlow && (active || isPrimaryCenter) && style.glowIntensity > 0.05f) {
        Modifier.shadow(
            elevation = (10f * style.glowIntensity.coerceIn(0f, 1.5f)).dp,
            shape = shape,
            spotColor = accentColor,
            ambientColor = accentColor
        )
    } else Modifier

    val borderWidth = style.borderWidthDp.coerceIn(0f, 3f).dp

    if (pillLabel != null) {
        Row(
            modifier = modifier
                .testTag(testTag)
                .minimumInteractiveComponentSize()
                .defaultMinSize(minHeight = targetButtonSize.coerceAtLeast(32.dp))
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .then(glowModifier)
                .clip(shape)
                .background(bgColor)
                .then(
                    if (borderWidth > 0.dp && borderColor.alpha > 0.01f) {
                        Modifier.border(borderWidth, borderColor, shape)
                    } else Modifier
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = accentColor),
                    onClick = { latestClick() }
                )
                .padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = tint,
                modifier = Modifier.size((targetIconSize.value * 0.85f).coerceIn(13f, 22f).dp)
            )
            Text(
                text = pillLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = tint,
                maxLines = 1
            )
        }
    } else {
        Box(
            modifier = modifier
                .testTag(testTag)
                .minimumInteractiveComponentSize()
                .size(targetButtonSize)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .then(glowModifier)
                .clip(shape)
                .background(bgColor)
                .then(
                    if (borderWidth > 0.dp && borderColor.alpha > 0.01f) {
                        Modifier.border(borderWidth, borderColor, shape)
                    } else Modifier
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = accentColor),
                    onClick = { latestClick() }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = tint,
                modifier = Modifier.size(targetIconSize)
            )
        }
    }
}

fun actionIconFor(id: VideoPlayerActionId, overlayState: PlayerOverlayStateSnapshot): ImageVector = when (id) {
    VideoPlayerActionId.EXIT_PLAYER -> Icons.Rounded.KeyboardArrowDown
    VideoPlayerActionId.PREVIOUS -> Icons.Rounded.SkipPrevious
    VideoPlayerActionId.SEEK_BACKWARD -> Icons.Rounded.Replay10
    VideoPlayerActionId.PLAY_PAUSE -> if (overlayState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow
    VideoPlayerActionId.SEEK_FORWARD -> Icons.Rounded.Forward10
    VideoPlayerActionId.NEXT -> Icons.Rounded.SkipNext
    VideoPlayerActionId.SPEED -> Icons.Rounded.Speed
    VideoPlayerActionId.ASPECT_RATIO -> Icons.Rounded.AspectRatio
    VideoPlayerActionId.ROTATE_ORIENTATION -> Icons.Rounded.ScreenRotation
    VideoPlayerActionId.FULLSCREEN -> if (overlayState.isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen
    VideoPlayerActionId.LOCK -> if (overlayState.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen
    VideoPlayerActionId.PIP -> Icons.Rounded.PictureInPictureAlt
    VideoPlayerActionId.AUDIO_TRACK -> Icons.Rounded.Audiotrack
    VideoPlayerActionId.SUBTITLES -> Icons.Rounded.ClosedCaption
    VideoPlayerActionId.QUEUE -> Icons.AutoMirrored.Rounded.QueueMusic
    VideoPlayerActionId.AUDIO_MODE -> Icons.Rounded.Headphones
    VideoPlayerActionId.REPEAT_MODE ->
        if (overlayState.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat
    VideoPlayerActionId.SHUFFLE -> Icons.Rounded.Shuffle
}
