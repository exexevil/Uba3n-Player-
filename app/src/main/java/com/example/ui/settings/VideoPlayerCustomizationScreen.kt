package com.example.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.PlayerButtonShape
import com.example.domain.model.PlayerControlActionItem
import com.example.domain.model.PlayerControlZone
import com.example.domain.model.PlayerOrientationMode
import com.example.domain.model.SeekBarTimePosition
import com.example.domain.model.SeekBarTrackShape
import com.example.domain.model.VideoAspectRatioMode
import com.example.domain.model.VideoPlayerActionId
import com.example.domain.model.VideoPlayerCustomizationConfig
import com.example.ui.LuminaViewModel
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassSurface
import com.example.ui.player.CustomizablePlayerOverlayContent
import com.example.ui.player.CustomizableSeekBarSection
import com.example.ui.player.PlayerOverlayStateSnapshot
import com.example.ui.player.actionIconFor
import com.example.ui.theme.LocalGlassTokens
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

private val PlayerCustomizationJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

private enum class PlayerCustomizeSection(val label: String) {
    ACTIONS("Actions & Zones"),
    BUTTONS("Buttons"),
    SEEKBAR("Seek Bar"),
    TIMING("Speed & Auto-Hide")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoPlayerCustomizationScreen(
    viewModel: LuminaViewModel,
    bottomContentPadding: Dp
) {
    val tokens = LocalGlassTokens.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val savedConfig = remember(settings.videoPlayerCustomization) {
        settings.videoPlayerCustomization.normalized()
    }

    var previousSnapshotJson by rememberSaveable {
        mutableStateOf(PlayerCustomizationJson.encodeToString(savedConfig))
    }
    var draftConfigJson by rememberSaveable {
        mutableStateOf(PlayerCustomizationJson.encodeToString(savedConfig))
    }
    var draftConfig by remember {
        mutableStateOf(
            runCatching {
                PlayerCustomizationJson.decodeFromString<VideoPlayerCustomizationConfig>(draftConfigJson).normalized()
            }.getOrElse { savedConfig }
        )
    }
    val updateDraft: (VideoPlayerCustomizationConfig) -> Unit = { next ->
        draftConfig = next
        draftConfigJson = PlayerCustomizationJson.encodeToString(next)
    }
    var previousSnapshot by remember {
        mutableStateOf(
            runCatching {
                PlayerCustomizationJson.decodeFromString<VideoPlayerCustomizationConfig>(previousSnapshotJson).normalized()
            }.getOrElse { savedConfig }
        )
    }
    val updatePrevious: (VideoPlayerCustomizationConfig) -> Unit = { prev ->
        previousSnapshot = prev
        previousSnapshotJson = PlayerCustomizationJson.encodeToString(prev)
    }
    LaunchedEffect(draftConfig) {
        draftConfigJson = PlayerCustomizationJson.encodeToString(draftConfig)
    }
    LaunchedEffect(previousSnapshot) {
        previousSnapshotJson = PlayerCustomizationJson.encodeToString(previousSnapshot)
    }

    var activeSection by rememberSaveable { mutableStateOf(PlayerCustomizeSection.ACTIONS) }
    var selectedZoneFilter by rememberSaveable { mutableStateOf<PlayerControlZone?>(null) }
    var expandedZoneEditorId by rememberSaveable { mutableStateOf<VideoPlayerActionId?>(null) }

    var previewPlaying by rememberSaveable { mutableStateOf(true) }
    var previewFullscreen by rememberSaveable { mutableStateOf(false) }
    var previewLocked by rememberSaveable { mutableStateOf(false) }
    var previewSpeedIndex by rememberSaveable { mutableIntStateOf(2) }
    var previewFraction by rememberSaveable { mutableFloatStateOf(0.42f) }
    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }

    val resolvedSpeeds = draftConfig.resolvedSpeedPresets()
    val previewSpeed = resolvedSpeeds.getOrElse(previewSpeedIndex.coerceIn(0, resolvedSpeeds.lastIndex)) { 1.0f }

    val previewOverlayState = remember(
        previewPlaying,
        previewFullscreen,
        previewLocked,
        previewSpeed
    ) {
        PlayerOverlayStateSnapshot(
            isLocked = previewLocked,
            isFullscreen = previewFullscreen,
            orientationMode = PlayerOrientationMode.PORTRAIT,
            isPlaying = previewPlaying,
            pipSupported = true,
            title = "Diablo Demo Reel • 4K HDR",
            speed = previewSpeed,
            aspectRatio = VideoAspectRatioMode.FIT,
            hasActiveSubtitles = true
        )
    }

    val isDirty = remember(draftConfig, savedConfig) {
        draftConfig.normalized() != savedConfig
    }

    val allOrdered = remember(draftConfig, selectedZoneFilter) {
        val list = draftConfig.allOrderedActions()
        if (selectedZoneFilter == null) list else list.filter { it.zone == selectedZoneFilter }
    }

    val zoneCounts = remember(draftConfig) {
        draftConfig.normalized().actions.groupBy { it.zone }.mapValues { it.value.size }
    }

