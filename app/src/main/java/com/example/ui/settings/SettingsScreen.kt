package com.example.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.MediaItemModel
import com.example.domain.model.MediaType
import com.example.domain.model.MiniPlayerPosition
import com.example.domain.model.PlayerOrientationMode
import com.example.domain.model.VideoAspectRatioMode
import com.example.ui.LuminaViewModel
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassSurface
import com.example.ui.miniplayer.AudioMiniPlayer
import com.example.ui.theme.LocalGlassTokens

enum class SettingsDestination(val title: String) {
    HUB("Settings"),
    APPEARANCE("Themes & Glass"),
    AMBIENT("Ambient Lighting"),
    VIDEO_PLAYER("Video Player"),
    GESTURES("Gesture Controls"),
    ACTION_BAR("Playback Action Bar"),
    MINI_PLAYER("Mini-Player"),
    AUDIO_MODE("Audio Mode"),
    SUBTITLES("Subtitles"),
    LIBRARY("Library & Playback"),
    NAVIGATION("Navigation Bar"),
    BACKUP("Backup & Restore"),
    ABOUT("About Lumina")
}

@Composable
fun SettingsScreen(
    viewModel: LuminaViewModel,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier,
    requestedDestination: SettingsDestination? = null,
    onConsumedRequestedDestination: () -> Unit = {}
) {
    val tokens = LocalGlassTokens.current
    var destination by remember { mutableStateOf(SettingsDestination.HUB) }

    LaunchedEffect(requestedDestination) {
        if (requestedDestination != null) {
            destination = requestedDestination
            onConsumedRequestedDestination()
        }
    }

    BackHandler(enabled = destination != SettingsDestination.HUB) {
        destination = SettingsDestination.HUB
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (destination != SettingsDestination.HUB) {
                GlassIconButton(
                    icon = Icons.Rounded.ArrowBack,
                    contentDescription = "Back to settings",
                    onClick = { destination = SettingsDestination.HUB },
                    testTag = "settings_back_button"
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            Text(
                text = destination.title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary
            )
        }

        when (destination) {
            SettingsDestination.HUB -> SettingsHubList(
                onNavigate = { destination = it },
                bottomContentPadding = bottomContentPadding
            )
            SettingsDestination.APPEARANCE -> ThemeCustomizationScreen(viewModel, bottomContentPadding)
            SettingsDestination.AMBIENT -> AmbientCustomizationScreen(viewModel, bottomContentPadding)
            SettingsDestination.GESTURES -> GestureManagerScreen(viewModel, bottomContentPadding)
            SettingsDestination.ACTION_BAR -> ActionBarCustomizationScreen(viewModel, bottomContentPadding)
            SettingsDestination.MINI_PLAYER -> MiniPlayerCustomizationScreen(viewModel, bottomContentPadding)
            SettingsDestination.NAVIGATION -> NavBarCustomizationScreen(viewModel, bottomContentPadding)
            SettingsDestination.VIDEO_PLAYER -> VideoPlayerSettingsView(
                viewModel = viewModel,
                bottomContentPadding = bottomContentPadding,
                onOpenGestures = { destination = SettingsDestination.GESTURES }
            )
            SettingsDestination.AUDIO_MODE -> AudioModeSettingsView(viewModel, bottomContentPadding)
            SettingsDestination.SUBTITLES -> SubtitleSettingsView(viewModel, bottomContentPadding)
            SettingsDestination.LIBRARY -> LibrarySettingsView(viewModel, bottomContentPadding)
            SettingsDestination.BACKUP -> BackupRestoreScreen(viewModel, bottomContentPadding)
            SettingsDestination.ABOUT -> AboutSettingsView(bottomContentPadding)
        }
    }
}

@Composable
private fun SettingsHubList(
    onNavigate: (SettingsDestination) -> Unit,
    bottomContentPadding: Dp
) {
    val entries = listOf(
        Triple(SettingsDestination.APPEARANCE, Icons.Rounded.Palette, "7 glass presets, custom accents & transparency"),
        Triple(SettingsDestination.AMBIENT, Icons.Rounded.AutoAwesome, "Dynamic thumbnail glow, blur, spread & live preview"),
        Triple(SettingsDestination.GESTURES, Icons.Rounded.TouchApp, "Video, mini-player, audio, library & conflict detector"),
        Triple(SettingsDestination.VIDEO_PLAYER, Icons.Rounded.PlayCircle, "Portrait/Landscape default, aspect ratio & PiP"),
        Triple(SettingsDestination.MINI_PLAYER, Icons.Rounded.PictureInPictureAlt, "1.3s auto-hide, free resize, presets, snap & live preview"),
        Triple(SettingsDestination.AUDIO_MODE, Icons.Rounded.Headphones, "Vinyl artwork, backdrop & independent Audio Mini-Player"),
        Triple(SettingsDestination.ACTION_BAR, Icons.Rounded.Tune, "Reorder, toggle, glow, blur & pill sizing"),
        Triple(SettingsDestination.SUBTITLES, Icons.Rounded.ClosedCaption, "Style, timing delay & OpenSubtitles API key"),
        Triple(SettingsDestination.LIBRARY, Icons.Rounded.VideoLibrary, "Card density, badges & hidden media management"),
        Triple(SettingsDestination.NAVIGATION, Icons.Rounded.Navigation, "Floating glass bar style, blur & indicators"),
        Triple(SettingsDestination.BACKUP, Icons.Rounded.Backup, "Local, SAF & Google Drive settings backup"),
        Triple(SettingsDestination.ABOUT, Icons.Rounded.Info, "Lumina architecture & media capabilities")
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 6.dp,
            bottom = bottomContentPadding + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        entries.forEach { (dest, icon, subtitle) ->
            item(key = dest.name) {
                SettingsCategoryRow(
                    title = dest.title,
                    subtitle = subtitle,
                    icon = icon,
                    onClick = { onNavigate(dest) },
                    testTag = "settings_cat_${dest.name.lowercase()}"
                )
            }
        }
    }
}

@Composable
private fun SettingsCategoryRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    val tokens = LocalGlassTokens.current
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tokens.primaryAccent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tokens.primaryAccent, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = tokens.textSecondary)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VideoPlayerSettingsView(
    viewModel: LuminaViewModel,
    bottomContentPadding: Dp,
    onOpenGestures: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val p = settings.playerPrefs

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = bottomContentPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Default Aspect Ratio", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VideoAspectRatioMode.entries.forEach { mode ->
                        GlassChip(
                            label = mode.displayName,
                            selected = p.defaultAspectRatio == mode,
                            onClick = { viewModel.updatePlayerPrefs(p.copy(defaultAspectRatio = mode)) }
                        )
                    }
                }
                Text("Default Playback Speed: ${p.defaultSpeed}x", color = tokens.textPrimary)
                Slider(
                    value = p.defaultSpeed,
                    onValueChange = {
                        val snapped = ((it * 4f).toInt() / 4f).coerceIn(0.5f, 2.0f)
                        viewModel.updatePlayerPrefs(p.copy(defaultSpeed = snapped))
                    },
                    valueRange = 0.5f..2.0f
                )

                Text("Startup Orientation Mode (Portrait is Default)", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlayerOrientationMode.entries.forEach { mode ->
                        GlassChip(
                            label = mode.displayName,
                            selected = p.preferredOrientation == mode,
                            onClick = { viewModel.updatePlayerPrefs(p.copy(preferredOrientation = mode)) }
                        )
                    }
                }
            }
        }

        SettingsToggleCard(
            title = "Remember Orientation Preference",
            subtitle = "Keep last used Portrait/Landscape mode across videos (off = always start Portrait)",
            checked = p.rememberOrientationPreference,
            onCheckedChange = { viewModel.updatePlayerPrefs(p.copy(rememberOrientationPreference = it)) }
        )
        SettingsToggleCard(
            title = "Smart Shuffle Queue",
            subtitle = "Auto-generate a shuffled queue starting from selected video",
            checked = p.smartShuffleEnabled,
            onCheckedChange = { viewModel.updatePlayerPrefs(p.copy(smartShuffleEnabled = it)) }
        )
        SettingsToggleCard(
            title = "Remember Playback Position",
            subtitle = "Resume videos and audio from where you left off",
            checked = p.rememberPosition,
            onCheckedChange = { viewModel.updatePlayerPrefs(p.copy(rememberPosition = it)) }
        )
        SettingsToggleCard(
            title = "Auto-Play Next Item",
            subtitle = "Continue seamlessly through the playback queue",
            checked = p.autoPlayNext,
            onCheckedChange = { viewModel.updatePlayerPrefs(p.copy(autoPlayNext = it)) }
        )
        SettingsToggleCard(
            title = "Swipe Brightness & Volume Gestures",
            subtitle = "Drag vertically on left/right edges during video playback",
            checked = p.swipeGesturesEnabled,
            onCheckedChange = { viewModel.updatePlayerPrefs(p.copy(swipeGesturesEnabled = it)) }
        )
        SettingsToggleCard(
            title = "Keep Screen On During Video",
            subtitle = "Prevent screen sleep while video is visible",
            checked = p.keepScreenOn,
            onCheckedChange = { viewModel.updatePlayerPrefs(p.copy(keepScreenOn = it)) }
        )

        OutlinedButton(onClick = onOpenGestures, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.TouchApp, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Customize All 12 Video Player Gestures")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AudioModeSettingsView(viewModel: LuminaViewModel, bottomContentPadding: Dp) {
    val tokens = LocalGlassTokens.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val a = settings.audioModePrefs
    val sampleTrack = remember {
        MediaItemModel(
            id = 0L,
            mediaKey = "audio_preview",
            contentUri = "",
            type = MediaType.AUDIO,
            title = "Midnight Synthwave",
            displayName = "midnight_synth.mp3",
            artist = "Lumina Audio Engine",
            durationMs = 215_000L
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = bottomContentPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Live Audio Mini-Player Preview (Tap to reveal auto-hidden controls)", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
        AudioMiniPlayer(
            item = sampleTrack,
            isPlaying = true,
            positionMs = 82_000L,
            durationMs = 215_000L,
            prefs = a,
            ambientConfig = settings.ambient,
            ambientEngine = viewModel.ambientEngine,
            gesturesConfig = settings.gestures,
            onExpand = {},
            onTogglePlayPause = {},
            onPrevious = {},
            onNext = {},
            onClose = {}
        )

        SettingsToggleCard(
            title = "Rotating Vinyl Artwork",
            subtitle = "Spin artwork disc smoothly while playing in Audio Mode",
            checked = a.rotatingArtwork,
            onCheckedChange = { viewModel.updateAudioModePrefs(a.copy(rotatingArtwork = it)) }
        )
        SettingsToggleCard(
            title = "Dynamic Ambient Backdrop",
            subtitle = "Fill Audio Mode background with dominant artwork colors",
            checked = a.ambientBackdrop,
            onCheckedChange = { viewModel.updateAudioModePrefs(a.copy(ambientBackdrop = it)) }
        )
        SettingsToggleCard(
            title = "Show Playback Speed Chip",
            subtitle = "Quick speed selector inside Audio Mode controls",
            checked = a.showPlaybackSpeedChip,
            onCheckedChange = { viewModel.updateAudioModePrefs(a.copy(showPlaybackSpeedChip = it)) }
        )

        Text("Independent Audio Mini-Player Customization", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Width: ${(a.miniPlayerWidthFraction * 100).toInt()}%", color = tokens.textPrimary)
                Slider(
                    value = a.miniPlayerWidthFraction,
                    onValueChange = { viewModel.updateAudioModePrefs(a.copy(miniPlayerWidthFraction = it)) },
                    valueRange = 0.65f..1.0f
                )
                Text("Height: ${a.miniPlayerHeightDp.toInt()} dp", color = tokens.textPrimary)
                Slider(
                    value = a.miniPlayerHeightDp,
                    onValueChange = { viewModel.updateAudioModePrefs(a.copy(miniPlayerHeightDp = it)) },
                    valueRange = 56f..96f
                )
                Text("Corner Radius: ${a.miniPlayerCornerRadiusDp.toInt()} dp", color = tokens.textPrimary)
                Slider(
                    value = a.miniPlayerCornerRadiusDp,
                    onValueChange = { viewModel.updateAudioModePrefs(a.copy(miniPlayerCornerRadiusDp = it)) },
                    valueRange = 12f..36f
                )
                Text("Glass Transparency: ${(a.miniPlayerTransparency * 100).toInt()}%", color = tokens.textPrimary)
                Slider(
                    value = a.miniPlayerTransparency,
                    onValueChange = { viewModel.updateAudioModePrefs(a.copy(miniPlayerTransparency = it)) },
                    valueRange = 0.08f..0.60f
                )
                Text("Glass Blur: ${a.miniPlayerBlurDp.toInt()} dp", color = tokens.textPrimary)
                Slider(
                    value = a.miniPlayerBlurDp,
                    onValueChange = { viewModel.updateAudioModePrefs(a.copy(miniPlayerBlurDp = it)) },
                    valueRange = 0f..36f
                )
                Text("Border Thickness: ${"%.1f".format(a.miniPlayerBorderThicknessDp)} dp", color = tokens.textPrimary)
                Slider(
                    value = a.miniPlayerBorderThicknessDp,
                    onValueChange = { viewModel.updateAudioModePrefs(a.copy(miniPlayerBorderThicknessDp = it)) },
                    valueRange = 0.5f..3.0f
                )
                Text("Glow Intensity: ${(a.miniPlayerGlowIntensity * 100).toInt()}%", color = tokens.textPrimary)
                Slider(
                    value = a.miniPlayerGlowIntensity,
                    onValueChange = { viewModel.updateAudioModePrefs(a.copy(miniPlayerGlowIntensity = it)) },
                    valueRange = 0f..1.4f
                )
                Text("Dock Position", color = tokens.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniPlayerPosition.entries.forEach { pos ->
                        GlassChip(
                            label = pos.displayName,
                            selected = a.miniPlayerPosition == pos,
                            onClick = { viewModel.updateAudioModePrefs(a.copy(miniPlayerPosition = pos)) }
                        )
                    }
                }
                ColorSwatchPickerRow(
                    label = "Custom Border Color (when Ambient Border is off)",
                    selectedArgb = a.miniPlayerBorderColorArgb,
                    onSelect = { viewModel.updateAudioModePrefs(a.copy(miniPlayerBorderColorArgb = it, miniPlayerAccentBorder = false)) }
                )
            }
        }

        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Hide Audio Mini Controls", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                        Text("Fade buttons out after inactivity while preserving art & progress", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                    }
                    Switch(
                        checked = a.miniPlayerAutoHideControls,
                        onCheckedChange = { viewModel.updateAudioModePrefs(a.copy(miniPlayerAutoHideControls = it)) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto-Hide Delay: ${a.miniPlayerAutoHideDelayMs} ms (${"%.1f".format(a.miniPlayerAutoHideDelayMs / 1000f)}s)", color = tokens.textPrimary)
                    GlassChip(
                        label = "Reset 1.3s",
                        selected = a.miniPlayerAutoHideDelayMs == 1300L,
                        onClick = { viewModel.updateAudioModePrefs(a.copy(miniPlayerAutoHideDelayMs = 1300L)) }
                    )
                }
                Slider(
                    value = a.miniPlayerAutoHideDelayMs.toFloat(),
                    onValueChange = {
                        val snapped = ((it / 100f).toInt() * 100L).coerceIn(500L, 5000L)
                        viewModel.updateAudioModePrefs(a.copy(miniPlayerAutoHideDelayMs = snapped))
                    },
                    valueRange = 500f..5000f
                )
                Text("Fade Animation Duration: ${a.miniPlayerFadeAnimationDurationMs} ms", color = tokens.textPrimary)
                Slider(
                    value = a.miniPlayerFadeAnimationDurationMs.toFloat(),
                    onValueChange = { viewModel.updateAudioModePrefs(a.copy(miniPlayerFadeAnimationDurationMs = it.toInt().coerceIn(80, 500))) },
                    valueRange = 80f..500f
                )
            }
        }

        SettingsToggleCard(
            title = "Compact Audio Mini-Player Layout",
            subtitle = "Streamlined bar hiding the dedicated expand icon",
            checked = a.miniPlayerCompactLayout,
            onCheckedChange = { viewModel.updateAudioModePrefs(a.copy(miniPlayerCompactLayout = it)) }
        )
        SettingsToggleCard(
            title = "Show Artwork in Mini-Player",
            subtitle = "Display album art or video frame in Audio Mini-Player",
            checked = a.miniPlayerShowArtwork,
            onCheckedChange = { viewModel.updateAudioModePrefs(a.copy(miniPlayerShowArtwork = it)) }
        )
        SettingsToggleCard(
            title = "Spinning Mini Artwork",
            subtitle = "Rotate circular vinyl artwork while audio plays",
            checked = a.miniPlayerSpinArtwork,
            onCheckedChange = { viewModel.updateAudioModePrefs(a.copy(miniPlayerSpinArtwork = it)) }
        )
        SettingsToggleCard(
            title = "Show Next / Previous Controls",
            subtitle = "Quick track skipping directly from Audio Mini-Player",
            checked = a.miniPlayerShowNextPrev,
            onCheckedChange = { viewModel.updateAudioModePrefs(a.copy(miniPlayerShowNextPrev = it)) }
        )
        SettingsToggleCard(
            title = "Show Progress Indicator",
            subtitle = "Ambient gradient progress line at the bottom edge",
            checked = a.miniPlayerShowProgress,
            onCheckedChange = { viewModel.updateAudioModePrefs(a.copy(miniPlayerShowProgress = it)) }
        )
        SettingsToggleCard(
            title = "Ambient Accent Border",
            subtitle = "Glow border synced to active track colors",
            checked = a.miniPlayerAccentBorder,
            onCheckedChange = { viewModel.updateAudioModePrefs(a.copy(miniPlayerAccentBorder = it)) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubtitleSettingsView(viewModel: LuminaViewModel, bottomContentPadding: Dp) {
    val tokens = LocalGlassTokens.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val s = settings.subtitleStyle
    var apiKeyText by remember(settings.openSubtitlesApiKey) { mutableStateOf(settings.openSubtitlesApiKey) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = bottomContentPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassSurface(modifier = Modifier.fillMaxWidth(), strong = true) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .background(Color(0xFF0A1020))
                    .padding(16.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = s.backgroundOpacity))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Sample subtitle preview line",
                        color = Color(s.textColorArgb),
                        fontSize = s.fontSizeSp.sp,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            shadow = if (s.outlineEnabled) Shadow(Color.Black, blurRadius = 6f) else null
                        )
                    )
                }
            }
        }

        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Font Size: ${s.fontSizeSp.toInt()} sp", color = tokens.textPrimary)
                Slider(
                    value = s.fontSizeSp,
                    onValueChange = { viewModel.updateSubtitleStyle(s.copy(fontSizeSp = it)) },
                    valueRange = 12f..32f
                )
                Text("Background Opacity: ${(s.backgroundOpacity * 100).toInt()}%", color = tokens.textPrimary)
                Slider(
                    value = s.backgroundOpacity,
                    onValueChange = { viewModel.updateSubtitleStyle(s.copy(backgroundOpacity = it)) },
                    valueRange = 0f..0.9f
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Outline / Drop Shadow", color = tokens.textPrimary)
                    Switch(
                        checked = s.outlineEnabled,
                        onCheckedChange = { viewModel.updateSubtitleStyle(s.copy(outlineEnabled = it)) }
                    )
                }
                Text("Text Color", color = tokens.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "White" to 0xFFFFFFFFL,
                        "Yellow" to 0xFFFDE047L,
                        "Cyan" to 0xFF38BDF8L,
                        "Emerald" to 0xFF34D399L
                    ).forEach { (name, argb) ->
                        GlassChip(
                            label = name,
                            selected = s.textColorArgb == argb,
                            onClick = { viewModel.updateSubtitleStyle(s.copy(textColorArgb = argb)) }
                        )
                    }
                }
            }
        }

        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("OpenSubtitles REST API v1", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                Text(
                    "Provide your OpenSubtitles Consumer API Key to enable authenticated online subtitle search & download.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
                OutlinedTextField(
                    value = apiKeyText,
                    onValueChange = { apiKeyText = it },
                    label = { Text("OpenSubtitles API Key") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { viewModel.updateOpenSubtitlesApiKey(apiKeyText) },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Save API Key")
                }
            }
        }
    }
}

