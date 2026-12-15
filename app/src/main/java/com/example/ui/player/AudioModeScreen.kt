package com.example.ui.player

import android.content.ContentUris
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import coil.request.videoFramePercent
import com.example.R
import com.example.ambient.AmbientLightingBackdrop
import com.example.ambient.ambientCardGlow
import com.example.ambient.rememberMediaAmbientPalette
import com.example.ambient.rememberResolvedAmbientColors
import com.example.domain.model.AmbientPosition
import com.example.domain.model.MediaType
import com.example.domain.model.formatDurationMs
import com.example.ui.LuminaViewModel
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassPillButton
import com.example.ui.theme.LocalGlassTokens

@Composable
fun AudioModeScreen(
    viewModel: LuminaViewModel,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val item = playbackState.currentItem ?: return

    BackHandler {
        viewModel.playback.minimizeToMiniPlayer()
    }

    val extracted = rememberMediaAmbientPalette(item, viewModel.ambientEngine, tokens.config)
    val (glowPrimary, glowSecondary) = rememberResolvedAmbientColors(extracted, settings.ambient, tokens.config)

    val infiniteTransition = rememberInfiniteTransition(label = "vinylSpin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "artworkSpin"
    )

    var speedMenuOpen by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    val eqConfig by viewModel.audioEffects.config.collectAsStateWithLifecycle()
    val sleepRemainingMs by viewModel.audioEffects.sleepRemainingMs.collectAsStateWithLifecycle()
    val stopAfterTrack by viewModel.audioEffects.stopAfterCurrentTrack.collectAsStateWithLifecycle()

    AmbientLightingBackdrop(
        primaryColor = glowPrimary,
        secondaryColor = glowSecondary,
        config = settings.ambient.copy(enabled = settings.ambient.enabled && settings.audioModePrefs.ambientBackdrop),
        overridePosition = AmbientPosition.SURROUND,
        modifier = modifier
            .fillMaxSize()
            .background(tokens.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Minimize to mini-player",
                    onClick = { viewModel.playback.minimizeToMiniPlayer() },
                    testTag = "audio_mode_minimize"
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (item.type == MediaType.VIDEO) "AUDIO MODE" else "NOW PLAYING",
                        style = MaterialTheme.typography.labelMedium,
                        color = glowPrimary
                    )
                    Text(
                        text = item.album.ifBlank { item.folderName },
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (item.type == MediaType.VIDEO) {
                        GlassIconButton(
                            icon = Icons.Rounded.Videocam,
                            contentDescription = "Switch to Video Mode",
                            active = true,
                            onClick = { viewModel.playback.switchToVideoMode() },
                            testTag = "switch_to_video_mode"
                        )
                    }
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = "Open Queue",
                        onClick = onOpenQueue,
                        testTag = "audio_mode_queue"
                    )
                }
            }

            Spacer(modifier = Modifier.weight(0.6f))

            // Large Ambient Artwork Disc/Card
            val artShape = if (settings.audioModePrefs.rotatingArtwork) CircleShape else RoundedCornerShape(28.dp)
            val artData = remember(item.contentUri, item.albumId) {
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
                    .size(256.dp)
                    .ambientCardGlow(
                        primaryColor = glowPrimary,
                        secondaryColor = glowSecondary,
                        enabled = settings.ambient.enabled,
                        intensity = settings.ambient.intensity * 1.1f,
                        cornerRadius = if (settings.audioModePrefs.rotatingArtwork) 128.dp else 28.dp
                    )
                    .shadow(24.dp, artShape)
                    .clip(artShape)
                    .graphicsLayer {
                        if (settings.audioModePrefs.rotatingArtwork && playbackState.isPlaying) {
                            rotationZ = spinAngle
                        }
                    }
                    .border(2.dp, glowPrimary.copy(alpha = 0.55f), artShape)
            ) {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(artData)
                        .apply {
                            if (item.type == MediaType.VIDEO) videoFramePercent(0.18)
                        }
                        .size(600, 600)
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

            Spacer(modifier = Modifier.weight(0.5f))

            // Title & Artist + Quick Actions
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.artist.ifBlank { item.folderName },
                    style = MaterialTheme.typography.bodyLarge,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassIconButton(
                        icon = if (item.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorite",
                        active = item.isFavorite,
                        onClick = { viewModel.toggleFavorite(item.mediaKey) }
                    )
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        contentDescription = "Add to Playlist",
                        onClick = { viewModel.openAddToPlaylistDialog(item) }
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.Tune,
                        contentDescription = "Equalizer and audio effects",
                        active = eqConfig.enabled || eqConfig.channelBalance != 0f,
                        onClick = { showEqualizerSheet = true },
                        testTag = "audio_mode_equalizer_button"
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.Timer,
                        contentDescription = "Sleep timer",
                        active = sleepRemainingMs > 0L || stopAfterTrack,
                        onClick = { showEqualizerSheet = true },
                        testTag = "audio_mode_sleep_timer_button"
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.Share,
                        contentDescription = "Share",
                        onClick = {
                            context.startActivity(
                                Intent.createChooser(viewModel.buildShareMediaIntent(item), "Share Media")
                            )
                        }
                    )
                    if (settings.audioModePrefs.showPlaybackSpeedChip) {
                        Box {
                            GlassPillButton(onClick = { speedMenuOpen = true }) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, tint = glowPrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${playbackState.playbackSpeed}x", style = MaterialTheme.typography.labelMedium, color = tokens.textPrimary)
                            }
                            DropdownMenu(expanded = speedMenuOpen, onDismissRequest = { speedMenuOpen = false }) {
                                listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                    DropdownMenuItem(
                                        text = { Text("${spd}x") },
                                        onClick = {
                                            viewModel.playback.setPlaybackSpeed(spd)
                                            speedMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (sleepRemainingMs > 0L || stopAfterTrack) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (stopAfterTrack) {
                            "Sleep Timer: Stopping after current track"
                        } else {
                            "Sleep Timer: ${formatDurationMs(sleepRemainingMs)} remaining"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = glowPrimary
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Isolated Progress Scrubber (recomposes on ticks without touching artwork/backdrop)
                AudioProgressScrubberSection(
                    viewModel = viewModel,
                    fallbackDurationMs = item.durationMs,
                    glowPrimary = glowPrimary,
                    inactiveTrackColor = tokens.borderGlass,
                    timeTextColor = tokens.textSecondary
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Main Glass Transport Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassIconButton(
                        icon = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        active = playbackState.shuffleEnabled,
                        onClick = { viewModel.playback.toggleShuffle() },
                        testTag = "audio_shuffle_button"
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        size = 52.dp,
                        iconSize = 26.dp,
                        onClick = { viewModel.playback.previousTrack() },
                        testTag = "audio_prev_button"
                    )
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(glowPrimary, glowSecondary)))
                            .border(1.5.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        GlassIconButton(
                            icon = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                            size = 72.dp,
                            iconSize = 36.dp,
                            tint = Color.White,
                            onClick = { viewModel.playback.togglePlayPause() },
                            testTag = "audio_play_pause_button"
                        )
                    }
                    GlassIconButton(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        size = 52.dp,
                        iconSize = 26.dp,
                        onClick = { viewModel.playback.nextTrack() },
                        testTag = "audio_next_button"
                    )
                    GlassIconButton(
                        icon = if (playbackState.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat mode",
                        active = playbackState.repeatMode != Player.REPEAT_MODE_OFF,
                        onClick = { viewModel.playback.cycleRepeatMode() },
                        testTag = "audio_repeat_button"
                    )
                }
            }

            Spacer(modifier = Modifier.weight(0.5f))
        }
    }

    if (showEqualizerSheet) {
        AudioEqualizerSheet(
            audioEffects = viewModel.audioEffects,
            onDismiss = { showEqualizerSheet = false }
        )
    }
}

@Composable
private fun AudioProgressScrubberSection(
    viewModel: LuminaViewModel,
    fallbackDurationMs: Long,
    glowPrimary: Color,
    inactiveTrackColor: Color,
    timeTextColor: Color
) {
    val progress by viewModel.playbackProgressState.collectAsStateWithLifecycle()
    var draggingProgress by remember { mutableStateOf(false) }
    var sliderVal by remember { mutableFloatStateOf(0f) }

    val duration = progress.durationMs.takeIf { it > 0L } ?: fallbackDurationMs.coerceAtLeast(1L)
    val currentFraction = if (draggingProgress) {
        sliderVal
    } else {
        (progress.currentPositionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    }

    Slider(
        value = currentFraction,
        onValueChange = {
            draggingProgress = true
            sliderVal = it
        },
        onValueChangeFinished = {
            viewModel.playback.seekTo((sliderVal * duration).toLong())
            draggingProgress = false
        },
        colors = SliderDefaults.colors(
            thumbColor = glowPrimary,
            activeTrackColor = glowPrimary,
            inactiveTrackColor = inactiveTrackColor
        ),
        modifier = Modifier.fillMaxWidth()
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        val shownMs = if (draggingProgress) (sliderVal * duration).toLong() else progress.currentPositionMs
        Text(formatDurationMs(shownMs), style = MaterialTheme.typography.labelMedium, color = timeTextColor)
        Text(formatDurationMs(duration), style = MaterialTheme.typography.labelMedium, color = timeTextColor)
    }
}
