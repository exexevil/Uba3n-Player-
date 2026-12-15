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
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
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
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFramePercent
import com.example.ambient.AmbientLightingBackdrop
import com.example.ambient.rememberMediaAmbientPalette
import com.example.ambient.rememberResolvedAmbientColors
import com.example.domain.model.AmbientPosition
import com.example.domain.model.GestureAction
import com.example.domain.model.GestureRuleConfig
import com.example.domain.model.MediaType
import com.example.domain.model.PlaybackActionId
import com.example.domain.model.PlayerOrientationMode
import com.example.domain.model.SubtitleCue
import com.example.domain.model.SubtitleStyleConfig
import com.example.domain.model.VideoAspectRatioMode
import com.example.domain.model.VideoPlayerActionId
import com.example.domain.model.formatDurationMs
import com.example.gestures.VideoMinimizeGestureMath
import com.example.gestures.effectiveSwipeDistancePx
import com.example.playback.PipController
import com.example.playback.PlaybackProgressState
import com.example.subtitles.SubtitleCueParser
import com.example.ui.LuminaViewModel
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassSurface
import com.example.ui.miniplayer.SharedVideoSurfaceSlot
import com.example.ui.theme.LocalGlassTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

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
    sharedPlayerSurface: SharedVideoSurfaceSlot? = null,
    showSystemStatusBar: Boolean = true,
    onOpenActionBarSettings: (() -> Unit)? = null,
    onOpenCustomizePlayer: (() -> Unit)? = null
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
    var speedDialogOpen by remember { mutableStateOf(false) }
    var audioTrackDialogOpen by remember { mutableStateOf(false) }
    var gestureHudText by remember { mutableStateOf<String?>(null) }
    var draggingProgress by remember { mutableStateOf(false) }
    var dragTransitionOffsetY by remember { mutableFloatStateOf(0f) }
    var isActivelyDraggingVertical by remember { mutableStateOf(false) }
    var viewportContainerHeightPx by remember { mutableFloatStateOf(1800f) }
    var pinchZoomScale by remember(item.mediaKey) { mutableFloatStateOf(1f) }
    var volumeAccum by remember { mutableFloatStateOf(0f) }

    val extracted = rememberMediaAmbientPalette(item, viewModel.ambientEngine, tokens.config)
    val (glowPrimary, glowSecondary) = rememberResolvedAmbientColors(extracted, settings.ambient, tokens.config)

    val isLandscape = playbackState.orientationMode == PlayerOrientationMode.LANDSCAPE
    val isFullViewport = playbackState.isFullscreen || isLandscape
    val pipSupported = settings.playerPrefs.pipEnabled && PipController.supportsPip(context)

    BackHandler(enabled = !isInPipMode) {
        when {
            playbackState.orientationMode == PlayerOrientationMode.LANDSCAPE -> {
                viewModel.playback.setOrientationMode(PlayerOrientationMode.PORTRAIT)
            }
            playbackState.isFullscreen -> {
                viewModel.playback.setFullscreen(false)
            }
            else -> {
                viewModel.playback.minimizeToMiniPlayer()
            }
        }
    }

    DisposableEffect(playbackState.isFullscreen, playbackState.orientationMode, isInPipMode, showSystemStatusBar) {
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
                controller.show(WindowInsetsCompat.Type.navigationBars())
                if (showSystemStatusBar) {
                    controller.show(WindowInsetsCompat.Type.statusBars())
                } else {
                    controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.statusBars())
                }
            }
        }
        onDispose {
            val w = activity?.window
            if (w != null && !isInPipMode) {
                val c = WindowCompat.getInsetsController(w, w.decorView)
                c.show(WindowInsetsCompat.Type.navigationBars())
                if (showSystemStatusBar) {
                    c.show(WindowInsetsCompat.Type.statusBars())
                } else {
                    c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    c.hide(WindowInsetsCompat.Type.statusBars())
                }
            }
            if (!isInPipMode) {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    val autoHideCfg = settings.videoPlayerCustomization.autoHide
    LaunchedEffect(
        controlsVisible,
        interactionNonce,
        playbackState.isPlaying,
        draggingProgress,
        speedDialogOpen,
        audioTrackDialogOpen,
        playbackState.isControlsLocked,
        autoHideCfg
    ) {
        val blockedByPause = !playbackState.isPlaying && autoHideCfg.keepVisibleWhilePaused
        if (controlsVisible && autoHideCfg.enabled && !draggingProgress && !speedDialogOpen && !audioTrackDialogOpen && !blockedByPause) {
            delay(autoHideCfg.delayMs.coerceIn(500L, 10_000L))
            controlsVisible = false
        }
    }

    LaunchedEffect(gestureHudText) {
        if (gestureHudText != null) {
            delay(1100L)
            gestureHudText = null
        }
    }

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var brightnessLevel by remember {
        mutableFloatStateOf(
            activity?.window?.attributes?.screenBrightness?.takeIf { it in 0f..1f } ?: 0.55f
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

    val fallbackPlayerSurface = remember {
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
    val resolvedPlayerSurface: SharedVideoSurfaceSlot = sharedPlayerSurface ?: { bp, rm, ko, zs ->
        fallbackPlayerSurface(bp, rm, ko, zs)
    }

    val posterImageRequest = remember(item.mediaKey, item.contentUri) {
        val thumbKey = "thumb_${item.mediaKey}"
        ImageRequest.Builder(context)
            .data(Uri.parse(item.contentUri))
            .memoryCacheKey(thumbKey)
            .diskCacheKey(thumbKey)
            .videoFramePercent(0.18)
            .size(640, 360)
            .build()
    }

    val animatedDragOffset by animateFloatAsState(
        targetValue = dragTransitionOffsetY,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 540f),
        label = "swipeOffset"
    )
    val effectiveDragOffsetY = if (isActivelyDraggingVertical) dragTransitionOffsetY else animatedDragOffset
    val downMinimizeProgress = VideoMinimizeGestureMath.computeDragProgress(
        totalDyPx = effectiveDragOffsetY,
        containerHeightPx = viewportContainerHeightPx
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

    val toggleOrientationWithPrefs: () -> Unit = {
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
            GestureAction.MINIMIZE_TO_MINI_PLAYER -> viewModel.playback.minimizeToMiniPlayer()
            GestureAction.ENTER_PIP -> {
                if (pipSupported) onEnterPip() else viewModel.playback.minimizeToMiniPlayer()
            }
            GestureAction.TOGGLE_ORIENTATION -> toggleOrientationWithPrefs()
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

    val dispatchPlayerOverlayAction: (VideoPlayerActionId) -> Unit = { actionId ->
        interactionNonce++
        when (actionId) {
            VideoPlayerActionId.EXIT_PLAYER -> viewModel.playback.minimizeToMiniPlayer()
            VideoPlayerActionId.PREVIOUS -> viewModel.playback.previousTrack()
            VideoPlayerActionId.SEEK_BACKWARD ->
                viewModel.playback.seekBy(-settings.playerPrefs.doubleTapSeekSeconds * 1000L)
            VideoPlayerActionId.PLAY_PAUSE -> viewModel.playback.togglePlayPause()
            VideoPlayerActionId.SEEK_FORWARD ->
                viewModel.playback.seekBy(settings.playerPrefs.doubleTapSeekSeconds * 1000L)
            VideoPlayerActionId.NEXT -> viewModel.playback.nextTrack()
            VideoPlayerActionId.SPEED -> speedDialogOpen = true
            VideoPlayerActionId.ASPECT_RATIO -> {
                pinchZoomScale = 1f
                viewModel.playback.cycleAspectRatio()
            }
            VideoPlayerActionId.ROTATE_ORIENTATION -> toggleOrientationWithPrefs()
            VideoPlayerActionId.FULLSCREEN -> {
                if (isFullViewport) {
                    if (isLandscape) {
                        viewModel.playback.setOrientationMode(PlayerOrientationMode.PORTRAIT)
                    }
                    viewModel.playback.setFullscreen(false)
                } else {
                    viewModel.playback.setFullscreen(true)
                }
            }
            VideoPlayerActionId.LOCK -> viewModel.playback.toggleControlsLocked()
            VideoPlayerActionId.PIP -> if (pipSupported) onEnterPip()
            VideoPlayerActionId.AUDIO_TRACK -> audioTrackDialogOpen = true
            VideoPlayerActionId.SUBTITLES -> onOpenSubtitles()
            VideoPlayerActionId.QUEUE -> onOpenQueue()
            VideoPlayerActionId.AUDIO_MODE -> viewModel.playback.switchToAudioMode()
            VideoPlayerActionId.REPEAT_MODE -> viewModel.playback.cycleRepeatMode()
            VideoPlayerActionId.SHUFFLE -> viewModel.playback.toggleShuffle()
        }
    }

    val overlaySnapshot = remember(
        playbackState.isControlsLocked,
        isFullViewport,
        playbackState.orientationMode,
        playbackState.isPlaying,
        pipSupported,
        item.title,
        playbackState.playbackSpeed,
        playbackState.aspectRatio,
        playbackState.repeatMode,
        playbackState.shuffleEnabled,
        subtitleState.activeExternalOption,
        playbackState.selectedEmbeddedSubtitleId
    ) {
        PlayerOverlayStateSnapshot(
            isLocked = playbackState.isControlsLocked,
            isFullscreen = isFullViewport,
            orientationMode = playbackState.orientationMode,
            isPlaying = playbackState.isPlaying,
            pipSupported = pipSupported,
            title = item.title,
            speed = playbackState.playbackSpeed,
            aspectRatio = playbackState.aspectRatio,
            repeatMode = playbackState.repeatMode,
            shuffleEnabled = playbackState.shuffleEnabled,
            hasActiveSubtitles = subtitleState.activeExternalOption != null ||
                playbackState.selectedEmbeddedSubtitleId != null
        )
    }

    val durationFallback = item.durationMs.coerceAtLeast(1L)
    val seekFractionHandler: (Float) -> Unit = { frac ->
        val dur = viewModel.playback.progressState.value.durationMs.takeIf { it > 0L } ?: durationFallback
        viewModel.playback.seekTo((frac.coerceIn(0f, 1f) * dur).toLong())
        draggingProgress = false
        interactionNonce++
    }

    if (isInPipMode) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black)
                .testTag("video_pip_surface")
        ) {
            resolvedPlayerSurface(player, AspectRatioFrameLayout.RESIZE_MODE_FIT, keepScreenOn, 1f)
            VideoSubtitleCueLayer(
                progressStateFlow = viewModel.playbackProgressState,
                cues = subtitleState.activeCues,
                style = settings.subtitleStyle,
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    val swipeDownRule = settings.gestures.ruleFor(com.example.domain.model.GestureId.VIDEO_SWIPE_DOWN)
    val fullscreenDownMinimizes = swipeDownRule.enabled &&
        settings.gestures.masterEnabled &&
        swipeDownRule.action == GestureAction.MINIMIZE_TO_MINI_PLAYER
    val backdropRevealAlpha = if (!isFullViewport || fullscreenDownMinimizes) {
        (1f - downMinimizeProgress * 1.15f).coerceIn(0f, 1f)
    } else {
        (1f - downMinimizeProgress * 0.38f).coerceIn(0.62f, 1f)
    }
    val topBarInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Top)

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { sz ->
                if (sz.height > 0) viewportContainerHeightPx = sz.height.toFloat()
            }
    ) {
        // Progressive backdrop so dragging down naturally reveals the Library underneath
        AmbientLightingBackdrop(
            primaryColor = glowPrimary,
            secondaryColor = glowSecondary,
            config = settings.ambient.copy(enabled = ambientVideoEnabled),
            overridePosition = if (isFullViewport) AmbientPosition.SURROUND else AmbientPosition.BEHIND,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = backdropRevealAlpha }
                .background(if (isFullViewport) Color(0xFF03050B) else tokens.background)
        ) {}

        if (isFullViewport) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (effectiveDragOffsetY > 0f) {
                            if (fullscreenDownMinimizes) {
                                val targetTy = viewportContainerHeightPx * 0.56f
                                translationY = downMinimizeProgress * targetTy
                                translationX = downMinimizeProgress * with(density) { 14.dp.toPx() }
                                val scale = (1f - downMinimizeProgress * 0.62f).coerceIn(0.32f, 1f)
                                scaleX = scale
                                scaleY = scale
                                transformOrigin = TransformOrigin(0.08f, 0.12f)
                            } else {
                                translationY = effectiveDragOffsetY * 0.35f
                                val shrink = (1f - (effectiveDragOffsetY / 2000f)).coerceIn(0.84f, 1f)
                                scaleX = shrink
                                scaleY = shrink
                            }
                        }
                    }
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
                val dynamicCorner = if (fullscreenDownMinimizes && downMinimizeProgress > 0f) {
                    (fullscreenCorner.value + downMinimizeProgress * 18f).dp
                } else {
                    fullscreenCorner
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
                        .clip(RoundedCornerShape(dynamicCorner))
                        .then(
                            if (ambientVideoEnabled && targetAspect != containerAspect) {
                                Modifier.border(
                                    1.dp,
                                    glowPrimary.copy(alpha = 0.35f),
                                    RoundedCornerShape(dynamicCorner)
                                )
                            } else Modifier
                        )
                        .background(Color.Black.copy(alpha = 0.88f))
                ) {
                    resolvedPlayerSurface(player, resizeMode, keepScreenOn, pinchZoomScale)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !playbackState.hasRenderedFirstFrame && item.type == MediaType.VIDEO,
                        exit = fadeOut(tween(150))
                    ) {
                        AsyncImage(
                            model = posterImageRequest,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                VideoGestureOverlay(
                    gesturesConfig = settings.gestures,
                    legacySwipeEnabled = settings.playerPrefs.swipeGesturesEnabled,
                    legacyDoubleTapSec = settings.playerPrefs.doubleTapSeekSeconds,
                    isControlsLocked = playbackState.isControlsLocked,
                    isFullscreen = true,
                    positionProvider = { viewModel.playback.progressState.value.currentPositionMs },
                    durationProvider = {
                        viewModel.playback.progressState.value.durationMs
                            .takeIf { it > 0L } ?: durationFallback
                    },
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
                        if (totalY > 0f) {
                            isActivelyDraggingVertical = true
                            dragTransitionOffsetY = totalY.coerceAtLeast(0f)
                        }
                    },
                    onCenterVerticalDragEnd = { totalDeltaY, velocityY, swipeUpRule, swipeDownRule ->
                        isActivelyDraggingVertical = false
                        dragTransitionOffsetY = 0f
                        if (playbackState.isControlsLocked) return@VideoGestureOverlay
                        val downThreshold = swipeDownRule.effectiveSwipeDistancePx(density.density)
                        if (VideoMinimizeGestureMath.shouldCommitMinimize(totalDeltaY, velocityY, downThreshold, viewportContainerHeightPx)) {
                            if (swipeDownRule.enabled && settings.gestures.masterEnabled) {
                                when {
                                    swipeDownRule.action == GestureAction.MINIMIZE_TO_MINI_PLAYER ->
                                        viewModel.playback.minimizeToMiniPlayer()
                                    swipeDownRule.action == GestureAction.ENTER_PIP ->
                                        if (pipSupported) onEnterPip() else viewModel.playback.minimizeToMiniPlayer()
                                    swipeDownRule.action == GestureAction.EXIT_FULLSCREEN && isLandscape ->
                                        viewModel.playback.setOrientationMode(PlayerOrientationMode.PORTRAIT)
                                    else -> executeVideoGestureAction(swipeDownRule.action, swipeDownRule, 1f)
                                }
                            } else if (isLandscape) {
                                viewModel.playback.setOrientationMode(PlayerOrientationMode.PORTRAIT)
                            } else {
                                viewModel.playback.setFullscreen(false)
                            }
                        } else if (totalDeltaY < -swipeUpRule.effectiveSwipeDistancePx(density.density) || velocityY < -680f) {
                            if (swipeUpRule.enabled && settings.gestures.masterEnabled) {
                                executeVideoGestureAction(swipeUpRule.action, swipeUpRule, -1f)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                VideoSubtitleCueLayer(
                    progressStateFlow = viewModel.playbackProgressState,
                    cues = subtitleState.activeCues,
                    style = settings.subtitleStyle,
                    modifier = Modifier.fillMaxSize()
                )

                if (playbackState.isBuffering) {
                    CircularProgressIndicator(
                        color = glowPrimary,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                gestureHudText?.let { hud ->
                    GestureHudPill(text = hud, modifier = Modifier.align(Alignment.Center))
                }

                CustomizablePlayerControls(
                    visible = controlsVisible && downMinimizeProgress < 0.08f,
                    config = settings.videoPlayerCustomization,
                    overlayState = overlaySnapshot,
                    progressStateFlow = viewModel.playbackProgressState,
                    fallbackDurationMs = durationFallback,
                    glowPrimary = glowPrimary,
                    onAction = dispatchPlayerOverlayAction,
                    onSeekPreviewFraction = {
                        draggingProgress = true
                        interactionNonce++
                    },
                    onSeekCommitFraction = seekFractionHandler,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(topBarInsets)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                val standardContainerAspect = naturalAspectRatio.coerceIn(1.1f, 1.88f)
                val dragCornerDp = (downMinimizeProgress * 18f).coerceIn(0f, 16f).dp
                val upNextAlpha = (1f - downMinimizeProgress * 2.2f).coerceIn(0f, 1f)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(standardContainerAspect)
                        .graphicsLayer {
                            when {
                                effectiveDragOffsetY > 0f -> {
                                    val targetTy = (viewportContainerHeightPx * 0.56f).coerceAtLeast(240f)
                                    translationY = downMinimizeProgress * targetTy
                                    translationX = downMinimizeProgress * with(density) { 14.dp.toPx() }
                                    val shrink = (1f - downMinimizeProgress * 0.62f).coerceIn(0.32f, 1f)
                                    scaleX = shrink
                                    scaleY = shrink
                                    transformOrigin = TransformOrigin(0.08f, 0.0f)
                                }
                                effectiveDragOffsetY < 0f -> {
                                    val expandFactor = (1f + (-effectiveDragOffsetY / 1600f)).coerceIn(1f, 1.08f)
                                    scaleX = expandFactor
                                    scaleY = expandFactor
                                }
                            }
                        }
                        .onGloballyPositioned { coords ->
                            val b = coords.boundsInWindow()
                            onVideoBoundsChanged(Rect(b.left.toInt(), b.top.toInt(), b.right.toInt(), b.bottom.toInt()))
                        }
                        .clip(RoundedCornerShape(dragCornerDp))
                        .background(Color.Black)
                ) {
                    resolvedPlayerSurface(player, resizeMode, keepScreenOn, pinchZoomScale)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !playbackState.hasRenderedFirstFrame && item.type == MediaType.VIDEO,
                        exit = fadeOut(tween(150))
                    ) {
                        AsyncImage(
                            model = posterImageRequest,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    VideoGestureOverlay(
                        gesturesConfig = settings.gestures,
                        legacySwipeEnabled = settings.playerPrefs.swipeGesturesEnabled,
                        legacyDoubleTapSec = settings.playerPrefs.doubleTapSeekSeconds,
                        isControlsLocked = playbackState.isControlsLocked,
                        isFullscreen = false,
                        positionProvider = { viewModel.playback.progressState.value.currentPositionMs },
                        durationProvider = {
                            viewModel.playback.progressState.value.durationMs
                                .takeIf { it > 0L } ?: durationFallback
                        },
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
                            isActivelyDraggingVertical = true
                            dragTransitionOffsetY = if (totalY < 0f) {
                                totalY.coerceAtLeast(-220f)
                            } else {
                                totalY.coerceAtLeast(0f)
                            }
                        },
                        onCenterVerticalDragEnd = { totalDeltaY, velocityY, swipeUpRule, swipeDownRule ->
                            isActivelyDraggingVertical = false
                            dragTransitionOffsetY = 0f
                            if (playbackState.isControlsLocked) return@VideoGestureOverlay
                            val upThreshold = swipeUpRule.effectiveSwipeDistancePx(density.density)
                            val downThreshold = swipeDownRule.effectiveSwipeDistancePx(density.density)
                            if (VideoMinimizeGestureMath.shouldCommitMinimize(totalDeltaY, velocityY, downThreshold, viewportContainerHeightPx)) {
                                if (swipeDownRule.enabled && settings.gestures.masterEnabled && swipeDownRule.action == GestureAction.ENTER_PIP) {
                                    if (pipSupported) onEnterPip() else viewModel.playback.minimizeToMiniPlayer()
                                } else if (swipeDownRule.enabled && settings.gestures.masterEnabled && swipeDownRule.action == GestureAction.NONE) {
                                    // Respect explicit user disable of downward swipe
                                } else {
                                    viewModel.playback.minimizeToMiniPlayer()
                                }
                            } else if (totalDeltaY < -upThreshold || velocityY < -650f) {
                                if (swipeUpRule.enabled && settings.gestures.masterEnabled) {
                                    executeVideoGestureAction(swipeUpRule.action, swipeUpRule, -1f)
                                } else {
                                    viewModel.playback.setFullscreen(true)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    VideoSubtitleCueLayer(
                        progressStateFlow = viewModel.playbackProgressState,
                        cues = subtitleState.activeCues,
                        style = settings.subtitleStyle,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (playbackState.isBuffering) {
                        CircularProgressIndicator(
                            color = glowPrimary,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    gestureHudText?.let { hud ->
                        GestureHudPill(text = hud, modifier = Modifier.align(Alignment.Center))
                    }

                    CustomizablePlayerControls(
                        visible = controlsVisible && downMinimizeProgress < 0.08f,
                        config = settings.videoPlayerCustomization,
                        overlayState = overlaySnapshot,
                        progressStateFlow = viewModel.playbackProgressState,
                        fallbackDurationMs = durationFallback,
                        glowPrimary = glowPrimary,
                        onAction = dispatchPlayerOverlayAction,
                        onSeekPreviewFraction = {
                            draggingProgress = true
                            interactionNonce++
                        },
                        onSeekCommitFraction = seekFractionHandler,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                AmbientLightingBackdrop(
                    primaryColor = glowPrimary,
                    secondaryColor = glowSecondary,
                    config = settings.ambient.copy(enabled = ambientVideoEnabled),
                    overridePosition = AmbientPosition.TOP,
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            alpha = upNextAlpha
                            translationY = downMinimizeProgress * 84f
                        }
                ) {
                    val upcomingQueue = remember(playbackState.queue, playbackState.currentIndex, item.mediaKey) {
                        if (playbackState.currentIndex in playbackState.queue.indices) {
                            playbackState.queue.drop(playbackState.currentIndex + 1)
                        } else {
                            playbackState.queue.filter { it.mediaKey != item.mediaKey }
                        }
                    }

                    UpNextVideoList(
                        item = item,
                        playbackState = playbackState,
                        subtitleState = subtitleState,
                        settings = settings,
                        upcomingQueue = upcomingQueue,
                        ambientEngine = viewModel.ambientEngine,
                        glowPrimary = glowPrimary,
                        pipSupported = pipSupported,
                        onActionBarItemClick = { actionId ->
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
                        },
                        onOpenActionBarSettings = onOpenActionBarSettings,
                        onOpenSubtitles = onOpenSubtitles,
                        onOpenAudioTracks = { audioTrackDialogOpen = true },
                        onCycleRepeat = { viewModel.playback.cycleRepeatMode() },
                        onCycleAspect = {
                            pinchZoomScale = 1f
                            viewModel.playback.cycleAspectRatio()
                        },
                        onToggleOrientation = toggleOrientationWithPrefs,
                        onEnterPip = onEnterPip,
                        onSelectSpeed = { spd -> viewModel.playback.setPlaybackSpeed(spd) },
                        onToggleShuffle = { viewModel.playback.toggleShuffle() },
                        onOpenQueue = onOpenQueue,
                        onOpenCustomizePlayer = onOpenCustomizePlayer,
                        onPlayRecommendation = { nextVideo -> viewModel.playRecommendation(nextVideo) }
                    )
                }
            }
        }
    }

    if (speedDialogOpen) {
        val presets = remember(settings.videoPlayerCustomization) {
            settings.videoPlayerCustomization.resolvedSpeedPresets()
        }
        AlertDialog(
            onDismissRequest = { speedDialogOpen = false },
            title = { Text("Playback Speed") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEach { spd ->
                        GlassChip(
                            label = "${spd}x",
                            selected = kotlin.math.abs(playbackState.playbackSpeed - spd) < 0.02f,
                            onClick = {
                                viewModel.playback.setPlaybackSpeed(spd)
                                speedDialogOpen = false
                                interactionNonce++
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { speedDialogOpen = false }) { Text("Close") }
            }
        )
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
private fun VideoSubtitleCueLayer(
    progressStateFlow: StateFlow<PlaybackProgressState>,
    cues: List<SubtitleCue>,
    style: SubtitleStyleConfig,
    modifier: Modifier = Modifier
) {
    if (cues.isEmpty()) return
    val progress by progressStateFlow.collectAsStateWithLifecycle()
    val cueText = remember(cues, progress.currentPositionMs, style.delayMs) {
        SubtitleCueParser.findActiveCueText(
            cues = cues,
            positionMs = progress.currentPositionMs,
            delayMs = style.delayMs
        )
    } ?: return

    SubtitleOverlayText(
        text = cueText,
        style = style,
        modifier = modifier
    )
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
