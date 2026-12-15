package com.example.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AnimationQuality
import com.example.domain.model.PerformancePreferences
import com.example.domain.model.PipAspectRatioOption
import com.example.playback.PipController
import com.example.ui.LuminaViewModel
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassSurface
import com.example.ui.theme.LocalGlassTokens
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PipSettingsView(
    viewModel: LuminaViewModel,
    bottomContentPadding: Dp
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val p = settings.playerPrefs
    val systemSupported = PipController.supportsPip(context)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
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
                    imageVector = Icons.Rounded.PictureInPictureAlt,
                    contentDescription = null,
                    tint = tokens.primaryAccent
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Native Android Picture-in-Picture",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = if (systemSupported) {
                            "Supported on this device. Switching apps or pressing Home/Back while a video plays seamlessly shrinks playback into an OS PiP window."
                        } else {
                            "Device system reported Picture-in-Picture unsupported; controls remain stored for compatible sessions."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
            }
        }

        SettingsToggleCard(
            title = "Enable Picture-in-Picture",
            subtitle = "Allow native PiP window for video playback",
            checked = p.pipEnabled,
            onCheckedChange = { viewModel.updatePlayerPrefs(p.copy(pipEnabled = it)) }
        )
        SettingsToggleCard(
            title = "Auto-Enter PiP When Leaving App",
            subtitle = "Automatically launch PiP on Home/Recents/Back while video is actively playing",
            checked = p.autoEnterPip,
            onCheckedChange = { viewModel.updatePlayerPrefs(p.copy(autoEnterPip = it)) }
        )
        SettingsToggleCard(
            title = "Show Play / Pause Action in PiP",
            subtitle = "Include Play/Pause remote action button on the PiP overlay",
            checked = p.pipShowPlayPause,
            onCheckedChange = { viewModel.updatePlayerPrefs(p.copy(pipShowPlayPause = it)) }
        )
        SettingsToggleCard(
            title = "Show Next / Previous Actions in PiP",
            subtitle = "Include Next & Previous remote actions when queue controls are visible",
            checked = p.pipShowNextPrev,
            onCheckedChange = { viewModel.updatePlayerPrefs(p.copy(pipShowNextPrev = it)) }
        )

        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("PiP Window Aspect Ratio", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PipAspectRatioOption.entries.forEach { opt ->
                        GlassChip(
                            label = opt.displayName,
                            selected = p.pipAspectRatio == opt,
                            onClick = { viewModel.updatePlayerPrefs(p.copy(pipAspectRatio = opt)) },
                            testTag = "pip_aspect_${opt.name.lowercase()}"
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = {
                viewModel.updatePlayerPrefs(
                    p.copy(
                        pipEnabled = true,
                        autoEnterPip = true,
                        pipShowPlayPause = true,
                        pipShowNextPrev = true,
                        pipAspectRatio = PipAspectRatioOption.AUTO
                    )
                )
                viewModel.showMessage("Picture-in-Picture settings reset to defaults.")
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Reset PiP Defaults")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PerformanceSettingsView(
    viewModel: LuminaViewModel,
    bottomContentPadding: Dp
) {
    val tokens = LocalGlassTokens.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val perf = settings.performance

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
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
                Icon(Icons.Rounded.Speed, contentDescription = null, tint = tokens.primaryAccent)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Rendering, Motion & Memory",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "Tune UI transition timing, GPU ambient intensity cap, and cached thumbnail limits.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
            }
        }

        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Animation Quality", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AnimationQuality.entries.forEach { quality ->
                        GlassChip(
                            label = quality.displayName,
                            selected = perf.animationQuality == quality,
                            onClick = { viewModel.updatePerformance(perf.copy(animationQuality = quality)) },
                            testTag = "perf_anim_${quality.name.lowercase()}"
                        )
                    }
                }

                Text("Max Ambient Glow Cap: ${(perf.ambientIntensityCap * 100).toInt()}%", color = tokens.textPrimary)
                Slider(
                    value = perf.ambientIntensityCap,
                    onValueChange = { viewModel.updatePerformance(perf.copy(ambientIntensityCap = it)) },
                    valueRange = 0.2f..1.0f
                )

                Text("Thumbnail Cache Budget: ${perf.thumbnailCacheMb} MB", color = tokens.textPrimary)
                Slider(
                    value = perf.thumbnailCacheMb.toFloat(),
                    onValueChange = {
                        val snapped = ((it / 16f).roundToInt() * 16).coerceIn(32, 256)
                        viewModel.updatePerformance(perf.copy(thumbnailCacheMb = snapped))
                    },
                    valueRange = 32f..256f
                )
            }
        }

        SettingsToggleCard(
            title = "Smooth Player Opening Transitions",
            subtitle = "Scale + vertical slide curve when launching video or audio mode",
            checked = perf.smoothOpeningTransitions,
            onCheckedChange = { viewModel.updatePerformance(perf.copy(smoothOpeningTransitions = it)) }
        )

        OutlinedButton(
            onClick = {
                viewModel.ambientEngine.clearCache()
                viewModel.showMessage("Ambient palette cache cleared.")
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("clear_ambient_cache_button")
        ) {
            Text("Clear Ambient Palette Cache")
        }

        OutlinedButton(
            onClick = {
                viewModel.updatePerformance(PerformancePreferences())
                viewModel.showMessage("Performance settings reset to Ultra Smooth.")
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Reset Performance Defaults")
        }
    }
}
