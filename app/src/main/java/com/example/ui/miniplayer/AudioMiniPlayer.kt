package com.example.ui.miniplayer

import android.content.ContentUris
import android.net.Uri
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import com.example.domain.model.AudioModePreferences
import com.example.domain.model.MediaItemModel
import com.example.domain.model.MediaType
import com.example.ui.theme.LocalGlassTokens

@Composable
fun AudioMiniPlayer(
    item: MediaItemModel,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    prefs: AudioModePreferences,
    ambientConfig: AmbientLightingConfig,
    ambientEngine: AmbientColorEngine,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val extracted = rememberMediaAmbientPalette(item, ambientEngine, tokens.config)
    val (glowPrimary, glowSecondary) = rememberResolvedAmbientColors(extracted, ambientConfig, tokens.config)

    val progress by animateFloatAsState(
        targetValue = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
        label = "audioMiniProgress"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "audioMiniSpin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "audioDiscAngle"
    )

    val corner = prefs.miniPlayerCornerRadiusDp.coerceIn(12f, 36f).dp
    val shape = RoundedCornerShape(corner)
    val baseHeight = if (prefs.miniPlayerCompactLayout) {
        prefs.miniPlayerHeightDp.coerceIn(56f, 76f)
    } else {
        prefs.miniPlayerHeightDp.coerceIn(64f, 92f)
    }.dp
    val ambientOn = ambientConfig.enabled && prefs.miniPlayerAccentBorder

    val baseFill = if (tokens.isLight) {
        Color.White.copy(alpha = (0.78f + prefs.miniPlayerTransparency * 0.30f).coerceIn(0.62f, 0.95f))
    } else {
        Color(0xFF11152B).copy(alpha = (1f - prefs.miniPlayerTransparency * 1.15f).coerceIn(0.46f, 0.92f))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .height(baseHeight)
                .testTag("audio_mini_player")
                .ambientCardGlow(
                    primaryColor = glowPrimary,
                    secondaryColor = glowSecondary,
                    enabled = ambientOn,
                    intensity = ambientConfig.intensity * 0.95f,
                    cornerRadius = corner
                )
                .shadow(16.dp, shape, clip = false)
                .clip(shape)
                .clickable(onClick = onExpand)
        ) {
            val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && prefs.miniPlayerBlurDp > 4f) {
                Modifier.blur((prefs.miniPlayerBlurDp * 0.32f).coerceIn(0f, 16f).dp)
            } else Modifier

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(blurMod)
                    .background(baseFill)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                glowPrimary.copy(alpha = if (ambientOn) 0.24f else 0.08f),
                                Color.Transparent,
                                glowSecondary.copy(alpha = if (ambientOn) 0.20f else 0.08f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .border(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(
                            listOf(
                                (if (ambientOn) glowPrimary else tokens.borderGlass).copy(alpha = 0.65f),
                                (if (ambientOn) glowSecondary else tokens.borderGlass).copy(alpha = 0.45f)
                            )
                        ),
                        shape = shape
                    )
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (prefs.miniPlayerShowArtwork) {
                        val artSize = (baseHeight - 16.dp).coerceIn(38.dp, 58.dp)
                        val artShape = if (prefs.miniPlayerSpinArtwork) CircleShape else RoundedCornerShape(12.dp)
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
                                .size(artSize)
                                .clip(artShape)
                                .border(1.5.dp, glowPrimary.copy(alpha = 0.65f), artShape)
                                .graphicsLayer {
                                    if (prefs.miniPlayerSpinArtwork && isPlaying) {
                                        rotationZ = spinAngle
                                    }
                                },
                            contentAlignment = Alignment.Center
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
                            if (prefs.miniPlayerSpinArtwork) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0A0F1F))
                                        .border(1.dp, glowPrimary.copy(alpha = 0.8f), CircleShape)
                                )
                            }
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = glowPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = item.artist.ifBlank { item.album.ifBlank { "Audio Mode" } },
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (prefs.miniPlayerShowNextPrev) {
                            AudioMiniButton(
                                icon = Icons.Rounded.SkipPrevious,
                                contentDescription = "Previous track",
                                tint = tokens.textPrimary,
                                size = 34.dp,
                                onClick = onPrevious,
                                testTag = "audio_mini_prev"
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(glowPrimary, glowSecondary))
                                )
                                .clickable(onClick = onTogglePlayPause)
                                .testTag("audio_mini_play_pause"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        if (prefs.miniPlayerShowNextPrev) {
                            AudioMiniButton(
                                icon = Icons.Rounded.SkipNext,
                                contentDescription = "Next track",
                                tint = tokens.textPrimary,
                                size = 34.dp,
                                onClick = onNext,
                                testTag = "audio_mini_next"
                            )
                        }
                        if (!prefs.miniPlayerCompactLayout) {
                            AudioMiniButton(
                                icon = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = "Open Audio Mode",
                                tint = tokens.textPrimary,
                                size = 34.dp,
                                onClick = onExpand,
                                testTag = "audio_mini_expand"
                            )
                        }
                        AudioMiniButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Close audio mini-player",
                            tint = tokens.textSecondary,
                            size = 34.dp,
                            onClick = onClose,
                            testTag = "audio_mini_close"
                        )
                    }
                }

                if (prefs.miniPlayerShowProgress) {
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
                                .background(Brush.horizontalGradient(listOf(glowPrimary, glowSecondary)))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioMiniButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    size: Dp,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .testTag(testTag)
            .minimumInteractiveComponentSize()
            .size(size)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
    }
}
