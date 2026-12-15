package com.example.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.domain.model.LibraryPreferences
import com.example.domain.model.MediaSortOption
import com.example.domain.model.PlayerOrientationMode
import com.example.domain.model.VideoAspectRatioMode
import com.example.ui.LuminaViewModel
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassSurface
import com.example.ui.theme.LocalGlassTokens
import kotlin.math.roundToInt

enum class SettingsDestination(val title: String) {
    HUB("Settings"),
    APPEARANCE("Themes & Glass"),
    APP_ICON("App Icon"),
    AMBIENT("Ambient Lighting"),
    NAVIGATION("Navigation Bar"),
    SYSTEM_UI("Display & System UI"),
    EQUALIZER("Equalizer & Effects"),
    AUDIO_MINI_PLAYER("Audio Mini-Player"),
    AUDIO_MODE("Audio Mode"),
    PIP("Picture-in-Picture"),
    VIDEO_PLAYER("Video Player"),
    VIDEO_PLAYER_CONTROLS("Video Player Controls"),
    ACTION_BAR("Playback Action Bar"),
    GESTURES("Gesture Controls"),
    SUBTITLES("Subtitles"),
    LIBRARY("Library & Storage"),
    PERFORMANCE("Performance & Battery"),
    BACKUP("Backup & Restore"),
    ABOUT("About 𝑫𝒊𝒂𝒃𝒍𝒐")
}

private data class SettingsHubGroup(
    val sectionTitle: String,
    val items: List<Triple<SettingsDestination, ImageVector, String>>
)

@Composable
fun SettingsScreen(
    viewModel: LuminaViewModel,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier,
    requestedDestination: SettingsDestination? = null,
    onConsumedRequestedDestination: () -> Unit = {}
) {
    val tokens = LocalGlassTokens.current
    var destination by rememberSaveable { mutableStateOf(SettingsDestination.HUB) }
    val hubListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }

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
            .windowInsetsPadding(
                WindowInsets.statusBars
                    .union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Top)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (destination != SettingsDestination.HUB) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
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
                bottomContentPadding = bottomContentPadding,
                listState = hubListState
            )
            SettingsDestination.APPEARANCE -> ThemeCustomizationScreen(viewModel, bottomContentPadding)
            SettingsDestination.APP_ICON -> AppIconSettingsView(viewModel, bottomContentPadding)
            SettingsDestination.AMBIENT -> AmbientCustomizationScreen(viewModel, bottomContentPadding)
            SettingsDestination.NAVIGATION -> NavBarCustomizationScreen(viewModel, bottomContentPadding)
            SettingsDestination.SYSTEM_UI -> SystemUiSettingsView(viewModel, bottomContentPadding)
            SettingsDestination.EQUALIZER -> EqualizerSettingsView(viewModel, bottomContentPadding)
            SettingsDestination.AUDIO_MINI_PLAYER -> AudioMiniPlayerSettingsView(viewModel, bottomContentPadding)
            SettingsDestination.AUDIO_MODE -> AudioModeSettingsView(
                viewModel = viewModel,
                bottomContentPadding = bottomContentPadding,
                onOpenAudioMiniSettings = { destination = SettingsDestination.AUDIO_MINI_PLAYER },
                onOpenEqualizer = { destination = SettingsDestination.EQUALIZER }
            )
            SettingsDestination.PIP -> PipSettingsView(viewModel, bottomContentPadding)
            SettingsDestination.VIDEO_PLAYER -> VideoPlayerSettingsView(
                viewModel = viewModel,
                bottomContentPadding = bottomContentPadding,
                onOpenGestures = { destination = SettingsDestination.GESTURES },
                onOpenPip = { destination = SettingsDestination.PIP },
                onOpenControlsCustomizer = { destination = SettingsDestination.VIDEO_PLAYER_CONTROLS }
            )
            SettingsDestination.VIDEO_PLAYER_CONTROLS -> VideoPlayerCustomizationScreen(viewModel, bottomContentPadding)
            SettingsDestination.ACTION_BAR -> ActionBarCustomizationScreen(viewModel, bottomContentPadding)
            SettingsDestination.GESTURES -> GestureManagerScreen(viewModel, bottomContentPadding)
            SettingsDestination.SUBTITLES -> SubtitleSettingsView(viewModel, bottomContentPadding)
            SettingsDestination.LIBRARY -> LibrarySettingsView(viewModel, bottomContentPadding)
            SettingsDestination.PERFORMANCE -> PerformanceSettingsView(viewModel, bottomContentPadding)
            SettingsDestination.BACKUP -> BackupRestoreScreen(viewModel, bottomContentPadding)
            SettingsDestination.ABOUT -> AboutSettingsView(bottomContentPadding)
        }
    }
}