@Composable
private fun LibrarySettingsView(viewModel: LuminaViewModel, bottomContentPadding: Dp) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val l = settings.libraryPrefs

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = bottomContentPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingsToggleCard(
            title = "Compact Video Cards",
            subtitle = "Use denser horizontal thumbnail rows in Library",
            checked = l.compactCards,
            onCheckedChange = { viewModel.updateLibraryPrefs(l.copy(compactCards = it)) }
        )
        SettingsToggleCard(
            title = "Show Resolution Badges",
            subtitle = "Display 4K / 1080p / 720p badges on video cards",
            checked = l.showResolution,
            onCheckedChange = { viewModel.updateLibraryPrefs(l.copy(showResolution = it)) }
        )
        SettingsToggleCard(
            title = "Show File Size",
            subtitle = "Include file size metadata on cards",
            checked = l.showFileSize,
            onCheckedChange = { viewModel.updateLibraryPrefs(l.copy(showFileSize = it)) }
        )
        SettingsToggleCard(
            title = "Show Date Added",
            subtitle = "Include MediaStore date info on cards",
            checked = l.showDateInfo,
            onCheckedChange = { viewModel.updateLibraryPrefs(l.copy(showDateInfo = it)) }
        )
        OutlinedButton(
            onClick = { viewModel.unhideAllMedia() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Restore All Hidden Media Items")
        }
        OutlinedButton(
            onClick = { viewModel.refreshLibrary() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Rescan Local MediaStore Now")
        }
    }
}

