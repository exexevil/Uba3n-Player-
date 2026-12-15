package com.example.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.GestureCategory
import com.example.domain.model.GestureConflictDetector
import com.example.domain.model.GestureId
import com.example.domain.model.GestureRuleConfig
import com.example.domain.model.GestureZone
import com.example.gestures.DetectedGestureKind
import com.example.gestures.detectMultiAxisAndPinchGestures
import com.example.ui.LuminaViewModel
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassSurface
import com.example.ui.theme.LocalGlassTokens
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GestureManagerScreen(
    viewModel: LuminaViewModel,
    bottomContentPadding: Dp
) {
    val tokens = LocalGlassTokens.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val gestures = settings.gestures

    var selectedCategory by rememberSaveable { mutableStateOf<GestureCategory?>(null) }
    var editingGestureId by rememberSaveable { mutableStateOf<GestureId?>(null) }
    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }

    val conflicts = remember(gestures) { GestureConflictDetector.detect(gestures) }
    val displayedIds = remember(selectedCategory) {
        if (selectedCategory == null) {
            GestureId.entries
        } else {
            GestureId.entries.filter { it.category == selectedCategory }
        }
    }

    if (editingGestureId != null) {
        BackHandler { editingGestureId = null }
        val targetId = editingGestureId!!
        val rule = gestures.ruleFor(targetId)
        IndividualGestureEditor(
            gestureId = targetId,
            rule = rule,
            bottomContentPadding = bottomContentPadding,
            onUpdateRule = { updated ->
                viewModel.updateGestures(gestures.withUpdatedRule(targetId, updated))
            },
            onResetRule = {
                viewModel.updateGestures(gestures.resetRule(targetId))
            },
            onDone = { editingGestureId = null }
        )
        return
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 4.dp,
            bottom = bottomContentPadding + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "master_toggle") {
            SettingsToggleCard(
                title = "Master Gesture Engine",
                subtitle = "Enable customizable touch, swipe, pinch, and long-press controls across 𝑫𝒊𝒂𝒃𝒍𝒐",
                checked = gestures.masterEnabled,
                onCheckedChange = { viewModel.updateGestures(gestures.copy(masterEnabled = it)) }
            )
        }

        // Interactive Gesture Test Area
        item(key = "gesture_test_pad") {
            GestureTestAreaCard()
        }

        // Conflict Detector Card
        item(key = "conflict_card") {
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                strong = conflicts.isNotEmpty(),
                accentBorderColor = if (conflicts.isEmpty()) Color(0xFF34D399) else Color(0xFFFBBF24)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (conflicts.isEmpty()) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (conflicts.isEmpty()) Color(0xFF34D399) else Color(0xFFFBBF24)
                        )
                        Text(
                            text = if (conflicts.isEmpty()) {
                                "No Gesture Conflicts Detected"
                            } else {
                                "${conflicts.size} Gesture Conflict(s) Detected"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textPrimary
                        )
                    }
                    if (conflicts.isNotEmpty()) {
                        conflicts.forEach { conflict ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Black.copy(alpha = 0.25f))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(conflict.title, style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
                                    Text(conflict.description, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                GlassChip(
                                    label = "Fix",
                                    selected = true,
                                    leadingIcon = Icons.Rounded.AutoFixHigh,
                                    onClick = { viewModel.updateGestures(conflict.applyFix(gestures)) },
                                    testTag = "fix_conflict_${conflict.id}"
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "All active video, audio mini-player, audio mode, and navigation gesture thresholds are balanced.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                }
            }
        }

        // Category Filter Row
        item(key = "category_chips") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    GlassChip(
                        label = "All (${GestureId.entries.size})",
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null }
                    )
                }
                items(GestureCategory.entries) { category ->
                    val count = GestureId.entries.count { it.category == category }
                    GlassChip(
                        label = "${category.displayName} ($count)",
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category }
                    )
                }
            }
        }

        items(displayedIds, key = { it.name }) { gestureId ->
            val rule = gestures.ruleFor(gestureId)
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gesture_item_${gestureId.name.lowercase()}"),
                onClick = { editingGestureId = gestureId }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.primaryAccent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Gesture,
                            contentDescription = null,
                            tint = tokens.primaryAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = gestureId.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = "${gestureId.category.displayName} -> ${rule.action.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (rule.enabled) tokens.primaryAccent else tokens.textSecondary
                        )
                    }
                    Switch(
                        checked = rule.enabled,
                        onCheckedChange = { enabled ->
                            viewModel.updateGestures(gestures.withUpdatedRule(gestureId, rule.copy(enabled = enabled)))
                        }
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Edit ${gestureId.title}",
                        tint = tokens.textSecondary
                    )
                }
            }
        }

        item(key = "reset_all_gestures") {
            OutlinedButton(
                onClick = { viewModel.resetAllGestures() },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reset_all_gestures_button")
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reset All Gestures to Defaults")
            }
        }
    }
}

