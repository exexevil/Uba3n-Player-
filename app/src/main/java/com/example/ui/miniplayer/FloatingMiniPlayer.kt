package com.example.ui.miniplayer

import android.content.ContentUris
import android.net.Uri
import android.os.Build
import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import coil.request.videoFramePercent
import com.example.R
import com.example.ambient.AmbientColorEngine
import com.example.ambient.ambientCardGlow
import com.example.ambient.rememberMediaAmbientPalette
import com.example.ambient.rememberResolvedAmbientColors
import com.example.domain.model.AmbientLightingConfig
import com.example.domain.model.GestureAction
import com.example.domain.model.GestureId
import com.example.domain.model.GesturePreferencesConfig
import com.example.domain.model.GestureRuleConfig
import com.example.domain.model.MediaItemModel
import com.example.domain.model.MediaType
import com.example.domain.model.MiniPlayerConfig
import com.example.domain.model.MiniPlayerGeometry
import com.example.domain.model.MiniPlayerProgressStyle
import com.example.domain.model.formatDurationMs
import com.example.gestures.effectiveSwipeDistancePx
import com.example.ui.theme.LocalGlassTokens
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

@OptIn(UnstableApi::class)
@Composable
fun FloatingMiniPlayer(
    item: MediaItemModel,
    player: Player?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    config: MiniPlayerConfig,
    ambientConfig: AmbientLightingConfig,
    ambientEngine: AmbientColorEngine,
    gesturesConfig: GesturePreferencesConfig,
    availableWidthDp: Float,
    availableHeightDp: Float,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    topSafeDp: Float = 8f,
    bottomSafeDp: Float = 8f,
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
    onFloatOverApps: (() -> Unit)? = null,
    onSeekByMs: ((Long) -> Unit)? = null,
    onToggleMute: (() -> Unit)? = null,
    onOpenQuickSettings: (() -> Unit)? = null,
    onBoundsCommit: ((widthDp: Float, heightDp: Float, posXDp: Float, posYDp: Float, commitCustomSize: Boolean) -> Unit)? = null
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val extracted = rememberMediaAmbientPalette(item, ambientEngine, tokens.config)
    val (dynamicPrimary, dynamicSecondary) = rememberResolvedAmbientColors(extracted, ambientConfig, tokens.config)

    val glowPrimary = if (config.useDynamicAmbientGlow) dynamicPrimary else Color(config.ambientGlowPrimaryArgb)
    val glowSecondary = if (config.useDynamicAmbientGlow) dynamicSecondary else Color(config.ambientGlowSecondaryArgb)

    val progress by animateFloatAsState(
        targetValue = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
        label = "miniProgress"
    )

    // --- Bounds State ---
    var isActivelyModifyingBounds by remember { mutableStateOf(false) }
    var widthDp by remember { mutableFloatStateOf(264f) }
    var heightDp by remember { mutableFloatStateOf(152f) }
    var posXDp by remember { mutableFloatStateOf(12f) }
    var posYDp by remember { mutableFloatStateOf(200f) }

    LaunchedEffect(
        config.sizePreset,
        config.customWidthDp,
        config.customHeightDp,
        config.minWidthDp,
        config.maxWidthDp,
        config.minHeightDp,
        config.maxHeightDp,
        config.aspectRatioLocked,
        config.alignmentPreset,
        config.edgeMarginDp,
        config.edgeSnapEnabled,
        config.rememberLastPosition,
        config.savedPosXDp,
        config.savedPosYDp,
        availableWidthDp,
        availableHeightDp,
        topSafeDp,
        bottomSafeDp
    ) {
        if (!isActivelyModifyingBounds && availableWidthDp > 0f && availableHeightDp > 0f) {
            val videoRatio = if (item.width > 0 && item.height > 0) item.width.toFloat() / item.height.toFloat() else null
            val (w, h, x, y) = MiniPlayerGeometry.resolveInitialBounds(
                config = config,
                containerWidthDp = availableWidthDp,
                containerHeightDp = availableHeightDp,
                topSafeDp = topSafeDp,
                bottomSafeDp = bottomSafeDp,
                videoAspectRatio = videoRatio
            )
            widthDp = w
            heightDp = h
            posXDp = x
            posYDp = y
        }
    }

    // --- Auto-Hide Controls (default strictly 1300ms) ---
    var controlsVisible by remember { mutableStateOf(true) }
    var interactionNonce by remember { mutableIntStateOf(0) }

    fun registerInteraction(reveal: Boolean = true) {
        if (reveal) controlsVisible = true
        interactionNonce++
    }

    val autoHideDelayMs = config.resolvedAutoHideDelayMs()
    LaunchedEffect(config.autoHideControlsEnabled, autoHideDelayMs, interactionNonce, controlsVisible) {
        if (config.autoHideControlsEnabled && controlsVisible) {
            delay(autoHideDelayMs)
            controlsVisible = false
        } else if (!config.autoHideControlsEnabled) {
            controlsVisible = true
        }
    }

    val corner = config.cornerRadiusDp.coerceIn(8f, 34f).dp
    val shape = RoundedCornerShape(corner)
    val ambientOn = ambientConfig.enabled && config.ambientLighting
    val borderColor = if (config.useAmbientBorder && ambientOn) {
        glowPrimary.copy(alpha = 0.72f)
    } else {
        Color(config.borderColorArgb).copy(alpha = 0.55f)
    }

    val latestConfig by rememberUpdatedState(config)
    val latestGestures by rememberUpdatedState(gesturesConfig)
    val latestBoundsCommit by rememberUpdatedState(onBoundsCommit)
    val latestAvailableW by rememberUpdatedState(availableWidthDp)
    val latestAvailableH by rememberUpdatedState(availableHeightDp)
    val latestTopSafe by rememberUpdatedState(topSafeDp)
    val latestBottomSafe by rememberUpdatedState(bottomSafeDp)

    fun performGestureAction(action: GestureAction, rule: GestureRuleConfig) {
        if (action == GestureAction.NONE) return
        if (rule.hapticFeedback) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        when (action) {
            GestureAction.TOGGLE_CONTROLS -> {
                controlsVisible = !controlsVisible
                if (controlsVisible) interactionNonce++
            }
            GestureAction.PLAY_PAUSE -> {
                registerInteraction()
                onTogglePlayPause()
            }
            GestureAction.EXPAND_MAIN_PLAYER, GestureAction.EXPAND_FULLSCREEN -> onExpand()
            GestureAction.CLOSE_MINI_PLAYER, GestureAction.MINIMIZE_TO_MINI_PLAYER -> onClose()
            GestureAction.NEXT_TRACK -> {
                registerInteraction()
                onNext?.invoke()
            }
            GestureAction.PREVIOUS_TRACK -> {
                registerInteraction()
                onPrevious?.invoke()
            }
            GestureAction.SEEK_FORWARD -> {
                registerInteraction()
                onSeekByMs?.invoke((rule.seekDurationSec * 1000L).coerceAtLeast(1000L))
            }
            GestureAction.SEEK_BACKWARD -> {
                registerInteraction()
                onSeekByMs?.invoke(-(rule.seekDurationSec * 1000L).coerceAtLeast(1000L))
            }
            GestureAction.TOGGLE_MUTE -> {
                registerInteraction()
                onToggleMute?.invoke()
            }
            GestureAction.OPEN_QUICK_SETTINGS -> {
                registerInteraction()
                onOpenQuickSettings?.invoke()
            }
            GestureAction.FLOAT_OVER_APPS -> onFloatOverApps?.invoke()
            else -> Unit
        }
    }

    val animDuration = config.controlsAnimationDurationMs.coerceIn(80, 600)
    val enterAnim: EnterTransition = if (config.controlsFadeInEnabled) fadeIn(tween(animDuration)) else EnterTransition.None
    val exitAnim: ExitTransition = if (config.controlsFadeOutEnabled) fadeOut(tween(animDuration)) else ExitTransition.None

    val handleHitSize = config.resizeHandleSizeDp.coerceIn(18f, 40f).dp
    val handleVisualSize = (config.resizeHandleSizeDp * 0.48f).coerceIn(10f, 20f).dp

    Box(
        modifier = modifier
            .offset {
                with(density) {
                    IntOffset(posXDp.dp.roundToPx(), posYDp.dp.roundToPx())
                }
            }
            .size(width = widthDp.dp, height = heightDp.dp)
            .testTag("floating_mini_player")
            .ambientCardGlow(
                primaryColor = glowPrimary,
                secondaryColor = glowSecondary,
                enabled = ambientOn,
                intensity = (ambientConfig.intensity * config.ambientGlowIntensity).coerceIn(0f, 1.4f),
                cornerRadius = corner
            )
            .shadow((18f * config.shadowIntensity.coerceIn(0.1f, 1f)).dp, shape, clip = false)
            .clip(shape)
            .background(Color.Black.copy(alpha = (1f - config.backgroundTransparency * 0.35f).coerceIn(0.65f, 0.96f)))
            // Two-finger pinch-to-resize detector
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        val pinchRule = latestGestures.ruleFor(GestureId.MINI_VIDEO_PINCH_RESIZE)
                        if (pressed.size >= 2 && latestGestures.masterEnabled && pinchRule.enabled) {
                            val p1 = pressed[0].position
                            val p2 = pressed[1].position
                            val dist = hypot(p1.x - p2.x, p1.y - p2.y)
                            val prev1 = pressed[0].previousPosition
                            val prev2 = pressed[1].previousPosition
                            val prevDist = hypot(prev1.x - prev2.x, prev1.y - prev2.y)
                            if (prevDist > 12f && dist > 12f && abs(dist - prevDist) > 1.5f) {
                                isActivelyModifyingBounds = true
                                val scale = (dist / prevDist).coerceIn(0.88f, 1.12f)
                                val cfg = latestConfig
                                val videoRatio = if (item.width > 0 && item.height > 0) item.width.toFloat() / item.height.toFloat() else null
                                val (nw, nh) = MiniPlayerGeometry.clampSize(
                                    desiredWidthDp = widthDp * scale,
                                    desiredHeightDp = heightDp * scale,
                                    config = cfg.copy(aspectRatioLocked = true),
                                    maxAvailableWidthDp = latestAvailableW,
                                    maxAvailableHeightDp = (latestAvailableH - latestTopSafe - latestBottomSafe).coerceAtLeast(cfg.minHeightDp),
                                    videoAspectRatio = videoRatio
                                )
                                val (nx, ny) = MiniPlayerGeometry.clampPosition(
                                    xDp = posXDp,
                                    yDp = posYDp,
                                    widthDp = nw,
                                    heightDp = nh,
                                    config = cfg,
                                    containerWidthDp = latestAvailableW,
                                    containerHeightDp = latestAvailableH,
                                    topSafeDp = latestTopSafe,
                                    bottomSafeDp = latestBottomSafe,
                                    snapToEdge = false
                                )
                                widthDp = nw
                                heightDp = nh
                                posXDp = nx
                                posYDp = ny
                                pressed.forEach { if (it.positionChanged()) it.consume() }
                            }
                        } else if (isActivelyModifyingBounds && pressed.isEmpty()) {
                            isActivelyModifyingBounds = false
                            latestBoundsCommit?.invoke(widthDp, heightDp, posXDp, posYDp, true)
                            registerInteraction()
                        }
                    }
                }
            }
            // Single tap, double tap, long press
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        val tapRule = latestGestures.ruleFor(GestureId.MINI_VIDEO_SINGLE_TAP)
                        if (latestConfig.autoHideControlsEnabled && !controlsVisible) {
                            registerInteraction(reveal = true)
                        } else if (latestGestures.masterEnabled && tapRule.enabled) {
                            performGestureAction(tapRule.action, tapRule)
                        } else {
                            registerInteraction(reveal = true)
                        }
                    },
                    onDoubleTap = {
                        val dblRule = latestGestures.ruleFor(GestureId.MINI_VIDEO_DOUBLE_TAP)
                        if (latestGestures.masterEnabled && dblRule.enabled) {
                            performGestureAction(dblRule.action, dblRule)
                        } else {
                            onExpand()
                        }
                    },
                    onLongPress = {
                        val lpRule = latestGestures.ruleFor(GestureId.MINI_VIDEO_LONG_PRESS)
                        if (latestGestures.masterEnabled && lpRule.enabled) {
                            performGestureAction(lpRule.action, lpRule)
                        } else {
                            registerInteraction(reveal = true)
                            onOpenQuickSettings?.invoke()
                        }
                    }
                )
            }
            // Drag move + directional swipe detection
            .pointerInput(Unit) {
                var cumulativeDxPx = 0f
                var cumulativeDyPx = 0f
                detectDragGestures(
                    onDragStart = {
                        cumulativeDxPx = 0f
                        cumulativeDyPx = 0f
                        val moveRule = latestGestures.ruleFor(GestureId.MINI_VIDEO_DRAG_MOVE)
                        if (latestConfig.freePositionEnabled && (!latestGestures.masterEnabled || moveRule.enabled)) {
                            isActivelyModifyingBounds = true
                        }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        cumulativeDxPx += dragAmount.x
                        cumulativeDyPx += dragAmount.y
                        val cfg = latestConfig
                        val moveRule = latestGestures.ruleFor(GestureId.MINI_VIDEO_DRAG_MOVE)
                        if (cfg.freePositionEnabled && (!latestGestures.masterEnabled || moveRule.enabled)) {
                            val sens = moveRule.sensitivity.coerceIn(0.4f, 2.0f)
                            val dxDp = (dragAmount.x / density.density) * sens
                            val dyDp = (dragAmount.y / density.density) * sens
                            val (nx, ny) = MiniPlayerGeometry.clampPosition(
                                xDp = posXDp + dxDp,
                                yDp = posYDp + dyDp,
                                widthDp = widthDp,
                                heightDp = heightDp,
                                config = cfg,
                                containerWidthDp = latestAvailableW,
                                containerHeightDp = latestAvailableH,
                                topSafeDp = latestTopSafe,
                                bottomSafeDp = latestBottomSafe,
                                snapToEdge = false
                            )
                            posXDp = nx
                            posYDp = ny
                        }
                    },
                    onDragEnd = {
                        val cfg = latestConfig
                        val gestures = latestGestures
                        val moveEnabled = cfg.freePositionEnabled && (!gestures.masterEnabled || gestures.ruleFor(GestureId.MINI_VIDEO_DRAG_MOVE).enabled)
                        if (moveEnabled) {
                            val (snappedX, snappedY) = MiniPlayerGeometry.clampPosition(
                                xDp = posXDp,
                                yDp = posYDp,
                                widthDp = widthDp,
                                heightDp = heightDp,
                                config = cfg,
                                containerWidthDp = latestAvailableW,
                                containerHeightDp = latestAvailableH,
                                topSafeDp = latestTopSafe,
                                bottomSafeDp = latestBottomSafe,
                                snapToEdge = cfg.edgeSnapEnabled
                            )
                            posXDp = snappedX
                            posYDp = snappedY
                            isActivelyModifyingBounds = false
                            latestBoundsCommit?.invoke(widthDp, heightDp, posXDp, posYDp, false)
                            registerInteraction(reveal = false)
                        } else if (gestures.masterEnabled) {
                            // Evaluate directional swipes when free drag is turned off
                            val absX = abs(cumulativeDxPx)
                            val absY = abs(cumulativeDyPx)
                            if (absX > absY) {
                                val rule = gestures.ruleFor(
                                    if (cumulativeDxPx < 0) GestureId.MINI_VIDEO_SWIPE_LEFT else GestureId.MINI_VIDEO_SWIPE_RIGHT
                                )
                                if (rule.enabled && absX >= rule.effectiveSwipeDistancePx(density.density)) {
                                    performGestureAction(rule.action, rule)
                                }
                            } else {
                                val rule = gestures.ruleFor(
                                    if (cumulativeDyPx < 0) GestureId.MINI_VIDEO_SWIPE_UP else GestureId.MINI_VIDEO_SWIPE_DOWN
                                )
                                if (rule.enabled && absY >= rule.effectiveSwipeDistancePx(density.density)) {
                                    performGestureAction(rule.action, rule)
                                }
                            }
                        }
                        isActivelyModifyingBounds = false
                    },
                    onDragCancel = {
                        isActivelyModifyingBounds = false
                    }
                )
            }
    ) {
        // --- Layer 1: Live Video Surface or Thumbnail Preview ---
        if (player != null && item.type == MediaType.VIDEO) {
            MiniPlayerLiveVideoSurface(
                player = player,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            MiniPlayerThumbnailFallback(
                item = item,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Subtle glass sheen border
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(
                    width = config.borderThicknessDp.coerceIn(0.5f, 3f).dp,
                    color = borderColor,
                    shape = shape
                )
        )

        // --- Layer 2: Auto-Hiding Controls Overlay (fades cleanly after 1300ms) ---
        AnimatedVisibility(
            visible = controlsVisible,
            enter = enterAnim,
            exit = exitAnim,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.56f),
                                Color.Black.copy(alpha = 0.14f),
                                Color.Black.copy(alpha = 0.68f)
                            )
                        )
                    )
            ) {
                // Top Row: Title + Float-Over-Apps + Expand + Close
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (onFloatOverApps != null) {
                        MiniOverlayIconButton(
                            icon = Icons.Rounded.PictureInPictureAlt,
                            contentDescription = "Float over other apps",
                            tint = glowPrimary,
                            onClick = {
                                registerInteraction()
                                onFloatOverApps()
                            },
                            testTag = "miniplayer_overlay_button"
                        )
                    }
                    if (config.showExpand) {
                        MiniOverlayIconButton(
                            icon = Icons.Rounded.OpenInFull,
                            contentDescription = "Expand player",
                            tint = Color.White,
                            onClick = onExpand,
                            testTag = "miniplayer_expand"
                        )
                    }
                    if (config.showClose) {
                        MiniOverlayIconButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Close mini-player",
                            tint = Color.White.copy(alpha = 0.9f),
                            onClick = onClose,
                            testTag = "miniplayer_close"
                        )
                    }
                }

                // Center Playback Controls
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (config.showNextPrev && onPrevious != null) {
                        MiniOverlayIconButton(
                            icon = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            tint = Color.White,
                            size = 34.dp,
                            containerAlpha = 0.45f,
                            onClick = {
                                registerInteraction()
                                onPrevious()
                            },
                            testTag = "miniplayer_prev"
                        )
                    }
                    if (config.showPlayPause) {
                        MiniOverlayIconButton(
                            icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            size = 42.dp,
                            iconSize = 24.dp,
                            containerAlpha = 0.58f,
                            accentBorder = if (ambientOn) glowPrimary else null,
                            onClick = {
                                registerInteraction()
                                onTogglePlayPause()
                            },
                            testTag = "miniplayer_play_pause"
                        )
                    }
                    if (config.showNextPrev && onNext != null) {
                        MiniOverlayIconButton(
                            icon = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = Color.White,
                            size = 34.dp,
                            containerAlpha = 0.45f,
                            onClick = {
                                registerInteraction()
                                onNext()
                            },
                            testTag = "miniplayer_next"
                        )
                    }
                }

                // Bottom timestamp chip (when width is sufficient)
                if (widthDp >= 195f && durationMs > 0L) {
                    Text(
                        text = "${formatDurationMs(positionMs)} / ${formatDurationMs(durationMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 10.dp, bottom = 8.dp)
                    )
                }
            }
        }

        // --- Layer 3: Persistent Minimal Progress Bar (remains visible when controls auto-hide!) ---
        if (config.showProgressIndicator) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                when (config.progressStyle) {
                    MiniPlayerProgressStyle.GLOW_LINE -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(Color.White.copy(alpha = 0.16f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(progress)
                                    .background(Brush.horizontalGradient(listOf(glowPrimary, glowSecondary)))
                            )
                        }
                    }
                    MiniPlayerProgressStyle.SOLID_BAR -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(Color.White.copy(alpha = 0.16f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(progress)
                                    .background(glowPrimary)
                            )
                        }
                    }
                    MiniPlayerProgressStyle.PILL_TRACK -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .height(3.5.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.18f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(progress)
                                    .clip(CircleShape)
                                    .background(glowPrimary)
                            )
                        }
                    }
                    MiniPlayerProgressStyle.HIDDEN -> Unit
                }
            }
        }

        // --- Layer 4: 4 Corner Resize Handles (active even while hidden, visuals fade with controls) ---
        val resizeRule = gesturesConfig.ruleFor(GestureId.MINI_VIDEO_DRAG_RESIZE)
        if (!gesturesConfig.masterEnabled || resizeRule.enabled) {
            val handleCorners = listOf(
                Alignment.TopStart to (-1 to -1),
                Alignment.TopEnd to (1 to -1),
                Alignment.BottomStart to (-1 to 1),
                Alignment.BottomEnd to (1 to 1)
            )
            handleCorners.forEach { (cornerAlign, signs) ->
                val (signX, signY) = signs
                Box(
                    modifier = Modifier
                        .align(cornerAlign)
                        .size(handleHitSize)
                        .testTag("miniplayer_resize_handle_${cornerAlign}")
                        .pointerInput(cornerAlign) {
                            detectDragGestures(
                                onDragStart = {
                                    isActivelyModifyingBounds = true
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val cfg = latestConfig
                                    val sens = resizeRule.sensitivity.coerceIn(0.4f, 2.0f)
                                    val dxDp = (dragAmount.x / density.density) * sens
                                    val dyDp = (dragAmount.y / density.density) * sens
                                    val rawNewW = widthDp + dxDp * signX
                                    val rawNewH = heightDp + dyDp * signY
                                    val maxH = (latestAvailableH - latestTopSafe - latestBottomSafe).coerceAtLeast(cfg.minHeightDp)
                                    val videoRatio = if (item.width > 0 && item.height > 0) item.width.toFloat() / item.height.toFloat() else null
                                    val (clampedW, clampedH) = MiniPlayerGeometry.clampSize(
                                        desiredWidthDp = rawNewW,
                                        desiredHeightDp = rawNewH,
                                        config = cfg,
                                        maxAvailableWidthDp = latestAvailableW,
                                        maxAvailableHeightDp = maxH,
                                        videoAspectRatio = videoRatio
                                    )
                                    val actualDw = clampedW - widthDp
                                    val actualDh = clampedH - heightDp
                                    val nextX = if (signX < 0) posXDp - actualDw else posXDp
                                    val nextY = if (signY < 0) posYDp - actualDh else posYDp
                                    val (finalX, finalY) = MiniPlayerGeometry.clampPosition(
                                        xDp = nextX,
                                        yDp = nextY,
                                        widthDp = clampedW,
                                        heightDp = clampedH,
                                        config = cfg,
                                        containerWidthDp = latestAvailableW,
                                        containerHeightDp = latestAvailableH,
                                        topSafeDp = latestTopSafe,
                                        bottomSafeDp = latestBottomSafe,
                                        snapToEdge = false
                                    )
                                    widthDp = clampedW
                                    heightDp = clampedH
                                    posXDp = finalX
                                    posYDp = finalY
                                },
                                onDragEnd = {
                                    isActivelyModifyingBounds = false
                                    latestBoundsCommit?.invoke(widthDp, heightDp, posXDp, posYDp, true)
                                    registerInteraction()
                                },
                                onDragCancel = {
                                    isActivelyModifyingBounds = false
                                }
                            )
                        },
                    contentAlignment = cornerAlign
                ) {
                    AnimatedVisibility(
                        visible = controlsVisible,
                        enter = enterAnim,
                        exit = exitAnim
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(4.dp)
                                .size(handleVisualSize)
                                .clip(CircleShape)
                                .background(glowPrimary.copy(alpha = 0.85f))
                                .border(1.2.dp, Color.White, CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun MiniPlayerLiveVideoSurface(
    player: Player,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val playerView = remember(context) {
        (LayoutInflater.from(context).inflate(R.layout.lumina_overlay_player_view, null) as PlayerView).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            useController = false
        }
    }

    DisposableEffect(playerView, player) {
        playerView.player = player
        onDispose {
            if (playerView.player === player) {
                playerView.player = null
            }
        }
    }

    AndroidView(
        factory = { playerView },
        update = { view ->
            if (view.player !== player) {
                view.player = player
            }
        },
        modifier = modifier
    )
}

@Composable
private fun MiniPlayerThumbnailFallback(
    item: MediaItemModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val data = remember(item.contentUri, item.albumId) {
        if (item.type == MediaType.AUDIO && item.albumId > 0L) {
            ContentUris.withAppendedId(
                Uri.parse("content://media/external/audio/albumart"),
                item.albumId
            )
        } else {
            Uri.parse(item.contentUri)
        }
    }
    SubcomposeAsyncImage(
        model = ImageRequest.Builder(context)
            .data(data)
            .apply {
                if (item.type == MediaType.VIDEO) videoFramePercent(0.18)
            }
            .size(360, 220)
            .crossfade(true)
            .build(),
        contentDescription = item.title,
        contentScale = ContentScale.Crop,
        modifier = modifier,
        error = {
            Image(
                painter = painterResource(id = R.drawable.img_audio_vinyl_art_1797258694808),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    )
}

@Composable
private fun MiniOverlayIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String,
    size: Dp = 30.dp,
    iconSize: Dp = 17.dp,
    containerAlpha: Float = 0.42f,
    accentBorder: Color? = null
) {
    Box(
        modifier = Modifier
            .testTag(testTag)
            .size(size)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = containerAlpha))
            .then(
                if (accentBorder != null) {
                    Modifier.border(1.dp, accentBorder.copy(alpha = 0.85f), CircleShape)
                } else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}
