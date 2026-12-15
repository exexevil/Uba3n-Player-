package com.example.ui.player

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import coil.request.videoFramePercent
import com.example.R
import com.example.ambient.AmbientColorEngine
import com.example.ambient.rememberMediaAmbientPalette
import com.example.ambient.rememberResolvedAmbientColors
import com.example.domain.model.AmbientLightingConfig
import com.example.domain.model.LuminaSettingsSnapshot
import com.example.domain.model.MediaItemModel
import com.example.domain.model.PlaybackActionId
import com.example.domain.model.PlayerOrientationMode
import com.example.playback.PlaybackUiState
import com.example.ui.SubtitleUiState
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassPlaybackActionBar
import com.example.ui.components.GlassSurface
import com.example.ui.theme.LocalGlassTokens

@Composable
fun UpNextVideoList(
    item: MediaItemModel,
    playbackState: PlaybackUiState,
    subtitleState: SubtitleUiState,
    settings: LuminaSettingsSnapshot,
    upcomingQueue: List<MediaItemModel>,
    ambientEngine: AmbientColorEngine,
    glowPrimary: Color,
    pipSupported: Boolean,
    onActionBarItemClick: (PlaybackActionId) -> Unit,
    onOpenActionBarSettings: (() -> Unit)?,
    onOpenSubtitles: () -> Unit,
    onOpenAudioTracks: () -> Unit,
    onCycleRepeat: () -> Unit,
    onCycleAspect: () -> Unit,
    onToggleOrientation: () -> Unit,
    onEnterPip: () -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenCustomizePlayer: (() -> Unit)?,
    onPlayRecommendation: (MediaItemModel) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    var quickSpeedMenuOpen by remember { mutableStateOf(false) }

    val metaLine = remember(item.mediaKey, item.artist, item.folderName, item.width, item.height, item.sizeBytes) {
        buildList {
            if (item.artist.isNotBlank() && item.artist != "<unknown>") add(item.artist)
            add(item.folderName)
            item.resolutionLabel?.let { add(it) }
            if (item.sizeBytes > 0L) add(item.formattedSize)
        }.joinToString(" • ")
    }

    val speedOptions = remember(settings.videoPlayerCustomization) {
        settings.videoPlayerCustomization.resolvedSpeedPresets()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("video_up_next_lazy_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header_${item.mediaKey}") {
            Column {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
        }

        item(key = "action_bar") {
            GlassPlaybackActionBar(
                item = item,
                config = settings.actionBar,
                ambientPrimary = glowPrimary,
                gesturesConfig = settings.gestures,
                onLongPressCustomize = onOpenActionBarSettings,
                onAction = onActionBarItemClick
            )
        }

        item(key = "quick_controls_strip") {
            GlassSurface(modifier = Modifier.fillMaxWidth(), enableShadow = false) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassIconButton(
                        icon = Icons.Rounded.ClosedCaption,
                        contentDescription = "Subtitles",
                        active = subtitleState.activeExternalOption != null || playbackState.selectedEmbeddedSubtitleId != null,
                        onClick = onOpenSubtitles
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.Audiotrack,
                        contentDescription = "Audio tracks",
                        onClick = onOpenAudioTracks
                    )
                    GlassIconButton(
                        icon = if (playbackState.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat mode",
                        active = playbackState.repeatMode != Player.REPEAT_MODE_OFF,
                        onClick = onCycleRepeat
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.AspectRatio,
                        contentDescription = "Aspect ratio",
                        onClick = onCycleAspect
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.ScreenRotation,
                        contentDescription = "Switch orientation",
                        active = playbackState.orientationMode == PlayerOrientationMode.LANDSCAPE,
                        onClick = onToggleOrientation,
                        testTag = "player_quick_orientation_button"
                    )
                    if (pipSupported) {
                        GlassIconButton(
                            icon = Icons.Rounded.PictureInPictureAlt,
                            contentDescription = "Enter Picture-in-Picture",
                            onClick = onEnterPip,
                            testTag = "player_pip_button"
                        )
                    }
                    Box {
                        GlassIconButton(
                            icon = Icons.Rounded.Speed,
                            contentDescription = "Playback speed",
                            onClick = { quickSpeedMenuOpen = true }
                        )
                        DropdownMenu(
                            expanded = quickSpeedMenuOpen,
                            onDismissRequest = { quickSpeedMenuOpen = false }
                        ) {
                            speedOptions.forEach { spd ->
                                DropdownMenuItem(
                                    text = { Text("${spd}x") },
                                    onClick = {
                                        onSelectSpeed(spd)
                                        quickSpeedMenuOpen = false
                                    }
                                )
                            }
                        }
                    }
                    if (onOpenCustomizePlayer != null) {
                        GlassIconButton(
                            icon = Icons.Rounded.Tune,
                            contentDescription = "Customize video player controls",
                            onClick = onOpenCustomizePlayer,
                            testTag = "player_open_customization_button"
                        )
                    }
                }
            }
        }

        item(key = "up_next_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Up Next",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = if (upcomingQueue.isEmpty()) {
                            "Single video session"
                        } else {
                            "${upcomingQueue.size} videos queued"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassChip(
                        label = if (playbackState.shuffleEnabled) "Shuffle On" else "Ordered",
                        selected = playbackState.shuffleEnabled,
                        leadingIcon = Icons.Rounded.Shuffle,
                        onClick = onToggleShuffle,
                        testTag = "up_next_shuffle_toggle"
                    )
                    GlassChip(
                        label = "Queue",
                        selected = false,
                        leadingIcon = Icons.AutoMirrored.Rounded.QueueMusic,
                        onClick = onOpenQueue,
                        testTag = "up_next_open_queue"
                    )
                }
            }
        }

        if (upcomingQueue.isEmpty()) {
            item(key = "up_next_empty_tip") {
                GlassSurface(modifier = Modifier.fillMaxWidth(), enableShadow = false) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwipeVertical,
                            contentDescription = null,
                            tint = glowPrimary
                        )
                        Text(
                            text = "Swipe up on video for Portrait Fullscreen, tap the Rotate icon for Landscape, or long-press screen for temporary 2x speed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                }
            }
        } else {
            itemsIndexed(
                items = upcomingQueue,
                key = { _, nextVideo -> "upnext_${nextVideo.mediaKey}" }
            ) { idx, nextVideo ->
                UpNextRecommendationCard(
                    item = nextVideo,
                    queuePosition = idx + 1,
                    ambientConfig = settings.ambient,
                    ambientEngine = ambientEngine,
                    onClick = { onPlayRecommendation(nextVideo) }
                )
            }
        }
    }
}

