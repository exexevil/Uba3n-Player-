package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFramePercent
import com.example.ambient.AmbientColorEngine
import com.example.ambient.ambientCardGlow
import com.example.ambient.rememberMediaAmbientPalette
import com.example.ambient.rememberResolvedAmbientColors
import com.example.domain.model.AmbientLightingConfig
import com.example.domain.model.GestureAction
import com.example.domain.model.GestureId
import com.example.domain.model.GesturePreferencesConfig
import com.example.domain.model.GestureRuleConfig
import com.example.domain.model.LibraryPreferences
import com.example.domain.model.MediaItemModel
import com.example.gestures.effectiveSwipeDistancePx
import com.example.ui.theme.LocalGlassTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun VideoMediaCard(
    item: MediaItemModel,
    ambientEngine: AmbientColorEngine,
    ambientConfig: AmbientLightingConfig,
    libraryPrefs: LibraryPreferences,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShare: () -> Unit,
    onShowInfo: () -> Unit,
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
    gesturesConfig: GesturePreferencesConfig = GesturePreferencesConfig(),
    onGestureFeedback: ((String) -> Unit)? = null
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    var menuExpanded by remember { mutableStateOf(false) }
    var horizontalVisualOffsetPx by remember { mutableFloatStateOf(0f) }

    val extracted = rememberMediaAmbientPalette(item, ambientEngine, tokens.config)
    val (glowPrimary, glowSecondary) = rememberResolvedAmbientColors(extracted, ambientConfig, tokens.config)
    val cardGlowEnabled = ambientConfig.enabled && ambientConfig.libraryCardLighting

    val imageRequest = remember(item.contentUri) {
        ImageRequest.Builder(context)
            .data(Uri.parse(item.contentUri))
            .videoFramePercent(0.18)
            .size(640, 360)
            .crossfade(true)
            .build()
    }

    val latestGestures by rememberUpdatedState(gesturesConfig)
    val latestOnPlay by rememberUpdatedState(onPlay)

    fun dispatchCardAction(action: GestureAction, rule: GestureRuleConfig) {
        if (action == GestureAction.NONE) return
        if (rule.hapticFeedback) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        when (action) {
            GestureAction.TOGGLE_FAVORITE -> {
                onToggleFavorite()
                if (rule.showVisualFeedback) onGestureFeedback?.invoke(
                    if (item.isFavorite) "Removed from Favorites" else "Added to Favorites"
                )
            }
            GestureAction.PLAY_NEXT -> {
                onPlayNext()
                if (rule.showVisualFeedback) onGestureFeedback?.invoke("Playing next: ${item.title}")
            }
            GestureAction.ADD_TO_QUEUE -> {
                onAddToQueue()
                if (rule.showVisualFeedback) onGestureFeedback?.invoke("Added to Queue: ${item.title}")
            }
            GestureAction.OPEN_PLAYLIST_PICKER -> onAddToPlaylist()
            GestureAction.OPEN_CARD_MENU -> menuExpanded = true
            GestureAction.PLAY_VIDEO_ITEM -> latestOnPlay()
            GestureAction.OPEN_INFO -> onShowInfo()
            GestureAction.HIDE_ITEM -> onHide()
            else -> Unit
        }
    }

    val gestureCardModifier = modifier
        .offset { IntOffset(horizontalVisualOffsetPx.roundToInt(), 0) }
        .pointerInput(item.mediaKey) {
            detectTapGestures(
                onTap = { latestOnPlay() },
                onDoubleTap = {
                    val rule = latestGestures.ruleFor(GestureId.LIBRARY_CARD_DOUBLE_TAP)
                    if (latestGestures.masterEnabled && rule.enabled) {
                        dispatchCardAction(rule.action, rule)
                    } else {
                        onToggleFavorite()
                    }
                },
                onLongPress = {
                    val rule = latestGestures.ruleFor(GestureId.LIBRARY_CARD_LONG_PRESS)
                    if (latestGestures.masterEnabled && rule.enabled) {
                        dispatchCardAction(rule.action, rule)
                    } else {
                        menuExpanded = true
                    }
                }
            )
        }
        .pointerInput(item.mediaKey) {
            val touchSlop = viewConfiguration.touchSlop
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var totalDx = 0f
                var totalDy = 0f
                var lockedHorizontal = false
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) break
                    val delta = change.positionChange()
                    totalDx += delta.x
                    totalDy += delta.y
                    if (!lockedHorizontal) {
                        if (abs(totalDy) > touchSlop && abs(totalDy) > abs(totalDx)) {
                            // Vertical LazyColumn scroll takes over cleanly
                            break
                        }
                        if (abs(totalDx) > touchSlop && abs(totalDx) > abs(totalDy) * 1.4f) {
                            lockedHorizontal = true
                        }
                    }
                    if (lockedHorizontal) {
                        change.consume()
                        horizontalVisualOffsetPx = (totalDx * 0.45f).coerceIn(-120f, 120f)
                    }
                }
                if (lockedHorizontal && latestGestures.masterEnabled) {
                    val rule = latestGestures.ruleFor(
                        if (totalDx > 0f) GestureId.LIBRARY_CARD_SWIPE_RIGHT else GestureId.LIBRARY_CARD_SWIPE_LEFT
                    )
                    if (rule.enabled && abs(totalDx) >= rule.effectiveSwipeDistancePx(density.density)) {
                        dispatchCardAction(rule.action, rule)
                    }
                }
                horizontalVisualOffsetPx = 0f
            }
        }

    if (libraryPrefs.compactCards) {
        GlassSurface(
            modifier = gestureCardModifier
                .fillMaxWidth()
                .testTag("video_card_${item.id}")
                .ambientCardGlow(
                    primaryColor = glowPrimary,
                    secondaryColor = glowSecondary,
                    enabled = cardGlowEnabled,
                    intensity = ambientConfig.intensity,
                    cornerRadius = tokens.cornerRadius
                ),
            accentBorderColor = if (cardGlowEnabled) glowPrimary else null
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(136.dp)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                ) {
                    AsyncImage(
                        model = imageRequest,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    DurationBadge(
                        text = item.formattedDuration,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                    )
                    if (item.progressFraction > 0.02f) {
                        LinearProgressIndicator(
                            progress = { item.progressFraction },
                            color = glowPrimary,
                            trackColor = Color.White.copy(alpha = 0.25f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = buildMetaSubtitle(item, libraryPrefs),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                CardOverflowMenu(
                    expanded = menuExpanded,
                    onOpen = { menuExpanded = true },
                    onDismiss = { menuExpanded = false },
                    isFavorite = item.isFavorite,
                    onToggleFavorite = onToggleFavorite,
                    onPlayNext = onPlayNext,
                    onAddToQueue = onAddToQueue,
                    onAddToPlaylist = onAddToPlaylist,
                    onShare = onShare,
                    onShowInfo = onShowInfo,
                    onHide = onHide
                )
            }
        }
    } else {
        GlassSurface(
            modifier = gestureCardModifier
                .fillMaxWidth()
                .testTag("video_card_${item.id}")
                .ambientCardGlow(
                    primaryColor = glowPrimary,
                    secondaryColor = glowSecondary,
                    enabled = cardGlowEnabled,
                    intensity = ambientConfig.intensity,
                    cornerRadius = tokens.cornerRadius
                ),
            accentBorderColor = if (cardGlowEnabled) glowPrimary else null
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(topStart = tokens.cornerRadius, topEnd = tokens.cornerRadius))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    glowPrimary.copy(alpha = 0.22f),
                                    Color(0xFF0A0D18),
                                    glowSecondary.copy(alpha = 0.22f)
                                )
                            )
                        )
                ) {
                    AsyncImage(
                        model = imageRequest,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                                )
                            )
                    )
                    if (libraryPrefs.showResolution && item.resolutionLabel != null) {
                        ResolutionPill(
                            label = item.resolutionLabel!!,
                            accent = glowPrimary,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.42f))
                            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play ${item.title}",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    DurationBadge(
                        text = item.formattedDuration,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                    )
                    if (item.progressFraction > 0.02f) {
                        LinearProgressIndicator(
                            progress = { item.progressFraction },
                            color = glowPrimary,
                            trackColor = Color.White.copy(alpha = 0.28f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(3.5.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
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
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = buildMetaSubtitle(item, libraryPrefs),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("fav_video_${item.id}")
                    ) {
                        Icon(
                            imageVector = if (item.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (item.isFavorite) "Remove favorite" else "Add favorite",
                            tint = if (item.isFavorite) glowPrimary else tokens.textSecondary
                        )
                    }
                    CardOverflowMenu(
                        expanded = menuExpanded,
                        onOpen = { menuExpanded = true },
                        onDismiss = { menuExpanded = false },
                        isFavorite = item.isFavorite,
                        onToggleFavorite = onToggleFavorite,
                        onPlayNext = onPlayNext,
                        onAddToQueue = onAddToQueue,
                        onAddToPlaylist = onAddToPlaylist,
                        onShare = onShare,
                        onShowInfo = onShowInfo,
                        onHide = onHide
                    )
                }
            }
        }
    }
}