@Composable
private fun SettingsHubList(
    onNavigate: (SettingsDestination) -> Unit,
    bottomContentPadding: Dp,
    listState: LazyListState
) {
    val tokens = LocalGlassTokens.current
    val groups = remember {
        listOf(
            SettingsHubGroup(
                sectionTitle = "Appearance & Brand",
                items = listOf(
                    Triple(SettingsDestination.APPEARANCE, Icons.Rounded.Palette, "Diablo Crimson + 7 glass presets, accents & blur"),
                    Triple(SettingsDestination.APP_ICON, Icons.Rounded.Apps, "5 custom adaptive launcher icon styles"),
                    Triple(SettingsDestination.AMBIENT, Icons.Rounded.AutoAwesome, "5 curated palettes, dynamic glow, blur & spread"),
                    Triple(SettingsDestination.NAVIGATION, Icons.Rounded.Navigation, "Reorder tabs, hide tabs, icon styles, height & blur"),
                    Triple(SettingsDestination.SYSTEM_UI, Icons.Rounded.PhoneAndroid, "System status bar visibility & display insets")
                )
            ),
            SettingsHubGroup(
                sectionTitle = "Audio & DSP",
                items = listOf(
                    Triple(SettingsDestination.EQUALIZER, Icons.Rounded.GraphicEq, "Multiband EQ presets, bass boost, L/R balance & sleep timer"),
                    Triple(SettingsDestination.AUDIO_MINI_PLAYER, Icons.Rounded.MusicNote, "5 presets, live preview, colors, dimensions & auto-hide"),
                    Triple(SettingsDestination.AUDIO_MODE, Icons.Rounded.Headphones, "Vinyl artwork, ambient backdrop & playback speed chip")
                )
            ),
            SettingsHubGroup(
                sectionTitle = "Video & Picture-in-Picture",
                items = listOf(
                    Triple(SettingsDestination.PIP, Icons.Rounded.PictureInPictureAlt, "Native Android PiP auto-enter, remote actions & aspect"),
                    Triple(SettingsDestination.VIDEO_PLAYER, Icons.Rounded.PlayCircle, "Portrait/Landscape default, aspect ratio & speed"),
                    Triple(SettingsDestination.VIDEO_PLAYER_CONTROLS, Icons.Rounded.Tune, "Overlay buttons, 8 zones, seek bar, speed & auto-hide"),
                    Triple(SettingsDestination.ACTION_BAR, Icons.Rounded.Tune, "Reorder, toggle, glow, blur & pill sizing")
                )
            ),
            SettingsHubGroup(
                sectionTitle = "Library, Controls & System",
                items = listOf(
                    Triple(SettingsDestination.GESTURES, Icons.Rounded.TouchApp, "Video, audio, nav bar gestures & conflict detector"),
                    Triple(SettingsDestination.SUBTITLES, Icons.Rounded.ClosedCaption, "Style, timing delay & OpenSubtitles API key"),
                    Triple(SettingsDestination.LIBRARY, Icons.Rounded.VideoLibrary, "Card layout, sort order, rescan index & hidden media"),
                    Triple(SettingsDestination.PERFORMANCE, Icons.Rounded.Speed, "Animation smoothness, ambient cap & thumbnail cache"),
                    Triple(SettingsDestination.BACKUP, Icons.Rounded.Backup, "Local, SAF & Google Drive settings backup"),
                    Triple(SettingsDestination.ABOUT, Icons.Rounded.Info, "𝑫𝒊𝒂𝒃𝒍𝒐 media engine & architecture")
                )
            )
        )
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 4.dp,
            bottom = bottomContentPadding + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        groups.forEach { group ->
            item(key = "header_${group.sectionTitle}") {
                Text(
                    text = group.sectionTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.primaryAccent,
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                )
            }
            group.items.forEach { (dest, icon, subtitle) ->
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
    onOpenGestures: () -> Unit,
    onOpenPip: () -> Unit,
    onOpenControlsCustomizer: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val p = settings.playerPrefs
    val scrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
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
            subtitle = "Keep last used Portrait/Landscape mode across videos",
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

        OutlinedButton(onClick = onOpenControlsCustomizer, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.Tune, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Customize Player Overlay, Buttons & Seek Bar")
        }

        OutlinedButton(onClick = onOpenPip, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Configure Native Picture-in-Picture")
        }

        OutlinedButton(onClick = onOpenGestures, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.TouchApp, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Customize Video Player Gestures")
        }
    }
}

@Composable
private fun AudioModeSettingsView(
    viewModel: LuminaViewModel,
    bottomContentPadding: Dp,
    onOpenAudioMiniSettings: () -> Unit,
    onOpenEqualizer: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val a = settings.audioModePrefs
    val scrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp)
            .padding(bottom = bottomContentPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
        SettingsToggleCard(
            title = "Continue Audio in Background",
            subtitle = "Keep background MediaSession service active across apps",
            checked = a.continueInBackground,
            onCheckedChange = { viewModel.updateAudioModePrefs(a.copy(continueInBackground = it)) }
        )

        OutlinedButton(onClick = onOpenAudioMiniSettings, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.MusicNote, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Customize Audio Mini-Player")
        }
        OutlinedButton(onClick = onOpenEqualizer, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.GraphicEq, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Open Equalizer, Balance & Sleep Timer")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubtitleSettingsView(viewModel: LuminaViewModel, bottomContentPadding: Dp) {
    val tokens = LocalGlassTokens.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val s = settings.subtitleStyle
    var apiKeyText by rememberSaveable { mutableStateOf(settings.openSubtitlesApiKey) }
    var lastLoadedKey by rememberSaveable { mutableStateOf(settings.openSubtitlesApiKey) }
    LaunchedEffect(settings.openSubtitlesApiKey) {
        if (settings.openSubtitlesApiKey != lastLoadedKey) {
            if (apiKeyText == lastLoadedKey) {
                apiKeyText = settings.openSubtitlesApiKey
            }
            lastLoadedKey = settings.openSubtitlesApiKey
        }
    }
    val scrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }

    @Composable
    fun SubtitlePreviewCard() {
        GlassSurface(modifier = Modifier.fillMaxWidth(), strong = true) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .background(Color(0xFF0A0A12))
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
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val pinPreview = maxHeight >= 480.dp
        Column(modifier = Modifier.fillMaxSize()) {
            if (pinPreview) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    SubtitlePreviewCard()
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp)
                    .padding(top = 6.dp, bottom = bottomContentPadding + 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!pinPreview) {
                    SubtitlePreviewCard()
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
                                "Crimson" to 0xFFDC2626L,
                                "Violet" to 0xFF8B5CF6L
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
    }
}

@Composable
private fun SystemUiSettingsView(viewModel: LuminaViewModel, bottomContentPadding: Dp) {
    val tokens = LocalGlassTokens.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sys = settings.systemUiPrefs
    val scrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp)
            .padding(bottom = bottomContentPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassSurface(modifier = Modifier.fillMaxWidth(), strong = true) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhoneAndroid,
                    contentDescription = null,
                    tint = tokens.primaryAccent
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "System Status Bar & Safe Display",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = if (sys.showSystemStatusBar) {
                            "Status bar is visible in Library, Settings, and portrait screens. Fullscreen playback hides it automatically."
                        } else {
                            "Immersive top edge active: status bar stays hidden across app screens while protecting display cutouts."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
            }
        }

        SettingsToggleCard(
            title = "Show System Status Bar",
            subtitle = "Display system clock, battery, and notification icons above app headers",
            checked = sys.showSystemStatusBar,
            onCheckedChange = {
                viewModel.updateSystemUiPrefs(sys.copy(showSystemStatusBar = it))
            },
            modifier = Modifier.testTag("toggle_system_status_bar")
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LibrarySettingsView(viewModel: LuminaViewModel, bottomContentPadding: Dp) {
    val tokens = LocalGlassTokens.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val l = settings.libraryPrefs
    val scrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp)
            .padding(bottom = bottomContentPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Library Appearance",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.primaryAccent
        )

        SettingsToggleCard(
            title = "Compact Video Cards",
            subtitle = "Switch between full widescreen cards and compact horizontal rows",
            checked = l.compactCards,
            onCheckedChange = { viewModel.updateLibraryPrefs(l.copy(compactCards = it)) },
            modifier = Modifier.testTag("library_compact_cards_toggle")
        )

        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Card Corner Radius: ${l.cardCornerRadiusDp.roundToInt()} dp",
                    color = tokens.textPrimary
                )
                Slider(
                    value = l.cardCornerRadiusDp,
                    onValueChange = { viewModel.updateLibraryPrefs(l.copy(cardCornerRadiusDp = it)) },
                    valueRange = 8f..28f,
                    modifier = Modifier.testTag("library_corner_radius_slider")
                )
            }
        }

        SettingsToggleCard(
            title = "Confined Header Ambient Glow",
            subtitle = "Tint the top Library header & chips from the leading video palette",
            checked = l.ambientHeaderLighting,
            onCheckedChange = { viewModel.updateLibraryPrefs(l.copy(ambientHeaderLighting = it)) },
            modifier = Modifier.testTag("library_header_ambient_toggle")
        )
        SettingsToggleCard(
            title = "Show Thumbnail Duration Badge",
            subtitle = "Display video length pill in the corner of thumbnails",
            checked = l.showThumbnailDuration,
            onCheckedChange = { viewModel.updateLibraryPrefs(l.copy(showThumbnailDuration = it)) },
            modifier = Modifier.testTag("library_show_duration_toggle")
        )
        SettingsToggleCard(
            title = "Show Resume Progress Bar",
            subtitle = "Display red/accent watch progress line on partially watched videos",
            checked = l.showThumbnailProgress,
            onCheckedChange = { viewModel.updateLibraryPrefs(l.copy(showThumbnailProgress = it)) },
            modifier = Modifier.testTag("library_show_progress_toggle")
        )
        SettingsToggleCard(
            title = "Show Date Added",
            subtitle = "Include date added alongside folder/artist below thumbnails",
            checked = l.showDateInfo,
            onCheckedChange = { viewModel.updateLibraryPrefs(l.copy(showDateInfo = it)) },
            modifier = Modifier.testTag("library_show_date_toggle")
        )
        SettingsToggleCard(
            title = "Show Resolution Badge",
            subtitle = "Include resolution label (4K, 1080p, 720p) in card metadata",
            checked = l.showResolution,
            onCheckedChange = { viewModel.updateLibraryPrefs(l.copy(showResolution = it)) },
            modifier = Modifier.testTag("library_show_resolution_toggle")
        )
        SettingsToggleCard(
            title = "Show File Size",
            subtitle = "Include file size in card metadata",
            checked = l.showFileSize,
            onCheckedChange = { viewModel.updateLibraryPrefs(l.copy(showFileSize = it)) },
            modifier = Modifier.testTag("library_show_size_toggle")
        )

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Sorting & Media Index",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.primaryAccent
        )

        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Default Sort Order", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MediaSortOption.entries.forEach { option ->
                        GlassChip(
                            label = option.label,
                            selected = filters.sortOption == option,
                            onClick = { viewModel.setSortOption(option) },
                            testTag = "library_sort_${option.name.lowercase()}"
                        )
                    }
                }
            }
        }

        SettingsToggleCard(
            title = "Auto-Scan on Launch",
            subtitle = "Automatically refresh device MediaStore index when opening 𝑫𝒊𝒂𝒃𝒍𝒐",
            checked = l.autoScanOnLaunch,
            onCheckedChange = { viewModel.updateLibraryPrefs(l.copy(autoScanOnLaunch = it)) },
            modifier = Modifier.testTag("library_auto_scan_toggle")
        )

        Button(
            onClick = { viewModel.refreshLibrary() },
            enabled = !syncStatus.isSyncing,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_rescan_library_btn")
        ) {
            if (syncStatus.isSyncing) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Rescanning MediaStore...")
            } else {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Rescan Local Media Index")
            }
        }

        OutlinedButton(
            onClick = { viewModel.unhideAllMedia() },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_restore_hidden_btn")
        ) {
            Text("Restore All Hidden Media Items")
        }

        OutlinedButton(
            onClick = {
                val defaults = LibraryPreferences()
                viewModel.updateLibraryPrefs(defaults)
                viewModel.setSortOption(defaults.defaultSortOption)
                viewModel.showMessage("Library settings reset to defaults.")
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Reset Library Settings")
        }
    }
}

