package com.example.ui

import android.app.Activity
import android.graphics.Rect
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import com.example.ambient.AmbientPalette
import com.example.ambient.rememberMediaAmbientPalette
import com.example.ambient.rememberResolvedAmbientColors
import com.example.ambient.AmbientColorEngine
import com.example.domain.model.AmbientLightingConfig
import com.example.domain.model.GesturePreferencesConfig
import com.example.domain.model.AudioModePreferences
import com.example.domain.model.MediaItemModel
import com.example.domain.model.MediaType
import com.example.domain.model.PlayerOrientationMode
import com.example.playback.PlaybackProgressState
import com.example.playback.PlayerDisplayMode
import com.example.ui.audio.AudioScreen
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.DiabloStartupOverlay
import com.example.ui.components.DiabloStartupSessionGate
import com.example.ui.components.FloatingGlassNavBar
import com.example.ui.components.GlassNavigationRail
import com.example.ui.components.GlassPillButton
import com.example.ui.components.LuminaTab
import com.example.ui.components.MediaFileInfoDialog
import com.example.ui.library.LibraryScreen
import com.example.ui.miniplayer.AudioMiniPlayer
import com.example.ui.miniplayer.SharedVideoSurfaceSlot
import com.example.ui.miniplayer.VideoMiniPlayer
import com.example.ui.player.AudioModeScreen
import com.example.ui.player.QueueBottomSheet
import com.example.ui.player.SubtitleManagerSheet
import com.example.ui.player.VideoPlayerScreen
import com.example.ui.playlists.PlaylistsScreen
import com.example.ui.search.UniversalSearchOverlay
import com.example.ui.settings.SettingsDestination
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.LuminaTheme
import com.example.ui.videos.VideosScreen
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

