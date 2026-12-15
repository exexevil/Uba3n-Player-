package com.example.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.EqualizerConfig
import com.example.domain.model.EqualizerPreset
import com.example.domain.model.formatDurationMs
import com.example.playback.AudioEffectsController
import com.example.playback.SleepTimerOption
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassPillButton
import com.example.ui.components.GlassSurface
import com.example.ui.theme.LocalGlassTokens
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AudioEqualizerSheet(
    audioEffects: AudioEffectsController,
    onDismiss: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val eqConfig by audioEffects.config.collectAsStateWithLifecycle()
    val hwState by audioEffects.hardwareState.collectAsStateWithLifecycle()
    val activeSleep by audioEffects.activeSleepOption.collectAsStateWithLifecycle()
    val sleepRemainingMs by audioEffects.sleepRemainingMs.collectAsStateWithLifecycle()
    val stopAfterTrack by audioEffects.stopAfterCurrentTrack.collectAsStateWithLifecycle()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.surfaceGlassStrong
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = tokens.primaryAccent)
                    Text(
                        text = "Equalizer & Audio Effects",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { audioEffects.resetToDefault() }) {
                        Icon(Icons.Rounded.Restore, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset")
                    }
                    Switch(
                        checked = eqConfig.enabled,
                        onCheckedChange = { audioEffects.updateConfig(eqConfig.copy(enabled = it)) },
                        modifier = Modifier.testTag("eq_master_switch")
                    )
                }
            }

            if (!hwState.equalizerSupported) {
                GlassSurface(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Hardware multiband equalizer attaches automatically when an active audio session opens. Stereo balance, gapless, crossfade & sleep timer remain active.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Text(
                text = "Presets",
                style = MaterialTheme.typography.labelLarge,
                color = tokens.textSecondary
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(EqualizerPreset.entries) { preset ->
                    GlassChip(
                        label = preset.displayName,
                        selected = eqConfig.preset == preset,
                        onClick = { audioEffects.selectPreset(preset) },
                        testTag = "eq_preset_${preset.name.lowercase()}"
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
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Frequency Bands",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary
                    )
                    bands.forEachIndexed { idx, mb ->
                        val hz = hwState.bandCenterFreqHz.getOrElse(idx) { 1000 }
                        val freqLabel = if (hz >= 1000) "${"%.1f".format(hz / 1000f)} kHz" else "$hz Hz"
                        val dbVal = mb / 100f
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = freqLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.textSecondary,
                                modifier = Modifier.width(68.dp)
                            )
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

            // Spatial & Enhancement Sliders
            GlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Spatial & Enhancement",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary
                    )

                    EqLabeledSlider(
                        label = "Bass Boost",
                        valueText = "${(eqConfig.bassBoostStrength / 10f).roundToInt()}%",
                        value = eqConfig.bassBoostStrength.toFloat(),
                        range = 0f..1000f,
                        enabled = eqConfig.enabled,
                        onValueChange = {
                            audioEffects.updateConfig(eqConfig.copy(bassBoostStrength = it.roundToInt()))
                        }
                    )

                    EqLabeledSlider(
                        label = "Virtualizer / Surround",
                        valueText = "${(eqConfig.virtualizerStrength / 10f).roundToInt()}%",
                        value = eqConfig.virtualizerStrength.toFloat(),
                        range = 0f..1000f,
                        enabled = eqConfig.enabled,
                        onValueChange = {
                            audioEffects.updateConfig(eqConfig.copy(virtualizerStrength = it.roundToInt()))
                        }
                    )

                    EqLabeledSlider(
                        label = "Preamp / Gain",
                        valueText = "${if (eqConfig.preampGainMb >= 0) "+" else ""}${"%.1f".format(eqConfig.preampGainMb / 100f)} dB",
                        value = eqConfig.preampGainMb.toFloat(),
                        range = -600f..1200f,
                        enabled = eqConfig.enabled,
                        onValueChange = {
                            audioEffects.updateConfig(eqConfig.copy(preampGainMb = it.roundToInt()))
                        }
                    )

                    val balPct = (eqConfig.channelBalance * 100f).roundToInt()
                    val balText = when {
                        balPct < -2 -> "Left ${-balPct}%"
                        balPct > 2 -> "Right $balPct%"
                        else -> "Center"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Stereo L/R Balance ($balText)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textPrimary
                        )
                        if (balPct != 0) {
                            TextButton(
                                onClick = { audioEffects.updateConfig(eqConfig.copy(channelBalance = 0f)) }
                            ) {
                                Text("Center")
                            }
                        }
                    }
                    Slider(
                        value = eqConfig.channelBalance,
                        onValueChange = { audioEffects.updateConfig(eqConfig.copy(channelBalance = it)) },
                        valueRange = -1f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = tokens.secondaryAccent,
                            activeTrackColor = tokens.secondaryAccent
                        )
                    )
                }
            }

            // Playback Transitions (Crossfade & Gapless)
            GlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EqToggleRow(
                        label = "Gapless Playback",
                        checked = eqConfig.gaplessEnabled,
                        onCheckedChange = { audioEffects.updateConfig(eqConfig.copy(gaplessEnabled = it)) }
                    )
                    EqToggleRow(
                        label = "Smooth Track Crossfade",
                        checked = eqConfig.crossfadeEnabled,
                        onCheckedChange = { audioEffects.updateConfig(eqConfig.copy(crossfadeEnabled = it)) }
                    )
                    if (eqConfig.crossfadeEnabled) {
                        EqLabeledSlider(
                            label = "Crossfade Window",
                            valueText = "${"%.1f".format(eqConfig.crossfadeMs / 1000f)}s",
                            value = eqConfig.crossfadeMs.toFloat(),
                            range = 500f..6000f,
                            enabled = true,
                            onValueChange = {
                                audioEffects.updateConfig(eqConfig.copy(crossfadeMs = it.roundToInt()))
                            }
                        )
                    }
                }
            }

            HorizontalDivider(color = tokens.borderGlass)

            // Sleep Timer & Stop After Current Track
            GlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = tokens.primaryAccent)
                            Text(
                                text = "Sleep Timer",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textPrimary
                            )
                        }
                        val statusBadge = when {
                            stopAfterTrack -> "Stopping at End of Track"
                            sleepRemainingMs > 0L -> formatDurationMs(sleepRemainingMs)
                            else -> "Off"
                        }
                        Text(
                            text = statusBadge,
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.primaryAccent
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SleepTimerOption.entries.forEach { option ->
                            GlassChip(
                                label = option.label,
                                selected = activeSleep == option,
                                onClick = { audioEffects.setSleepTimer(option) },
                                testTag = "sleep_timer_${option.name.lowercase()}"
                            )
                        }
                    }

                    EqToggleRow(
                        label = "Stop After Current Track",
                        checked = stopAfterTrack,
                        onCheckedChange = { audioEffects.setStopAfterCurrentTrack(it) }
                    )
                }
            }

            GlassPillButton(
                onClick = onDismiss,
                accent = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Done", color = tokens.textPrimary, fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun EqLabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit
) {
    val tokens = LocalGlassTokens.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = tokens.primaryAccent)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = tokens.primaryAccent,
                activeTrackColor = tokens.primaryAccent
            )
        )
    }
}

@Composable
private fun EqToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = LocalGlassTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