    @Composable
    fun LivePreviewSection() {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassSurface(modifier = Modifier.fillMaxWidth(), strong = true, enableShadow = false) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isDirty) "Live Preview (Unsaved Changes)" else "Live Overlay Preview",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDirty) tokens.primaryAccent else tokens.textPrimary
                        )
                        GlassChip(
                            label = if (previewFullscreen) "Fullscreen Mode" else "Portrait Mode",
                            selected = previewFullscreen,
                            onClick = { previewFullscreen = !previewFullscreen },
                            testTag = "preview_mode_toggle"
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xFF0A0A12),
                                        tokens.primaryAccent.copy(alpha = 0.25f),
                                        Color(0xFF140D22),
                                        Color(0xFF06060A)
                                    )
                                )
                            )
                            .border(1.dp, tokens.borderGlass, RoundedCornerShape(14.dp))
                    ) {
                        CustomizablePlayerOverlayContent(
                            config = draftConfig,
                            overlayState = previewOverlayState,
                            glowPrimary = tokens.primaryAccent,
                            onAction = { actionId ->
                                when (actionId) {
                                    VideoPlayerActionId.PLAY_PAUSE -> previewPlaying = !previewPlaying
                                    VideoPlayerActionId.FULLSCREEN -> previewFullscreen = !previewFullscreen
                                    VideoPlayerActionId.LOCK -> previewLocked = !previewLocked
                                    VideoPlayerActionId.SPEED -> previewSpeedIndex = (previewSpeedIndex + 1) % resolvedSpeeds.size
                                    else -> Unit
                                }
                            },
                            seekBarSlot = {
                                val totalMs = 240_000L
                                CustomizableSeekBarSection(
                                    style = draftConfig.seekBarStyle,
                                    progressFraction = previewFraction,
                                    bufferedFraction = (previewFraction + 0.16f).coerceAtMost(1f),
                                    positionMs = (previewFraction * totalMs).toLong(),
                                    durationMs = totalMs,
                                    glowPrimary = tokens.primaryAccent,
                                    onScrubFraction = { previewFraction = it },
                                    onCommitFraction = { previewFraction = it }
                                )
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        updatePrevious(savedConfig)
                        val normalized = draftConfig.normalized()
                        updateDraft(normalized)
                        viewModel.updateVideoPlayerCustomization(normalized)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_player_customization_btn")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save")
                }
                OutlinedButton(
                    onClick = {
                        updateDraft(previousSnapshot)
                        viewModel.updateVideoPlayerCustomization(previousSnapshot)
                        viewModel.showMessage("Restored previous player configuration.")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("restore_previous_customization_btn")
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Previous")
                }
                OutlinedButton(
                    onClick = {
                        updatePrevious(draftConfig.normalized())
                        val defaults = VideoPlayerCustomizationConfig()
                        updateDraft(defaults)
                        viewModel.updateVideoPlayerCustomization(defaults)
                        viewModel.showMessage("Video player controls reset to defaults.")
                    },
                    modifier = Modifier.testTag("reset_player_customization_btn")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset Defaults")
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("video_player_customization_screen")
    ) {
        val pinPreview = maxHeight >= 520.dp
        Column(modifier = Modifier.fillMaxSize()) {
            if (pinPreview) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    LivePreviewSection()
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 6.dp,
                    bottom = bottomContentPadding + 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!pinPreview) {
                    item(key = "live_preview_scrollable") {
                        LivePreviewSection()
                    }
                }

                // Section Tabs
                item(key = "section_tabs") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlayerCustomizeSection.entries.forEach { sec ->
                            GlassChip(
                                label = sec.label,
                                selected = activeSection == sec,
                                onClick = { activeSection = sec },
                                testTag = "player_cust_tab_${sec.name.lowercase()}"
                            )
                        }
                    }
                }

                when (activeSection) {
            PlayerCustomizeSection.ACTIONS -> {
                item(key = "zone_filters") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GlassChip(
                            label = "All (${draftConfig.actions.size})",
                            selected = selectedZoneFilter == null,
                            onClick = { selectedZoneFilter = null }
                        )
                        PlayerControlZone.entries.forEach { zone ->
                            val count = zoneCounts[zone] ?: 0
                            GlassChip(
                                label = "${zone.displayName} ($count)",
                                selected = selectedZoneFilter == zone,
                                onClick = { selectedZoneFilter = zone }
                            )
                        }
                    }
                }

                items(
                    items = allOrdered,
                    key = { "action_${it.id.name}" }
                ) { actionItem ->
                    val sameZone = draftConfig.actions
                        .filter { it.zone == actionItem.zone }
                        .sortedBy { it.order }
                    val indexInZone = sameZone.indexOfFirst { it.id == actionItem.id }
                    ActionItemCustomizerCard(
                        item = actionItem,
                        overlayState = previewOverlayState,
                        canMoveUp = indexInZone > 0,
                        canMoveDown = indexInZone >= 0 && indexInZone < sameZone.lastIndex,
                        zonePickerExpanded = expandedZoneEditorId == actionItem.id,
                        onToggleZonePicker = {
                            expandedZoneEditorId = if (expandedZoneEditorId == actionItem.id) null else actionItem.id
                        },
                        onToggleVisible = { vis ->
                            draftConfig = draftConfig.withUpdatedItem(actionItem.id) { it.copy(visible = vis) }
                        },
                        onToggleEnabled = { en ->
                            draftConfig = draftConfig.withUpdatedItem(actionItem.id) { it.copy(enabled = en) }
                        },
                        onTogglePortrait = { portrait ->
                            draftConfig = draftConfig.withUpdatedItem(actionItem.id) { it.copy(showInPortrait = portrait) }
                        },
                        onToggleFullscreen = { fs ->
                            draftConfig = draftConfig.withUpdatedItem(actionItem.id) { it.copy(showInFullscreen = fs) }
                        },
                        onMoveUp = {
                            draftConfig = draftConfig.withReorderedInZone(actionItem.zone, actionItem.id, -1)
                        },
                        onMoveDown = {
                            draftConfig = draftConfig.withReorderedInZone(actionItem.zone, actionItem.id, +1)
                        },
                        onMoveToZone = { zone ->
                            draftConfig = draftConfig.withMovedToZone(actionItem.id, zone)
                            expandedZoneEditorId = null
                        }
                    )
                }
            }

            PlayerCustomizeSection.BUTTONS -> {
                item(key = "button_style_panel") {
                    val bs = draftConfig.buttonStyle
                    GlassSurface(modifier = Modifier.fillMaxWidth(), enableShadow = false) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Button Shape", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PlayerButtonShape.entries.forEach { shape ->
                                    GlassChip(
                                        label = shape.displayName,
                                        selected = bs.shape == shape,
                                        onClick = { draftConfig = draftConfig.copy(buttonStyle = bs.copy(shape = shape)) }
                                    )
                                }
                            }

                            LabeledCustomizationSlider(
                                label = "Button Size: ${bs.buttonSizeDp.roundToInt()} dp",
                                value = bs.buttonSizeDp,
                                range = 30f..56f,
                                onChange = { draftConfig = draftConfig.copy(buttonStyle = bs.copy(buttonSizeDp = it)) }
                            )
                            LabeledCustomizationSlider(
                                label = "Center Play Size: ${bs.centerPlaySizeDp.roundToInt()} dp",
                                value = bs.centerPlaySizeDp,
                                range = 44f..76f,
                                onChange = { draftConfig = draftConfig.copy(buttonStyle = bs.copy(centerPlaySizeDp = it)) }
                            )
                            LabeledCustomizationSlider(
                                label = "Icon Size: ${bs.iconSizeDp.roundToInt()} dp",
                                value = bs.iconSizeDp,
                                range = 14f..30f,
                                onChange = { draftConfig = draftConfig.copy(buttonStyle = bs.copy(iconSizeDp = it)) }
                            )
                            LabeledCustomizationSlider(
                                label = "Button Spacing: ${bs.buttonSpacingDp.roundToInt()} dp",
                                value = bs.buttonSpacingDp,
                                range = 2f..20f,
                                onChange = { draftConfig = draftConfig.copy(buttonStyle = bs.copy(buttonSpacingDp = it)) }
                            )
                            if (bs.shape == PlayerButtonShape.ROUNDED_SQUARE) {
                                LabeledCustomizationSlider(
                                    label = "Corner Radius: ${bs.cornerRadiusDp.roundToInt()} dp",
                                    value = bs.cornerRadiusDp,
                                    range = 4f..24f,
                                    onChange = { draftConfig = draftConfig.copy(buttonStyle = bs.copy(cornerRadiusDp = it)) }
                                )
                            }
                            LabeledCustomizationSlider(
                                label = "Container Opacity: ${(bs.backgroundOpacity * 100).roundToInt()}%",
                                value = bs.backgroundOpacity,
                                range = 0.08f..0.90f,
                                onChange = { draftConfig = draftConfig.copy(buttonStyle = bs.copy(backgroundOpacity = it)) }
                            )
                            LabeledCustomizationSlider(
                                label = "Border Opacity: ${(bs.borderOpacity * 100).roundToInt()}%",
                                value = bs.borderOpacity,
                                range = 0f..0.85f,
                                onChange = { draftConfig = draftConfig.copy(buttonStyle = bs.copy(borderOpacity = it)) }
                            )
                            LabeledCustomizationSlider(
                                label = "Glow Intensity: ${(bs.glowIntensity * 100).roundToInt()}%",
                                value = bs.glowIntensity,
                                range = 0f..1.5f,
                                onChange = { draftConfig = draftConfig.copy(buttonStyle = bs.copy(glowIntensity = it)) }
                            )

                            ColorSwatchPickerRow(
                                label = "Container Color",
                                selectedArgb = bs.backgroundColorArgb,
                                onSelect = { draftConfig = draftConfig.copy(buttonStyle = bs.copy(backgroundColorArgb = it)) }
                            )
                            ColorSwatchPickerRow(
                                label = "Border Color",
                                selectedArgb = bs.borderColorArgb,
                                onSelect = { draftConfig = draftConfig.copy(buttonStyle = bs.copy(borderColorArgb = it)) }
                            )
                            ColorSwatchPickerRow(
                                label = "Icon Tint",
                                selectedArgb = bs.iconColorArgb,
                                onSelect = { draftConfig = draftConfig.copy(buttonStyle = bs.copy(iconColorArgb = it)) }
                            )
                            if (!bs.useThemeAccentForActive) {
                                ColorSwatchPickerRow(
                                    label = "Custom Active Accent",
                                    selectedArgb = bs.activeTintColorArgb,
                                    onSelect = { draftConfig = draftConfig.copy(buttonStyle = bs.copy(activeTintColorArgb = it)) }
                                )
                            }
                        }
                    }
                }

                item(key = "button_toggles") {
                    val bs = draftConfig.buttonStyle
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingsToggleCard(
                            title = "Use Theme Accent for Active State",
                            subtitle = "Automatically tint Play/Pause and active toggles using current theme accent",
                            checked = bs.useThemeAccentForActive,
                            onCheckedChange = {
                                draftConfig = draftConfig.copy(buttonStyle = bs.copy(useThemeAccentForActive = it))
                            }
                        )
                        SettingsToggleCard(
                            title = "Active Button Glow",
                            subtitle = "Render soft neon halo around active and primary Play controls",
                            checked = bs.useGlow,
                            onCheckedChange = {
                                draftConfig = draftConfig.copy(buttonStyle = bs.copy(useGlow = it))
                            }
                        )
                        SettingsToggleCard(
                            title = "Show Video Title in Top Bar",
                            subtitle = "Display video title beside top-left overlay controls",
                            checked = draftConfig.showVideoTitleInTopBar,
                            onCheckedChange = {
                                draftConfig = draftConfig.copy(showVideoTitleInTopBar = it)
                            }
                        )
                    }
                }
            }

            PlayerCustomizeSection.SEEKBAR -> {
                item(key = "seekbar_style_panel") {
                    val sb = draftConfig.seekBarStyle
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingsToggleCard(
                            title = "Show Seek Bar in Overlay",
                            subtitle = "Display interactive timeline scrubber and timestamps",
                            checked = sb.visible,
                            onCheckedChange = { draftConfig = draftConfig.copy(seekBarStyle = sb.copy(visible = it)) }
                        )

                        GlassSurface(modifier = Modifier.fillMaxWidth(), enableShadow = false) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("Track Shape", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SeekBarTrackShape.entries.forEach { shape ->
                                        GlassChip(
                                            label = shape.displayName,
                                            selected = sb.trackShape == shape,
                                            onClick = { draftConfig = draftConfig.copy(seekBarStyle = sb.copy(trackShape = shape)) }
                                        )
                                    }
                                }

                                Text("Time Label Position", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SeekBarTimePosition.entries.forEach { pos ->
                                        GlassChip(
                                            label = pos.displayName,
                                            selected = sb.timePosition == pos,
                                            onClick = { draftConfig = draftConfig.copy(seekBarStyle = sb.copy(timePosition = pos)) }
                                        )
                                    }
                                }

                                LabeledCustomizationSlider(
                                    label = "Track Thickness: ${sb.trackThicknessDp.roundToInt()} dp",
                                    value = sb.trackThicknessDp,
                                    range = 2f..12f,
                                    onChange = { draftConfig = draftConfig.copy(seekBarStyle = sb.copy(trackThicknessDp = it)) }
                                )
                                LabeledCustomizationSlider(
                                    label = "Thumb Size: ${sb.thumbSizeDp.roundToInt()} dp",
                                    value = sb.thumbSizeDp,
                                    range = 8f..24f,
                                    onChange = { draftConfig = draftConfig.copy(seekBarStyle = sb.copy(thumbSizeDp = it)) }
                                )
                                LabeledCustomizationSlider(
                                    label = "Inactive Track Opacity: ${(sb.inactiveTrackOpacity * 100).roundToInt()}%",
                                    value = sb.inactiveTrackOpacity,
                                    range = 0.08f..0.85f,
                                    onChange = { draftConfig = draftConfig.copy(seekBarStyle = sb.copy(inactiveTrackOpacity = it)) }
                                )

                                if (!sb.useThemeAccent) {
                                    ColorSwatchPickerRow(
                                        label = "Active Track Color",
                                        selectedArgb = sb.activeTrackColorArgb,
                                        onSelect = { draftConfig = draftConfig.copy(seekBarStyle = sb.copy(activeTrackColorArgb = it)) }
                                    )
                                }
                                ColorSwatchPickerRow(
                                    label = "Thumb Color",
                                    selectedArgb = sb.thumbColorArgb,
                                    onSelect = { draftConfig = draftConfig.copy(seekBarStyle = sb.copy(thumbColorArgb = it)) }
                                )
                            }
                        }

                        SettingsToggleCard(
                            title = "Use Theme Accent Color",
                            subtitle = "Match active track and thumb border to current theme",
                            checked = sb.useThemeAccent,
                            onCheckedChange = { draftConfig = draftConfig.copy(seekBarStyle = sb.copy(useThemeAccent = it)) }
                        )
                        SettingsToggleCard(
                            title = "Show Current & Total Time Labels",
                            subtitle = "Display playback timestamp indicators along seek bar",
                            checked = sb.showTimeLabels,
                            onCheckedChange = { draftConfig = draftConfig.copy(seekBarStyle = sb.copy(showTimeLabels = it)) }
                        )
                        SettingsToggleCard(
                            title = "Seek Thumb Glow",
                            subtitle = "Highlight active scrubber thumb with soft ambient shadow",
                            checked = sb.glowEnabled,
                            onCheckedChange = { draftConfig = draftConfig.copy(seekBarStyle = sb.copy(glowEnabled = it)) }
                        )
                    }
                }
            }

            PlayerCustomizeSection.TIMING -> {
                item(key = "speed_and_autohide_panel") {
                    val ah = draftConfig.autoHide
                    val activeSpeeds = draftConfig.resolvedSpeedPresets()
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GlassSurface(modifier = Modifier.fillMaxWidth(), enableShadow = false) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Selectable Playback Speed Presets",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = "Choose which speed options appear in the Speed menu during playback (minimum 1).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    VideoPlayerCustomizationConfig.ALL_SPEED_CANDIDATES.forEach { candidate ->
                                        val isIncluded = activeSpeeds.any { kotlin.math.abs(it - candidate) < 0.02f }
                                        GlassChip(
                                            label = "${candidate}x",
                                            selected = isIncluded,
                                            onClick = {
                                                val nextList = if (isIncluded) {
                                                    if (activeSpeeds.size > 1) {
                                                        activeSpeeds.filterNot { kotlin.math.abs(it - candidate) < 0.02f }
                                                    } else activeSpeeds
                                                } else {
                                                    (activeSpeeds + candidate).sorted()
                                                }
                                                draftConfig = draftConfig.copy(speedPresets = nextList)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        SettingsToggleCard(
                            title = "Auto-Hide Controls While Playing",
                            subtitle = "Fade overlay controls cleanly after inactivity during playback",
                            checked = ah.enabled,
                            onCheckedChange = { draftConfig = draftConfig.copy(autoHide = ah.copy(enabled = it)) }
                        )

                        GlassSurface(modifier = Modifier.fillMaxWidth(), enableShadow = false) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Hide Delay: ${"%.1f".format(ah.delayMs / 1000f)}s (${ah.delayMs} ms)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = tokens.textPrimary
                                    )
                                    GlassChip(
                                        label = "1.3s Default",
                                        selected = ah.delayMs == 1300L,
                                        onClick = { draftConfig = draftConfig.copy(autoHide = ah.copy(delayMs = 1300L)) }
                                    )
                                }
                                Slider(
                                    value = ah.delayMs.toFloat(),
                                    onValueChange = {
                                        val snapped = ((it / 100f).roundToInt() * 100L).coerceIn(500L, 6000L)
                                        draftConfig = draftConfig.copy(autoHide = ah.copy(delayMs = snapped))
                                    },
                                    valueRange = 500f..6000f
                                )
                                LabeledCustomizationSlider(
                                    label = "Fade-In Duration: ${ah.fadeInMs} ms",
                                    value = ah.fadeInMs.toFloat(),
                                    range = 80f..450f,
                                    onChange = { draftConfig = draftConfig.copy(autoHide = ah.copy(fadeInMs = it.roundToInt())) }
                                )
                                LabeledCustomizationSlider(
                                    label = "Fade-Out Duration: ${ah.fadeOutMs} ms",
                                    value = ah.fadeOutMs.toFloat(),
                                    range = 80f..450f,
                                    onChange = { draftConfig = draftConfig.copy(autoHide = ah.copy(fadeOutMs = it.roundToInt())) }
                                )
                            }
                        }

                        SettingsToggleCard(
                            title = "Keep Controls Visible While Paused",
                            subtitle = "Prevent overlay fade-out when playback is paused",
                            checked = ah.keepVisibleWhilePaused,
                            onCheckedChange = { draftConfig = draftConfig.copy(autoHide = ah.copy(keepVisibleWhilePaused = it)) }
                        )
                    }
                }
            }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActionItemCustomizerCard(
    item: PlayerControlActionItem,
    overlayState: PlayerOverlayStateSnapshot,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    zonePickerExpanded: Boolean,
    onToggleZonePicker: () -> Unit,
    onToggleVisible: (Boolean) -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onTogglePortrait: (Boolean) -> Unit,
    onToggleFullscreen: (Boolean) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onMoveToZone: (PlayerControlZone) -> Unit
) {
    val tokens = LocalGlassTokens.current
    GlassSurface(modifier = Modifier.fillMaxWidth(), enableShadow = false) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(tokens.primaryAccent.copy(alpha = if (item.visible && item.enabled) 0.18f else 0.08f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = actionIconFor(item.id, overlayState),
                        contentDescription = null,
                        tint = if (item.visible && item.enabled) tokens.primaryAccent else tokens.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.id.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "${item.zone.displayName} • ${item.id.description}",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
                Switch(checked = item.visible, onCheckedChange = onToggleVisible)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    GlassChip(
                        label = item.zone.displayName,
                        selected = zonePickerExpanded,
                        onClick = onToggleZonePicker
                    )
                    GlassChip(
                        label = if (item.enabled) "Enabled" else "Disabled",
                        selected = item.enabled,
                        onClick = { onToggleEnabled(!item.enabled) }
                    )
                    GlassChip(
                        label = "Portrait",
                        selected = item.showInPortrait,
                        onClick = { onTogglePortrait(!item.showInPortrait) }
                    )
                    GlassChip(
                        label = "Fullscreen",
                        selected = item.showInFullscreen,
                        onClick = { onToggleFullscreen(!item.showInFullscreen) }
                    )
                }
                Row {
                    IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                        Icon(
                            Icons.Rounded.ArrowUpward,
                            contentDescription = "Move up",
                            tint = if (canMoveUp) tokens.textPrimary else tokens.textSecondary.copy(alpha = 0.35f)
                        )
                    }
                    IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                        Icon(
                            Icons.Rounded.ArrowDownward,
                            contentDescription = "Move down",
                            tint = if (canMoveDown) tokens.textPrimary else tokens.textSecondary.copy(alpha = 0.35f)
                        )
                    }
                }
            }

            if (zonePickerExpanded) {
                Text(
                    text = "Move to Overlay Zone",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.primaryAccent
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlayerControlZone.entries.forEach { targetZone ->
                        GlassChip(
                            label = targetZone.displayName,
                            selected = item.zone == targetZone,
                            onClick = { onMoveToZone(targetZone) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LabeledCustomizationSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    val tokens = LocalGlassTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}