@Composable
private fun AboutSettingsView(bottomContentPadding: Dp) {
    val tokens = LocalGlassTokens.current
    val scrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp)
            .padding(bottom = bottomContentPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassSurface(modifier = Modifier.fillMaxWidth(), strong = true) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("𝑫𝒊𝒂𝒃𝒍𝒐 Media Player", style = MaterialTheme.typography.headlineSmall, color = tokens.textPrimary)
                Text("Android Media3 • Native PiP • Obsidian Glass Engine", style = MaterialTheme.typography.bodyMedium, color = tokens.primaryAccent)
                Text(
                    "Built with Jetpack Compose, AndroidX Media3 ExoPlayer, MediaSessionService for background playback & lock-screen controls, real hardware Equalizer + Stereo Balance DSP, native Android Picture-in-Picture, Palette-powered dynamic ambient lighting, customizable navigation & gesture engine, Room persistence, and versioned local/SAF/Google Drive backup.",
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
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    GlassSurface(
        modifier = modifier.fillMaxWidth(),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorSwatchPickerRow(
    label: String,
    selectedArgb: Long,
    onSelect: (Long) -> Unit
) {
    val tokens = LocalGlassTokens.current
    val swatches = listOf(
        0xFFDC2626L,
        0xFF8B5CF6L,
        0xFF38BDF8L,
        0xFF34D399L,
        0xFFF43F5EL,
        0xFFFB923CL,
        0xFF2563EBL,
        0xFFE2E8F0L,
        0xFF06060AL,
        0xFF0E0E15L,
        0xFFF1F5F9L
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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