@Composable
private fun DurationBadge(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black.copy(alpha = 0.72f))
            .border(0.75.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White
        )
    }
}

@Composable
private fun ResolutionPill(label: String, accent: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black.copy(alpha = 0.58f))
            .border(0.75.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

@Composable
private fun CardOverflowMenu(
    expanded: Boolean,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShare: () -> Unit,
    onShowInfo: () -> Unit,
    onHide: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    Box {
        IconButton(onClick = onOpen) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = "More options",
                tint = tokens.textSecondary
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
            DropdownMenuItem(
                text = { Text("Play Next") },
                onClick = { onDismiss(); onPlayNext() }
            )
            DropdownMenuItem(
                text = { Text("Add to Queue") },
                onClick = { onDismiss(); onAddToQueue() }
            )
            DropdownMenuItem(
                text = { Text("Add to Playlist") },
                onClick = { onDismiss(); onAddToPlaylist() }
            )
            DropdownMenuItem(
                text = { Text(if (isFavorite) "Remove from Favorites" else "Add to Favorites") },
                onClick = { onDismiss(); onToggleFavorite() }
            )
            DropdownMenuItem(
                text = { Text("Share") },
                onClick = { onDismiss(); onShare() }
            )
            DropdownMenuItem(
                text = { Text("File Info") },
                onClick = { onDismiss(); onShowInfo() }
            )
            DropdownMenuItem(
                text = { Text("Hide from Library") },
                onClick = { onDismiss(); onHide() }
            )
        }
    }
}

private fun buildMetaSubtitle(item: MediaItemModel, prefs: LibraryPreferences): String {
    val parts = mutableListOf(item.folderName)
    if (prefs.showFileSize && item.sizeBytes > 0L) {
        parts.add(item.formattedSize)
    }
    if (prefs.showDateInfo && item.dateAddedSec > 0L) {
        val dateStr = SimpleDateFormat("MMM d", Locale.getDefault())
            .format(Date(item.dateAddedSec * 1000L))
        parts.add(dateStr)
    }
    return parts.joinToString(" • ")
}
