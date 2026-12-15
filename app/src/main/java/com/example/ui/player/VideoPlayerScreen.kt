package com.example.ui.player

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Rect
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import coil.request.videoFramePercent
import com.example.R
import com.example.ambient.AmbientColorEngine
import com.example.ambient.AmbientLightingBackdrop
import com.example.ambient.ambientCardGlow
import com.example.ambient.rememberMediaAmbientPalette
import com.example.ambient.rememberResolvedAmbientColors
import com.example.domain.model.AmbientLightingConfig
import com.example.domain.model.AmbientPosition
import com.example.domain.model.GestureAction
import com.example.domain.model.GestureId
import com.example.domain.model.GesturePreferencesConfig
import com.example.domain.model.GestureRuleConfig
import com.example.domain.model.MediaItemModel
import com.example.domain.model.PlaybackActionId
import com.example.domain.model.PlayerOrientationMode
import com.example.domain.model.SubtitleStyleConfig
import com.example.domain.model.VideoAspectRatioMode
import com.example.domain.model.formatDurationMs
import com.example.gestures.DetectedGestureKind
import com.example.gestures.detectMultiAxisAndPinchGestures
import com.example.gestures.effectiveSwipeDistancePx
import com.example.gestures.matches
import com.example.playback.PipController
import com.example.subtitles.SubtitleCueParser
import com.example.ui.LuminaViewModel
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassPlaybackActionBar
import com.example.ui.components.GlassPillButton
import com.example.ui.components.GlassSurface
import com.example.ui.theme.LocalGlassTokens
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    viewModel: LuminaViewModel,
    isInPipMode: Boolean,
    onEnterPip: () -> Unit,
    onVideoBoundsChanged: (Rect) -> Unit,
    onOpenQueue: () -> Unit,
    onOpenSubtitles: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenActionBarSettings: (() -> Unit)? = null
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val activity = context as? Activity
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current

    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val subtitleState by viewModel.subtitleState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val item = playbackState.currentItem ?: return

    var controlsVisible by remember { mutableStateOf(true) }
    var interactionNonce by remember { mutableIntStateOf(0) }
    var speedMenuOpen by remember { mutableStateOf(false) }
    var audioTrackDialogOpen by remember { mutableStateOf(false) }
    var gestureHudText by remember { mutableStateOf<String?>(null) }
    var draggingProgress by remember { mutableStateOf(false) }
    var sliderVal by remember { mutableFloatStateOf(0f) }
    var dragTransitionOffsetY by remember { mutableFloatStateOf(0f) }
    var pinchZoomScale by remember(item.mediaKey) { mutableFloatStateOf(1f) }
    var volumeAccum by remember { mutableFloatStateOf(0f) }

    val extracted = rememberMediaAmbientPalette(item, viewModel.ambientEngine, tokens.config)
    val (glowPrimary, glowSecondary) = rememberResolvedAmbientColors(extracted, settings.ambient, tokens.config)

    val isLandscape = playbackState.orientationMode == PlayerOrientationMode.LANDSCAPE
    val isFullViewport = playbackState.isFullscreen || isLandscape

    // Back button exits Landscape -> Portrait, Fullscreen -> Standard Portrait,
    // enters PiP ONLY if actively playing & PiP+AutoPiP enabled, otherwise exits cleanly to Library.
    BackHandler(enabled = !isInPipMode) {
        when {
            playbackState.orientationMode == PlayerOrientationMode.LANDSCAPE -> {
                viewModel.playback.setOrientationMode(PlayerOrientationMode.PORTRAIT)
            }
            playbackState.isFullscreen -> {
                viewModel.playback.setFullscreen(false)
            }
            PipController.shouldEnterPipOnBack(playbackState, settings.playerPrefs) &&
                PipController.supportsPip(context) -> {
                onEnterPip()
            }
            else -> {
                viewModel.playback.exitVideoPlayer()
            }
        }
    }

    // Explicit Portrait/Landscape controller (Portrait always default; Landscape ONLY on user toggle)
    DisposableEffect(playbackState.isFullscreen, playbackState.orientationMode, isInPipMode) {
        val window = activity?.window
        if (window != null && !isInPipMode) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            activity.requestedOrientation = when (playbackState.orientationMode) {
                PlayerOrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                PlayerOrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            }
            if (playbackState.isFullscreen || playbackState.orientationMode == PlayerOrientationMode.LANDSCAPE) {
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            val w = activity?.window
            if (w != null && !isInPipMode) {
                WindowCompat.getInsetsController(w, w.decorView).show(WindowInsetsCompat.Type.systemBars())
            }
            if (!isInPipMode) {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    LaunchedEffect(controlsVisible, interactionNonce, playbackState.isPlaying) {
        if (controlsVisible && playbackState.isPlaying && !draggingProgress) {
            delay(3600L)
            controlsVisible = false
        }
    }

    LaunchedEffect(gestureHudText) {
        if (gestureHudText != null) {
            delay(1100L)
            gestureHudText = null
        }
    }

    val duration = playbackState.durationMs.coerceAtLeast(1L)
    val progressFraction = if (draggingProgress) sliderVal else {
        (playbackState.currentPositionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    }

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var brightnessLevel by remember {
        mutableFloatStateOf(
            activity?.window?.attributes?.screenBrightness?.takeIf { it in 0f..1f } ?: 0.55f
        )
    }

    val activeCueText = remember(
        subtitleState.activeCues,
        playbackState.currentPositionMs,
        settings.subtitleStyle.delayMs
    ) {
        SubtitleCueParser.findActiveCueText(
            cues = subtitleState.activeCues,
            positionMs = playbackState.currentPositionMs,
            delayMs = settings.subtitleStyle.delayMs
        )
    }

    val ambientVideoEnabled = settings.ambient.enabled &&
        if (isFullViewport) settings.ambient.fullscreenLighting else settings.ambient.videoSpecificLighting

    val videoWidth = playbackState.videoWidth.takeIf { it > 0 } ?: item.width
    val videoHeight = playbackState.videoHeight.takeIf { it > 0 } ?: item.height
    val naturalAspectRatio = if (videoWidth > 0 && videoHeight > 0) {
        (videoWidth.toFloat() / videoHeight.toFloat()).coerceIn(0.42f, 2.5f)
    } else {
        16f / 9f
    }

    val player = viewModel.playback.playerOrNull
    val resizeMode = when (playbackState.aspectRatio) {
        VideoAspectRatioMode.FIT,
        VideoAspectRatioMode.SIXTEEN_NINE,
        VideoAspectRatioMode.FOUR_THREE -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        VideoAspectRatioMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        VideoAspectRatioMode.STRETCH -> AspectRatioFrameLayout.RESIZE_MODE_FILL
    }
    val keepScreenOn = settings.playerPrefs.keepScreenOn

    // Single persistent PlayerView instance moved cleanly between Portrait, Fullscreen & Landscape containers
    val persistentPlayerSurface = remember {
        movableContentOf<Player?, Int, Boolean, Float> { boundPlayer, targetResizeMode, targetKeepOn, zoomScale ->
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { pv ->
                    if (pv.player !== boundPlayer) {
                        pv.player = boundPlayer
                    }
                    if (pv.resizeMode != targetResizeMode) {
                        pv.resizeMode = targetResizeMode
                    }
                    if (pv.keepScreenOn != targetKeepOn) {
                        pv.keepScreenOn = targetKeepOn
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = zoomScale
                        scaleY = zoomScale
                    }
            )
        }
    }

    val animatedDragOffset by animateFloatAsState(
        targetValue = dragTransitionOffsetY,
        animationSpec = spring(stiffness = 550f),
        label = "swipeOffset"
    )
    val fullscreenCorner by animateDpAsState(
        targetValue = if (isFullViewport && ambientVideoEnabled) 18.dp else 0.dp,
        label = "fullscreenCorner"
    )

    val adjustBrightness: (Float, Boolean) -> Unit = { delta, showHud ->
        brightnessLevel = (brightnessLevel + delta).coerceIn(0.05f, 1f)
        activity?.window?.let { w ->
            val lp = w.attributes
            lp.screenBrightness = brightnessLevel
            w.attributes = lp
        }
        if (showHud) {
            gestureHudText = "Brightness ${(brightnessLevel * 100).toInt()}%"
        }
    }

    val adjustVolume: (Float, Boolean) -> Unit = { delta, showHud ->
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        volumeAccum += delta * maxVol
        val step = volumeAccum.toInt()
        if (step != 0) {
            volumeAccum -= step
            val next = (curVol + step).coerceIn(0, maxVol)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0)
            if (showHud) {
                gestureHudText = "Volume ${(next * 100) / maxVol}%"
            }
        }
    }

    fun executeVideoGestureAction(action: GestureAction, rule: GestureRuleConfig, directionSign: Float = 1f) {
        if (action == GestureAction.NONE) return
        if (rule.hapticFeedback) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        when (action) {
            GestureAction.TOGGLE_CONTROLS -> {
                controlsVisible = !controlsVisible
                interactionNonce++
            }
            GestureAction.PLAY_PAUSE -> {
                viewModel.playback.togglePlayPause()
                interactionNonce++
                if (rule.visualFeedback) gestureHudText = if (playbackState.isPlaying) "Paused" else "Playing"
            }
            GestureAction.SEEK_FORWARD -> {
                val sec = rule.seekSeconds.coerceAtLeast(1)
                viewModel.playback.seekBy(sec * 1000L)
                if (rule.visualFeedback) gestureHudText = "+${sec}s"
            }
            GestureAction.SEEK_BACKWARD -> {
                val sec = rule.seekSeconds.coerceAtLeast(1)
                viewModel.playback.seekBy(-sec * 1000L)
                if (rule.visualFeedback) gestureHudText = "-${sec}s"
            }
            GestureAction.NEXT_TRACK -> {
                viewModel.playback.nextTrack()
                if (rule.visualFeedback) gestureHudText = "Next Video"
            }
            GestureAction.PREVIOUS_TRACK -> {
                viewModel.playback.previousTrack()
                if (rule.visualFeedback) gestureHudText = "Previous Video"
            }
            GestureAction.ENTER_FULLSCREEN -> viewModel.playback.setFullscreen(true)
            GestureAction.EXIT_FULLSCREEN -> viewModel.playback.setFullscreen(false)
            GestureAction.TOGGLE_FULLSCREEN -> viewModel.playback.setFullscreen(!playbackState.isFullscreen)
            GestureAction.MINIMIZE_TO_MINI_PLAYER -> {
                if (settings.playerPrefs.pipEnabled && PipController.supportsPip(context)) {
                    onEnterPip()
                } else {
                    viewModel.playback.exitVideoPlayer()
                }
            }
            GestureAction.TOGGLE_ORIENTATION -> {
                viewModel.playback.toggleOrientationMode()
                if (settings.playerPrefs.rememberOrientationPreference) {
                    val next = if (playbackState.orientationMode == PlayerOrientationMode.PORTRAIT) {
                        PlayerOrientationMode.LANDSCAPE
                    } else {
                        PlayerOrientationMode.PORTRAIT
                    }
                    viewModel.updatePlayerPrefs(settings.playerPrefs.copy(preferredOrientation = next))
                }
            }
            GestureAction.TOGGLE_LOCK -> viewModel.playback.toggleControlsLocked()
            GestureAction.TOGGLE_MUTE -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE, 0)
                }
                if (rule.visualFeedback) gestureHudText = "Mute Toggled"
            }
            GestureAction.CYCLE_ASPECT_RATIO -> {
                pinchZoomScale = 1f
                viewModel.playback.cycleAspectRatio()
                if (rule.visualFeedback) gestureHudText = "Aspect Updated"
            }
            GestureAction.SCRUB_SEEK -> {
                val delta = (directionSign * rule.seekSeconds * 1000L).toLong()
                viewModel.playback.seekBy(delta)
            }
            else -> Unit
        }
    }

    if (isInPipMode) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black)
                .testTag("video_pip_surface")
        ) {
            persistentPlayerSurface(player, AspectRatioFrameLayout.RESIZE_MODE_FIT, keepScreenOn, 1f)
            activeCueText?.let { cue ->
                SubtitleOverlayText(
                    text = cue,
                    style = settings.subtitleStyle,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        return
    }

    AmbientLightingBackdrop(
        primaryColor = glowPrimary,
        secondaryColor = glowSecondary,
        config = settings.ambient.copy(enabled = ambientVideoEnabled),
        overridePosition = if (isFullViewport) AmbientPosition.SURROUND else AmbientPosition.BEHIND,
        modifier = modifier
            .fillMaxSize()
            .background(if (isFullViewport) Color(0xFF03050B) else tokens.background)
            .graphicsLayer {
                if (isFullViewport && animatedDragOffset > 0f) {
                    translationY = animatedDragOffset * 0.45f
                    val shrink = (1f - (animatedDragOffset / 2200f)).coerceIn(0.86f, 1f)
                    scaleX = shrink
                    scaleY = shrink
                }
            }
    ) {
        if (isFullViewport) {
            // Portrait Immersive Fullscreen OR Explicit Landscape Viewport with aspect-preserved framing + Surround Ambient Glow
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("video_immersive_fullscreen")
            ) {
                val containerAspect = (maxWidth.value / maxHeight.value.coerceAtLeast(1f)).coerceAtLeast(0.2f)
                val targetAspect = when (playbackState.aspectRatio) {
                    VideoAspectRatioMode.FIT -> naturalAspectRatio
                    VideoAspectRatioMode.SIXTEEN_NINE -> 16f / 9f
                    VideoAspectRatioMode.FOUR_THREE -> 4f / 3f
                    VideoAspectRatioMode.ZOOM, VideoAspectRatioMode.STRETCH -> containerAspect
                }

                val frameModifier = when (playbackState.aspectRatio) {
                    VideoAspectRatioMode.ZOOM,
                    VideoAspectRatioMode.STRETCH -> Modifier.fillMaxSize()
                    else -> if (targetAspect >= containerAspect) {
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(targetAspect)
                    } else {
                        Modifier
                            .fillMaxHeight()
                            .aspectRatio(targetAspect)
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = if (ambientVideoEnabled && !isLandscape && targetAspect > 0.75f) 8.dp else 0.dp)
                        .then(frameModifier)
                        .onGloballyPositioned { coords ->
                            val b = coords.boundsInWindow()
                            onVideoBoundsChanged(Rect(b.left.toInt(), b.top.toInt(), b.right.toInt(), b.bottom.toInt()))
                        }
                        .clip(RoundedCornerShape(fullscreenCorner))
                        .then(
                            if (ambientVideoEnabled && targetAspect != containerAspect) {
                                Modifier.border(
                                    1.dp,
                                    glowPrimary.copy(alpha = 0.35f),
                                    RoundedCornerShape(fullscreenCorner)
                                )
                            } else Modifier
                        )
                        .background(Color.Black.copy(alpha = 0.88f))
                ) {
                    persistentPlayerSurface(player, resizeMode, keepScreenOn, pinchZoomScale)
                }

                VideoGestureOverlay(
                    gesturesConfig = settings.gestures,
                    legacySwipeEnabled = settings.playerPrefs.swipeGesturesEnabled,
                    legacyDoubleTapSec = settings.playerPrefs.doubleTapSeekSeconds,
                    isControlsLocked = playbackState.isControlsLocked,
                    isFullscreen = isFullViewport,
                    currentPositionMs = playbackState.currentPositionMs,
                    durationMs = duration,
                    currentSpeed = playbackState.playbackSpeed,
                    onDispatchAction = { action, rule, dir -> executeVideoGestureAction(action, rule, dir) },
                    onBrightnessDrag = adjustBrightness,
                    onVolumeDrag = adjustVolume,
                    onScrubSeekPreview = { targetMs, deltaSec, showHud ->
                        if (showHud) {
                            val sign = if (deltaSec >= 0) "+" else ""
                            gestureHudText = "${formatDurationMs(targetMs)} ($sign${deltaSec}s)"
                        }
                    },
                    onScrubSeekCommit = { targetMs -> viewModel.playback.seekTo(targetMs) },
                    onTempSpeedChange = { spd, hudLabel ->
                        viewModel.playback.setPlaybackSpeed(spd)
                        gestureHudText = hudLabel
                    },
                    onPinchZoom = { zoomFactor, showHud ->
                        pinchZoomScale = (pinchZoomScale * zoomFactor).coerceIn(1.0f, 2.6f)
                        if (showHud) gestureHudText = "Zoom ${"%.1f".format(pinchZoomScale)}x"
                    },
                    onCenterVerticalDrag = { totalY ->
                        if (totalY > 0f) dragTransitionOffsetY = totalY.coerceAtMost(320f)
                    },
                    onCenterVerticalDragEnd = { totalDeltaY, velocityY, swipeUpRule, swipeDownRule ->
                        dragTransitionOffsetY = 0f
                        if (playbackState.isControlsLocked) return@VideoGestureOverlay
                        val downThreshold = swipeDownRule.effectiveSwipeDistancePx(density.density)
                        if (totalDeltaY > downThreshold || velocityY > 680f) {
                            if (swipeDownRule.enabled && settings.gestures.masterEnabled) {
                                if (swipeDownRule.action == GestureAction.EXIT_FULLSCREEN && isLandscape) {
                                    viewModel.playback.setOrientationMode(PlayerOrientationMode.PORTRAIT)
                                } else {
                                    executeVideoGestureAction(swipeDownRule.action, swipeDownRule, 1f)
                                }
                            } else {
                                if (isLandscape) {
                                    viewModel.playback.setOrientationMode(PlayerOrientationMode.PORTRAIT)
                                } else {
                                    viewModel.playback.setFullscreen(false)
                                }
                            }
                        } else if (totalDeltaY < -swipeUpRule.effectiveSwipeDistancePx(density.density) || velocityY < -680f) {
                            if (swipeUpRule.enabled && settings.gestures.masterEnabled) {
                                executeVideoGestureAction(swipeUpRule.action, swipeUpRule, -1f)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                activeCueText?.let { cue ->
                    SubtitleOverlayText(
                        text = cue,
                        style = settings.subtitleStyle,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (playbackState.isBuffering) {
                    CircularProgressIndicator(
                        color = glowPrimary,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                gestureHudText?.let { hud ->
                    GestureHudPill(text = hud, modifier = Modifier.align(Alignment.Center))
                }

                PlayerControlsOverlay(
                    visible = controlsVisible,
                    isLocked = playbackState.isControlsLocked,
                    isFullscreen = isFullViewport,
                    orientationMode = playbackState.orientationMode,
                    isPlaying = playbackState.isPlaying,
                    pipSupported = settings.playerPrefs.pipEnabled && PipController.supportsPip(context),
                    title = item.title,
                    positionMs = if (draggingProgress) (sliderVal * duration).toLong() else playbackState.currentPositionMs,
                    durationMs = duration,
                    progressFraction = progressFraction,
                    speed = playbackState.playbackSpeed,
                    aspectRatio = playbackState.aspectRatio,
                    glowPrimary = glowPrimary,
                    onToggleLock = { viewModel.playback.toggleControlsLocked() },
                    onExitPlayer = { viewModel.playback.exitVideoPlayer() },
                    onEnterPip = onEnterPip,
                    onSwitchAudioMode = { viewModel.playback.switchToAudioMode() },
                    onOpenQueue = onOpenQueue,
                    onPrevious = { viewModel.playback.previousTrack() },
                    onSeekBack = { viewModel.playback.seekBy(-settings.playerPrefs.doubleTapSeekSeconds * 1000L) },
                    onPlayPause = { viewModel.playback.togglePlayPause(); interactionNonce++ },
                    onSeekForward = { viewModel.playback.seekBy(settings.playerPrefs.doubleTapSeekSeconds * 1000L) },
                    onNext = { viewModel.playback.nextTrack() },
                    onSeekChange = { draggingProgress = true; sliderVal = it; interactionNonce++ },
                    onSeekFinished = {
                        viewModel.playback.seekTo((sliderVal * duration).toLong())
                        draggingProgress = false
                    },
                    onOpenSpeed = { speedMenuOpen = true },
                    onCycleAspect = {
                        pinchZoomScale = 1f
                        viewModel.playback.cycleAspectRatio()
                    },
                    onOpenAudioTracks = { audioTrackDialogOpen = true },
                    onOpenSubtitles = onOpenSubtitles,
                    onToggleOrientation = {
                        viewModel.playback.toggleOrientationMode()
                        if (settings.playerPrefs.rememberOrientationPreference) {
                            val next = if (playbackState.orientationMode == PlayerOrientationMode.PORTRAIT) {
                                PlayerOrientationMode.LANDSCAPE
                            } else {
                                PlayerOrientationMode.PORTRAIT
                            }
                            viewModel.updatePlayerPrefs(settings.playerPrefs.copy(preferredOrientation = next))
                        }
                        interactionNonce++
                    },
                    onToggleFullscreen = {
                        if (isLandscape) {
                            viewModel.playback.setOrientationMode(PlayerOrientationMode.PORTRAIT)
                            viewModel.playback.setFullscreen(false)
                        } else {
                            viewModel.playback.setFullscreen(false)
                        }
                    }
                )
            }
        } else {
            // YouTube-Inspired Portrait Video Player + Up Next Thumbnail Queue
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                val standardContainerAspect = naturalAspectRatio.coerceIn(1.1f, 1.88f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(standardContainerAspect)
                        .onGloballyPositioned { coords ->
                            val b = coords.boundsInWindow()
                            onVideoBoundsChanged(Rect(b.left.toInt(), b.top.toInt(), b.right.toInt(), b.bottom.toInt()))
                        }
                        .clip(RoundedCornerShape(0.dp))
                        .background(Color.Black)
                        .graphicsLayer {
                            if (animatedDragOffset < 0f) {
                                val expandFactor = (1f + (-animatedDragOffset / 1600f)).coerceIn(1f, 1.08f)
                                scaleX = expandFactor
                                scaleY = expandFactor
                            }
                        }
                ) {
                    persistentPlayerSurface(player, resizeMode, keepScreenOn, pinchZoomScale)

                    VideoGestureOverlay(
                        gesturesConfig = settings.gestures,
                        legacySwipeEnabled = settings.playerPrefs.swipeGesturesEnabled,
                        legacyDoubleTapSec = settings.playerPrefs.doubleTapSeekSeconds,
                        isControlsLocked = playbackState.isControlsLocked,
                        isFullscreen = false,
                        currentPositionMs = playbackState.currentPositionMs,
                        durationMs = duration,
                        currentSpeed = playbackState.playbackSpeed,
                        onDispatchAction = { action, rule, dir -> executeVideoGestureAction(action, rule, dir) },
                        onBrightnessDrag = adjustBrightness,
                        onVolumeDrag = adjustVolume,
                        onScrubSeekPreview = { targetMs, deltaSec, showHud ->
                            if (showHud) {
                                val sign = if (deltaSec >= 0) "+" else ""
                                gestureHudText = "${formatDurationMs(targetMs)} ($sign${deltaSec}s)"
                            }
                        },
                        onScrubSeekCommit = { targetMs -> viewModel.playback.seekTo(targetMs) },
                        onTempSpeedChange = { spd, hudLabel ->
                            viewModel.playback.setPlaybackSpeed(spd)
                            gestureHudText = hudLabel
                        },
                        onPinchZoom = { zoomFactor, showHud ->
                            pinchZoomScale = (pinchZoomScale * zoomFactor).coerceIn(1.0f, 2.6f)
                            if (showHud) gestureHudText = "Zoom ${"%.1f".format(pinchZoomScale)}x"
                        },
                        onCenterVerticalDrag = { totalY ->
                            if (totalY < 0f) dragTransitionOffsetY = totalY.coerceAtLeast(-220f)
                        },
                        onCenterVerticalDragEnd = { totalDeltaY, velocityY, swipeUpRule, swipeDownRule ->
                            dragTransitionOffsetY = 0f
                            if (playbackState.isControlsLocked) return@VideoGestureOverlay
                            val upThreshold = swipeUpRule.effectiveSwipeDistancePx(density.density)
                            val downThreshold = swipeDownRule.effectiveSwipeDistancePx(density.density)
                            if (totalDeltaY < -upThreshold || velocityY < -650f) {
                                if (swipeUpRule.enabled && settings.gestures.masterEnabled) {
                                    executeVideoGestureAction(swipeUpRule.action, swipeUpRule, -1f)
                                } else {
                                    viewModel.playback.setFullscreen(true)
                                }
                            } else if (totalDeltaY > downThreshold || velocityY > 680f) {
                                if (swipeDownRule.enabled && settings.gestures.masterEnabled) {
                                    executeVideoGestureAction(swipeDownRule.action, swipeDownRule, 1f)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    activeCueText?.let { cue ->
                        SubtitleOverlayText(
                            text = cue,
                            style = settings.subtitleStyle,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    if (playbackState.isBuffering) {
                        CircularProgressIndicator(
                            color = glowPrimary,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    gestureHudText?.let { hud ->
                        GestureHudPill(text = hud, modifier = Modifier.align(Alignment.Center))
                    }

                    PlayerControlsOverlay(
                        visible = controlsVisible,
                        isLocked = playbackState.isControlsLocked,
                        isFullscreen = false,
                        orientationMode = playbackState.orientationMode,
                        isPlaying = playbackState.isPlaying,
                        pipSupported = settings.playerPrefs.pipEnabled && PipController.supportsPip(context),
                        title = item.title,
                        positionMs = if (draggingProgress) (sliderVal * duration).toLong() else playbackState.currentPositionMs,
                        durationMs = duration,
                        progressFraction = progressFraction,
                        speed = playbackState.playbackSpeed,
                        aspectRatio = playbackState.aspectRatio,
                        glowPrimary = glowPrimary,
                        onToggleLock = { viewModel.playback.toggleControlsLocked() },
                        onExitPlayer = { viewModel.playback.exitVideoPlayer() },
                        onEnterPip = onEnterPip,
                        onSwitchAudioMode = { viewModel.playback.switchToAudioMode() },
                        onOpenQueue = onOpenQueue,
                        onPrevious = { viewModel.playback.previousTrack() },
                        onSeekBack = { viewModel.playback.seekBy(-settings.playerPrefs.doubleTapSeekSeconds * 1000L) },
                        onPlayPause = { viewModel.playback.togglePlayPause(); interactionNonce++ },
                        onSeekForward = { viewModel.playback.seekBy(settings.playerPrefs.doubleTapSeekSeconds * 1000L) },
                        onNext = { viewModel.playback.nextTrack() },
                        onSeekChange = { draggingProgress = true; sliderVal = it; interactionNonce++ },
                        onSeekFinished = {
                            viewModel.playback.seekTo((sliderVal * duration).toLong())
                            draggingProgress = false
                        },
                        onOpenSpeed = { speedMenuOpen = true },
                        onCycleAspect = {
                            pinchZoomScale = 1f
                            viewModel.playback.cycleAspectRatio()
                        },
                        onOpenAudioTracks = { audioTrackDialogOpen = true },
                        onOpenSubtitles = onOpenSubtitles,
                        onToggleOrientation = {
                            viewModel.playback.toggleOrientationMode()
                            if (settings.playerPrefs.rememberOrientationPreference) {
                                viewModel.updatePlayerPrefs(
                                    settings.playerPrefs.copy(preferredOrientation = PlayerOrientationMode.LANDSCAPE)
                                )
                            }
                            interactionNonce++
                        },
                        onToggleFullscreen = { viewModel.playback.setFullscreen(true) }
                    )
                }

                // Below-Video Ambient Lighting, Customizable Action Bar & YouTube-Style Up Next Queue
                AmbientLightingBackdrop(
                    primaryColor = glowPrimary,
                    secondaryColor = glowSecondary,
                    config = settings.ambient.copy(enabled = ambientVideoEnabled),
                    overridePosition = AmbientPosition.TOP,
                    modifier = Modifier.weight(1f)
                ) {
                    val upcomingQueue = remember(playbackState.queue, playbackState.currentIndex) {
                        if (playbackState.currentIndex in playbackState.queue.indices) {
                            playbackState.queue.drop(playbackState.currentIndex + 1)
                        } else {
                            playbackState.queue.filter { it.mediaKey != item.mediaKey }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val metaParts = buildList {
                                if (item.artist.isNotBlank()) add(item.artist)
                                add(item.folderName)
                                item.resolutionLabel?.let { add(it) }
                                if (item.sizeBytes > 0L) add(item.formattedSize)
                            }
                            Text(
                                text = metaParts.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary
                            )
                        }

                        // Customizable Translucent Glass Action Bar (long-press opens Action Bar customization)
                        GlassPlaybackActionBar(
                            item = item,
                            config = settings.actionBar,
                            ambientPrimary = glowPrimary,
                            gesturesConfig = settings.gestures,
                            onLongPressCustomize = onOpenActionBarSettings,
                            onAction = { actionId ->
                                when (actionId) {
                                    PlaybackActionId.LIKE -> viewModel.toggleLike(item.mediaKey)
                                    PlaybackActionId.DISLIKE -> viewModel.toggleDislike(item.mediaKey)
                                    PlaybackActionId.SAVE -> viewModel.toggleFavorite(item.mediaKey)
                                    PlaybackActionId.PLAYLIST -> viewModel.openAddToPlaylistDialog(item)
                                    PlaybackActionId.SHARE -> context.startActivity(
                                        Intent.createChooser(viewModel.buildShareMediaIntent(item), "Share Video")
                                    )
                                    PlaybackActionId.HIDE -> {
                                        viewModel.hideMedia(item)
                                        viewModel.playback.exitVideoPlayer()
                                    }
                                    PlaybackActionId.AUDIO_MODE -> viewModel.playback.switchToAudioMode()
                                    PlaybackActionId.INFO -> viewModel.openInfoDialog(item)
                                }
                            }
                        )

                        // Quick Controls Strip (Subtitles, Audio, Repeat, Aspect, Orientation, PiP, Speed)
                        GlassSurface(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GlassIconButton(
                                    icon = Icons.Rounded.ClosedCaption,
                                    contentDescription = "Subtitles",
                                    active = subtitleState.activeExternalOption != null || playbackState.selectedEmbeddedSubtitleId != null,
                                    onClick = onOpenSubtitles
                                )
                                GlassIconButton(
                                    icon = Icons.Rounded.Audiotrack,
                                    contentDescription = "Audio tracks",
                                    onClick = { audioTrackDialogOpen = true }
                                )
                                GlassIconButton(
                                    icon = if (playbackState.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                    contentDescription = "Repeat mode",
                                    active = playbackState.repeatMode != Player.REPEAT_MODE_OFF,
                                    onClick = { viewModel.playback.cycleRepeatMode() }
                                )
                                GlassIconButton(
                                    icon = Icons.Rounded.AspectRatio,
                                    contentDescription = "Aspect ratio",
                                    onClick = {
                                        pinchZoomScale = 1f
                                        viewModel.playback.cycleAspectRatio()
                                    }
                                )
                                GlassIconButton(
                                    icon = Icons.Rounded.ScreenRotation,
                                    contentDescription = "Switch to landscape",
                                    active = playbackState.orientationMode == PlayerOrientationMode.LANDSCAPE,
                                    onClick = { viewModel.playback.toggleOrientationMode() },
                                    testTag = "player_quick_orientation_button"
                                )
                                if (settings.playerPrefs.pipEnabled && PipController.supportsPip(context)) {
                                    GlassIconButton(
                                        icon = Icons.Rounded.PictureInPictureAlt,
                                        contentDescription = "Enter Picture-in-Picture",
                                        onClick = onEnterPip,
                                        testTag = "player_pip_button"
                                    )
                                }
                                Box {
                                    GlassIconButton(
                                        icon = Icons.Rounded.Speed,
                                        contentDescription = "Playback speed",
                                        onClick = { speedMenuOpen = true }
                                    )
                                    DropdownMenu(expanded = speedMenuOpen, onDismissRequest = { speedMenuOpen = false }) {
                                        listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                            DropdownMenuItem(
                                                text = { Text("${spd}x") },
                                                onClick = {
                                                    viewModel.playback.setPlaybackSpeed(spd)
                                                    speedMenuOpen = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Up Next",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = if (upcomingQueue.isEmpty()) {
                                        "Single video session"
                                    } else {
                                        "${upcomingQueue.size} videos queued"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GlassChip(
                                    label = if (playbackState.shuffleEnabled) "Shuffle On" else "Ordered",
                                    selected = playbackState.shuffleEnabled,
                                    leadingIcon = Icons.Rounded.Shuffle,
                                    onClick = { viewModel.playback.toggleShuffle() },
                                    testTag = "up_next_shuffle_toggle"
                                )
                                GlassChip(
                                    label = "Queue",
                                    selected = false,
                                    leadingIcon = Icons.AutoMirrored.Rounded.QueueMusic,
                                    onClick = onOpenQueue,
                                    testTag = "up_next_open_queue"
                                )
                            }
                        }

                        if (upcomingQueue.isEmpty()) {
                            GlassSurface(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwipeVertical,
                                        contentDescription = null,
                                        tint = glowPrimary
                                    )
                                    Text(
                                        text = "Swipe up on video for Portrait Fullscreen, tap the Rotate icon for Landscape, or long-press screen for temporary 2x speed.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                            }
                        } else {
                            upcomingQueue.take(24).forEachIndexed { idx, nextVideo ->
                                UpNextRecommendationCard(
                                    item = nextVideo,
                                    queuePosition = idx + 1,
                                    ambientConfig = settings.ambient,
                                    ambientEngine = viewModel.ambientEngine,
                                    onClick = { viewModel.playRecommendation(nextVideo) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (audioTrackDialogOpen) {
        AlertDialog(
            onDismissRequest = { audioTrackDialogOpen = false },
            title = { Text("Audio Tracks") },
            text = {
                if (playbackState.audioTracks.isEmpty()) {
                    Text("Single default audio stream active.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        playbackState.audioTracks.forEach { track ->
                            GlassChip(
                                label = track.label,
                                selected = track.isSelected,
                                onClick = {
                                    viewModel.playback.selectAudioTrack(track)
                                    audioTrackDialogOpen = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { audioTrackDialogOpen = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun UpNextRecommendationCard(
    item: MediaItemModel,
    queuePosition: Int,
    ambientConfig: AmbientLightingConfig,
    ambientEngine: AmbientColorEngine,
    onClick: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val extracted = rememberMediaAmbientPalette(item, ambientEngine, tokens.config)
    val (glowPrimary, glowSecondary) = rememberResolvedAmbientColors(extracted, ambientConfig, tokens.config)
    val corner = (tokens.cornerRadius - 4.dp).coerceAtLeast(14.dp)

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("up_next_item_${item.mediaKey}")
            .ambientCardGlow(
                primaryColor = glowPrimary,
                secondaryColor = glowSecondary,
                enabled = ambientConfig.enabled && ambientConfig.libraryCardLighting,
                intensity = ambientConfig.intensity * 0.72f,
                cornerRadius = corner
            ),
        cornerRadius = corner,
        accentBorderColor = if (ambientConfig.enabled) glowPrimary else null,
        onClick = onClick
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
            ) {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(Uri.parse(item.contentUri))
                        .videoFramePercent(0.18)
                        .size(640, 360)
                        .crossfade(true)
                        .build(),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    error = {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_library_hero_1797258696592),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(54.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                            )
                        )
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .border(1.dp, glowPrimary.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (queuePosition == 1) "UP NEXT" else "#$queuePosition",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = glowPrimary
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = item.formattedDuration,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    val infoLine = buildList {
                        add(item.folderName)
                        item.resolutionLabel?.let { add(it) }
                        if (item.sizeBytes > 0L) add(item.formattedSize)
                    }.joinToString(" • ")
                    Text(
                        text = infoLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play ${item.title}",
                    tint = glowPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun VideoGestureOverlay(
    gesturesConfig: GesturePreferencesConfig,
    legacySwipeEnabled: Boolean,
    legacyDoubleTapSec: Int,
    isControlsLocked: Boolean,
    isFullscreen: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    currentSpeed: Float,
    onDispatchAction: (GestureAction, GestureRuleConfig, Float) -> Unit,
    onBrightnessDrag: (Float, Boolean) -> Unit,
    onVolumeDrag: (Float, Boolean) -> Unit,
    onScrubSeekPreview: (Long, Int, Boolean) -> Unit,
    onScrubSeekCommit: (Long) -> Unit,
    onTempSpeedChange: (Float, String?) -> Unit,
    onPinchZoom: (Float, Boolean) -> Unit,
    onCenterVerticalDrag: (Float) -> Unit,
    onCenterVerticalDragEnd: (Float, Float, GestureRuleConfig, GestureRuleConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestGestures by rememberUpdatedState(gesturesConfig)
    val latestLocked by rememberUpdatedState(isControlsLocked)
    val latestPositionMs by rememberUpdatedState(currentPositionMs)
    val latestDurationMs by rememberUpdatedState(durationMs)
    val latestSpeed by rememberUpdatedState(currentSpeed)
    val latestSwipeLegacy by rememberUpdatedState(legacySwipeEnabled)
    val latestDoubleTapLegacy by rememberUpdatedState(legacyDoubleTapSec)

    var isMultiAxisDragging by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            // Tap + Double Tap (Left/Center/Right) + Long Press Temp Speed Boost
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        val tapRule = latestGestures.ruleFor(GestureId.VIDEO_SINGLE_TAP)
                        if (latestGestures.masterEnabled && tapRule.enabled && !latestLocked) {
                            onDispatchAction(tapRule.action, tapRule, 0f)
                        } else {
                            onDispatchAction(GestureAction.TOGGLE_CONTROLS, tapRule, 0f)
                        }
                    },
                    onDoubleTap = { offset ->
                        if (latestLocked) return@detectTapGestures
                        val w = size.width.coerceAtLeast(1).toFloat()
                        val nx = offset.x / w
                        val gestureId = when {
                            nx < 0.34f -> GestureId.VIDEO_DOUBLE_TAP_LEFT
                            nx > 0.66f -> GestureId.VIDEO_DOUBLE_TAP_RIGHT
                            else -> GestureId.VIDEO_DOUBLE_TAP_CENTER
                        }
                        val rule = latestGestures.ruleFor(gestureId)
                        if (latestGestures.masterEnabled && rule.enabled && rule.activationZone.matches(nx)) {
                            val effectiveRule = if (rule.seekSeconds <= 0) {
                                rule.copy(seekDurationSec = latestDoubleTapLegacy)
                            } else rule
                            onDispatchAction(effectiveRule.action, effectiveRule, 0f)
                        } else if (!latestGestures.masterEnabled && latestSwipeLegacy) {
                            val sec = latestDoubleTapLegacy
                            if (nx < 0.5f) {
                                onDispatchAction(GestureAction.SEEK_BACKWARD, rule.copy(seekDurationSec = sec), -1f)
                            } else {
                                onDispatchAction(GestureAction.SEEK_FORWARD, rule.copy(seekDurationSec = sec), 1f)
                            }
                        }
                    },
                    onPress = {
                        if (latestLocked) {
                            tryAwaitRelease()
                            return@detectTapGestures
                        }
                        val speedRule = latestGestures.ruleFor(GestureId.VIDEO_LONG_PRESS_SPEED)
                        if (!latestGestures.masterEnabled || !speedRule.enabled || speedRule.action != GestureAction.TEMP_SPEED_BOOST) {
                            tryAwaitRelease()
                            return@detectTapGestures
                        }
                        val originalSpeed = latestSpeed
                        var speedBoostApplied = false
                        coroutineScope {
                            val boostJob = launch {
                                delay(speedRule.longPressDelayMs.coerceIn(220L, 1200L))
                                if (!isMultiAxisDragging) {
                                    speedBoostApplied = true
                                    val boost = speedRule.longPressSpeedMultiplier.coerceIn(1.25f, 3.0f)
                                    onTempSpeedChange(boost, if (speedRule.visualFeedback) "${boost}x Speed" else null)
                                }
                            }
                            try {
                                tryAwaitRelease()
                            } finally {
                                boostJob.cancel()
                                if (speedBoostApplied) {
                                    onTempSpeedChange(originalSpeed, if (speedRule.visualFeedback) "${originalSpeed}x Speed" else null)
                                }
                            }
                        }
                    }
                )
            }
            // Horizontal Seek Scrub + Vertical Edge Brightness/Volume + Center Fullscreen Swipe + Pinch Zoom + Two-Finger Tap
            .pointerInput(isFullscreen) {
                var activeKind = DetectedGestureKind.NONE
                var startXFrac = 0.5f
                var scrubStartMs = 0L
                var scrubTargetMs = 0L
                var verticalCumulativeY = 0f

                detectMultiAxisAndPinchGestures(
                    onTwoFingerTap = {
                        if (!latestLocked && latestGestures.masterEnabled) {
                            val rule = latestGestures.ruleFor(GestureId.VIDEO_TWO_FINGER_TAP)
                            if (rule.enabled) {
                                onDispatchAction(rule.action, rule, 0f)
                            }
                        }
                    },
                    onPinch = { zoomFactor ->
                        if (!latestLocked && latestGestures.masterEnabled) {
                            val rule = latestGestures.ruleFor(GestureId.VIDEO_PINCH_ZOOM)
                            if (rule.enabled && rule.action == GestureAction.ZOOM_VIDEO) {
                                onPinchZoom(zoomFactor, rule.visualFeedback)
                            }
                        }
                    },
                    onGestureStart = { offset, kind ->
                        isMultiAxisDragging = true
                        activeKind = kind
                        val w = size.width.coerceAtLeast(1).toFloat()
                        startXFrac = (offset.x / w).coerceIn(0f, 1f)
                        scrubStartMs = latestPositionMs
                        scrubTargetMs = latestPositionMs
                        verticalCumulativeY = 0f
                    },
                    onHorizontalDrag = { totalDxPx, _ ->
                        if (latestLocked || !latestGestures.masterEnabled) return@detectMultiAxisAndPinchGestures
                        val rule = latestGestures.ruleFor(GestureId.VIDEO_HORIZONTAL_SCRUB)
                        if (rule.enabled && rule.action == GestureAction.SCRUB_SEEK) {
                            val w = size.width.coerceAtLeast(1).toFloat()
                            val spanMs = (latestDurationMs.coerceAtLeast(20_000L)).coerceAtMost(120_000L)
                            val deltaMs = ((totalDxPx / w) * spanMs * rule.sensitivity).toLong()
                            scrubTargetMs = (scrubStartMs + deltaMs).coerceIn(0L, latestDurationMs)
                            val deltaSec = ((scrubTargetMs - scrubStartMs) / 1000L).toInt()
                            onScrubSeekPreview(scrubTargetMs, deltaSec, rule.visualFeedback)
                        }
                    },
                    onVerticalDrag = { deltaYPx, totalDyPx ->
                        if (latestLocked) return@detectMultiAxisAndPinchGestures
                        verticalCumulativeY = totalDyPx
                        val h = size.height.coerceAtLeast(1).toFloat()
                        val normalizedDelta = -deltaYPx / h

                        val leftRule = latestGestures.ruleFor(GestureId.VIDEO_VERTICAL_LEFT_EDGE)
                        val rightRule = latestGestures.ruleFor(GestureId.VIDEO_VERTICAL_RIGHT_EDGE)

                        when {
                            startXFrac <= 0.30f && (latestGestures.masterEnabled && leftRule.enabled) -> {
                                when (leftRule.action) {
                                    GestureAction.ADJUST_BRIGHTNESS -> onBrightnessDrag(
                                        normalizedDelta * leftRule.sensitivity,
                                        leftRule.visualFeedback
                                    )
                                    GestureAction.ADJUST_VOLUME -> onVolumeDrag(
                                        normalizedDelta * leftRule.sensitivity,
                                        leftRule.visualFeedback
                                    )
                                    else -> Unit
                                }
                            }
                            startXFrac >= 0.70f && (latestGestures.masterEnabled && rightRule.enabled) -> {
                                when (rightRule.action) {
                                    GestureAction.ADJUST_VOLUME -> onVolumeDrag(
                                        normalizedDelta * rightRule.sensitivity,
                                        rightRule.visualFeedback
                                    )
                                    GestureAction.ADJUST_BRIGHTNESS -> onBrightnessDrag(
                                        normalizedDelta * rightRule.sensitivity,
                                        rightRule.visualFeedback
                                    )
                                    else -> Unit
                                }
                            }
                            startXFrac in 0.25f..0.75f -> {
                                onCenterVerticalDrag(verticalCumulativeY)
                            }
                            !latestGestures.masterEnabled && latestSwipeLegacy -> {
                                if (startXFrac < 0.5f) {
                                    onBrightnessDrag(normalizedDelta, true)
                                } else {
                                    onVolumeDrag(normalizedDelta, true)
                                }
                            }
                        }
                    },
                    onGestureEnd = { _, totalDyPx, velocityY ->
                        isMultiAxisDragging = false
                        if (!latestLocked) {
                            if (activeKind == DetectedGestureKind.HORIZONTAL_DRAG && latestGestures.masterEnabled) {
                                val scrubRule = latestGestures.ruleFor(GestureId.VIDEO_HORIZONTAL_SCRUB)
                                if (scrubRule.enabled && scrubRule.action == GestureAction.SCRUB_SEEK) {
                                    onScrubSeekCommit(scrubTargetMs)
                                }
                            } else if (activeKind == DetectedGestureKind.VERTICAL_DRAG && startXFrac in 0.25f..0.75f) {
                                val upRule = latestGestures.ruleFor(GestureId.VIDEO_SWIPE_UP)
                                val downRule = latestGestures.ruleFor(GestureId.VIDEO_SWIPE_DOWN)
                                onCenterVerticalDragEnd(totalDyPx, velocityY, upRule, downRule)
                            } else {
                                onCenterVerticalDragEnd(0f, 0f, latestGestures.ruleFor(GestureId.VIDEO_SWIPE_UP), latestGestures.ruleFor(GestureId.VIDEO_SWIPE_DOWN))
                            }
                        }
                        activeKind = DetectedGestureKind.NONE
                    }
                )
            }
    )
}

@Composable
private fun PlayerControlsOverlay(
    visible: Boolean,
    isLocked: Boolean,
    isFullscreen: Boolean,
    orientationMode: PlayerOrientationMode,
    isPlaying: Boolean,
    pipSupported: Boolean,
    title: String,
    positionMs: Long,
    durationMs: Long,
    progressFraction: Float,
    speed: Float,
    aspectRatio: VideoAspectRatioMode,
    glowPrimary: Color,
    onToggleLock: () -> Unit,
    onExitPlayer: () -> Unit,
    onEnterPip: () -> Unit,
    onSwitchAudioMode: () -> Unit,
    onOpenQueue: () -> Unit,
    onPrevious: () -> Unit,
    onSeekBack: () -> Unit,
    onPlayPause: () -> Unit,
    onSeekForward: () -> Unit,
    onNext: () -> Unit,
    onSeekChange: (Float) -> Unit,
    onSeekFinished: () -> Unit,
    onOpenSpeed: () -> Unit,
    onCycleAspect: () -> Unit,
    onOpenAudioTracks: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onToggleOrientation: () -> Unit,
    onToggleFullscreen: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        if (isLocked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                GlassIconButton(
                    icon = Icons.Rounded.Lock,
                    contentDescription = "Unlock controls",
                    active = true,
                    onClick = onToggleLock,
                    modifier = Modifier.align(Alignment.TopEnd),
                    testTag = "player_unlock_button"
                )
            }
        } else {
            Box(
                modifier = Modifier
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
                        vertical = if (isFullscreen) 20.dp else 10.dp
                    )
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        GlassIconButton(
                            icon = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Exit video player",
                            size = 38.dp,
                            iconSize = 20.dp,
                            tint = Color.White,
                            onClick = onExitPlayer,
                            testTag = "player_minimize_button"
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GlassIconButton(
                            icon = Icons.Rounded.Headphones,
                            contentDescription = "Audio mode",
                            size = 36.dp,
                            iconSize = 18.dp,
                            tint = Color.White,
                            onClick = onSwitchAudioMode
                        )
                        if (pipSupported) {
                            GlassIconButton(
                                icon = Icons.Rounded.PictureInPictureAlt,
                                contentDescription = "Picture in Picture",
                                size = 36.dp,
                                iconSize = 18.dp,
                                tint = Color.White,
                                onClick = onEnterPip,
                                testTag = "player_top_pip_button"
                            )
                        }
                        GlassIconButton(
                            icon = Icons.Rounded.LockOpen,
                            contentDescription = "Lock controls",
                            size = 36.dp,
                            iconSize = 18.dp,
                            tint = Color.White,
                            onClick = onToggleLock,
                            testTag = "player_lock_button"
                        )
                    }
                }

                // Center Glass Transport Controls
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassIconButton(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous video",
                        size = 40.dp,
                        iconSize = 22.dp,
                        tint = Color.White,
                        onClick = onPrevious
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.Replay10,
                        contentDescription = "Seek backward",
                        size = 42.dp,
                        iconSize = 22.dp,
                        tint = Color.White,
                        onClick = onSeekBack
                    )
                    GlassIconButton(
                        icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        size = 58.dp,
                        iconSize = 32.dp,
                        active = true,
                        tint = Color.White,
                        onClick = onPlayPause,
                        testTag = "player_play_pause_button"
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.Forward10,
                        contentDescription = "Seek forward",
                        size = 42.dp,
                        iconSize = 22.dp,
                        tint = Color.White,
                        onClick = onSeekForward
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = "Next video",
                        size = 40.dp,
                        iconSize = 22.dp,
                        tint = Color.White,
                        onClick = onNext
                    )
                }

                // Bottom Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatDurationMs(positionMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                        Slider(
                            value = progressFraction,
                            onValueChange = onSeekChange,
                            onValueChangeFinished = onSeekFinished,
                            colors = SliderDefaults.colors(
                                thumbColor = glowPrimary,
                                activeTrackColor = glowPrimary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                                .height(26.dp)
                        )
                        Text(
                            text = formatDurationMs(durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (isFullscreen) {
                                GlassIconButton(
                                    icon = Icons.Rounded.ClosedCaption,
                                    contentDescription = "Subtitles",
                                    size = 34.dp,
                                    iconSize = 18.dp,
                                    tint = Color.White,
                                    onClick = onOpenSubtitles
                                )
                                GlassIconButton(
                                    icon = Icons.Rounded.Audiotrack,
                                    contentDescription = "Audio tracks",
                                    size = 34.dp,
                                    iconSize = 18.dp,
                                    tint = Color.White,
                                    onClick = onOpenAudioTracks
                                )
                                GlassIconButton(
                                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                                    contentDescription = "Queue",
                                    size = 34.dp,
                                    iconSize = 18.dp,
                                    tint = Color.White,
                                    onClick = onOpenQueue
                                )
                            }
                            GlassPillButton(onClick = onOpenSpeed) {
                                Text("${speed}x", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                            GlassPillButton(onClick = onCycleAspect) {
                                Text(aspectRatio.displayName, style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlassIconButton(
                                icon = Icons.Rounded.ScreenRotation,
                                contentDescription = if (orientationMode == PlayerOrientationMode.PORTRAIT) {
                                    "Switch to Landscape"
                                } else {
                                    "Switch to Portrait"
                                },
                                active = orientationMode == PlayerOrientationMode.LANDSCAPE,
                                size = 36.dp,
                                iconSize = 19.dp,
                                tint = Color.White,
                                onClick = onToggleOrientation,
                                testTag = "player_orientation_button"
                            )
                            GlassIconButton(
                                icon = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                contentDescription = if (isFullscreen) "Exit fullscreen" else "Enter portrait fullscreen",
                                size = 36.dp,
                                iconSize = 20.dp,
                                tint = Color.White,
                                onClick = onToggleFullscreen,
                                testTag = "player_fullscreen_button"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubtitleOverlayText(
    text: String,
    style: SubtitleStyleConfig,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        val topBias = style.verticalPositionFraction.coerceIn(0.55f, 0.95f)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(topBias),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = style.backgroundOpacity.coerceIn(0f, 0.9f)))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = text,
                    color = Color(style.textColorArgb),
                    fontSize = style.fontSizeSp.sp,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        shadow = if (style.outlineEnabled) {
                            Shadow(color = Color.Black, blurRadius = 6f)
                        } else null
                    )
                )
            }
        }
    }
}

@Composable
private fun GestureHudPill(text: String, modifier: Modifier = Modifier) {
    GlassSurface(
        modifier = modifier,
        cornerRadius = 100.dp,
        strong = true
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}