@Composable
private fun AboutSettingsView(bottomContentPadding: Dp) {
    val tokens = LocalGlassTokens.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = bottomContentPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassSurface(modifier = Modifier.fillMaxWidth(), strong = true) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Lumina Media Player", style = MaterialTheme.typography.headlineSmall, color = tokens.textPrimary)
                Text("Version 1.0 • Android Media3 & Glassmorphism Engine", style = MaterialTheme.typography.bodyMedium, color = tokens.primaryAccent)
                Text(
                    "Built with Jetpack Compose, AndroidX Media3 ExoPlayer, MediaSessionService for background playback & lock-screen controls, Palette-powered dynamic ambient lighting, customizable gesture engine, freely resizable floating mini-player, Room persistence, and versioned local/SAF/Google Drive settings backup.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
            }
        }
    }
}

@Composable
fun SettingsToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = LocalGlassTokens.current
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        onClick = { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
fun ColorSwatchPickerRow(
    label: String,
    selectedArgb: Long,
    onSelect: (Long) -> Unit
) {
    val tokens = LocalGlassTokens.current
    val swatches = listOf(
        0xFF38BDF8L,
        0xFFA855F7L,
        0xFF34D399L,
        0xFFF472B6L,
        0xFFFB923CL,
        0xFF3B82F6L,
        0xFFE2E8F0L,
        0xFF070912L,
        0xFF060E14L,
        0xFFF1F5F9L
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            swatches.forEach { argb ->
                val isSelected = selectedArgb == argb
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) Color.White else tokens.borderGlass,
                            shape = CircleShape
                        )
                        .clickable { onSelect(argb) }
                )
            }
        }
    }
}