@Composable
private fun UpNextRecommendationCard(
    item: MediaItemModel,
    queuePosition: Int,
    ambientConfig: AmbientLightingConfig,
    ambientEngine: AmbientColorEngine,
    onClick: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val extracted = rememberMediaAmbientPalette(item, ambientEngine, tokens.config)
    val (glowPrimary, _) = rememberResolvedAmbientColors(extracted, ambientConfig, tokens.config)
    val corner = (tokens.cornerRadius - 4.dp).coerceAtLeast(14.dp)

    val imageRequest = remember(item.mediaKey, item.contentUri) {
        val thumbKey = "thumb_${item.mediaKey}"
        ImageRequest.Builder(context)
            .data(Uri.parse(item.contentUri))
            .memoryCacheKey(thumbKey)
            .diskCacheKey(thumbKey)
            .videoFramePercent(0.18)
            .size(480, 270)
            .crossfade(true)
            .build()
    }

    val infoLine = remember(item.mediaKey, item.folderName, item.width, item.height, item.sizeBytes) {
        buildList {
            add(item.folderName)
            item.resolutionLabel?.let { add(it) }
            if (item.sizeBytes > 0L) add(item.formattedSize)
        }.joinToString(" • ")
    }

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("up_next_item_${item.mediaKey}"),
        cornerRadius = corner,
        accentBorderColor = if (ambientConfig.enabled) glowPrimary else null,
        enableShadow = false,
        onClick = onClick
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
            ) {
                SubcomposeAsyncImage(
                    model = imageRequest,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    error = {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_library_hero_1797258696592),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(50.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                            )
                        )
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .border(1.dp, glowPrimary.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (queuePosition == 1) "UP NEXT" else "#$queuePosition",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = glowPrimary
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = item.formattedDuration,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = infoLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play ${item.title}",
                    tint = glowPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}
