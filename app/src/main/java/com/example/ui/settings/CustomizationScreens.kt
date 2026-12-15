package com.example.ui.settings

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.domain.model.AmbientLightingConfig
import com.example.domain.model.AmbientPalettePreset
import com.example.domain.model.AmbientPosition
import com.example.domain.model.GlassThemePreset
import com.example.domain.model.IconAppearance
import com.example.domain.model.MediaItemModel
import com.example.domain.model.MediaType
import com.example.domain.model.NavBarConfig
import com.example.domain.model.NavBarStyle
import com.example.domain.model.NavIndicatorStyle
import com.example.domain.model.NavTabIconStyle
import com.example.domain.model.PlaybackActionBarConfig
import com.example.ui.LuminaViewModel
import com.example.ui.components.FloatingGlassNavBar
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassPlaybackActionBar
import com.example.ui.components.GlassSurface
import com.example.ui.components.LuminaTab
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
    var showSaveDialog by rememberSaveable { mutableStateOf(false) }
    val scrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }

    @Composable
    fun ThemePreviewCard() {
        GlassSurface(modifier = Modifier.fillMaxWidth(), strong = true) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Live Theme Preview • ${t.name}", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassChip(label = "Primary Accent", selected = true, onClick = {})
                    GlassChip(label = "Glass Surface", selected = false, onClick = {})
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val pinPreview = maxHeight >= 480.dp
        Column(modifier = Modifier.fillMaxSize()) {
            if (pinPreview) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    ThemePreviewCard()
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
                    ThemePreviewCard()
                }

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
    val scrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }

    @Composable
    fun AmbientPreviewCard() {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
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
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val pinPreview = maxHeight >= 480.dp
        Column(modifier = Modifier.fillMaxSize()) {
            if (pinPreview) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    AmbientPreviewCard()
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
                    AmbientPreviewCard()
                }

        SettingsToggleCard(
            title = "Enable Ambient Lighting",
            subtitle = "Master switch for dynamic ambient illumination",
            checked = a.enabled,
            onCheckedChange = { viewModel.updateAmbient(a.copy(enabled = it)) }
        )

        GlassSurface(modifier = Modifier.fillMaxWidth(), strong = true) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Curated Ambient Palettes", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AmbientPalettePreset.entries.forEach { preset ->
                        GlassChip(
                            label = preset.displayName,
                            selected = a.palettePreset == preset && a.staticPrimaryArgb == preset.primaryArgb,
                            onClick = {
                                viewModel.updateAmbient(
                                    a.copy(
                                        palettePreset = preset,
                                        staticPrimaryArgb = preset.primaryArgb,
                                        staticSecondaryArgb = preset.secondaryArgb,
                                        colorMode = AmbientColorMode.STATIC_CUSTOM
                                    )
                                )
                            },
                            testTag = "ambient_preset_${preset.name.lowercase()}"
                        )
                    }
                }
            }
        }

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
                    onSelect = { viewModel.updateAmbient(a.copy(staticPrimaryArgb = it, colorMode = AmbientColorMode.STATIC_CUSTOM)) }
                )
                ColorSwatchPickerRow(
                    label = "Static Secondary Color",
                    selectedArgb = a.staticSecondaryArgb,
                    onSelect = { viewModel.updateAmbient(a.copy(staticSecondaryArgb = it, colorMode = AmbientColorMode.STATIC_CUSTOM)) }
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

        OutlinedButton(
            onClick = {
                viewModel.updateAmbient(AmbientLightingConfig())
                viewModel.showMessage("Ambient lighting reset to Diablo Crimson & Violet defaults.")
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Reset Ambient Lighting")
        }
            }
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

    val scrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }

    @Composable
    fun ActionBarPreviewCard() {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val pinPreview = maxHeight >= 480.dp
        Column(modifier = Modifier.fillMaxSize()) {
            if (pinPreview) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    ActionBarPreviewCard()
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
                    ActionBarPreviewCard()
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
    val allOrdered = n.allOrderedTabKeys()
    val enabledKeys = n.resolvedTabKeys()
    var iconConfigTabKey by rememberSaveable { mutableStateOf(enabledKeys.first()) }
    val scrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }

    val previewSelectedTab = LuminaTab.fromRouteKey(enabledKeys.first()) ?: LuminaTab.LIBRARY

    @Composable
    fun NavPreviewCard() {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Live Navigation Bar Preview", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
            FloatingGlassNavBar(
                selectedTab = previewSelectedTab,
                onSelectTab = {},
                navConfig = n,
                ambientPrimary = tokens.primaryAccent,
                ambientSecondary = tokens.secondaryAccent
            )
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val pinPreview = maxHeight >= 480.dp
        Column(modifier = Modifier.fillMaxSize()) {
            if (pinPreview) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    NavPreviewCard()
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
                    NavPreviewCard()
                }

        GlassSurface(modifier = Modifier.fillMaxWidth(), strong = true) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tab Order & Visibility (At least 1 tab required)", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                allOrdered.forEachIndexed { idx, routeKey ->
                    val tab = LuminaTab.fromRouteKey(routeKey) ?: return@forEachIndexed
                    val isVisible = routeKey in enabledKeys
                    val canDisable = !isVisible || enabledKeys.size > 1
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = tab.selectedIcon,
                            contentDescription = null,
                            tint = if (isVisible) tokens.primaryAccent else tokens.textSecondary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = tokens.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (idx > 0) {
                                    val reordered = allOrdered.toMutableList()
                                    val moved = reordered.removeAt(idx)
                                    reordered.add(idx - 1, moved)
                                    val nextEnabled = reordered.filter { it in enabledKeys }
                                    viewModel.updateNavBar(n.copy(enabledTabs = nextEnabled))
                                }
                            },
                            enabled = idx > 0
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = "Move ${tab.label} up",
                                tint = if (idx > 0) tokens.textPrimary else tokens.textSecondary.copy(alpha = 0.35f)
                            )
                        }
                        IconButton(
                            onClick = {
                                if (idx < allOrdered.lastIndex) {
                                    val reordered = allOrdered.toMutableList()
                                    val moved = reordered.removeAt(idx)
                                    reordered.add(idx + 1, moved)
                                    val nextEnabled = reordered.filter { it in enabledKeys }
                                    viewModel.updateNavBar(n.copy(enabledTabs = nextEnabled))
                                }
                            },
                            enabled = idx < allOrdered.lastIndex
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = "Move ${tab.label} down",
                                tint = if (idx < allOrdered.lastIndex) tokens.textPrimary else tokens.textSecondary.copy(alpha = 0.35f)
                            )
                        }
                        Switch(
                            checked = isVisible,
                            enabled = canDisable,
                            onCheckedChange = { checked ->
                                val updated = if (checked) {
                                    allOrdered.filter { it in enabledKeys || it == routeKey }
                                } else {
                                    enabledKeys.filterNot { it == routeKey }.ifEmpty { enabledKeys }
                                }
                                viewModel.updateNavBar(n.copy(enabledTabs = updated))
                            }
                        )
                    }
                }
            }
        }

        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Per-Tab Icon Style", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LuminaTab.entries.forEach { tab ->
                        GlassChip(
                            label = tab.label,
                            selected = iconConfigTabKey == tab.routeKey,
                            onClick = { iconConfigTabKey = tab.routeKey }
                        )
                    }
                }
                val currentStyle = n.iconStyleFor(iconConfigTabKey)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NavTabIconStyle.entries.forEach { style ->
                        GlassChip(
                            label = style.displayName,
                            selected = currentStyle == style,
                            onClick = {
                                val nextMap = n.tabIconStyles.toMutableMap().apply {
                                    this[iconConfigTabKey] = style.name
                                }
                                viewModel.updateNavBar(n.copy(tabIconStyles = nextMap))
                            }
                        )
                    }
                }
            }
        }

        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Bar Height: ${n.barHeightDp.toInt()} dp", color = tokens.textPrimary)
                Slider(value = n.barHeightDp, onValueChange = { viewModel.updateNavBar(n.copy(barHeightDp = it)) }, valueRange = 52f..84f)

                Text("Tab Item Spacing: ${n.itemSpacingDp.toInt()} dp", color = tokens.textPrimary)
                Slider(value = n.itemSpacingDp, onValueChange = { viewModel.updateNavBar(n.copy(itemSpacingDp = it)) }, valueRange = 0f..16f)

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
            title = "Show Tab Labels",
            subtitle = "Display text labels below navigation icons",
            checked = n.showLabels,
            onCheckedChange = { viewModel.updateNavBar(n.copy(showLabels = it)) }
        )

        SettingsToggleCard(
            title = "Ambient Color Influence",
            subtitle = "Tint navigation bar border and glow from active media",
            checked = n.ambientInfluence,
            onCheckedChange = { viewModel.updateNavBar(n.copy(ambientInfluence = it)) }
        )

        OutlinedButton(
            onClick = {
                viewModel.updateNavBar(NavBarConfig())
                viewModel.showMessage("Navigation bar reset to defaults.")
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("reset_navbar_button")
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Reset Navigation Bar Defaults")
        }
            }
        }
    }
}
