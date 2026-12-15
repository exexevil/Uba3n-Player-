package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.StartupAnimationConfig
import com.example.domain.model.StartupAnimationStyle
import com.example.ui.theme.DiabloCrimson
import com.example.ui.theme.DiabloViolet
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

object DiabloStartupSessionGate {
    @Volatile
    var hasPlayedColdStart: Boolean = false
}

@Composable
fun DiabloStartupOverlay(
    config: StartupAnimationConfig,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestFinished by rememberUpdatedState(onFinished)
    val progress = remember(config.style) { Animatable(0f) }
    val overlayAlpha = remember(config.style) { Animatable(1f) }
    val interactionSource = remember { MutableInteractionSource() }

    LaunchedEffect(config.style) {
        val totalMs = config.style.durationMs.coerceIn(360, 1200)
        val fadeOutMs = (totalMs * 0.28f).toInt().coerceIn(140, 320)
        val revealMs = (totalMs - fadeOutMs).coerceAtLeast(220)

        coroutineScope {
            val animJob = launch {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = revealMs,
                        easing = if (config.style == StartupAnimationStyle.MINIMAL_FADE) {
                            LinearEasing
                        } else {
                            FastOutSlowInEasing
                        }
                    )
                )
                overlayAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = fadeOutMs, easing = FastOutSlowInEasing)
                )
            }
            animJob.join()
        }
        latestFinished()
    }

    val p = progress.value
    val logoScale = when (config.style) {
        StartupAnimationStyle.CINEMATIC_ECLIPSE -> 0.86f + (0.14f * p)
        StartupAnimationStyle.CRIMSON_PULSE -> 0.90f + (0.12f * kotlin.math.sin(p * Math.PI).toFloat())
        StartupAnimationStyle.MINIMAL_FADE -> 0.96f + (0.04f * p)
    }
    val wordAlpha = ((p - 0.14f) / 0.55f).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("diablo_startup_overlay")
            .graphicsLayer { alpha = overlayAlpha.value }
            .background(Color(0xFF06060A))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { latestFinished() }
            ),
        contentAlignment = Alignment.Center
    ) {
        // GPU-composited radial ambient aura + razor eclipse emblem
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = size.minDimension * 0.44f
            val auraAlpha = when (config.style) {
                StartupAnimationStyle.CINEMATIC_ECLIPSE -> 0.34f * p
                StartupAnimationStyle.CRIMSON_PULSE -> 0.42f * kotlin.math.sin(p * Math.PI).toFloat().coerceAtLeast(0.12f)
                StartupAnimationStyle.MINIMAL_FADE -> 0.18f * p
            }

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        DiabloCrimson.copy(alpha = auraAlpha),
                        DiabloViolet.copy(alpha = auraAlpha * 0.52f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxRadius
                ),
                radius = maxRadius,
                center = center
            )

            if (config.style != StartupAnimationStyle.MINIMAL_FADE) {
                val ringRadius = size.minDimension * 0.14f
                val sweep = 360f * p.coerceIn(0.05f, 1f)
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(DiabloCrimson, DiabloViolet, DiabloCrimson),
                        center = center
                    ),
                    startAngle = -90f + (p * 55f),
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
                    size = androidx.compose.ui.geometry.Size(ringRadius * 2f, ringRadius * 2f),
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.graphicsLayer {
                scaleX = logoScale
                scaleY = logoScale
                alpha = wordAlpha
            }
        ) {
            Spacer(modifier = Modifier.height(if (config.style == StartupAnimationStyle.MINIMAL_FADE) 0.dp else 132.dp))
            Text(
                text = "𝑫𝒊𝒂𝒃𝒍𝒐",
                fontSize = 38.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "ULTRA LOCAL MEDIA ENGINE",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 3.2.sp,
                color = DiabloCrimson.copy(alpha = 0.88f)
            )
        }
    }
}
