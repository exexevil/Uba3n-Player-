package com.example.ui.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.util.Rational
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
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import com.example.domain.model.MediaItemModel
import com.example.domain.model.PlaybackActionId
import com.example.domain.model.SubtitleStyleConfig
import com.example.domain.model.VideoAspectRatioMode
import com.example.domain.model.formatDurationMs
import com.example.subtitles.SubtitleCueParser
import com.example.ui.LuminaViewModel
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassPlaybackActionBar
import com.example.ui.components.GlassPillButton
import com.example.ui.components.GlassSurface
import com.example.ui.theme.LocalGlassTokens
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    viewModel: LuminaViewModel,
    onOpenQueue: () -> Unit,
    onOpenSubtitles: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val activity = context as? Activity
    val density = LocalDensity.current

    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val subtitleState by viewModel.subtitleState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val item = playbackState.currentItem ?: return

    var controlsVisible by remember { mutableStateOf(true) }
    var interactionNonce by remember { mutableStateOf(0) }
    var speedMenuOpen by remember { mutableStateOf(false) }
    var audioTrackDialogOpen by remember { mutableStateOf(false) }
    var gestureHudText by remember { mutableStateOf<String?>(null) }
    var draggingProgress by remember { mutableStateOf(false) }
    var sliderVal by remember { mutableFloatStateOf(0f) }
    var dragTransitionOffsetY by remember { mutableFloatStateOf(0f) }

    val extracted = rememberMediaAmbientPalette(item, viewModel.ambientEngine, tokens.config)
    val (glowPrimary, glowSecondary) = rememberResolvedAmbientColors(extracted, settings.ambient, tokens.config)

    // Back button exits portrait immersive fullscreen first, otherwise minimizes smoothly to mini-player
    BackHandler {
        if (playbackState.isFullscreen) {
            viewModel.playback.setFullscreen(false)
        } else {
            viewModel.playback.minimizeToMiniPlayer()
        }
    }

    // Keep playback strictly Portrait; hide system bars when in Portrait Immersive Fullscreen
    DisposableEffect(playbackState.isFullscreen) {
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            if (playbackState.isFullscreen) {
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            val w = activity?.window
            if (w != null) {
                WindowCompat.getInsetsController(w, w.decorView).show(WindowInsetsCompat.Type.systemBars())
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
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
        if (playbackState.isFullscreen) settings.ambient.fullscreenLighting else settings.ambient.videoSpecificLighting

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

    // Single persistent PlayerView instance moved cleanly between standard & immersive portrait containers
    val persistentPlayerSurface = remember {
        movableContentOf<Player?, Int, Boolean> { boundPlayer, targetResizeMode, targetKeepOn ->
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
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    val animatedDragOffset by animateFloatAsState(
        targetValue = dragTransitionOffsetY,
        animationSpec = spring(stiffness = 550f),
        label = "swipeOffset"
    )
    val fullscreenCorner by animateDpAsState(
        targetValue = if (playbackState.isFullscreen && ambientVideoEnabled) 18.dp else 0.dp,
        label = "fullscreenCorner"
    )

    val swipeThresholdUpPx = with(density) { 64.dp.toPx() }
    val swipeThresholdDownPx = with(density) { 80.dp.toPx() }

    val handleCenterVerticalGestureEnd: (Float, Float) -> Unit = { totalDeltaY, velocityY ->
        dragTransitionOffsetY = 0f
        if (!playbackState.isControlsLocked) {
            if (!playbackState.isFullscreen && (totalDeltaY < -swipeThresholdUpPx || velocityY < -650f)) {
                viewModel.playback.setFullscreen(true)
            } else if (playbackState.isFullscreen && (totalDeltaY > swipeThresholdDownPx || velocityY > 680f)) {
                viewModel.playback.minimizeToMiniPlayer()
            }
        }
    }

    AmbientLightingBackdrop(
        primaryColor = glowPrimary,
        secondaryColor = glowSecondary,
        config = settings.ambient.copy(enabled = ambientVideoEnabled),
        overridePosition = if (playbackState.isFullscreen) AmbientPosition.SURROUND else AmbientPosition.BEHIND,
        modifier = modifier
            .fillMaxSize()
            .background(if (playbackState.isFullscreen) Color(0xFF03050B) else tokens.background)
            .graphicsLayer {
                if (playbackState.isFullscreen && animatedDragOffset > 0f) {
                    translationY = animatedDragOffset * 0.45f
                    val shrink = (1f - (animatedDragOffset / 2200f)).coerceIn(0.86f, 1f)
                    scaleX = shrink
                    scaleY = shrink
                }
            }
    ) {
        if (playbackState.isFullscreen) {
            // Portrait Immersive Fullscreen with Dynamic Ambient Surround outside non-matching aspect frames
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("video_immersive_fullscreen")
            ) {
                val frameModifier = when (playbackState.aspectRatio) {
                    VideoAspectRatioMode.FIT -> if (naturalAspectRatio > 0.72f) {
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(naturalAspectRatio)
                    } else {
                        Modifier.fillMaxSize()
                    }
                    VideoAspectRatioMode.SIXTEEN_NINE -> Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                    VideoAspectRatioMode.FOUR_THREE -> Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                    VideoAspectRatioMode.ZOOM,
                    VideoAspectRatioMode.STRETCH -> Modifier.fillMaxSize()
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = if (ambientVideoEnabled && naturalAspectRatio > 0.75f) 8.dp else 0.dp)
                        .then(frameModifier)
                        .clip(RoundedCornerShape(fullscreenCorner))
                        .then(
                            if (ambientVideoEnabled && naturalAspectRatio > 0.75f) {
                                Modifier.border(
                                    1.dp,
                                    glowPrimary.copy(alpha = 0.35f),
                                    RoundedCornerShape(fullscreenCorner)
                                )
                            } else Modifier
                        )
                        .background(Color.Black.copy(alpha = 0.85f))
                ) {
                    persistentPlayerSurface(player, resizeMode, keepScreenOn)
                }

                // Gesture Layer across full immersive surface
                VideoGestureOverlay(
                    gesturesEnabled = settings.playerPrefs.swipeGesturesEnabled && !playbackState.isControlsLocked,
                    doubleTapSeekSec = settings.playerPrefs.doubleTapSeekSeconds,
                    isFullscreen = true,
                    onTap = {
                        controlsVisible = !controlsVisible
                        interactionNonce++
                    },
                    onDoubleTapSeek = { deltaMs ->
                        viewModel.playback.seekBy(deltaMs)
                        gestureHudText = if (deltaMs > 0) "+${deltaMs / 1000}s" else "${deltaMs / 1000}s"
                    },
                    onBrightnessDrag = { delta ->
                        brightnessLevel = (brightnessLevel + delta).coerceIn(0.05f, 1f)
                        activity?.window?.let { w ->
                            val lp = w.attributes
                            lp.screenBrightness = brightnessLevel
                            w.attributes = lp
                        }
                        gestureHudText = "Brightness ${(brightnessLevel * 100).toInt()}%"
                    },
                    onVolumeDrag = { delta ->
                        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                        val step = if (delta > 0.04f) 1 else if (delta < -0.04f) -1 else 0
                        if (step != 0) {
                            val next = (curVol + step).coerceIn(0, maxVol)
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0)
                            gestureHudText = "Volume ${(next * 100) / maxVol}%"
                        }
                    },
                    onCenterVerticalDrag = { totalY ->
                        if (totalY > 0f) {
                            dragTransitionOffsetY = totalY.coerceAtMost(320f)
                        }
                    },
                    onCenterVerticalDragEnd = handleCenterVerticalGestureEnd,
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
                    isFullscreen = true,
                    isPlaying = playbackState.isPlaying,
                    title = item.title,
                    positionMs = if (draggingProgress) (sliderVal * duration).toLong() else playbackState.currentPositionMs,
                    durationMs = duration,
                    progressFraction = progressFraction,
                    speed = playbackState.playbackSpeed,
                    aspectRatio = playbackState.aspectRatio,
                    glowPrimary = glowPrimary,
                    onToggleLock = { viewModel.playback.toggleControlsLocked() },
                    onMinimize = { viewModel.playback.minimizeToMiniPlayer() },
                    onEnterPip = { enterPipMode(activity, videoWidth, videoHeight) },
                    onFloatOverApps = { viewModel.requestCrossAppFloatingOverlay() },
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
                    onCycleAspect = { viewModel.playback.cycleAspectRatio() },
                    onOpenAudioTracks = { audioTrackDialogOpen = true },
                    onOpenSubtitles = onOpenSubtitles,
                    onToggleFullscreen = { viewModel.playback.setFullscreen(false) }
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
                        .background(Color.Black)
                        .graphicsLayer {
                            if (animatedDragOffset < 0f) {
                                val expandFactor = (1f + (-animatedDragOffset / 1600f)).coerceIn(1f, 1.08f)
                                scaleX = expandFactor
                                scaleY = expandFactor
                            }
                        }
                ) {
                    persistentPlayerSurface(player, resizeMode, keepScreenOn)

                    VideoGestureOverlay(
                        gesturesEnabled = settings.playerPrefs.swipeGesturesEnabled && !playbackState.isControlsLocked,
                        doubleTapSeekSec = settings.playerPrefs.doubleTapSeekSeconds,
                        isFullscreen = false,
                        onTap = {
                            controlsVisible = !controlsVisible
                            interactionNonce++
                        },
                        onDoubleTapSeek = { deltaMs ->
                            viewModel.playback.seekBy(deltaMs)
                            gestureHudText = if (deltaMs > 0) "+${deltaMs / 1000}s" else "${deltaMs / 1000}s"
                        },
                        onBrightnessDrag = { delta ->
                            brightnessLevel = (brightnessLevel + delta).coerceIn(0.05f, 1f)
                            activity?.window?.let { w ->
                                val lp = w.attributes
                                lp.screenBrightness = brightnessLevel
                                w.attributes = lp
                            }
                            gestureHudText = "Brightness ${(brightnessLevel * 100).toInt()}%"
                        },
                        onVolumeDrag = { delta ->
                            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                            val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                            val step = if (delta > 0.04f) 1 else if (delta < -0.04f) -1 else 0
                            if (step != 0) {
                                val next = (curVol + step).coerceIn(0, maxVol)
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0)
                                gestureHudText = "Volume ${(next * 100) / maxVol}%"
                            }
                        },
                        onCenterVerticalDrag = { totalY ->
                            if (totalY < 0f) {
                                dragTransitionOffsetY = totalY.coerceAtLeast(-220f)
                            }
                        },
                        onCenterVerticalDragEnd = handleCenterVerticalGestureEnd,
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
                        isPlaying = playbackState.isPlaying,
                        title = item.title,
                        positionMs = if (draggingProgress) (sliderVal * duration).toLong() else playbackState.currentPositionMs,
                        durationMs = duration,
                        progressFraction = progressFraction,
                        speed = playbackState.playbackSpeed,
                        aspectRatio = playbackState.aspectRatio,
                        glowPrimary = glowPrimary,
                        onToggleLock = { viewModel.playback.toggleControlsLocked() },
                        onMinimize = { viewModel.playback.minimizeToMiniPlayer() },
                        onEnterPip = { enterPipMode(activity, videoWidth, videoHeight) },
                        onFloatOverApps = { viewModel.requestCrossAppFloatingOverlay() },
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
                        onCycleAspect = { viewModel.playback.cycleAspectRatio() },
                        onOpenAudioTracks = { audioTrackDialogOpen = true },
                        onOpenSubtitles = onOpenSubtitles,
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
                        // Video Title & Metadata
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

                        // Customizable Translucent Glass Action Bar
                        GlassPlaybackActionBar(
                            item = item,
                            config = settings.actionBar,
                            ambientPrimary = glowPrimary,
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
                                        viewModel.playback.minimizeToMiniPlayer()
                                    }
                                    PlaybackActionId.AUDIO_MODE -> viewModel.playback.switchToAudioMode()
                                    PlaybackActionId.INFO -> viewModel.openInfoDialog(item)
                                }
                            }
                        )

                        // Quick Controls Strip (Subtitles, Audio, Repeat, Aspect, Speed, Float Over Apps)
                        GlassSurface(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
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
                                    onClick = { viewModel.playback.cycleAspectRatio() }
                                )
                                GlassIconButton(
                                    icon = Icons.Rounded.PictureInPictureAlt,
                                    contentDescription = "Float over other apps",
                                    active = settings.miniPlayer.crossAppOverlayEnabled,
                                    onClick = { viewModel.requestCrossAppFloatingOverlay() },
                                    testTag = "player_float_overlay_button"
                                )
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

                        // Up Next Header + Shuffle Toggle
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

                        // YouTube-Inspired Large Thumbnail Up Next Queue List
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
                                        text = "Swipe up on the video for portrait fullscreen, or tap Queue to append more local videos.",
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
    gesturesEnabled: Boolean,
    doubleTapSeekSec: Int,
    isFullscreen: Boolean,
    onTap: () -> Unit,
    onDoubleTapSeek: (Long) -> Unit,
    onBrightnessDrag: (Float) -> Unit,
    onVolumeDrag: (Float) -> Unit,
    onCenterVerticalDrag: (Float) -> Unit,
    onCenterVerticalDragEnd: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .pointerInput(gesturesEnabled, doubleTapSeekSec) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { offset ->
                        if (gesturesEnabled) {
                            if (offset.x < size.width / 2f) {
                                onDoubleTapSeek(-doubleTapSeekSec * 1000L)
                            } else {
                                onDoubleTapSeek(doubleTapSeekSec * 1000L)
                            }
                        }
                    }
                )
            }
            .pointerInput(gesturesEnabled, isFullscreen) {
                if (!gesturesEnabled) return@pointerInput
                val velocityTracker = VelocityTracker()
                var startInCenterZone = false
                var cumulativeY = 0f
                var startX = 0f

                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        velocityTracker.resetTracking()
                        cumulativeY = 0f
                        startX = offset.x
                        val w = size.width.coerceAtLeast(1).toFloat()
                        startInCenterZone = offset.x in (w * 0.22f)..(w * 0.78f)
                    },
                    onVerticalDrag = { change, dragAmount ->
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        cumulativeY += dragAmount
                        if (startInCenterZone) {
                            onCenterVerticalDrag(cumulativeY)
                        } else {
                            val h = size.height.coerceAtLeast(1)
                            val delta = -dragAmount / h.toFloat()
                            if (startX < size.width / 2f) {
                                onBrightnessDrag(delta)
                            } else {
                                onVolumeDrag(delta)
                            }
                        }
                    },
                    onDragEnd = {
                        if (startInCenterZone) {
                            val velY = velocityTracker.calculateVelocity().y
                            onCenterVerticalDragEnd(cumulativeY, velY)
                        }
                    },
                    onDragCancel = {
                        if (startInCenterZone) {
                            onCenterVerticalDragEnd(0f, 0f)
                        }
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
    isPlaying: Boolean,
    title: String,
    positionMs: Long,
    durationMs: Long,
    progressFraction: Float,
    speed: Float,
    aspectRatio: VideoAspectRatioMode,
    glowPrimary: Color,
    onToggleLock: () -> Unit,
    onMinimize: () -> Unit,
    onEnterPip: () -> Unit,
    onFloatOverApps: () -> Unit,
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
                        vertical = if (isFullscreen) 24.dp else 10.dp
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
                            contentDescription = "Minimize player",
                            size = 38.dp,
                            iconSize = 20.dp,
                            tint = Color.White,
                            onClick = onMinimize,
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
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            GlassIconButton(
                                icon = Icons.Rounded.PictureInPictureAlt,
                                contentDescription = "Picture in Picture or Floating Overlay",
                                size = 36.dp,
                                iconSize = 18.dp,
                                tint = Color.White,
                                onClick = onEnterPip
                            )
                        } else {
                            GlassIconButton(
                                icon = Icons.Rounded.PictureInPictureAlt,
                                contentDescription = "Float over other apps",
                                size = 36.dp,
                                iconSize = 18.dp,
                                tint = Color.White,
                                onClick = onFloatOverApps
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

                        GlassIconButton(
                            icon = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                            contentDescription = if (isFullscreen) "Exit portrait fullscreen" else "Enter portrait fullscreen",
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

private fun enterPipMode(activity: Activity?, videoWidth: Int, videoHeight: Int) {
    if (activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    runCatching {
        val w = videoWidth.takeIf { it > 0 } ?: 16
        val h = videoHeight.takeIf { it > 0 } ?: 9
        val ratio = Rational(w, h).coerceIn(Rational(100, 239), Rational(239, 100))
        val params = PictureInPictureParams.Builder()
            .setAspectRatio(ratio)
            .build()
        activity.enterPictureInPictureMode(params)
    }
}
