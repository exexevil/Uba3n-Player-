package com.example.ui.settings

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AudioMiniPlayerPreset
import com.example.domain.model.AudioModePreferences
import com.example.domain.model.EqualizerPreset
import com.example.domain.model.MediaItemModel
import com.example.domain.model.MediaType
import com.example.domain.model.MiniPlayerPosition
import com.example.domain.model.formatDurationMs
import com.example.playback.SleepTimerOption
import com.example.ui.LuminaViewModel
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassSurface
import com.example.ui.miniplayer.AudioMiniPlayer
import com.example.ui.theme.LocalGlassTokens
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioMiniPlayerSettingsView(
    viewModel: LuminaViewModel,
    bottomContentPadding: Dp
) {
    val tokens = LocalGlassTokens.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val a = settings.audioModePrefs
    val sampleTrack = remember {
        MediaItemModel(
            id = 0L,
            mediaKey = "audio_preview",
            contentUri = "",
            type = MediaType.AUDIO,
            title = "Midnight Crimson Echoes",
            displayName = "midnight_crimson.mp3",
            artist = "𝑫𝒊𝒂𝒃𝒍𝒐 Audio Engine",
            durationMs = 215_000L
        )
    }

    val scrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }

    @Composable
    fun MiniPreviewBlock() {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Live Audio Mini-Player Preview",
                style = MaterialTheme.typography.titleSmall,
                color = tokens.textPrimary
            )
            AudioMiniPlayer(
                item = sampleTrack,
                isPlaying = true,
                positionMs = 86_000L,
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
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val pinPreview = maxHeight >= 480.dp
        Column(modifier = Modifier.fillMaxSize()) {
            if (pinPreview) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    MiniPreviewBlock()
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
                    MiniPreviewBlock()
                }

        GlassSurface(modifier = Modifier.fillMaxWidth(), strong = true) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Audio Mini-Player Presets", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AudioMiniPlayerPreset.entries.forEach { preset ->
                        GlassChip(
                            label = preset.displayName,
                            selected = a.miniPlayerPreset == preset,
                            onClick = { viewModel.updateAudioModePrefs(a.applyPreset(preset)) },
                            testTag = "audio_mini_preset_${preset.name.lowercase()}"
                        )
                    }
                }
            }
        }

        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Layout & Dimensions", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)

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
                    valueRange = 10f..38f
                )

                Text("Artwork Size: ${a.miniPlayerArtworkSizeDp.toInt()} dp", color = tokens.textPrimary)
                Slider(
                    value = a.miniPlayerArtworkSizeDp,
                    onValueChange = { viewModel.updateAudioModePrefs(a.copy(miniPlayerArtworkSizeDp = it)) },
                    valueRange = 32f..64f
                )

                Text("Element Spacing: ${a.miniPlayerItemSpacingDp.toInt()} dp", color = tokens.textPrimary)
                Slider(
                    value = a.miniPlayerItemSpacingDp,
                    onValueChange = { viewModel.updateAudioModePrefs(a.copy(miniPlayerItemSpacingDp = it)) },
                    valueRange = 2f..18f
                )

                Text("Width: ${(a.miniPlayerWidthFraction * 100).toInt()}%", color = tokens.textPrimary)
                Slider(
                    value = a.miniPlayerWidthFraction,
                    onValueChange = { viewModel.updateAudioModePrefs(a.copy(miniPlayerWidthFraction = it)) },
                    valueRange = 0.65f..1.0f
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
            }
        }

        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Glass, Colors & Glow", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)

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

                ColorSwatchPickerRow(
                    label = "Custom Accent Color (when Dynamic Colors is off)",
                    selectedArgb = a.miniPlayerCustomAccentArgb,
                    onSelect = { viewModel.updateAudioModePrefs(a.copy(miniPlayerCustomAccentArgb = it, miniPlayerUseDynamicColors = false)) }
                )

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
                        Text("Auto-Hide Controls", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                        Text("Fade buttons out after inactivity while keeping artwork & bar visible", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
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
                    Text("Auto-Hide Delay: ${a.miniPlayerAutoHideDelayMs} ms", color = tokens.textPrimary)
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

        SettingsToggleCard("Dynamic Artwork Colors", "Extract glow & gradient colors from active album art", a.miniPlayerUseDynamicColors, onCheckedChange = {
            viewModel.updateAudioModePrefs(a.copy(miniPlayerUseDynamicColors = it))
        })
        SettingsToggleCard("Gradient Surface Fill", "Subtle horizontal ambient gradient across mini-player", a.miniPlayerUseGradient, onCheckedChange = {
            viewModel.updateAudioModePrefs(a.copy(miniPlayerUseGradient = it))
        })
        SettingsToggleCard("Ambient Accent Border", "Color border edge using active track palette", a.miniPlayerAccentBorder, onCheckedChange = {
            viewModel.updateAudioModePrefs(a.copy(miniPlayerAccentBorder = it))
        })
        SettingsToggleCard("Show Album Artwork", "Display album art or video frame in mini-player", a.miniPlayerShowArtwork, onCheckedChange = {
            viewModel.updateAudioModePrefs(a.copy(miniPlayerShowArtwork = it))
        })
        SettingsToggleCard("Spinning Vinyl Artwork", "Rotate circular artwork disc while playing", a.miniPlayerSpinArtwork, onCheckedChange = {
            viewModel.updateAudioModePrefs(a.copy(miniPlayerSpinArtwork = it))
        })
        SettingsToggleCard("Show Song Title", "Display active track or video title", a.miniPlayerShowTitle, onCheckedChange = {
            viewModel.updateAudioModePrefs(a.copy(miniPlayerShowTitle = it))
        })
        SettingsToggleCard("Show Artist Name", "Display artist or album subtitle", a.miniPlayerShowArtist, onCheckedChange = {
            viewModel.updateAudioModePrefs(a.copy(miniPlayerShowArtist = it))
        })
        SettingsToggleCard("Show Play / Pause Button", "Include quick play/pause button", a.miniPlayerShowPlayPause, onCheckedChange = {
            viewModel.updateAudioModePrefs(a.copy(miniPlayerShowPlayPause = it))
        })
        SettingsToggleCard("Show Next / Previous Controls", "Include skip track controls", a.miniPlayerShowNextPrev, onCheckedChange = {
            viewModel.updateAudioModePrefs(a.copy(miniPlayerShowNextPrev = it))
        })
        SettingsToggleCard("Show Expand Button", "Show dedicated button to open full Audio Mode", a.miniPlayerShowExpand, onCheckedChange = {
            viewModel.updateAudioModePrefs(a.copy(miniPlayerShowExpand = it))
        })
        SettingsToggleCard("Show Dismiss / Close Button", "Show X button on Audio Mini-Player", a.miniPlayerShowClose, onCheckedChange = {
            viewModel.updateAudioModePrefs(a.copy(miniPlayerShowClose = it))
        })
        SettingsToggleCard("Show Progress Bar", "Thin ambient gradient track progress bar", a.miniPlayerShowProgress, onCheckedChange = {
            viewModel.updateAudioModePrefs(a.copy(miniPlayerShowProgress = it))
        })
        SettingsToggleCard("Tap Anywhere to Expand", "Tapping the bar opens full Audio Mode", a.miniPlayerTapToExpand, onCheckedChange = {
            viewModel.updateAudioModePrefs(a.copy(miniPlayerTapToExpand = it))
        })
        SettingsToggleCard("Dismiss Keeps Audio Playing", "Closing mini-player hides the banner without stopping audio", a.miniPlayerDismissKeepsPlayback, onCheckedChange = {
            viewModel.updateAudioModePrefs(a.copy(miniPlayerDismissKeepsPlayback = it))
        })
        SettingsToggleCard("Compact Layout Mode", "Streamlined compact bar", a.miniPlayerCompactLayout, onCheckedChange = {
            viewModel.updateAudioModePrefs(a.copy(miniPlayerCompactLayout = it))
        })

        OutlinedButton(
            onClick = {
                val defaults = AudioModePreferences()
                viewModel.updateAudioModePrefs(
                    a.copy(
                        miniPlayerPreset = defaults.miniPlayerPreset,
                        miniPlayerHeightDp = defaults.miniPlayerHeightDp,
                        miniPlayerCornerRadiusDp = defaults.miniPlayerCornerRadiusDp,
                        miniPlayerArtworkSizeDp = defaults.miniPlayerArtworkSizeDp,
                        miniPlayerItemSpacingDp = defaults.miniPlayerItemSpacingDp,
                        miniPlayerTransparency = defaults.miniPlayerTransparency,
                        miniPlayerBlurDp = defaults.miniPlayerBlurDp,
                        miniPlayerShowArtwork = defaults.miniPlayerShowArtwork,
                        miniPlayerSpinArtwork = defaults.miniPlayerSpinArtwork,
                        miniPlayerShowTitle = defaults.miniPlayerShowTitle,
                        miniPlayerShowArtist = defaults.miniPlayerShowArtist,
                        miniPlayerShowPlayPause = defaults.miniPlayerShowPlayPause,
                        miniPlayerShowNextPrev = defaults.miniPlayerShowNextPrev,
                        miniPlayerShowClose = defaults.miniPlayerShowClose,
                        miniPlayerShowExpand = defaults.miniPlayerShowExpand,
                        miniPlayerShowProgress = defaults.miniPlayerShowProgress,
                        miniPlayerAccentBorder = defaults.miniPlayerAccentBorder,
                        miniPlayerTapToExpand = defaults.miniPlayerTapToExpand,
                        miniPlayerDismissKeepsPlayback = defaults.miniPlayerDismissKeepsPlayback,
                        miniPlayerUseDynamicColors = defaults.miniPlayerUseDynamicColors,
                        miniPlayerUseGradient = defaults.miniPlayerUseGradient,
                        miniPlayerCompactLayout = defaults.miniPlayerCompactLayout,
                        miniPlayerWidthFraction = defaults.miniPlayerWidthFraction,
                        miniPlayerPosition = defaults.miniPlayerPosition,
                        miniPlayerBorderThicknessDp = defaults.miniPlayerBorderThicknessDp,
                        miniPlayerGlowIntensity = defaults.miniPlayerGlowIntensity,
                        miniPlayerAutoHideControls = defaults.miniPlayerAutoHideControls,
                        miniPlayerAutoHideDelayMs = defaults.miniPlayerAutoHideDelayMs,
                        miniPlayerFadeAnimationDurationMs = defaults.miniPlayerFadeAnimationDurationMs
                    )
                )
                viewModel.showMessage("Audio Mini-Player reset to Premium Glass defaults.")
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Reset Audio Mini-Player Defaults")
        }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EqualizerSettingsView(
    viewModel: LuminaViewModel,
    bottomContentPadding: Dp
) {
    val tokens = LocalGlassTokens.current
    val audioEffects = viewModel.audioEffects
    val eqConfig by audioEffects.config.collectAsStateWithLifecycle()
    val hwState by audioEffects.hardwareState.collectAsStateWithLifecycle()
    val activeSleep by audioEffects.activeSleepOption.collectAsStateWithLifecycle()
    val sleepRemainingMs by audioEffects.sleepRemainingMs.collectAsStateWithLifecycle()
    val stopAfterTrack by audioEffects.stopAfterCurrentTrack.collectAsStateWithLifecycle()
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = tokens.primaryAccent)
                    Column {
                        Text("Master Equalizer", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        Text(
                            if (hwState.equalizerSupported) "Hardware DSP active" else "Applies automatically on audio session",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                }
                Switch(
                    checked = eqConfig.enabled,
                    onCheckedChange = { audioEffects.updateConfig(eqConfig.copy(enabled = it)) }
                )
            }
        }

        Text("Presets", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(EqualizerPreset.entries) { preset ->
                GlassChip(
                    label = preset.displayName,
                    selected = eqConfig.preset == preset,
                    onClick = { audioEffects.selectPreset(preset) }
                )
            }
        }

        val bandCount = hwState.bandCount.coerceIn(5, 8)
        val bands = eqConfig.normalizedBands(bandCount)
        val minMb = hwState.minBandLevelMb.toFloat()
        val maxMb = hwState.maxBandLevelMb.coerceAtLeast(hwState.minBandLevelMb + 100).toFloat()

        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Frequency Bands", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                bands.forEachIndexed { idx, mb ->
                    val hz = hwState.bandCenterFreqHz.getOrElse(idx) { 1000 }
                    val freqLabel = if (hz >= 1000) "${"%.1f".format(hz / 1000f)} kHz" else "$hz Hz"
                    val dbVal = mb / 100f
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(freqLabel, style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary, modifier = Modifier.width(68.dp))
                        Slider(
                            value = mb.toFloat().coerceIn(minMb, maxMb),
                            onValueChange = { v -> audioEffects.updateBandLevel(idx, v.roundToInt()) },
                            valueRange = minMb..maxMb,
                            enabled = eqConfig.enabled,
                            colors = SliderDefaults.colors(
                                thumbColor = tokens.primaryAccent,
                                activeTrackColor = tokens.primaryAccent
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${if (dbVal >= 0f) "+" else ""}${"%.1f".format(dbVal)} dB",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.primaryAccent,
                            modifier = Modifier.width(56.dp)
                        )
                    }
                }
            }
        }

        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Bass Boost (${(eqConfig.bassBoostStrength / 10f).roundToInt()}%)", color = tokens.textPrimary)
                Slider(
                    value = eqConfig.bassBoostStrength.toFloat(),
                    onValueChange = { audioEffects.updateConfig(eqConfig.copy(bassBoostStrength = it.roundToInt())) },
                    valueRange = 0f..1000f,
                    enabled = eqConfig.enabled
                )

                Text("Virtualizer / Surround (${(eqConfig.virtualizerStrength / 10f).roundToInt()}%)", color = tokens.textPrimary)
                Slider(
                    value = eqConfig.virtualizerStrength.toFloat(),
                    onValueChange = { audioEffects.updateConfig(eqConfig.copy(virtualizerStrength = it.roundToInt())) },
                    valueRange = 0f..1000f,
                    enabled = eqConfig.enabled
                )

                Text("Preamp Gain (${if (eqConfig.preampGainMb >= 0) "+" else ""}${"%.1f".format(eqConfig.preampGainMb / 100f)} dB)", color = tokens.textPrimary)
                Slider(
                    value = eqConfig.preampGainMb.toFloat(),
                    onValueChange = { audioEffects.updateConfig(eqConfig.copy(preampGainMb = it.roundToInt())) },
                    valueRange = -600f..1200f,
                    enabled = eqConfig.enabled
                )

                val balPct = (eqConfig.channelBalance * 100f).roundToInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            balPct < -2 -> "Stereo Balance: Left ${-balPct}%"
                            balPct > 2 -> "Stereo Balance: Right $balPct%"
                            else -> "Stereo Balance: Center"
                        },
                        color = tokens.textPrimary
                    )
                    if (balPct != 0) {
                        TextButton(onClick = { audioEffects.updateConfig(eqConfig.copy(channelBalance = 0f)) }) {
                            Text("Center")
                        }
                    }
                }
                Slider(
                    value = eqConfig.channelBalance,
                    onValueChange = { audioEffects.updateConfig(eqConfig.copy(channelBalance = it)) },
                    valueRange = -1f..1f
                )
            }
        }

        SettingsToggleCard(
            title = "Gapless Playback",
            subtitle = "Transition cleanly between tracks without artificial pauses",
            checked = eqConfig.gaplessEnabled,
            onCheckedChange = { audioEffects.updateConfig(eqConfig.copy(gaplessEnabled = it)) }
        )
        SettingsToggleCard(
            title = "Smooth Track Crossfade",
            subtitle = "Gentle volume ramp across track transitions (${"%.1f".format(eqConfig.crossfadeMs / 1000f)}s)",
            checked = eqConfig.crossfadeEnabled,
            onCheckedChange = { audioEffects.updateConfig(eqConfig.copy(crossfadeEnabled = it)) }
        )

        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = tokens.primaryAccent)
                        Text("Sleep Timer", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                    }
                    Text(
                        text = when {
                            stopAfterTrack -> "End of Track"
                            sleepRemainingMs > 0L -> formatDurationMs(sleepRemainingMs)
                            else -> "Off"
                        },
                        color = tokens.primaryAccent
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SleepTimerOption.entries.forEach { option ->
                        GlassChip(
                            label = option.label,
                            selected = activeSleep == option,
                            onClick = { audioEffects.setSleepTimer(option) }
                        )
                    }
                }
                HorizontalDivider(color = tokens.borderGlass)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Stop After Current Track", color = tokens.textPrimary)
                    Switch(
                        checked = stopAfterTrack,
                        onCheckedChange = { audioEffects.setStopAfterCurrentTrack(it) }
                    )
                }
            }
        }

        OutlinedButton(
            onClick = {
                audioEffects.resetToDefault()
                viewModel.showMessage("Equalizer reset to Normal.")
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Reset Equalizer & Effects")
        }
    }
}
