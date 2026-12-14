package com.example.ui.miniplayer

import android.content.ContentUris
import android.net.Uri
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import coil.request.videoFramePercent
import com.example.R
import com.example.ambient.AmbientColorEngine
import com.example.ambient.ambientCardGlow
import com.example.ambient.rememberMediaAmbientPalette
import com.example.ambient.rememberResolvedAmbientColors
import com.example.domain.model.AmbientLightingConfig
import com.example.domain.model.MediaItemModel
import com.example.domain.model.MediaType
import com.example.domain.model.MiniPlayerConfig
import com.example.domain.model.MiniPlayerPosition
import com.example.domain.model.MiniPlayerProgressStyle
import com.example.ui.theme.LocalGlassTokens

@Composable
fun FloatingMiniPlayer(
    item: MediaItemModel,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    config: MiniPlayerConfig,
    ambientConfig: AmbientLightingConfig,
    ambientEngine: AmbientColorEngine,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val extracted = rememberMediaAmbientPalette(item, ambientEngine, tokens.config)
    val (glowPrimary, glowSecondary) = rememberResolvedAmbientColors(extracted, ambientConfig, tokens.config)

    val progress by animateFloatAsState(
        targetValue = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
        label = "miniProgress"
    )

    val corner = config.cornerRadiusDp.coerceIn(8f, 34f).dp
    val shape = RoundedCornerShape(corner)
    val effectiveHeight = (config.heightDp * config.sizeScale).coerceIn(52f, 96f).dp
    val ambientOn = ambientConfig.enabled && config.ambientLighting

    val alignment = when (config.position) {
        MiniPlayerPosition.COMPACT_LEFT -> Alignment.CenterStart
        MiniPlayerPosition.COMPACT_RIGHT -> Alignment.CenterEnd
        else -> Alignment.Center
    }
    val horizontalPad = when (config.position) {
        MiniPlayerPosition.COMPACT_WIDE -> 0.dp
        else -> 12.dp
    }
    val maxWidth = when (config.position) {
        MiniPlayerPosition.COMPACT_LEFT, MiniPlayerPosition.COMPACT_RIGHT -> 310.dp
        else -> 560.dp
    }

    val fillAlpha = (1f - config.backgroundTransparency * 1.1f).coerceIn(0.45f, 0.92f)
    val baseFill = if (tokens.isLight) {
        Color.White.copy(alpha = (0.76f + config.backgroundTransparency * 0.35f).coerceIn(0.6f, 0.95f))
    } else {
        Color(0xFF10172A).copy(alpha = fillAlpha)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPad),
        contentAlignment = alignment
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .height(effectiveHeight)
                .testTag("floating_mini_player")
                .ambientCardGlow(
                    primaryColor = glowPrimary,
                    secondaryColor = glowSecondary,
                    enabled = ambientOn,
                    intensity = ambientConfig.intensity,
                    cornerRadius = corner
                )
                .shadow(16.dp, shape, clip = false)
                .clip(shape)
                .clickable(onClick = onExpand)
        ) {
            val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && config.blurAmountDp > 4f) {
                Modifier.blur((config.blurAmountDp * 0.35f).coerceIn(0f, 16f).dp)
            } else Modifier

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(blurMod)
                    .background(baseFill)
                    .then(
                        if (ambientOn) {
                            Modifier.background(
                                Brush.horizontalGradient(
                                    listOf(
                                        glowPrimary.copy(alpha = 0.20f),
                                        Color.Transparent,
                                        glowSecondary.copy(alpha = 0.16f)
                                    )
                                )
                            )
                        } else Modifier
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .border(
                        1.dp,
                        if (ambientOn) glowPrimary.copy(alpha = 0.45f) else tokens.borderGlass,
                        shape
                    )
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (config.showThumbnail) {
                        val thumbSize = (effectiveHeight - 16.dp).coerceAtLeast(36.dp)
                        val data = remember(item.contentUri, item.albumId) {
                            if (item.type == MediaType.AUDIO && item.albumId > 0L) {
                                ContentUris.withAppendedId(
                                    Uri.parse("content://media/external/audio/albumart"),
                                    item.albumId
                                )
                            } else {
                                Uri.parse(item.contentUri)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(thumbSize)
                                .clip(RoundedCornerShape((corner - 6.dp).coerceAtLeast(8.dp)))
                                .background(Color.Black.copy(alpha = 0.4f))
                        ) {
                            SubcomposeAsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(data)
                                    .apply {
                                        if (item.type == MediaType.VIDEO) videoFramePercent(0.18)
                                    }
                                    .size(160, 160)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                                error = {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_audio_vinyl_art_1797258694808),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.artist.ifBlank { item.folderName },
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (config.showPlayPause) {
                            IconButton(
                                onClick = onTogglePlayPause,
                                modifier = Modifier.testTag("miniplayer_play_pause")
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = if (ambientOn) glowPrimary else tokens.primaryAccent
                                )
                            }
                        }
                        if (config.showExpand) {
                            IconButton(
                                onClick = onExpand,
                                modifier = Modifier.testTag("miniplayer_expand")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = "Expand player",
                                    tint = tokens.textPrimary
                                )
                            }
                        }
                        if (config.showClose) {
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier.testTag("miniplayer_close")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close mini-player",
                                    tint = tokens.textSecondary
                                )
                            }
                        }
                    }
                }

                when (config.progressStyle) {
                    MiniPlayerProgressStyle.GLOW_LINE -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(Color.White.copy(alpha = 0.10f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(progress)
                                    .background(
                                        Brush.horizontalGradient(listOf(glowPrimary, glowSecondary))
                                    )
                            )
                        }
                    }
                    MiniPlayerProgressStyle.SOLID_BAR -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(Color.White.copy(alpha = 0.12f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(progress)
                                    .background(tokens.primaryAccent)
                            )
                        }
                    }
                    MiniPlayerProgressStyle.PILL_TRACK -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(progress)
                                    .clip(CircleShape)
                                    .background(glowPrimary)
                            )
                        }
                    }
                    MiniPlayerProgressStyle.HIDDEN -> Unit
                }
            }
        }
    }
}
