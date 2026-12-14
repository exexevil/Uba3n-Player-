package com.example.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ambient.AmbientLightingBackdrop
import com.example.ambient.ambientCardGlow
import com.example.domain.model.AmbientColorMode
import com.example.domain.model.AmbientPosition
import com.example.domain.model.GlassThemePreset
import com.example.domain.model.IconAppearance
import com.example.domain.model.MediaItemModel
import com.example.domain.model.MediaType
import com.example.domain.model.MiniPlayerAlignment
import com.example.domain.model.MiniPlayerAnimationStyle
import com.example.domain.model.MiniPlayerProgressStyle
import com.example.domain.model.MiniPlayerSizePreset
import com.example.domain.model.NavBarStyle
import com.example.domain.model.NavIndicatorStyle
import com.example.domain.model.PlaybackActionBarConfig
import com.example.ui.LuminaViewModel
import com.example.ui.components.FloatingGlassNavBar
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassPlaybackActionBar
import com.example.ui.components.GlassSurface
import com.example.ui.components.LuminaTab
import com.example.ui.miniplayer.FloatingMiniPlayer
import com.example.ui.playlists.TextPromptDialog
import com.example.ui.theme.LocalGlassTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeCustomizationScreen(
    viewModel: LuminaViewModel,
    bottomContentPadding: Dp
) {
    val tokens = LocalGlassTokens.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val savedThemes by viewModel.savedThemes.collectAsStateWithLifecycle()
    val t = settings.theme
    var showSaveDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = bottomContentPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live Theme Preview
        GlassSurface(modifier = Modifier.fillMaxWidth(), strong = true) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Live Theme Preview • ${t.name}", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassChip(label = "Primary Accent", selected = true, onClick = {})
                    GlassChip(label = "Glass Surface", selected = false, onClick = {})
                }
            }
        }

        // 7 Predefined Presets
        Text("Predefined Glass Themes", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassThemePreset.entries.filter { it != GlassThemePreset.CUSTOM }.forEach { preset ->
                GlassChip(
                    label = preset.displayName,
                    selected = t.preset == preset,
                    onClick = { viewModel.applyThemePreset(preset) },
                    testTag = "theme_preset_${preset.name.lowercase()}"
                )
            }
        }

        if (savedThemes.isNotEmpty()) {
            Text("Saved Custom Themes", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
            savedThemes.forEach { saved ->
                GlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    accentBorderColor = if (t.id == saved.id) tokens.primaryAccent else null,
                    onClick = { viewModel.updateTheme(saved) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(saved.name, color = tokens.textPrimary, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.deleteSavedTheme(saved.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete custom theme", tint = tokens.textSecondary)
                        }
                    }
                }
            }
        }

        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ColorSwatchPickerRow(
                    label = "Primary Accent Color",
                    selectedArgb = t.primaryAccentArgb,
                    onSelect = { viewModel.updateTheme(t.copy(preset = GlassThemePreset.CUSTOM, primaryAccentArgb = it)) }
                )
                ColorSwatchPickerRow(
                    label = "Secondary Accent Color",
                    selectedArgb = t.secondaryAccentArgb,
                    onSelect = { viewModel.updateTheme(t.copy(preset = GlassThemePreset.CUSTOM, secondaryAccentArgb = it)) }
                )
                ColorSwatchPickerRow(
                    label = "Background Tone",
                    selectedArgb = t.backgroundArgb,
                    onSelect = {
                        val isLightBg = it == 0xFFF1F5F9L || it == 0xFFE2E8F0L
                        viewModel.updateTheme(t.copy(preset = GlassThemePreset.CUSTOM, backgroundArgb = it, isLight = isLightBg))
                    }
                )

                Text("Glass Transparency: ${(t.glassTransparency * 100).toInt()}%", color = tokens.textPrimary)
                Slider(
                    value = t.glassTransparency,
                    onValueChange = { viewModel.updateTheme(t.copy(preset = GlassThemePreset.CUSTOM, glassTransparency = it)) },
                    valueRange = 0.06f..0.75f
                )

                Text("Blur Intensity: ${t.blurIntensity.toInt()} dp", color = tokens.textPrimary)
                Slider(
                    value = t.blurIntensity,
                    onValueChange = { viewModel.updateTheme(t.copy(preset = GlassThemePreset.CUSTOM, blurIntensity = it)) },
                    valueRange = 0f..36f
                )

                Text("Border Opacity: ${(t.borderOpacity * 100).toInt()}%", color = tokens.textPrimary)
                Slider(
                    value = t.borderOpacity,
                    onValueChange = { viewModel.updateTheme(t.copy(preset = GlassThemePreset.CUSTOM, borderOpacity = it)) },
                    valueRange = 0.08f..0.60f
                )

                Text("Corner Radius: ${t.cornerRadiusDp.toInt()} dp", color = tokens.textPrimary)
                Slider(
                    value = t.cornerRadiusDp,
                    onValueChange = { viewModel.updateTheme(t.copy(preset = GlassThemePreset.CUSTOM, cornerRadiusDp = it)) },
                    valueRange = 8f..32f
                )

                Text("Shadow Intensity: ${(t.shadowIntensity * 100).toInt()}%", color = tokens.textPrimary)
                Slider(
                    value = t.shadowIntensity,
                    onValueChange = { viewModel.updateTheme(t.copy(preset = GlassThemePreset.CUSTOM, shadowIntensity = it)) },
                    valueRange = 0f..0.7f
                )

                Text("Icon Style", color = tokens.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconAppearance.entries.forEach { app ->
                        GlassChip(
                            label = app.displayName,
                            selected = t.iconAppearance == app,
                            onClick = { viewModel.updateTheme(t.copy(preset = GlassThemePreset.CUSTOM, iconAppearance = app)) }
                        )
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { showSaveDialog = true },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Theme")
            }
            OutlinedButton(
                onClick = { viewModel.resetTheme() },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reset")
            }
        }
    }

    if (showSaveDialog) {
        TextPromptDialog(
            title = "Save Custom Theme",
            initialValue = "My Glass Theme",
            placeholder = "Theme name",
            confirmLabel = "Save",
            onConfirm = {
                viewModel.saveCustomTheme(t, it)
                showSaveDialog = false
            },
            onDismiss = { showSaveDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AmbientCustomizationScreen(
    viewModel: LuminaViewModel,
    bottomContentPadding: Dp
) {
    val tokens = LocalGlassTokens.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val a = settings.ambient

    val previewPrimary = if (a.colorMode == AmbientColorMode.STATIC_CUSTOM || !a.dynamicColorExtraction) {
        Color(a.staticPrimaryArgb)
    } else tokens.primaryAccent
    val previewSecondary = if (a.colorMode == AmbientColorMode.STATIC_CUSTOM || !a.dynamicColorExtraction) {
        Color(a.staticSecondaryArgb)
    } else tokens.secondaryAccent

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = bottomContentPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live Ambient Preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(tokens.background)
        ) {
            AmbientLightingBackdrop(
                primaryColor = previewPrimary,
                secondaryColor = previewSecondary,
                config = a,
                modifier = Modifier.fillMaxSize()
            ) {
                GlassSurface(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth(0.84f)
                        .ambientCardGlow(
                            primaryColor = previewPrimary,
                            secondaryColor = previewSecondary,
                            enabled = a.enabled && a.libraryCardLighting,
                            intensity = a.intensity,
                            cornerRadius = tokens.cornerRadius
                        ),
                    accentBorderColor = previewPrimary
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = previewPrimary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Live Ambient Preview", fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                            Text("Intensity ${(a.intensity * 100).toInt()}% • ${a.position.displayName}", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                        }
                    }
                }
            }
        }

        SettingsToggleCard(
            title = "Enable Ambient Lighting",
            subtitle = "Master switch for dynamic ambient illumination",
            checked = a.enabled,
            onCheckedChange = { viewModel.updateAmbient(a.copy(enabled = it)) }
        )

        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Intensity: ${(a.intensity * 100).toInt()}%", color = tokens.textPrimary)
                Slider(value = a.intensity, onValueChange = { viewModel.updateAmbient(a.copy(intensity = it)) }, valueRange = 0.1f..1.0f)

                Text("Blur Amount: ${a.blurAmountDp.toInt()} dp", color = tokens.textPrimary)
                Slider(value = a.blurAmountDp, onValueChange = { viewModel.updateAmbient(a.copy(blurAmountDp = it)) }, valueRange = 4f..80f)

                Text("Glow Spread: ${String.format("%.2f", a.glowSpread)}x", color = tokens.textPrimary)
                Slider(value = a.glowSpread, onValueChange = { viewModel.updateAmbient(a.copy(glowSpread = it)) }, valueRange = 0.6f..1.9f)

                Text("Lighting Brightness: ${(a.brightness * 100).toInt()}%", color = tokens.textPrimary)
                Slider(value = a.brightness, onValueChange = { viewModel.updateAmbient(a.copy(brightness = it)) }, valueRange = 0.25f..1.0f)

                Text("Transition Animation Speed: ${String.format("%.1f", a.animationSpeed)}x", color = tokens.textPrimary)
                Slider(value = a.animationSpeed, onValueChange = { viewModel.updateAmbient(a.copy(animationSpeed = it)) }, valueRange = 0.4f..2.2f)

                Text("Lighting Position", color = tokens.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AmbientPosition.entries.forEach { pos ->
                        GlassChip(
                            label = pos.displayName,
                            selected = a.position == pos,
                            onClick = { viewModel.updateAmbient(a.copy(position = pos)) }
                        )
                    }
                }

                Text("Color Mode", color = tokens.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AmbientColorMode.entries.forEach { mode ->
                        GlassChip(
                            label = mode.displayName,
                            selected = a.colorMode == mode,
                            onClick = { viewModel.updateAmbient(a.copy(colorMode = mode)) }
                        )
                    }
                }

                ColorSwatchPickerRow(
                    label = "Static Primary Color",
                    selectedArgb = a.staticPrimaryArgb,
                    onSelect = { viewModel.updateAmbient(a.copy(staticPrimaryArgb = it)) }
                )
                ColorSwatchPickerRow(
                    label = "Static Secondary Color",
                    selectedArgb = a.staticSecondaryArgb,
                    onSelect = { viewModel.updateAmbient(a.copy(staticSecondaryArgb = it)) }
                )
            }
        }

        SettingsToggleCard(
            title = "Dynamic Color Extraction",
            subtitle = "Extract dominant palette from video thumbnails",
            checked = a.dynamicColorExtraction,
            onCheckedChange = { viewModel.updateAmbient(a.copy(dynamicColorExtraction = it)) }
        )
        SettingsToggleCard(
            title = "Library Card Lighting",
            subtitle = "Soft ambient glow behind individual video cards",
            checked = a.libraryCardLighting,
            onCheckedChange = { viewModel.updateAmbient(a.copy(libraryCardLighting = it)) }
        )
        SettingsToggleCard(
            title = "Video Player Lighting",
            subtitle = "Ambient wash below player & info panel",
            checked = a.videoSpecificLighting,
            onCheckedChange = { viewModel.updateAmbient(a.copy(videoSpecificLighting = it)) }
        )
        SettingsToggleCard(
            title = "Fullscreen Ambient Lighting",
            subtitle = "Subtle cinema glow framing fullscreen video",
            checked = a.fullscreenLighting,
            onCheckedChange = { viewModel.updateAmbient(a.copy(fullscreenLighting = it)) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MiniPlayerCustomizationScreen(
    viewModel: LuminaViewModel,
    bottomContentPadding: Dp
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val hasOverlayPerm by viewModel.hasOverlayPermission.collectAsStateWithLifecycle()
    val m = settings.miniPlayer

    val sampleItem = remember {
        MediaItemModel(
            id = 0L,
            mediaKey = "preview_mini",
            contentUri = "",
            type = MediaType.VIDEO,
            title = "Lumina Ambient Preview",
            displayName = "preview.mp4",
            artist = "Drag or resize corners",
            durationMs = 180_000L
        )
    }

    var previewPlaying by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = bottomContentPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Interactive Live Mini-Player Preview (Drag, Resize Corners, Wait 1.3s to Auto-Hide)",
            style = MaterialTheme.typography.titleSmall,
            color = tokens.textPrimary
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(252.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF070B16))
                .border(1.dp, tokens.primaryAccent.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
        ) {
            val boxW = maxWidth.value
            val boxH = maxHeight.value
            FloatingMiniPlayer(
                item = sampleItem,
                player = null,
                isPlaying = previewPlaying,
                positionMs = 74_000L,
                durationMs = 180_000L,
                config = m,
                ambientConfig = settings.ambient,
                ambientEngine = viewModel.ambientEngine,
                gesturesConfig = settings.gestures,
                availableWidthDp = boxW,
                availableHeightDp = boxH,
                topSafeDp = 4f,
                bottomSafeDp = 4f,
                onExpand = {},
                onTogglePlayPause = { previewPlaying = !previewPlaying },
                onClose = {},
                onPrevious = {},
                onNext = {},
                onFloatOverApps = {},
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

        // Auto-Hide Controls (Default strictly 1300 ms)
        GlassSurface(modifier = Modifier.fillMaxWidth(), strong = true) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Auto-Hide Controls (Default 1.3s)", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Hide Mini Controls", color = tokens.textPrimary)
                        Text("Smoothly fade out buttons & resize handle visuals when idle", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                    }
                    Switch(
                        checked = m.autoHideControlsEnabled,
                        onCheckedChange = { viewModel.updateMiniPlayer(m.copy(autoHideControlsEnabled = it)) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Delay: ${m.resolvedAutoHideDelayMs()} ms (${"%.1f".format(m.resolvedAutoHideDelayMs() / 1000f)}s)",
                        color = tokens.textPrimary
                    )
                    GlassChip(
                        label = "Reset 1.3s",
                        selected = m.autoHideDelayMs == 1300L,
                        onClick = { viewModel.updateMiniPlayer(m.copy(autoHideDelayMs = 1300L)) },
                        testTag = "reset_mini_autohide_1300"
                    )
                }
                Slider(
                    value = m.resolvedAutoHideDelayMs().toFloat(),
                    onValueChange = {
                        val snapped = ((it / 100f).toInt() * 100L).coerceIn(500L, 5000L)
                        viewModel.updateMiniPlayer(m.copy(autoHideDelayMs = snapped))
                    },
                    valueRange = 500f..5000f
                )

                Text("Fade Duration: ${m.controlsAnimationDurationMs} ms", color = tokens.textPrimary)
                Slider(
                    value = m.controlsAnimationDurationMs.toFloat(),
                    onValueChange = { viewModel.updateMiniPlayer(m.copy(controlsAnimationDurationMs = it.toInt().coerceIn(80, 600))) },
                    valueRange = 80f..600f
                )
            }
        }

        SettingsToggleCard("Controls Fade-In Animation", "Animate controls smoothly when revealed by tap", m.controlsFadeInEnabled) {
            viewModel.updateMiniPlayer(m.copy(controlsFadeInEnabled = it))
        }
        SettingsToggleCard("Controls Fade-Out Animation", "Animate controls smoothly when auto-hiding", m.controlsFadeOutEnabled) {
            viewModel.updateMiniPlayer(m.copy(controlsFadeOutEnabled = it))
        }

        // Size Presets & Free Dimensions
        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Floating Video Size & Resize Bounds", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniPlayerSizePreset.entries.forEach { preset ->
                        GlassChip(
                            label = preset.displayName,
                            selected = m.sizePreset == preset,
                            onClick = {
                                viewModel.updateMiniPlayer(
                                    m.copy(
                                        sizePreset = preset,
                                        customWidthDp = if (preset == MiniPlayerSizePreset.CUSTOM) m.customWidthDp else preset.widthDp,
                                        customHeightDp = if (preset == MiniPlayerSizePreset.CUSTOM) m.customHeightDp else preset.heightDp
                                    )
                                )
                            }
                        )
                    }
                }

                Text("Custom Width: ${m.customWidthDp.toInt()} dp", color = tokens.textPrimary)
                Slider(
                    value = m.customWidthDp.coerceIn(m.minWidthDp, m.maxWidthDp),
                    onValueChange = { viewModel.updateMiniPlayer(m.copy(sizePreset = MiniPlayerSizePreset.CUSTOM, customWidthDp = it)) },
                    valueRange = m.minWidthDp.coerceAtLeast(120f)..m.maxWidthDp.coerceAtLeast(220f)
                )

                Text("Custom Height: ${m.customHeightDp.toInt()} dp", color = tokens.textPrimary)
                Slider(
                    value = m.customHeightDp.coerceIn(m.minHeightDp, m.maxHeightDp),
                    onValueChange = { viewModel.updateMiniPlayer(m.copy(sizePreset = MiniPlayerSizePreset.CUSTOM, customHeightDp = it)) },
                    valueRange = m.minHeightDp.coerceAtLeast(80f)..m.maxHeightDp.coerceAtLeast(180f)
                )

                Text("Minimum / Maximum Width: ${m.minWidthDp.toInt()}..${m.maxWidthDp.toInt()} dp", color = tokens.textPrimary)
                Slider(
                    value = m.maxWidthDp,
                    onValueChange = { viewModel.updateMiniPlayer(m.copy(maxWidthDp = it.coerceAtLeast(m.minWidthDp + 40f))) },
                    valueRange = 220f..420f
                )

                Text("Resize Handle Touch Size: ${m.resizeHandleSizeDp.toInt()} dp", color = tokens.textPrimary)
                Slider(
                    value = m.resizeHandleSizeDp,
                    onValueChange = { viewModel.updateMiniPlayer(m.copy(resizeHandleSizeDp = it)) },
                    valueRange = 18f..40f
                )
            }
        }

        SettingsToggleCard("Lock Video Aspect Ratio", "Preserve 16:9 proportions while drag-resizing corners", m.aspectRatioLocked) {
            viewModel.updateMiniPlayer(m.copy(aspectRatioLocked = it))
        }

        // Position & Edge Snapping
        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Floating Position & Edge Snapping", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniPlayerAlignment.entries.forEach { align ->
                        GlassChip(
                            label = align.displayName,
                            selected = m.alignmentPreset == align,
                            onClick = { viewModel.updateMiniPlayer(m.copy(alignmentPreset = align, savedPosXDp = -1f, savedPosYDp = -1f)) }
                        )
                    }
                }
                Text("Safe Edge Margin: ${m.edgeMarginDp.toInt()} dp", color = tokens.textPrimary)
                Slider(
                    value = m.edgeMarginDp,
                    onValueChange = { viewModel.updateMiniPlayer(m.copy(edgeMarginDp = it)) },
                    valueRange = 4f..32f
                )
                OutlinedButton(
                    onClick = {
                        viewModel.updateMiniPlayer(
                            m.copy(
                                savedPosXDp = -1f,
                                savedPosYDp = -1f,
                                alignmentPreset = MiniPlayerAlignment.BOTTOM_RIGHT
                            )
                        )
                        viewModel.showMessage("Floating position reset to Bottom Right.")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset Saved Position")
                }
            }
        }

        SettingsToggleCard("Allow Free Drag Positioning", "Move the video mini-player anywhere inside safe bounds", m.freePositionEnabled) {
            viewModel.updateMiniPlayer(m.copy(freePositionEnabled = it))
        }
        SettingsToggleCard("Snap to Horizontal Edge", "Automatically snap to left/right edge after drag release", m.edgeSnapEnabled) {
            viewModel.updateMiniPlayer(m.copy(edgeSnapEnabled = it))
        }
        SettingsToggleCard("Remember Last Position", "Restore your dragged coordinates on next minimize", m.rememberLastPosition) {
            viewModel.updateMiniPlayer(m.copy(rememberLastPosition = it))
        }

        // Cross-App Floating Overlay Controls
        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Floating Over Other Apps", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                Text(
                    text = if (hasOverlayPerm) {
                        "Overlay permission is granted. Lumina can float a resizable mini video window above other apps."
                    } else {
                        "Requires Android \"Display over other apps\" permission. Native PiP remains available even if denied."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
                SettingsToggleCard(
                    title = "Float Above Other Apps",
                    subtitle = "Automatically launch floating overlay when switching apps",
                    checked = m.crossAppOverlayEnabled && hasOverlayPerm,
                    onCheckedChange = { viewModel.setCrossAppOverlayEnabled(it) }
                )
                if (!hasOverlayPerm) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(viewModel.overlayManager.buildOverlayPermissionIntent())
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("grant_overlay_permission_button")
                    ) {
                        Text("Grant Overlay Permission")
                    }
                }
            }
        }

        // Visual Styling
        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Corner Radius: ${m.cornerRadiusDp.toInt()} dp", color = tokens.textPrimary)
                Slider(value = m.cornerRadiusDp, onValueChange = { viewModel.updateMiniPlayer(m.copy(cornerRadiusDp = it)) }, valueRange = 8f..32f)

                Text("Background Transparency: ${(m.backgroundTransparency * 100).toInt()}%", color = tokens.textPrimary)
                Slider(value = m.backgroundTransparency, onValueChange = { viewModel.updateMiniPlayer(m.copy(backgroundTransparency = it)) }, valueRange = 0.08f..0.65f)

                Text("Glass Blur: ${m.blurAmountDp.toInt()} dp", color = tokens.textPrimary)
                Slider(value = m.blurAmountDp, onValueChange = { viewModel.updateMiniPlayer(m.copy(blurAmountDp = it)) }, valueRange = 0f..36f)

                Text("Border Thickness: ${String.format("%.1f", m.borderThicknessDp)} dp", color = tokens.textPrimary)
                Slider(value = m.borderThicknessDp, onValueChange = { viewModel.updateMiniPlayer(m.copy(borderThicknessDp = it)) }, valueRange = 0.5f..3.0f)

                Text("Shadow Intensity: ${(m.shadowIntensity * 100).toInt()}%", color = tokens.textPrimary)
                Slider(value = m.shadowIntensity, onValueChange = { viewModel.updateMiniPlayer(m.copy(shadowIntensity = it)) }, valueRange = 0.1f..1.0f)

                Text("Ambient Glow Intensity: ${(m.ambientGlowIntensity * 100).toInt()}%", color = tokens.textPrimary)
                Slider(value = m.ambientGlowIntensity, onValueChange = { viewModel.updateMiniPlayer(m.copy(ambientGlowIntensity = it)) }, valueRange = 0.1f..1.35f)

                Text("Progress Bar Style", color = tokens.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniPlayerProgressStyle.entries.forEach { ps ->
                        GlassChip(label = ps.displayName, selected = m.progressStyle == ps, onClick = { viewModel.updateMiniPlayer(m.copy(progressStyle = ps)) })
                    }
                }

                Text("Animation Style", color = tokens.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniPlayerAnimationStyle.entries.forEach { anim ->
                        GlassChip(label = anim.displayName, selected = m.animationStyle == anim, onClick = { viewModel.updateMiniPlayer(m.copy(animationStyle = anim)) })
                    }
                }

                ColorSwatchPickerRow(
                    label = "Custom Border Color (when Ambient Border is off)",
                    selectedArgb = m.borderColorArgb,
                    onSelect = { viewModel.updateMiniPlayer(m.copy(borderColorArgb = it, useAmbientBorder = false)) }
                )

                if (!m.useDynamicAmbientGlow) {
                    ColorSwatchPickerRow(
                        label = "Custom Ambient Glow Primary",
                        selectedArgb = m.ambientGlowPrimaryArgb,
                        onSelect = { viewModel.updateMiniPlayer(m.copy(ambientGlowPrimaryArgb = it)) }
                    )
                    ColorSwatchPickerRow(
                        label = "Custom Ambient Glow Secondary",
                        selectedArgb = m.ambientGlowSecondaryArgb,
                        onSelect = { viewModel.updateMiniPlayer(m.copy(ambientGlowSecondaryArgb = it)) }
                    )
                }
            }
        }

        SettingsToggleCard("Dynamic Ambient Glow Colors", "Extract glow palette from active playing video", m.useDynamicAmbientGlow) {
            viewModel.updateMiniPlayer(m.copy(useDynamicAmbientGlow = it))
        }
        SettingsToggleCard("Mini-Player Ambient Glow", "Enable ambient lighting halo around the mini window", m.ambientLighting) {
            viewModel.updateMiniPlayer(m.copy(ambientLighting = it))
        }
        SettingsToggleCard("Sync Border With Ambient Color", "Use dominant video color on border edge", m.useAmbientBorder) {
            viewModel.updateMiniPlayer(m.copy(useAmbientBorder = it))
        }
        SettingsToggleCard("Show Progress Indicator", "Keep minimal progress bar visible even when controls hide", m.showProgressIndicator) {
            viewModel.updateMiniPlayer(m.copy(showProgressIndicator = it))
        }
        SettingsToggleCard("Show Play/Pause Button", "Toggle quick play/pause control", m.showPlayPause) {
            viewModel.updateMiniPlayer(m.copy(showPlayPause = it))
        }
        SettingsToggleCard("Show Next / Previous Buttons", "Quick skip controls inside mini-player", m.showNextPrev) {
            viewModel.updateMiniPlayer(m.copy(showNextPrev = it))
        }
        SettingsToggleCard("Show Expand Button", "Toggle expand icon", m.showExpand) {
            viewModel.updateMiniPlayer(m.copy(showExpand = it))
        }
        SettingsToggleCard("Show Close Button", "Toggle dismiss/stop button", m.showClose) {
            viewModel.updateMiniPlayer(m.copy(showClose = it))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActionBarCustomizationScreen(
    viewModel: LuminaViewModel,
    bottomContentPadding: Dp
) {
    val tokens = LocalGlassTokens.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val cfg = settings.actionBar
    val ordered = cfg.resolvedAllOrderedActions()

    val sampleItem = remember {
        MediaItemModel(
            id = 1L,
            mediaKey = "action_preview",
            contentUri = "",
            type = MediaType.VIDEO,
            title = "Preview Video",
            displayName = "preview.mp4",
            isLiked = true,
            isFavorite = true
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
        Text("Live Action Bar Preview", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
        GlassSurface(modifier = Modifier.fillMaxWidth(), strong = true) {
            Box(modifier = Modifier.padding(12.dp)) {
                GlassPlaybackActionBar(
                    item = sampleItem,
                    config = cfg,
                    ambientPrimary = tokens.primaryAccent,
                    onAction = {}
                )
            }
        }

        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Button Height: ${cfg.buttonHeightDp.toInt()} dp", color = tokens.textPrimary)
                Slider(value = cfg.buttonHeightDp, onValueChange = { viewModel.updateActionBar(cfg.copy(buttonHeightDp = it)) }, valueRange = 34f..54f)

                Text("Icon Size: ${cfg.iconSizeDp.toInt()} dp", color = tokens.textPrimary)
                Slider(value = cfg.iconSizeDp, onValueChange = { viewModel.updateActionBar(cfg.copy(iconSizeDp = it)) }, valueRange = 14f..24f)

                Text("Spacing: ${cfg.itemSpacingDp.toInt()} dp", color = tokens.textPrimary)
                Slider(value = cfg.itemSpacingDp, onValueChange = { viewModel.updateActionBar(cfg.copy(itemSpacingDp = it)) }, valueRange = 4f..16f)

                Text("Glass Transparency: ${(cfg.glassTransparency * 100).toInt()}%", color = tokens.textPrimary)
                Slider(value = cfg.glassTransparency, onValueChange = { viewModel.updateActionBar(cfg.copy(glassTransparency = it)) }, valueRange = 0.06f..0.60f)

                Text("Blur Intensity: ${cfg.blurAmountDp.toInt()} dp", color = tokens.textPrimary)
                Slider(value = cfg.blurAmountDp, onValueChange = { viewModel.updateActionBar(cfg.copy(blurAmountDp = it)) }, valueRange = 0f..36f)

                Text("Glow Intensity: ${(cfg.glowIntensity * 100).toInt()}%", color = tokens.textPrimary)
                Slider(value = cfg.glowIntensity, onValueChange = { viewModel.updateActionBar(cfg.copy(glowIntensity = it)) }, valueRange = 0f..1.0f)

                ColorSwatchPickerRow(
                    label = "Custom Pill Border Color",
                    selectedArgb = cfg.borderColorArgb,
                    onSelect = { viewModel.updateActionBar(cfg.copy(borderColorArgb = it, useAmbientBorder = false)) }
                )
            }
        }

        SettingsToggleCard(
            title = "Sync Border With Ambient Color",
            subtitle = "Tint action pill borders using active video colors",
            checked = cfg.useAmbientBorder,
            onCheckedChange = { viewModel.updateActionBar(cfg.copy(useAmbientBorder = it)) }
        )

        Text("Action Order & Visibility", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
        ordered.forEachIndexed { index, actionId ->
            val enabled = actionId !in cfg.disabledActions
            GlassSurface(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = actionId.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (index > 0) {
                                val mutable = ordered.toMutableList()
                                val swapped = mutable.removeAt(index)
                                mutable.add(index - 1, swapped)
                                viewModel.updateActionBar(cfg.copy(actionOrder = mutable))
                            }
                        },
                        enabled = index > 0
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = "Move ${actionId.displayName} up",
                            tint = if (index > 0) tokens.textPrimary else tokens.textSecondary.copy(alpha = 0.35f)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (index < ordered.lastIndex) {
                                val mutable = ordered.toMutableList()
                                val swapped = mutable.removeAt(index)
                                mutable.add(index + 1, swapped)
                                viewModel.updateActionBar(cfg.copy(actionOrder = mutable))
                            }
                        },
                        enabled = index < ordered.lastIndex
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = "Move ${actionId.displayName} down",
                            tint = if (index < ordered.lastIndex) tokens.textPrimary else tokens.textSecondary.copy(alpha = 0.35f)
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { checked ->
                            val nextDisabled = if (checked) {
                                cfg.disabledActions - actionId
                            } else {
                                cfg.disabledActions + actionId
                            }
                            viewModel.updateActionBar(cfg.copy(disabledActions = nextDisabled))
                        }
                    )
                }
            }
        }

        OutlinedButton(
            onClick = { viewModel.updateActionBar(PlaybackActionBarConfig()) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Reset Action Bar Defaults")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NavBarCustomizationScreen(
    viewModel: LuminaViewModel,
    bottomContentPadding: Dp
) {
    val tokens = LocalGlassTokens.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val n = settings.navBar

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = bottomContentPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Live Navigation Bar Preview", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
        FloatingGlassNavBar(
            selectedTab = LuminaTab.LIBRARY,
            onSelectTab = {},
            navConfig = n,
            ambientPrimary = tokens.primaryAccent,
            ambientSecondary = tokens.secondaryAccent
        )

        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Glass Transparency: ${(n.glassTransparency * 100).toInt()}%", color = tokens.textPrimary)
                Slider(value = n.glassTransparency, onValueChange = { viewModel.updateNavBar(n.copy(glassTransparency = it)) }, valueRange = 0.08f..0.60f)

                Text("Blur Intensity: ${n.blurIntensity.toInt()} dp", color = tokens.textPrimary)
                Slider(value = n.blurIntensity, onValueChange = { viewModel.updateNavBar(n.copy(blurIntensity = it)) }, valueRange = 0f..36f)

                Text("Corner Radius: ${n.cornerRadiusDp.toInt()} dp", color = tokens.textPrimary)
                Slider(value = n.cornerRadiusDp, onValueChange = { viewModel.updateNavBar(n.copy(cornerRadiusDp = it)) }, valueRange = 10f..34f)

                Text("Icon Size: ${n.iconSizeDp.toInt()} dp", color = tokens.textPrimary)
                Slider(value = n.iconSizeDp, onValueChange = { viewModel.updateNavBar(n.copy(iconSizeDp = it)) }, valueRange = 18f..28f)

                Text("Navigation Style", color = tokens.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NavBarStyle.entries.forEach { st ->
                        GlassChip(label = st.displayName, selected = n.style == st, onClick = { viewModel.updateNavBar(n.copy(style = st)) })
                    }
                }

                Text("Selected Indicator", color = tokens.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NavIndicatorStyle.entries.forEach { ind ->
                        GlassChip(label = ind.displayName, selected = n.indicatorStyle == ind, onClick = { viewModel.updateNavBar(n.copy(indicatorStyle = ind)) })
                    }
                }

                ColorSwatchPickerRow(
                    label = "Navigation Background Tone",
                    selectedArgb = n.backgroundArgb,
                    onSelect = { viewModel.updateNavBar(n.copy(backgroundArgb = it)) }
                )
            }
        }

        SettingsToggleCard(
            title = "Ambient Color Influence",
            subtitle = "Tint navigation bar border and glow from active media",
            checked = n.ambientInfluence,
            onCheckedChange = { viewModel.updateNavBar(n.copy(ambientInfluence = it)) }
        )
    }
}