@Composable
private fun GestureTestAreaCard() {
    val tokens = LocalGlassTokens.current
    val density = LocalDensity.current
    var detectedSummary by remember { mutableStateOf("Tap, double-tap, long-press, swipe, pinch, or two-finger tap here") }
    var metricText by remember { mutableStateOf("Waiting for touch input...") }

    GlassSurface(modifier = Modifier.fillMaxWidth(), strong = true) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = tokens.primaryAccent)
                Text("Interactive Gesture Test Pad", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                tokens.primaryAccent.copy(alpha = 0.16f),
                                Color.Black.copy(alpha = 0.35f),
                                tokens.secondaryAccent.copy(alpha = 0.16f)
                            )
                        )
                    )
                    .border(1.dp, tokens.primaryAccent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .testTag("gesture_test_pad_box")
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = {
                                detectedSummary = "Single Tap Detected"
                                metricText = "Position: (${(it.x / density.density).toInt()}dp, ${(it.y / density.density).toInt()}dp)"
                            },
                            onDoubleTap = { offset ->
                                val zone = when {
                                    offset.x < size.width * 0.34f -> "Left Zone"
                                    offset.x > size.width * 0.66f -> "Right Zone"
                                    else -> "Center Zone"
                                }
                                detectedSummary = "Double Tap ($zone)"
                                metricText = "Instant +10s / -10s / Play-Pause trigger ready"
                            },
                            onLongPress = {
                                detectedSummary = "Long Press Triggered"
                                metricText = "Ready for Temp Speed Boost or Quick Settings"
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectMultiAxisAndPinchGestures(
                            onTwoFingerTap = {
                                detectedSummary = "Two-Finger Tap Detected"
                                metricText = "2 simultaneous pointers"
                            },
                            onPinch = { zoomFactor ->
                                detectedSummary = if (zoomFactor >= 1f) "Pinch Out (Zoom In)" else "Pinch In (Shrink)"
                                metricText = "Scale factor: ${"%.3f".format(zoomFactor)}x"
                            },
                            onHorizontalDrag = { totalDx, _ ->
                                val dp = (abs(totalDx) / density.density).toInt()
                                detectedSummary = if (totalDx >= 0) "Horizontal Swipe Right" else "Horizontal Swipe Left"
                                metricText = "Horizontal delta: ${dp} dp"
                            },
                            onVerticalDrag = { _, totalDy ->
                                val dp = (abs(totalDy) / density.density).toInt()
                                detectedSummary = if (totalDy < 0) "Vertical Swipe Up" else "Vertical Swipe Down"
                                metricText = "Vertical delta: ${dp} dp"
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = detectedSummary,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = metricText,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.primaryAccent,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IndividualGestureEditor(
    gestureId: GestureId,
    rule: GestureRuleConfig,
    bottomContentPadding: Dp,
    onUpdateRule: (GestureRuleConfig) -> Unit,
    onResetRule: () -> Unit,
    onDone: () -> Unit
) {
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
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(gestureId.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = tokens.textPrimary)
                Text(gestureId.description, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enable Gesture", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                    Switch(checked = rule.enabled, onCheckedChange = { onUpdateRule(rule.copy(enabled = it)) })
                }
            }
        }

        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Mapped Action", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    gestureId.allowedActions.forEach { act ->
                        GlassChip(
                            label = act.displayName,
                            selected = rule.action == act,
                            onClick = { onUpdateRule(rule.copy(action = act)) }
                        )
                    }
                }

                Text("Sensitivity: ${"%.2f".format(rule.sensitivity)}x", color = tokens.textPrimary)
                Slider(
                    value = rule.sensitivity,
                    onValueChange = { onUpdateRule(rule.copy(sensitivity = it)) },
                    valueRange = 0.4f..2.2f
                )

                Text("Activation Threshold: ${rule.thresholdDp.toInt()} dp", color = tokens.textPrimary)
                Slider(
                    value = rule.thresholdDp,
                    onValueChange = { onUpdateRule(rule.copy(thresholdDp = it)) },
                    valueRange = 6f..40f
                )

                Text("Required Swipe Distance: ${rule.swipeDistanceDp.toInt()} dp", color = tokens.textPrimary)
                Slider(
                    value = rule.swipeDistanceDp,
                    onValueChange = { onUpdateRule(rule.copy(swipeDistanceDp = it)) },
                    valueRange = 20f..140f
                )

                if (gestureId == GestureId.VIDEO_DOUBLE_TAP_LEFT || gestureId == GestureId.VIDEO_DOUBLE_TAP_RIGHT || gestureId == GestureId.VIDEO_HORIZONTAL_SWIPE) {
                    Text("Seek Step Duration: ${rule.seekDurationSec} sec", color = tokens.textPrimary)
                    Slider(
                        value = rule.seekDurationSec.toFloat(),
                        onValueChange = { onUpdateRule(rule.copy(seekDurationSec = it.toInt().coerceIn(3, 60))) },
                        valueRange = 3f..60f
                    )
                }

                if (gestureId == GestureId.VIDEO_LONG_PRESS) {
                    Text("Long-Press Delay: ${rule.longPressDelayMs} ms", color = tokens.textPrimary)
                    Slider(
                        value = rule.longPressDelayMs.toFloat(),
                        onValueChange = { onUpdateRule(rule.copy(longPressDelayMs = ((it / 25f).toInt() * 25L).coerceIn(220L, 1000L))) },
                        valueRange = 220f..1000f
                    )
                    Text("Temp Speed Multiplier: ${"%.2f".format(rule.longPressSpeedMultiplier)}x", color = tokens.textPrimary)
                    Slider(
                        value = rule.longPressSpeedMultiplier,
                        onValueChange = {
                            val snapped = ((it * 4f).toInt() / 4f).coerceIn(1.25f, 3.0f)
                            onUpdateRule(rule.copy(longPressSpeedMultiplier = snapped))
                        },
                        valueRange = 1.25f..3.0f
                    )
                }

                Text("Activation Zone", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GestureZone.entries.forEach { z ->
                        GlassChip(
                            label = z.displayName,
                            selected = rule.activationZone == z,
                            onClick = { onUpdateRule(rule.copy(activationZone = z)) }
                        )
                    }
                }
            }
        }

        SettingsToggleCard(
            title = "Visual HUD Feedback",
            subtitle = "Show floating glass pill indicator when triggered",
            checked = rule.showVisualFeedback,
            onCheckedChange = { onUpdateRule(rule.copy(showVisualFeedback = it)) }
        )
        SettingsToggleCard(
            title = "Haptic Vibration Feedback",
            subtitle = "Trigger subtle tactile vibration upon activation",
            checked = rule.hapticFeedback,
            onCheckedChange = { onUpdateRule(rule.copy(hapticFeedback = it)) }
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onResetRule, modifier = Modifier.weight(1f)) {
                Text("Reset Gesture")
            }
            Button(onClick = onDone, modifier = Modifier.weight(1f)) {
                Text("Back to List")
            }
        }
    }
}
