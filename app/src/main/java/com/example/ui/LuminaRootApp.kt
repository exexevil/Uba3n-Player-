package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ambient.AmbientPalette
import com.example.ambient.rememberMediaAmbientPalette
import com.example.ambient.rememberResolvedAmbientColors
import com.example.domain.model.MediaType
import com.example.domain.model.MiniPlayerAnimationStyle
import com.example.domain.model.MiniPlayerSizePreset
import com.example.playback.PlayerDisplayMode
import com.example.ui.audio.AudioScreen
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.FloatingGlassNavBar
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassNavigationRail
import com.example.ui.components.LuminaTab
import com.example.ui.components.MediaFileInfoDialog
import com.example.ui.library.LibraryScreen
import com.example.ui.miniplayer.AudioMiniPlayer
import com.example.ui.miniplayer.FloatingMiniPlayer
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LuminaRootApp(viewModel: LuminaViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val isSearchOpen by viewModel.isUniversalSearchOpen.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val addToPlaylistTarget by viewModel.addToPlaylistTarget.collectAsStateWithLifecycle()
    val infoDialogTarget by viewModel.infoDialogTarget.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val permissions by viewModel.permissionsState.collectAsStateWithLifecycle()
    val showOverlayDialog by viewModel.showOverlayPermissionDialog.collectAsStateWithLifecycle()
    val showQuickMiniSettings by viewModel.showMiniPlayerQuickSettings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val density = LocalDensity.current

    var headerAmbientPalette by remember { mutableStateOf(AmbientPalette.Default) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showSubtitleSheet by remember { mutableStateOf(false) }
    var requestedPermissionsOnLaunch by remember { mutableStateOf(false) }
    var requestedSettingsDest by remember { mutableStateOf<SettingsDestination?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.onPermissionsResult()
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
            viewModel.refreshLibrary()
        }
    }

    LaunchedEffect(snackbarMsg) {
        val msg = snackbarMsg ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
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

    LuminaTheme(
        themeConfig = settings.theme,
        ambientPrimary = effectiveBasePalette.primary,
        ambientSecondary = effectiveBasePalette.secondary
    ) {
        val tokens = LocalGlassTokens.current
        val (navAmbientPrimary, navAmbientSecondary) = rememberResolvedAmbientColors(
            extracted = effectiveBasePalette,
            ambientConfig = settings.ambient,
            themeConfig = settings.theme
        )

        val currentItem = playbackState.currentItem
        val showMiniPlayer = playbackState.displayMode == PlayerDisplayMode.MINI_PLAYER &&
            currentItem != null
        val isAudioMini = currentItem != null &&
            (playbackState.preferAudioModeOnExpand || currentItem.type == MediaType.AUDIO)
        val audioDockExtraHeight = if (showMiniPlayer && isAudioMini) {
            (settings.audioModePrefs.miniPlayerHeightDp + 18f).dp
        } else 0.dp

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.background)
        ) {
            val rootWidthDp = maxWidth.value
            val rootHeightDp = maxHeight.value
            val isExpandedScreen = maxWidth >= 840.dp
            val bottomPaddingForNav = if (isExpandedScreen) audioDockExtraHeight + 16.dp else 94.dp + audioDockExtraHeight
            val topSafeDp = with(density) { WindowInsets.statusBars.getTop(this).toDp().value }.coerceAtLeast(8f)
            val navBottomSafeDp = with(density) { WindowInsets.navigationBars.getBottom(this).toDp().value }
            val bottomSafeDp = (navBottomSafeDp + if (isExpandedScreen) 12f else 90f)

            val miniEnter = when (settings.miniPlayer.animationStyle) {
                MiniPlayerAnimationStyle.SPRING_FLOAT -> slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f)
                ) + fadeIn()
                MiniPlayerAnimationStyle.SLIDE_SMOOTH -> slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = tween(220)
                ) + fadeIn()
                MiniPlayerAnimationStyle.SCALE_FADE -> scaleIn(initialScale = 0.88f) + fadeIn()
            }
            val miniExit = when (settings.miniPlayer.animationStyle) {
                MiniPlayerAnimationStyle.SPRING_FLOAT,
                MiniPlayerAnimationStyle.SLIDE_SMOOTH -> slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
                MiniPlayerAnimationStyle.SCALE_FADE -> scaleOut(targetScale = 0.88f) + fadeOut()
            }

            Row(modifier = Modifier.fillMaxSize()) {
                if (isExpandedScreen) {
                    GlassNavigationRail(
                        selectedTab = selectedTab,
                        onSelectTab = { viewModel.selectTab(it) },
                        accentColor = navAmbientPrimary,
                        modifier = Modifier.fillMaxHeight()
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (selectedTab) {
                        LuminaTab.LIBRARY -> LibraryScreen(
                            viewModel = viewModel,
                            onOpenSearch = { viewModel.openUniversalSearch(true) },
                            onOpenSafMedia = openSafPicker,
                            onHeaderAmbientChanged = { headerAmbientPalette = it },
                            bottomContentPadding = bottomPaddingForNav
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

                    // Bottom Dock: Independent Audio Mini-Player cleanly above Floating Glass Nav Bar
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                    ) {
                        AnimatedVisibility(
                            visible = showMiniPlayer && isAudioMini,
                            enter = miniEnter,
                            exit = miniExit
                        ) {
                            playbackState.currentItem?.let { current ->
                                Column {
                                    AudioMiniPlayer(
                                        item = current,
                                        isPlaying = playbackState.isPlaying,
                                        positionMs = playbackState.currentPositionMs,
                                        durationMs = playbackState.durationMs,
                                        prefs = settings.audioModePrefs,
                                        ambientConfig = settings.ambient,
                                        ambientEngine = viewModel.ambientEngine,
                                        gesturesConfig = settings.gestures,
                                        onExpand = { viewModel.playback.expandFromMiniPlayer() },
                                        onTogglePlayPause = { viewModel.playback.togglePlayPause() },
                                        onPrevious = { viewModel.playback.previousTrack() },
                                        onNext = { viewModel.playback.nextTrack() },
                                        onClose = { viewModel.playback.closeMiniPlayer() },
                                        onSeekByMs = { delta -> viewModel.playback.seekBy(delta) },
                                        onOpenQuickSettings = { viewModel.openMiniPlayerQuickSettings(true) }
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                            }
                        }

                        if (!isExpandedScreen) {
                            FloatingGlassNavBar(
                                selectedTab = selectedTab,
                                onSelectTab = { viewModel.selectTab(it) },
                                navConfig = settings.navBar,
                                ambientPrimary = navAmbientPrimary,
                                ambientSecondary = navAmbientSecondary,
                                gesturesConfig = settings.gestures
                            )
                        } else if (showMiniPlayer && isAudioMini) {
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }
                }
            }

            // Freely Floatable, Resizable Video Mini-Player Overlay
            if (showMiniPlayer && !isAudioMini && currentItem != null) {
                val contentWidthDp = if (isExpandedScreen) (rootWidthDp - 96f).coerceAtLeast(240f) else rootWidthDp
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = if (isExpandedScreen) 96.dp else 0.dp)
                ) {
                    FloatingMiniPlayer(
                        item = currentItem,
                        player = viewModel.playback.playerOrNull,
                        isPlaying = playbackState.isPlaying,
                        positionMs = playbackState.currentPositionMs,
                        durationMs = playbackState.durationMs,
                        config = settings.miniPlayer,
                        ambientConfig = settings.ambient,
                        ambientEngine = viewModel.ambientEngine,
                        gesturesConfig = settings.gestures,
                        availableWidthDp = contentWidthDp,
                        availableHeightDp = rootHeightDp,
                        topSafeDp = topSafeDp,
                        bottomSafeDp = bottomSafeDp,
                        onExpand = { viewModel.playback.expandFromMiniPlayer() },
                        onTogglePlayPause = { viewModel.playback.togglePlayPause() },
                        onClose = { viewModel.playback.closeMiniPlayer() },
                        onPrevious = { viewModel.playback.previousTrack() },
                        onNext = { viewModel.playback.nextTrack() },
                        onFloatOverApps = { viewModel.requestCrossAppFloatingOverlay() },
                        onSeekByMs = { delta -> viewModel.playback.seekBy(delta) },
                        onOpenQuickSettings = { viewModel.openMiniPlayerQuickSettings(true) },
                        onBoundsCommit = { wDp, hDp, xDp, yDp, commitCustom ->
                            viewModel.updateMiniPlayerBounds(
                                widthDp = wDp,
                                heightDp = hDp,
                                posXDp = xDp,
                                posYDp = yDp,
                                commitPresetCustom = commitCustom
                            )
                        }
                    )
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

            // Full Video Player Overlay
            AnimatedVisibility(
                visible = playbackState.displayMode == PlayerDisplayMode.FULL_VIDEO &&
                    playbackState.currentItem != null,
                enter = slideInVertically(initialOffsetY = { it / 3 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 3 }) + fadeOut()
            ) {
                VideoPlayerScreen(
                    viewModel = viewModel,
                    onOpenQueue = { showQueueSheet = true },
                    onOpenSubtitles = { showSubtitleSheet = true },
                    onOpenActionBarSettings = {
                        viewModel.playback.minimizeToMiniPlayer()
                        requestedSettingsDest = SettingsDestination.ACTION_BAR
                        viewModel.selectTab(LuminaTab.SETTINGS)
                    }
                )
            }

            // Dedicated Audio Mode Overlay
            AnimatedVisibility(
                visible = playbackState.displayMode == PlayerDisplayMode.AUDIO_MODE &&
                    playbackState.currentItem != null,
                enter = slideInVertically(initialOffsetY = { it / 3 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 3 }) + fadeOut()
            ) {
                AudioModeScreen(
                    viewModel = viewModel,
                    onOpenQueue = { showQueueSheet = true }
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

        if (showQuickMiniSettings) {
            val mp = settings.miniPlayer
            AlertDialog(
                onDismissRequest = { viewModel.openMiniPlayerQuickSettings(false) },
                title = { Text("Mini-Player Quick Settings") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Auto-Hide Controls (${mp.resolvedAutoHideDelayMs()} ms)")
                            Switch(
                                checked = mp.autoHideControlsEnabled,
                                onCheckedChange = { viewModel.updateMiniPlayer(mp.copy(autoHideControlsEnabled = it)) }
                            )
                        }
                        Text("Size Preset")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                MiniPlayerSizePreset.COMPACT,
                                MiniPlayerSizePreset.SMALL,
                                MiniPlayerSizePreset.MEDIUM,
                                MiniPlayerSizePreset.LARGE
                            ).forEach { preset ->
                                GlassChip(
                                    label = preset.displayName,
                                    selected = mp.sizePreset == preset,
                                    onClick = { viewModel.updateMiniPlayer(mp.copy(sizePreset = preset)) }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Lock Aspect Ratio")
                            Switch(
                                checked = mp.aspectRatioLocked,
                                onCheckedChange = { viewModel.updateMiniPlayer(mp.copy(aspectRatioLocked = it)) }
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.openMiniPlayerQuickSettings(false)
                            requestedSettingsDest = SettingsDestination.MINI_PLAYER
                            viewModel.selectTab(LuminaTab.SETTINGS)
                        }
                    ) {
                        Text("Full Settings")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.openMiniPlayerQuickSettings(false) }) {
                        Text("Done")
                    }
                }
            )
        }

        if (showOverlayDialog) {
            AlertDialog(
                onDismissRequest = { viewModel.dismissOverlayPermissionDialog(grantedNavigationStarted = false) },
                title = { Text("Allow Floating Video Overlay") },
                text = {
                    Text(
                        "Lumina uses Android's \"Display over other apps\" permission to keep a draggable mini video window floating above other apps when you switch away. You can revoke this anytime in Settings."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.dismissOverlayPermissionDialog(grantedNavigationStarted = true)
                            runCatching {
                                context.startActivity(viewModel.overlayManager.buildOverlayPermissionIntent())
                            }
                        }
                    ) {
                        Text("Open Settings")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { viewModel.dismissOverlayPermissionDialog(grantedNavigationStarted = false) }
                    ) {
                        Text("Not Now")
                    }
                }
            )
        }
    }
}
