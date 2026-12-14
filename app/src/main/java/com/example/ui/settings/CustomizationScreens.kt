package com.example.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import com.example.domain.model.MiniPlayerPosition
import com.example.domain.model.MiniPlayerProgressStyle
import com.example.domain.model.NavBarStyle
import com.example.domain.model.NavIndicatorStyle
import com.example.ui.LuminaViewModel
import com.example.ui.components.FloatingGlassNavBar
import com.example.ui.components.GlassChip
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
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val m = settings.miniPlayer

    val sampleItem = remember {
        MediaItemModel(
            id = 0L,
            mediaKey = "preview_mini",
            contentUri = "",
            type = MediaType.AUDIO,
            title = "Lumina Ambient Preview",
            displayName = "preview.mp4",
            artist = "Live Customization",
            durationMs = 180_000L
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
        Text("Live Mini-Player Preview", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
        FloatingMiniPlayer(
            item = sampleItem,
            isPlaying = true,
            positionMs = 74_000L,
            durationMs = 180_000L,
            config = m,
            ambientConfig = settings.ambient,
            ambientEngine = viewModel.ambientEngine,
            onExpand = {},
            onTogglePlayPause = {},
            onClose = {}
        )

        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Height: ${m.heightDp.toInt()} dp", color = tokens.textPrimary)
                Slider(value = m.heightDp, onValueChange = { viewModel.updateMiniPlayer(m.copy(heightDp = it)) }, valueRange = 54f..90f)

                Text("Size Scale: ${String.format("%.2f", m.sizeScale)}x", color = tokens.textPrimary)
                Slider(value = m.sizeScale, onValueChange = { viewModel.updateMiniPlayer(m.copy(sizeScale = it)) }, valueRange = 0.85f..1.15f)

                Text("Corner Radius: ${m.cornerRadiusDp.toInt()} dp", color = tokens.textPrimary)
                Slider(value = m.cornerRadiusDp, onValueChange = { viewModel.updateMiniPlayer(m.copy(cornerRadiusDp = it)) }, valueRange = 8f..32f)

                Text("Background Transparency: ${(m.backgroundTransparency * 100).toInt()}%", color = tokens.textPrimary)
                Slider(value = m.backgroundTransparency, onValueChange = { viewModel.updateMiniPlayer(m.copy(backgroundTransparency = it)) }, valueRange = 0.08f..0.65f)

                Text("Glass Blur: ${m.blurAmountDp.toInt()} dp", color = tokens.textPrimary)
                Slider(value = m.blurAmountDp, onValueChange = { viewModel.updateMiniPlayer(m.copy(blurAmountDp = it)) }, valueRange = 0f..36f)

                Text("Progress Bar Style", color = tokens.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniPlayerProgressStyle.entries.forEach { ps ->
                        GlassChip(label = ps.displayName, selected = m.progressStyle == ps, onClick = { viewModel.updateMiniPlayer(m.copy(progressStyle = ps)) })
                    }
                }

                Text("Position", color = tokens.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniPlayerPosition.entries.forEach { pos ->
                        GlassChip(label = pos.displayName, selected = m.position == pos, onClick = { viewModel.updateMiniPlayer(m.copy(position = pos)) })
                    }
                }
            }
        }

        SettingsToggleCard("Show Thumbnail", "Display video/album art in mini-player", m.showThumbnail) {
            viewModel.updateMiniPlayer(m.copy(showThumbnail = it))
        }
        SettingsToggleCard("Mini-Player Ambient Glow", "Tint mini-player border with active media colors", m.ambientLighting) {
            viewModel.updateMiniPlayer(m.copy(ambientLighting = it))
        }
        SettingsToggleCard("Show Play/Pause Button", "Toggle quick play/pause control", m.showPlayPause) {
            viewModel.updateMiniPlayer(m.copy(showPlayPause = it))
        }
        SettingsToggleCard("Show Expand Button", "Toggle expand chevron icon", m.showExpand) {
            viewModel.updateMiniPlayer(m.copy(showExpand = it))
        }
        SettingsToggleCard("Show Close Button", "Toggle dismiss/stop button", m.showClose) {
            viewModel.updateMiniPlayer(m.copy(showClose = it))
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
