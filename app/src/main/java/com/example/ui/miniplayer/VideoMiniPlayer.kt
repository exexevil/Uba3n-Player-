package com.example.ui.miniplayer

import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFramePercent
import com.example.ambient.AmbientColorEngine
import com.example.ambient.rememberMediaAmbientPalette
import com.example.ambient.rememberResolvedAmbientColors
import com.example.domain.model.AmbientLightingConfig
import com.example.domain.model.MediaItemModel
import com.example.domain.model.MediaType
import com.example.domain.model.formatDurationMs
import com.example.playback.PlaybackProgressState
import com.example.ui.theme.DiabloCrimson
import com.example.ui.theme.LocalGlassTokens

typealias SharedVideoSurfaceSlot = @Composable (
    player: Player?,
    resizeMode: Int,
    keepScreenOn: Boolean,
    zoomScale: Float
) -> Unit

@OptIn(UnstableApi::class)
@Composable
fun VideoMiniPlayer(
    item: MediaItemModel,
    player: Player?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    hasRenderedFirstFrame: Boolean,
    videoWidth: Int,
    videoHeight: Int,
    keepScreenOn: Boolean,
    progress: PlaybackProgressState,
    ambientConfig: AmbientLightingConfig,
    ambientEngine: AmbientColorEngine,
    sharedPlayerSurface: SharedVideoSurfaceSlot,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current

    val extracted = rememberMediaAmbientPalette(item, ambientEngine, tokens.config)
    val (glowPrimary, glowSecondary) = rememberResolvedAmbientColors(extracted, ambientConfig, tokens.config)
    val accent = if (ambientConfig.enabled && glowPrimary.alpha > 0.05f) glowPrimary else DiabloCrimson
    val secondaryAccent = if (ambientConfig.enabled && glowSecondary.alpha > 0.05f) glowSecondary else tokens.secondaryAccent

    val duration = progress.durationMs.takeIf { it > 0L } ?: item.durationMs.coerceAtLeast(1L)
    val progressFraction by animateFloatAsState(
        targetValue = (progress.currentPositionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f),
        label = "videoMiniProgress"
    )

    val resolvedW = videoWidth.takeIf { it > 0 } ?: item.width
    val resolvedH = videoHeight.takeIf { it > 0 } ?: item.height
    val videoRatio = if (resolvedW > 0 && resolvedH > 0) {
        (resolvedW.toFloat() / resolvedH.toFloat()).coerceIn(1.0f, 1.85f)
    } else {
        16f / 9f
    }

    val thumbRequest = remember(item.mediaKey, item.contentUri) {
        val thumbKey = "thumb_${item.mediaKey}"
        ImageRequest.Builder(context)
            .data(Uri.parse(item.contentUri))
            .memoryCacheKey(thumbKey)
            .diskCacheKey(thumbKey)
            .videoFramePercent(0.18)
            .size(320, 180)
            .build()
    }

    var verticalSwipeOffset by remember { mutableFloatStateOf(0f) }
    val animatedSwipeOffset by animateFloatAsState(
        targetValue = verticalSwipeOffset,
        label = "videoMiniSwipeOffset"
    )

    val containerShape = RoundedCornerShape(16.dp)
    val surfaceFill = if (tokens.isLight) {
        Color(0xFFF8FAFC).copy(alpha = 0.94f)
    } else {
        Color(0xFF0C0C14).copy(alpha = 0.92f)
    }
    val borderBrush = Brush.linearGradient(
        listOf(
            accent.copy(alpha = 0.50f),
            tokens.borderGlass.copy(alpha = 0.28f),
            secondaryAccent.copy(alpha = 0.35f)
        )
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
                .graphicsLayer {
                    translationY = animatedSwipeOffset
                }
                .shadow(elevation = 14.dp, shape = containerShape, clip = false)
                .clip(containerShape)
                .background(surfaceFill)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            accent.copy(alpha = if (tokens.isLight) 0.08f else 0.14f),
                            Color.Transparent,
                            secondaryAccent.copy(alpha = if (tokens.isLight) 0.05f else 0.10f)
                        )
                    )
                )
                .border(width = 1.dp, brush = borderBrush, shape = containerShape)
                .pointerInput(item.mediaKey) {
                    var totalDy = 0f
                    detectVerticalDragGestures(
                        onDragStart = { totalDy = 0f },
                        onDragEnd = {
                            if (totalDy < -90f) {
                                onExpand()
                            } else if (totalDy > 95f) {
                                onClose()
                            }
                            verticalSwipeOffset = 0f
                        },
                        onDragCancel = { verticalSwipeOffset = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            totalDy += dragAmount
                            verticalSwipeOffset = (totalDy * 0.4f).coerceIn(-48f, 72f)
                        }
                    )
                }
                .clickable(onClick = onExpand)
                .testTag("video_mini_player")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Live video surface preview maintaining aspect ratio cleanly
                    Box(
                        modifier = Modifier
                            .height(54.dp)
                            .aspectRatio(videoRatio)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black)
                    ) {
                        sharedPlayerSurface(
                            player,
                            AspectRatioFrameLayout.RESIZE_MODE_FIT,
                            keepScreenOn,
                            1f
                        )
                        androidx.compose.animation.AnimatedVisibility(
                            visible = !hasRenderedFirstFrame && item.type == MediaType.VIDEO,
                            exit = fadeOut()
                        ) {
                            AsyncImage(
                                model = thumbRequest,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (isBuffering) {
                            CircularProgressIndicator(
                                color = accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${formatDurationMs(progress.currentPositionMs)} / ${formatDurationMs(duration)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .testTag("video_mini_play_pause")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.22f))
                                .border(1.dp, accent.copy(alpha = 0.55f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause video" else "Play video",
                                tint = if (tokens.isLight) accent else Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .testTag("video_mini_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close mini player",
                            tint = tokens.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Subtle bottom playback progress indicator
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(
                            if (tokens.isLight) Color.Black.copy(alpha = 0.08f)
                            else Color.White.copy(alpha = 0.10f)
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progressFraction)
                            .background(Brush.horizontalGradient(listOf(accent, secondaryAccent)))
                    )
                }
            }
        }
    }
}
