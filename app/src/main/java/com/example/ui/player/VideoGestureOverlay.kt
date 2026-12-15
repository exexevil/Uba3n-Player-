package com.example.ui.player

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import com.example.domain.model.GestureAction
import com.example.domain.model.GestureId
import com.example.domain.model.GesturePreferencesConfig
import com.example.domain.model.GestureRuleConfig
import com.example.gestures.DetectedGestureKind
import com.example.gestures.detectMultiAxisAndPinchGestures
import com.example.gestures.matches
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun VideoGestureOverlay(
    gesturesConfig: GesturePreferencesConfig,
    legacySwipeEnabled: Boolean,
    legacyDoubleTapSec: Int,
    isControlsLocked: Boolean,
    isFullscreen: Boolean,
    positionProvider: () -> Long,
    durationProvider: () -> Long,
    currentSpeed: Float,
    onDispatchAction: (GestureAction, GestureRuleConfig, Float) -> Unit,
    onBrightnessDrag: (Float, Boolean) -> Unit,
    onVolumeDrag: (Float, Boolean) -> Unit,
    onScrubSeekPreview: (Long, Int, Boolean) -> Unit,
    onScrubSeekCommit: (Long) -> Unit,
    onTempSpeedChange: (Float, String?) -> Unit,
    onPinchZoom: (Float, Boolean) -> Unit,
    onCenterVerticalDrag: (Float) -> Unit,
    onCenterVerticalDragEnd: (Float, Float, GestureRuleConfig, GestureRuleConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestGestures by rememberUpdatedState(gesturesConfig)
    val latestLocked by rememberUpdatedState(isControlsLocked)
    val latestPositionProvider by rememberUpdatedState(positionProvider)
    val latestDurationProvider by rememberUpdatedState(durationProvider)
    val latestSpeed by rememberUpdatedState(currentSpeed)
    val latestSwipeLegacy by rememberUpdatedState(legacySwipeEnabled)
    val latestDoubleTapLegacy by rememberUpdatedState(legacyDoubleTapSec)
    val latestDispatchAction by rememberUpdatedState(onDispatchAction)
    val latestBrightnessDrag by rememberUpdatedState(onBrightnessDrag)
    val latestVolumeDrag by rememberUpdatedState(onVolumeDrag)
    val latestScrubPreview by rememberUpdatedState(onScrubSeekPreview)
    val latestScrubCommit by rememberUpdatedState(onScrubSeekCommit)
    val latestTempSpeedChange by rememberUpdatedState(onTempSpeedChange)
    val latestPinchZoom by rememberUpdatedState(onPinchZoom)
    val latestCenterVerticalDrag by rememberUpdatedState(onCenterVerticalDrag)
    val latestCenterVerticalDragEnd by rememberUpdatedState(onCenterVerticalDragEnd)

    var isMultiAxisDragging by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        val tapRule = latestGestures.ruleFor(GestureId.VIDEO_SINGLE_TAP)
                        if (latestGestures.masterEnabled && tapRule.enabled && !latestLocked) {
                            latestDispatchAction(tapRule.action, tapRule, 0f)
                        } else {
                            latestDispatchAction(GestureAction.TOGGLE_CONTROLS, tapRule, 0f)
                        }
                    },
                    onDoubleTap = { offset ->
                        if (latestLocked) return@detectTapGestures
                        val w = size.width.coerceAtLeast(1).toFloat()
                        val nx = offset.x / w
                        val gestureId = when {
                            nx < 0.34f -> GestureId.VIDEO_DOUBLE_TAP_LEFT
                            nx > 0.66f -> GestureId.VIDEO_DOUBLE_TAP_RIGHT
                            else -> GestureId.VIDEO_DOUBLE_TAP_CENTER
                        }
                        val rule = latestGestures.ruleFor(gestureId)
                        if (latestGestures.masterEnabled && rule.enabled && rule.activationZone.matches(nx)) {
                            val effectiveRule = if (rule.seekSeconds <= 0) {
                                rule.copy(seekDurationSec = latestDoubleTapLegacy)
                            } else rule
                            latestDispatchAction(effectiveRule.action, effectiveRule, 0f)
                        } else if (!latestGestures.masterEnabled && latestSwipeLegacy) {
                            val sec = latestDoubleTapLegacy
                            if (nx < 0.5f) {
                                latestDispatchAction(GestureAction.SEEK_BACKWARD, rule.copy(seekDurationSec = sec), -1f)
                            } else {
                                latestDispatchAction(GestureAction.SEEK_FORWARD, rule.copy(seekDurationSec = sec), 1f)
                            }
                        }
                    },
                    onPress = {
                        if (latestLocked) {
                            tryAwaitRelease()
                            return@detectTapGestures
                        }
                        val speedRule = latestGestures.ruleFor(GestureId.VIDEO_LONG_PRESS_SPEED)
                        if (!latestGestures.masterEnabled || !speedRule.enabled || speedRule.action != GestureAction.TEMP_SPEED_BOOST) {
                            tryAwaitRelease()
                            return@detectTapGestures
                        }
                        val originalSpeed = latestSpeed
                        var speedBoostApplied = false
                        coroutineScope {
                            val boostJob = launch {
                                delay(speedRule.longPressDelayMs.coerceIn(220L, 1200L))
                                if (!isMultiAxisDragging) {
                                    speedBoostApplied = true
                                    val boost = speedRule.longPressSpeedMultiplier.coerceIn(1.25f, 3.0f)
                                    latestTempSpeedChange(boost, if (speedRule.visualFeedback) "${boost}x Speed" else null)
                                }
                            }
                            try {
                                tryAwaitRelease()
                            } finally {
                                boostJob.cancel()
                                if (speedBoostApplied) {
                                    latestTempSpeedChange(originalSpeed, if (speedRule.visualFeedback) "${originalSpeed}x Speed" else null)
                                }
                            }
                        }
                    }
                )
            }
            .pointerInput(isFullscreen) {
                var activeKind = DetectedGestureKind.NONE
                var startXFrac = 0.5f
                var scrubStartMs = 0L
                var scrubTargetMs = 0L
                var scrubDurationMs = 1L
                var verticalCumulativeY = 0f

                detectMultiAxisAndPinchGestures(
                    onTwoFingerTap = {
                        if (!latestLocked && latestGestures.masterEnabled) {
                            val rule = latestGestures.ruleFor(GestureId.VIDEO_TWO_FINGER_TAP)
                            if (rule.enabled) {
                                latestDispatchAction(rule.action, rule, 0f)
                            }
                        }
                    },
                    onPinch = { zoomFactor ->
                        if (!latestLocked && latestGestures.masterEnabled) {
                            val rule = latestGestures.ruleFor(GestureId.VIDEO_PINCH_ZOOM)
                            if (rule.enabled && rule.action == GestureAction.ZOOM_VIDEO) {
                                latestPinchZoom(zoomFactor, rule.visualFeedback)
                            }
                        }
                    },
                    onGestureStart = { offset, kind ->
                        isMultiAxisDragging = true
                        activeKind = kind
                        val w = size.width.coerceAtLeast(1).toFloat()
                        startXFrac = (offset.x / w).coerceIn(0f, 1f)
                        scrubStartMs = latestPositionProvider()
                        scrubDurationMs = latestDurationProvider().coerceAtLeast(1L)
                        scrubTargetMs = scrubStartMs
                        verticalCumulativeY = 0f
                    },
                    onHorizontalDrag = { totalDxPx, _ ->
                        if (latestLocked || !latestGestures.masterEnabled) return@detectMultiAxisAndPinchGestures
                        val rule = latestGestures.ruleFor(GestureId.VIDEO_HORIZONTAL_SCRUB)
                        if (rule.enabled && rule.action == GestureAction.SCRUB_SEEK) {
                            val w = size.width.coerceAtLeast(1).toFloat()
                            val spanMs = scrubDurationMs.coerceAtLeast(20_000L).coerceAtMost(120_000L)
                            val deltaMs = ((totalDxPx / w) * spanMs * rule.sensitivity).toLong()
                            scrubTargetMs = (scrubStartMs + deltaMs).coerceIn(0L, scrubDurationMs)
                            val deltaSec = ((scrubTargetMs - scrubStartMs) / 1000L).toInt()
                            latestScrubPreview(scrubTargetMs, deltaSec, rule.visualFeedback)
                        }
                    },
                    onVerticalDrag = { deltaYPx, totalDyPx ->
                        if (latestLocked) return@detectMultiAxisAndPinchGestures
                        verticalCumulativeY = totalDyPx
                        val h = size.height.coerceAtLeast(1).toFloat()
                        val normalizedDelta = -deltaYPx / h

                        val leftRule = latestGestures.ruleFor(GestureId.VIDEO_VERTICAL_LEFT_EDGE)
                        val rightRule = latestGestures.ruleFor(GestureId.VIDEO_VERTICAL_RIGHT_EDGE)

                        when {
                            startXFrac <= 0.30f && (latestGestures.masterEnabled && leftRule.enabled) -> {
                                when (leftRule.action) {
                                    GestureAction.ADJUST_BRIGHTNESS -> latestBrightnessDrag(
                                        normalizedDelta * leftRule.sensitivity,
                                        leftRule.visualFeedback
                                    )
                                    GestureAction.ADJUST_VOLUME -> latestVolumeDrag(
                                        normalizedDelta * leftRule.sensitivity,
                                        leftRule.visualFeedback
                                    )
                                    else -> Unit
                                }
                            }
                            startXFrac >= 0.70f && (latestGestures.masterEnabled && rightRule.enabled) -> {
                                when (rightRule.action) {
                                    GestureAction.ADJUST_VOLUME -> latestVolumeDrag(
                                        normalizedDelta * rightRule.sensitivity,
                                        rightRule.visualFeedback
                                    )
                                    GestureAction.ADJUST_BRIGHTNESS -> latestBrightnessDrag(
                                        normalizedDelta * rightRule.sensitivity,
                                        rightRule.visualFeedback
                                    )
                                    else -> Unit
                                }
                            }
                            startXFrac in 0.25f..0.75f -> {
                                latestCenterVerticalDrag(verticalCumulativeY)
                            }
                            !latestGestures.masterEnabled && latestSwipeLegacy -> {
                                if (startXFrac < 0.5f) {
                                    latestBrightnessDrag(normalizedDelta, true)
                                } else {
                                    latestVolumeDrag(normalizedDelta, true)
                                }
                            }
                        }
                    },
                    onGestureEnd = { _, totalDyPx, velocityY ->
                        isMultiAxisDragging = false
                        if (!latestLocked) {
                            if (activeKind == DetectedGestureKind.HORIZONTAL_DRAG && latestGestures.masterEnabled) {
                                val scrubRule = latestGestures.ruleFor(GestureId.VIDEO_HORIZONTAL_SCRUB)
                                if (scrubRule.enabled && scrubRule.action == GestureAction.SCRUB_SEEK) {
                                    latestScrubCommit(scrubTargetMs)
                                }
                            } else if (activeKind == DetectedGestureKind.VERTICAL_DRAG && startXFrac in 0.25f..0.75f) {
                                val upRule = latestGestures.ruleFor(GestureId.VIDEO_SWIPE_UP)
                                val downRule = latestGestures.ruleFor(GestureId.VIDEO_SWIPE_DOWN)
                                latestCenterVerticalDragEnd(totalDyPx, velocityY, upRule, downRule)
                            } else {
                                latestCenterVerticalDragEnd(
                                    0f,
                                    0f,
                                    latestGestures.ruleFor(GestureId.VIDEO_SWIPE_UP),
                                    latestGestures.ruleFor(GestureId.VIDEO_SWIPE_DOWN)
                                )
                            }
                        } else {
                            latestCenterVerticalDragEnd(
                                0f,
                                0f,
                                latestGestures.ruleFor(GestureId.VIDEO_SWIPE_UP),
                                latestGestures.ruleFor(GestureId.VIDEO_SWIPE_DOWN)
                            )
                        }
                        activeKind = DetectedGestureKind.NONE
                    }
                )
            }
    )
}