@OptIn(UnstableApi::class)
@Composable
fun LuminaRootApp(
    viewModel: LuminaViewModel,
    isInPipMode: Boolean = false,
    allowColdStartupAnimation: Boolean = true,
    onEnterPip: () -> Unit = {},
    onVideoBoundsChanged: (Rect) -> Unit = {}
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val isSearchOpen by viewModel.isUniversalSearchOpen.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val addToPlaylistTarget by viewModel.addToPlaylistTarget.collectAsStateWithLifecycle()
    val infoDialogTarget by viewModel.infoDialogTarget.collectAsStateWithLifecycle()
    val confirmDeleteTarget by viewModel.confirmDeleteTarget.collectAsStateWithLifecycle()
    val pendingDeleteSender by viewModel.pendingDeleteSender.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val permissions by viewModel.permissionsState.collectAsStateWithLifecycle()

    var headerAmbientPalette by remember { mutableStateOf(AmbientPalette.Default) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showSubtitleSheet by remember { mutableStateOf(false) }
    var requestedPermissionsOnLaunch by remember { mutableStateOf(false) }
    var requestedSettingsDest by remember { mutableStateOf<SettingsDestination?>(null) }
    var showColdStartupOverlay by remember {
        val shouldShow = allowColdStartupAnimation &&
            !DiabloStartupSessionGate.hasPlayedColdStart &&
            settings.startupAnimation.enabled
        if (shouldShow) DiabloStartupSessionGate.hasPlayedColdStart = true
        mutableStateOf(shouldShow)
    }

    val libraryListState = rememberLazyListState()
    val libraryFilterRowState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Single shared PlayerView surface seamlessly transferred between Full Video, Mini-Player, and OS PiP.
    val sharedPlayerSurface: SharedVideoSurfaceSlot = remember {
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

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.onPermissionsResult()
    }

    val deleteSenderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val item = pendingDeleteSender?.second
        viewModel.consumePendingDeleteSender()
        if (item != null) {
            viewModel.onSystemDeleteResult(result.resultCode == Activity.RESULT_OK, item)
        }
    }

    LaunchedEffect(pendingDeleteSender) {
        val pending = pendingDeleteSender ?: return@LaunchedEffect
        deleteSenderLauncher.launch(IntentSenderRequest.Builder(pending.first).build())
    }

    LaunchedEffect(Unit) {
        if (!permissions.hasAllMediaPermissions && !requestedPermissionsOnLaunch) {
            requestedPermissionsOnLaunch = true
            permissionLauncher.launch(
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    arrayOf(
                        android.Manifest.permission.READ_MEDIA_VIDEO,
                        android.Manifest.permission.READ_MEDIA_AUDIO,
                        android.Manifest.permission.POST_NOTIFICATIONS
                    )
                } else {
                    arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)
                }
            )
        } else if (settings.libraryPrefs.autoScanOnLaunch) {
            viewModel.scheduleBackgroundSync()
        }
    }

    LaunchedEffect(snackbarMsg) {
        val msg = snackbarMsg ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    val enabledKeys = settings.navBar.resolvedTabKeys()
    val effectiveTab = if (selectedTab.routeKey in enabledKeys) {
        selectedTab
    } else {
        LuminaTab.entries.firstOrNull { it.routeKey == enabledKeys.first() } ?: LuminaTab.LIBRARY
    }
    LaunchedEffect(enabledKeys, selectedTab) {
        if (selectedTab != effectiveTab) {
            viewModel.selectTab(effectiveTab)
        }
    }

    val showSystemStatusBar = settings.systemUiPrefs.showSystemStatusBar
    val isVideoFullViewport = playbackState.displayMode == PlayerDisplayMode.FULL_VIDEO &&
        playbackState.currentItem != null &&
        (playbackState.isFullscreen || playbackState.orientationMode == PlayerOrientationMode.LANDSCAPE)

    LaunchedEffect(showSystemStatusBar, isInPipMode, isVideoFullViewport, playbackState.displayMode) {
        val window = activity?.window ?: return@LaunchedEffect
        if (!isInPipMode && !isVideoFullViewport) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.show(WindowInsetsCompat.Type.navigationBars())
            if (showSystemStatusBar) {
                controller.show(WindowInsetsCompat.Type.statusBars())
            } else {
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.statusBars())
            }
        }
    }

    val safMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.openExternalUri(uri)
        }
    }

    val openSafPicker: () -> Unit = {
        safMediaLauncher.launch(arrayOf("video/*", "audio/*"))
    }

    val activePlaybackPalette = rememberMediaAmbientPalette(
        item = playbackState.currentItem,
        engine = viewModel.ambientEngine,
        fallbackTheme = settings.theme
    )
    val effectiveBasePalette = if (playbackState.currentItem != null) activePlaybackPalette else headerAmbientPalette

    val cappedAmbient = remember(settings.ambient, settings.performance.ambientIntensityCap) {
        settings.ambient.copy(
            intensity = settings.ambient.intensity.coerceAtMost(settings.performance.ambientIntensityCap)
        )
    }

    LuminaTheme(
        themeConfig = settings.theme,
        ambientPrimary = effectiveBasePalette.primary,
        ambientSecondary = effectiveBasePalette.secondary
    ) {
        val tokens = LocalGlassTokens.current

        // Pure Picture-in-Picture rendering without app chrome
        if (isInPipMode && playbackState.currentItem != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                VideoPlayerScreen(
                    viewModel = viewModel,
                    isInPipMode = true,
                    onEnterPip = onEnterPip,
                    onVideoBoundsChanged = onVideoBoundsChanged,
                    onOpenQueue = {},
                    onOpenSubtitles = {},
                    sharedPlayerSurface = sharedPlayerSurface,
                    showSystemStatusBar = showSystemStatusBar
                )
            }
            return@LuminaTheme
        }

        val (navAmbientPrimary, navAmbientSecondary) = rememberResolvedAmbientColors(
            extracted = effectiveBasePalette,
            ambientConfig = cappedAmbient,
            themeConfig = settings.theme
        )

        val currentItem = playbackState.currentItem
        val isAudioMini = currentItem != null &&
            (playbackState.preferAudioModeOnExpand || currentItem.type == MediaType.AUDIO)
        val showAudioMini = playbackState.displayMode == PlayerDisplayMode.MINI_PLAYER &&
            currentItem != null &&
            isAudioMini &&
            !playbackState.audioMiniBannerDismissed
        val showRestoreMiniPill = playbackState.displayMode == PlayerDisplayMode.MINI_PLAYER &&
            currentItem != null &&
            isAudioMini &&
            playbackState.audioMiniBannerDismissed
        val showVideoMini = playbackState.displayMode == PlayerDisplayMode.MINI_PLAYER &&
            currentItem != null &&
            !isAudioMini
        val showFullVideo = playbackState.displayMode == PlayerDisplayMode.FULL_VIDEO &&
            currentItem != null

        val audioDockExtraHeight = when {
            showAudioMini -> (settings.audioModePrefs.miniPlayerHeightDp + 16f).dp
            showRestoreMiniPill -> 48.dp
            else -> 0.dp
        }
        val videoDockExtraHeight = if (showVideoMini) 80.dp else 0.dp

        val durationScale = settings.performance.animationQuality.durationScale
        val smoothTransitions = settings.performance.smoothOpeningTransitions
        val videoEnter = if (smoothTransitions) {
            val animMs = (280f * durationScale).roundToInt().coerceIn(110, 340)
            scaleIn(
                initialScale = 0.92f,
                animationSpec = tween(animMs, easing = FastOutSlowInEasing)
            ) + slideInVertically(
                initialOffsetY = { it / 8 },
                animationSpec = tween(animMs, easing = FastOutSlowInEasing)
            ) + fadeIn(tween(animMs))
        } else {
            fadeIn(tween(90))
        }
        val videoExit = if (smoothTransitions) {
            val animMs = (220f * durationScale).roundToInt().coerceIn(90, 260)
            scaleOut(
                targetScale = 0.94f,
                animationSpec = tween(animMs, easing = FastOutSlowInEasing)
            ) + slideOutVertically(
                targetOffsetY = { it / 8 },
                animationSpec = tween(animMs, easing = FastOutSlowInEasing)
            ) + fadeOut(tween(animMs))
        } else {
            fadeOut(tween(80))
        }

        val miniEnter = slideInVertically(
            initialOffsetY = { it / 2 },
            animationSpec = spring(dampingRatio = 0.80f, stiffness = 420f)
        ) + fadeIn(tween((220f * durationScale).roundToInt().coerceIn(80, 260)))
        val miniExit = slideOutVertically(targetOffsetY = { it / 2 }) +
            fadeOut(tween((180f * durationScale).roundToInt().coerceIn(80, 220)))

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.background)
        ) {
            val isExpandedScreen = maxWidth >= 840.dp
            val navBarReserve = if (isExpandedScreen) 16.dp else (settings.navBar.barHeightDp + 28f).dp
            val bottomPaddingForNav = navBarReserve + audioDockExtraHeight + videoDockExtraHeight

            Row(modifier = Modifier.fillMaxSize()) {
                if (isExpandedScreen) {
                    GlassNavigationRail(
                        selectedTab = effectiveTab,
                        onSelectTab = { viewModel.selectTab(it) },
                        navConfig = settings.navBar,
                        accentColor = navAmbientPrimary,
                        modifier = Modifier.fillMaxHeight()
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (effectiveTab) {
                        LuminaTab.LIBRARY -> LibraryScreen(
                            viewModel = viewModel,
                            onOpenSearch = { viewModel.openUniversalSearch(true) },
                            onOpenSafMedia = openSafPicker,
                            onHeaderAmbientChanged = { headerAmbientPalette = it },
                            bottomContentPadding = bottomPaddingForNav,
                            listState = libraryListState,
                            filterRowState = libraryFilterRowState
                        )
                        LuminaTab.VIDEOS -> VideosScreen(
                            viewModel = viewModel,
                            onOpenSearch = { viewModel.openUniversalSearch(true) },
                            onOpenSafMedia = openSafPicker,
                            bottomContentPadding = bottomPaddingForNav
                        )
                        LuminaTab.AUDIO -> AudioScreen(
                            viewModel = viewModel,
                            onOpenSearch = { viewModel.openUniversalSearch(true) },
                            onOpenSafMedia = openSafPicker,
                            bottomContentPadding = bottomPaddingForNav
                        )
                        LuminaTab.PLAYLISTS -> PlaylistsScreen(
                            viewModel = viewModel,
                            bottomContentPadding = bottomPaddingForNav
                        )
                        LuminaTab.SETTINGS -> SettingsScreen(
                            viewModel = viewModel,
                            bottomContentPadding = bottomPaddingForNav,
                            requestedDestination = requestedSettingsDest,
                            onConsumedRequestedDestination = { requestedSettingsDest = null }
                        )
                    }

                    // Bottom Dock: Independent Audio / Video Mini-Player above Floating Glass Nav Bar
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                    ) {
                        AnimatedVisibility(
                            visible = showVideoMini,
                            enter = miniEnter,
                            exit = ExitTransition.None
                        ) {
                            currentItem?.let { activeVideo ->
                                Column(
                                    modifier = if (isExpandedScreen) {
                                        Modifier.navigationBarsPadding()
                                    } else {
                                        Modifier
                                    }
                                ) {
                                    VideoMiniPlayerDock(
                                        item = activeVideo,
                                        player = viewModel.playback.playerOrNull,
                                        isPlaying = playbackState.isPlaying,
                                        isBuffering = playbackState.isBuffering,
                                        hasRenderedFirstFrame = playbackState.hasRenderedFirstFrame,
                                        videoWidth = playbackState.videoWidth,
                                        videoHeight = playbackState.videoHeight,
                                        keepScreenOn = settings.playerPrefs.keepScreenOn,
                                        progressStateFlow = viewModel.playbackProgressState,
                                        ambientConfig = cappedAmbient,
                                        ambientEngine = viewModel.ambientEngine,
                                        sharedPlayerSurface = sharedPlayerSurface,
                                        onExpand = { viewModel.playback.expandFromMiniPlayer() },
                                        onTogglePlayPause = { viewModel.playback.togglePlayPause() },
                                        onClose = { viewModel.playback.closeMiniPlayer() }
                                    )
                                    Spacer(modifier = Modifier.height(if (isExpandedScreen) 14.dp else 6.dp))
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = showAudioMini,
                            enter = miniEnter,
                            exit = miniExit
                        ) {
                            playbackState.currentItem?.let { current ->
                                Column {
                                    AudioMiniPlayerDock(
                                        item = current,
                                        isPlaying = playbackState.isPlaying,
                                        progressStateFlow = viewModel.playbackProgressState,
                                        prefs = settings.audioModePrefs,
                                        ambientConfig = cappedAmbient,
                                        ambientEngine = viewModel.ambientEngine,
                                        gesturesConfig = settings.gestures,
                                        onExpand = { viewModel.playback.expandFromMiniPlayer() },
                                        onTogglePlayPause = { viewModel.playback.togglePlayPause() },
                                        onPrevious = { viewModel.playback.previousTrack() },
                                        onNext = { viewModel.playback.nextTrack() },
                                        onClose = {
                                            viewModel.playback.dismissAudioMiniPlayerBanner(
                                                settings.audioModePrefs.miniPlayerDismissKeepsPlayback
                                            )
                                        },
                                        onSeekByMs = { delta -> viewModel.playback.seekBy(delta) },
                                        onOpenQuickSettings = {
                                            requestedSettingsDest = SettingsDestination.AUDIO_MINI_PLAYER
                                            viewModel.selectTab(LuminaTab.SETTINGS)
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                            }
                        }

                        if (showRestoreMiniPill && currentItem != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                GlassPillButton(
                                    onClick = { viewModel.playback.restoreAudioMiniPlayerBanner() },
                                    accent = true,
                                    modifier = Modifier.testTag("restore_audio_mini_banner")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = navAmbientPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (playbackState.isPlaying) {
                                            "Playing: ${currentItem.title}"
                                        } else {
                                            "Show Mini-Player: ${currentItem.title}"
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = tokens.textPrimary
                                    )
                                }
                            }
                        }

                        if (!isExpandedScreen) {
                            FloatingGlassNavBar(
                                selectedTab = effectiveTab,
                                onSelectTab = { viewModel.selectTab(it) },
                                navConfig = settings.navBar,
                                ambientPrimary = navAmbientPrimary,
                                ambientSecondary = navAmbientSecondary,
                                gesturesConfig = settings.gestures
                            )
                        } else if (showAudioMini || showRestoreMiniPill) {
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }
                }
            }

            // Universal Search Overlay
            AnimatedVisibility(
                visible = isSearchOpen,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                UniversalSearchOverlay(
                    viewModel = viewModel,
                    onClose = { viewModel.openUniversalSearch(false) }
                )
            }

            // Full Video Player Overlay — never overlaps VideoMiniPlayer so sharedPlayerSurface stays unique
            if (showFullVideo) {
                val enterScale = remember(currentItem?.mediaKey) {
                    Animatable(if (smoothTransitions) 0.95f else 1f)
                }
                val enterAlpha = remember(currentItem?.mediaKey) {
                    Animatable(if (smoothTransitions) 0.72f else 1f)
                }
                LaunchedEffect(currentItem?.mediaKey, smoothTransitions) {
                    if (smoothTransitions) {
                        val animMs = (220f * durationScale).roundToInt().coerceIn(80, 260)
                        enterScale.animateTo(1f, tween(animMs, easing = FastOutSlowInEasing))
                    } else {
                        enterScale.snapTo(1f)
                    }
                }
                LaunchedEffect(currentItem?.mediaKey, smoothTransitions) {
                    if (smoothTransitions) {
                        val animMs = (180f * durationScale).roundToInt().coerceIn(70, 220)
                        enterAlpha.animateTo(1f, tween(animMs, easing = FastOutSlowInEasing))
                    } else {
                        enterAlpha.snapTo(1f)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = enterScale.value
                            scaleY = enterScale.value
                            alpha = enterAlpha.value
                        }
                ) {
                    VideoPlayerScreen(
                        viewModel = viewModel,
                        isInPipMode = false,
                        onEnterPip = onEnterPip,
                        onVideoBoundsChanged = onVideoBoundsChanged,
                        onOpenQueue = { showQueueSheet = true },
                        onOpenSubtitles = { showSubtitleSheet = true },
                        sharedPlayerSurface = sharedPlayerSurface,
                        showSystemStatusBar = showSystemStatusBar,
                        onOpenActionBarSettings = {
                            viewModel.playback.minimizeToMiniPlayer()
                            requestedSettingsDest = SettingsDestination.ACTION_BAR
                            viewModel.selectTab(LuminaTab.SETTINGS)
                        },
                        onOpenCustomizePlayer = {
                            viewModel.playback.minimizeToMiniPlayer()
                            requestedSettingsDest = SettingsDestination.VIDEO_PLAYER_CONTROLS
                            viewModel.selectTab(LuminaTab.SETTINGS)
                        }
                    )
                }
            }

            // Dedicated Audio Mode Overlay
            AnimatedVisibility(
                visible = playbackState.displayMode == PlayerDisplayMode.AUDIO_MODE &&
                    playbackState.currentItem != null,
                enter = videoEnter,
                exit = videoExit
            ) {
                AudioModeScreen(
                    viewModel = viewModel,
                    onOpenQueue = { showQueueSheet = true }
                )
            }

            if (showColdStartupOverlay) {
                DiabloStartupOverlay(
                    config = settings.startupAnimation,
                    onFinished = { showColdStartupOverlay = false }
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 48.dp, start = 16.dp, end = 16.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = tokens.surfaceGlassStrong,
                    contentColor = tokens.textPrimary
                )
            }
        }

        if (showQueueSheet) {
            QueueBottomSheet(
                viewModel = viewModel,
                onDismiss = { showQueueSheet = false }
            )
        }

        if (showSubtitleSheet) {
            SubtitleManagerSheet(
                viewModel = viewModel,
                onDismiss = { showSubtitleSheet = false }
            )
        }

        addToPlaylistTarget?.let { target ->
            AddToPlaylistDialog(
                target = target,
                playlists = playlists,
                onAddToExisting = { playlistId -> viewModel.addToPlaylist(playlistId, target.mediaKey) },
                onCreateAndAdd = { name -> viewModel.createPlaylist(name, listOf(target)) },
                onDismiss = { viewModel.openAddToPlaylistDialog(null) }
            )
        }

        infoDialogTarget?.let { target ->
            MediaFileInfoDialog(
                item = target,
                onDismiss = { viewModel.openInfoDialog(null) }
            )
        }

        confirmDeleteTarget?.let { target ->
            AlertDialog(
                onDismissRequest = { viewModel.cancelDeleteMedia() },
                title = { Text("Delete Media File?") },
                text = {
                    Text("Permanently remove \"${target.title}\" from device storage? This action cannot be undone.")
                },
                confirmButton = {
                    TextButton(
                        onClick = { viewModel.confirmDeleteMedia() },
                        modifier = Modifier.testTag("confirm_delete_media_button")
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.cancelDeleteMedia() }) {
                        Text("Cancel")
                    }
                }
            )
        }

        playbackState.errorMessage?.let { err ->
            AlertDialog(
                onDismissRequest = { viewModel.playback.clearError() },
                title = { Text("Playback Notice") },
                text = { Text(err) },
                confirmButton = {
                    TextButton(onClick = { viewModel.playback.clearError() }) {
                        Text("OK")
                    }
                }
            )
        }
    }
}

@Composable
private fun AudioMiniPlayerDock(
    item: MediaItemModel,
    isPlaying: Boolean,
    progressStateFlow: StateFlow<PlaybackProgressState>,
    prefs: AudioModePreferences,
    ambientConfig: AmbientLightingConfig,
    ambientEngine: AmbientColorEngine,
    gesturesConfig: GesturePreferencesConfig,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    onSeekByMs: (Long) -> Unit,
    onOpenQuickSettings: () -> Unit
) {
    val progress by progressStateFlow.collectAsStateWithLifecycle()
    AudioMiniPlayer(
        item = item,
        isPlaying = isPlaying,
        positionMs = progress.currentPositionMs,
        durationMs = progress.durationMs,
        prefs = prefs,
        ambientConfig = ambientConfig,
        ambientEngine = ambientEngine,
        gesturesConfig = gesturesConfig,
        onExpand = onExpand,
        onTogglePlayPause = onTogglePlayPause,
        onPrevious = onPrevious,
        onNext = onNext,
        onClose = onClose,
        onSeekByMs = onSeekByMs,
        onOpenQuickSettings = onOpenQuickSettings
    )
}

@Composable
private fun VideoMiniPlayerDock(
    item: MediaItemModel,
    player: Player?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    hasRenderedFirstFrame: Boolean,
    videoWidth: Int,
    videoHeight: Int,
    keepScreenOn: Boolean,
    progressStateFlow: StateFlow<PlaybackProgressState>,
    ambientConfig: AmbientLightingConfig,
    ambientEngine: AmbientColorEngine,
    sharedPlayerSurface: SharedVideoSurfaceSlot,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onClose: () -> Unit
) {
    val progress by progressStateFlow.collectAsStateWithLifecycle()
    VideoMiniPlayer(
        item = item,
        player = player,
        isPlaying = isPlaying,
        isBuffering = isBuffering,
        hasRenderedFirstFrame = hasRenderedFirstFrame,
        videoWidth = videoWidth,
        videoHeight = videoHeight,
        keepScreenOn = keepScreenOn,
        progress = progress,
        ambientConfig = ambientConfig,
        ambientEngine = ambientEngine,
        sharedPlayerSurface = sharedPlayerSurface,
        onExpand = onExpand,
        onTogglePlayPause = onTogglePlayPause,
        onClose = onClose
    )
}
