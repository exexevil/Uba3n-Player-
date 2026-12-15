package com.example.gestures

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import com.example.domain.model.GestureRuleConfig
import com.example.domain.model.GestureZone
import kotlin.math.abs
import kotlin.math.hypot

enum class DetectedGestureKind {
    NONE,
    HORIZONTAL_DRAG,
    VERTICAL_DRAG,
    PINCH,
    TWO_FINGER_TAP
}

fun GestureZone.matches(normalizedX: Float): Boolean {
    val nx = normalizedX.coerceIn(0f, 1f)
    return when (this) {
        GestureZone.FULL_AREA -> true
        GestureZone.LEFT_SIDE -> nx < 0.34f
        GestureZone.CENTER -> nx in 0.25f..0.75f
        GestureZone.RIGHT_SIDE -> nx > 0.66f
        GestureZone.EDGES -> nx <= 0.25f || nx >= 0.75f
    }
}

fun GestureZone.matches(x: Float, width: Float): Boolean {
    if (width <= 0f) return this == GestureZone.FULL_AREA
    return matches(x / width)
}

fun GestureRuleConfig.effectiveThresholdPx(density: Float): Float {
    val safeSensitivity = sensitivity.coerceIn(0.4f, 2.5f)
    return (thresholdDp * density) / safeSensitivity
}

fun GestureRuleConfig.effectiveSwipeDistancePx(density: Float): Float {
    val safeSensitivity = sensitivity.coerceIn(0.4f, 2.5f)
    return (swipeDistanceDp * density) / safeSensitivity
}

object VideoMinimizeGestureMath {
    fun computeDragProgress(totalDyPx: Float, containerHeightPx: Float): Float {
        if (totalDyPx <= 0f || containerHeightPx <= 1f) return 0f
        val fullSpanPx = (containerHeightPx * 0.44f).coerceAtLeast(180f)
        return (totalDyPx / fullSpanPx).coerceIn(0f, 1f)
    }

    fun shouldCommitMinimize(
        totalDyPx: Float,
        velocityYPxPerSec: Float,
        thresholdPx: Float,
        containerHeightPx: Float
    ): Boolean {
        if (totalDyPx <= 0f) return false
        val distanceTrigger = maxOf(thresholdPx, containerHeightPx * 0.16f)
        return totalDyPx >= distanceTrigger || velocityYPxPerSec >= 650f
    }
}

suspend fun PointerInputScope.detectMultiAxisAndPinchGestures(
    onTwoFingerTap: () -> Unit = {},
    onPinch: (zoomFactor: Float) -> Unit = {},
    onGestureStart: (offset: Offset, kind: DetectedGestureKind) -> Unit = { _, _ -> },
    onHorizontalDrag: (totalDxPx: Float, deltaXPx: Float) -> Unit = { _, _ -> },
    onVerticalDrag: (deltaYPx: Float, totalDyPx: Float) -> Unit = { _, _ -> },
    onGestureEnd: (totalDxPx: Float, totalDyPx: Float, velocityY: Float) -> Unit = { _, _, _ -> }
) {
    val touchSlop = viewConfiguration.touchSlop
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val startPos = down.position
        val startTimeMs = down.uptimeMillis
        var lastEventTimeMs = startTimeMs

        var activeKind = DetectedGestureKind.NONE
        var totalDx = 0f
        var totalDy = 0f
        var maxPointers = 1
        var sawMultiTouchDrag = false
        var prevPinchDistance = 0f
        val velocityTracker = VelocityTracker()
        velocityTracker.addPosition(down.uptimeMillis, down.position)

        while (true) {
            val event = awaitPointerEvent()
            val pressed = event.changes.filter { it.pressed }
            event.changes.firstOrNull()?.let { lastEventTimeMs = it.uptimeMillis }

            if (pressed.size > maxPointers) {
                maxPointers = pressed.size
            }

            if (pressed.isEmpty()) {
                break
            }

            if (pressed.size >= 2) {
                val p1 = pressed[0].position
                val p2 = pressed[1].position
                val distance = hypot(p1.x - p2.x, p1.y - p2.y)
                if (prevPinchDistance > 12f && distance > 12f) {
                    val deltaDist = abs(distance - prevPinchDistance)
                    if (deltaDist > 1.5f) {
                        sawMultiTouchDrag = true
                        if (activeKind != DetectedGestureKind.PINCH) {
                            activeKind = DetectedGestureKind.PINCH
                            onGestureStart(startPos, DetectedGestureKind.PINCH)
                        }
                        val zoomFactor = (distance / prevPinchDistance).coerceIn(0.82f, 1.25f)
                        onPinch(zoomFactor)
                        pressed.forEach { if (it.positionChanged()) it.consume() }
                    }
                }
                prevPinchDistance = distance
                continue
            }

            if (activeKind != DetectedGestureKind.PINCH) {
                val change = pressed.first()
                velocityTracker.addPosition(change.uptimeMillis, change.position)
                val delta = change.positionChange()
                totalDx += delta.x
                totalDy += delta.y

                if (activeKind == DetectedGestureKind.NONE) {
                    val absDx = abs(totalDx)
                    val absDy = abs(totalDy)
                    if (absDx > touchSlop && absDx > absDy * 1.15f) {
                        activeKind = DetectedGestureKind.HORIZONTAL_DRAG
                        onGestureStart(startPos, DetectedGestureKind.HORIZONTAL_DRAG)
                    } else if (absDy > touchSlop && absDy > absDx * 1.15f) {
                        activeKind = DetectedGestureKind.VERTICAL_DRAG
                        onGestureStart(startPos, DetectedGestureKind.VERTICAL_DRAG)
                    }
                }

                when (activeKind) {
                    DetectedGestureKind.HORIZONTAL_DRAG -> {
                        if (change.positionChanged()) change.consume()
                        onHorizontalDrag(totalDx, delta.x)
                    }
                    DetectedGestureKind.VERTICAL_DRAG -> {
                        if (change.positionChanged()) change.consume()
                        onVerticalDrag(delta.y, totalDy)
                    }
                    else -> Unit
                }
            }
        }

        val elapsedMs = (lastEventTimeMs - startTimeMs).coerceAtLeast(0L)
        if (maxPointers == 2 && !sawMultiTouchDrag && activeKind == DetectedGestureKind.NONE && elapsedMs <= 450L) {
            onTwoFingerTap()
        } else if (activeKind == DetectedGestureKind.HORIZONTAL_DRAG || activeKind == DetectedGestureKind.VERTICAL_DRAG) {
            val velocityY = runCatching { velocityTracker.calculateVelocity().y }.getOrDefault(0f)
            onGestureEnd(totalDx, totalDy, velocityY)
        }
    }
}
