package com.example.ui.miniplayer

import android.content.ContentUris
import android.net.Uri
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.example.domain.model.AudioMiniPlayerPreset
import com.example.domain.model.AudioModePreferences
import com.example.domain.model.GestureAction
import com.example.domain.model.GestureId
import com.example.domain.model.GesturePreferencesConfig
import com.example.domain.model.GestureRuleConfig
import com.example.domain.model.MediaItemModel
import com.example.domain.model.MediaType
import com.example.domain.model.MiniPlayerPosition
import com.example.gestures.effectiveSwipeDistancePx
import com.example.ui.theme.LocalGlassTokens
import kotlinx.coroutines.delay
import kotlin.math.abs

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
    modifier: Modifier = Modifier,
    gesturesConfig: GesturePreferencesConfig = GesturePreferencesConfig(),
    onSeekByMs: ((Long) -> Unit)? = null,
    onToggleMute: (() -> Unit)? = null,
    onOpenQuickSettings: (() -> Unit)? = null
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val extracted = rememberMediaAmbientPalette(item, ambientEngine, tokens.config)
    val (dynamicPrimary, dynamicSecondary) = rememberResolvedAmbientColors(extracted, ambientConfig, tokens.config)

    val customAccent = Color(prefs.miniPlayerCustomAccentArgb)
    val glowPrimary = if (prefs.miniPlayerUseDynamicColors) dynamicPrimary else customAccent
    val glowSecondary = if (prefs.miniPlayerUseDynamicColors) dynamicSecondary else tokens.secondaryAccent

    val progress by animateFloatAsState(
        targetValue = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
        label = "audioMiniProgress"
    )

    var controlsVisible by remember { mutableStateOf(true) }
    var interactionNonce by remember { mutableIntStateOf(0) }

    fun registerInteraction(reveal: Boolean = true) {
        if (reveal) controlsVisible = true
        interactionNonce++
    }

    val autoHideDelayMs = prefs.miniPlayerAutoHideDelayMs.coerceIn(500L, 10_000L)
    LaunchedEffect(prefs.miniPlayerAutoHideControls, autoHideDelayMs, interactionNonce, controlsVisible) {
        if (prefs.miniPlayerAutoHideControls && controlsVisible) {
            delay(autoHideDelayMs)
            controlsVisible = false
        } else if (!prefs.miniPlayerAutoHideControls) {
            controlsVisible = true
        }
    }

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

    val baseCorner = when (prefs.miniPlayerPreset) {
        AudioMiniPlayerPreset.ROUNDED_PILL -> prefs.miniPlayerCornerRadiusDp.coerceAtLeast(32f)
        AudioMiniPlayerPreset.MINIMAL_BAR -> prefs.miniPlayerCornerRadiusDp.coerceAtMost(18f)
        else -> prefs.miniPlayerCornerRadiusDp
    }.coerceIn(10f, 38f).dp
    val shape = RoundedCornerShape(baseCorner)
    val baseHeight = if (prefs.miniPlayerCompactLayout) {
        prefs.miniPlayerHeightDp.coerceIn(56f, 76f)
    } else {
        prefs.miniPlayerHeightDp.coerceIn(60f, 98f)
    }.dp
    val ambientOn = ambientConfig.enabled && (
        prefs.miniPlayerAccentBorder ||
            prefs.miniPlayerPreset == AudioMiniPlayerPreset.ARTWORK_AMBIENT ||
            prefs.miniPlayerPreset == AudioMiniPlayerPreset.PREMIUM_GLASS
        )
    val glowMult = prefs.miniPlayerGlowIntensity.coerceIn(0f, 1.4f)

    val containerAlignment = when (prefs.miniPlayerPosition) {
        MiniPlayerPosition.COMPACT_LEFT -> Alignment.CenterStart
        MiniPlayerPosition.COMPACT_RIGHT -> Alignment.CenterEnd
        else -> Alignment.Center
    }
    val horizontalPad = if (prefs.miniPlayerPosition == MiniPlayerPosition.COMPACT_WIDE) 0.dp else 12.dp
    val widthFrac = if (prefs.miniPlayerPosition == MiniPlayerPosition.COMPACT_WIDE) {
        1.0f
    } else {
        prefs.miniPlayerWidthFraction.coerceIn(0.65f, 1.0f)
    }
    val maxWidth = when (prefs.miniPlayerPosition) {
        MiniPlayerPosition.COMPACT_LEFT, MiniPlayerPosition.COMPACT_RIGHT -> 336.dp
        else -> 580.dp
    }

    val baseFill = if (tokens.isLight) {
        Color.White.copy(alpha = (0.78f + prefs.miniPlayerTransparency * 0.30f).coerceIn(0.62f, 0.95f))
    } else {
        val tone = when (prefs.miniPlayerPreset) {
            AudioMiniPlayerPreset.DARK_GLASS, AudioMiniPlayerPreset.MINIMAL_BAR -> Color(0xFF0B0B11)
            AudioMiniPlayerPreset.ARTWORK_AMBIENT -> Color(0xFF14111D)
            else -> Color(0xFF101018)
        }
        tone.copy(alpha = (1f - prefs.miniPlayerTransparency * 1.15f).coerceIn(0.46f, 0.94f))
    }

    val latestGestures by rememberUpdatedState(gesturesConfig)
    val latestPrefs by rememberUpdatedState(prefs)

    fun performAudioAction(action: GestureAction, rule: GestureRuleConfig) {
        if (action == GestureAction.NONE) return
        if (rule.hapticFeedback) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        when (action) {
            GestureAction.EXPAND_MAIN_PLAYER, GestureAction.EXPAND_FULLSCREEN, GestureAction.TOGGLE_AUDIO_MODE -> {
                if (latestPrefs.miniPlayerTapToExpand) onExpand() else registerInteraction(reveal = true)
            }
            GestureAction.PLAY_PAUSE -> {
                registerInteraction()
                onTogglePlayPause()
            }
            GestureAction.NEXT_TRACK -> {
                registerInteraction()
                onNext()
            }
            GestureAction.PREVIOUS_TRACK -> {
                registerInteraction()
                onPrevious()
            }
            GestureAction.CLOSE_MINI_PLAYER, GestureAction.MINIMIZE_TO_MINI_PLAYER -> onClose()
            GestureAction.SEEK_FORWARD -> {
                registerInteraction()
                onSeekByMs?.invoke((rule.seekDurationSec * 1000L).coerceAtLeast(1000L))
            }
            GestureAction.SEEK_BACKWARD -> {
                registerInteraction()
                onSeekByMs?.invoke(-(rule.seekDurationSec * 1000L).coerceAtLeast(1000L))
            }
            GestureAction.TOGGLE_MUTE -> {
                registerInteraction()
                onToggleMute?.invoke()
            }
            GestureAction.TOGGLE_CONTROLS -> {
                controlsVisible = !controlsVisible
                if (controlsVisible) interactionNonce++
            }
            GestureAction.OPEN_QUICK_SETTINGS -> {
                registerInteraction()
                onOpenQuickSettings?.invoke()
            }
            else -> Unit
        }
    }

    val fadeAnimMs = prefs.miniPlayerFadeAnimationDurationMs.coerceIn(80, 600)
    val itemGap = prefs.miniPlayerItemSpacingDp.coerceIn(2f, 18f).dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPad),
        contentAlignment = containerAlignment
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth(widthFrac)
                .height(baseHeight)
                .testTag("audio_mini_player")
                .ambientCardGlow(
                    primaryColor = glowPrimary,
                    secondaryColor = glowSecondary,
                    enabled = ambientOn,
                    intensity = (ambientConfig.intensity * glowMult).coerceIn(0f, 1.4f),
                    cornerRadius = baseCorner
                )
                .shadow(14.dp, shape, clip = false)
                .clip(shape)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            if (latestPrefs.miniPlayerAutoHideControls && !controlsVisible) {
                                registerInteraction(reveal = true)
                            } else {
                                val rule = latestGestures.ruleFor(GestureId.MINI_AUDIO_SINGLE_TAP)
                                if (latestGestures.masterEnabled && rule.enabled) {
                                    performAudioAction(rule.action, rule)
                                } else if (latestPrefs.miniPlayerTapToExpand) {
                                    onExpand()
                                } else {
                                    onTogglePlayPause()
                                }
                            }
                        },
                        onDoubleTap = {
                            val rule = latestGestures.ruleFor(GestureId.MINI_AUDIO_DOUBLE_TAP)
                            if (latestGestures.masterEnabled && rule.enabled) {
                                performAudioAction(rule.action, rule)
                            } else {
                                onTogglePlayPause()
                            }
                        },
                        onLongPress = {
                            val rule = latestGestures.ruleFor(GestureId.MINI_AUDIO_LONG_PRESS)
                            if (latestGestures.masterEnabled && rule.enabled) {
                                performAudioAction(rule.action, rule)
                            } else {
                                registerInteraction(reveal = true)
                                onOpenQuickSettings?.invoke()
                            }
                        }
                    )
                }
                .pointerInput(Unit) {
                    var totalDx = 0f
                    var totalDy = 0f
                    detectDragGestures(
                        onDragStart = {
                            totalDx = 0f
                            totalDy = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            totalDx += dragAmount.x
                            totalDy += dragAmount.y
                        },
                        onDragEnd = {
                            val gestures = latestGestures
                            if (!gestures.masterEnabled) return@detectDragGestures
                            if (abs(totalDx) > abs(totalDy)) {
                                val rule = gestures.ruleFor(
                                    if (totalDx < 0) GestureId.MINI_AUDIO_SWIPE_LEFT else GestureId.MINI_AUDIO_SWIPE_RIGHT
                                )
                                if (rule.enabled && abs(totalDx) >= rule.effectiveSwipeDistancePx(density.density)) {
                                    performAudioAction(rule.action, rule)
                                }
                            } else {
                                val rule = gestures.ruleFor(
                                    if (totalDy < 0) GestureId.MINI_AUDIO_SWIPE_UP else GestureId.MINI_AUDIO_SWIPE_DOWN
                                )
                                if (rule.enabled && abs(totalDy) >= rule.effectiveSwipeDistancePx(density.density)) {
                                    performAudioAction(rule.action, rule)
                                }
                            }
                        }
                    )
                }
        ) {
            val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && prefs.miniPlayerBlurDp > 4f) {
                Modifier.blur((prefs.miniPlayerBlurDp * 0.32f).coerceIn(0f, 16f).dp)
            } else Modifier

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(blurMod)
                    .background(baseFill)
                    .then(
                        if (prefs.miniPlayerUseGradient) {
                            Modifier.background(
                                Brush.horizontalGradient(
                                    listOf(
                                        glowPrimary.copy(alpha = (if (ambientOn) 0.26f else 0.12f) * glowMult.coerceIn(0.4f, 1.2f)),
                                        Color.Transparent,
                                        glowSecondary.copy(alpha = (if (ambientOn) 0.22f else 0.10f) * glowMult.coerceIn(0.4f, 1.2f))
                                    )
                                )
                            )
                        } else Modifier
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (prefs.miniPlayerAccentBorder || prefs.miniPlayerBorderThicknessDp > 0.2f) {
                            Modifier.border(
                                width = prefs.miniPlayerBorderThicknessDp.coerceIn(0.5f, 3f).dp,
                                brush = Brush.horizontalGradient(
                                    listOf(
                                        (if (ambientOn) glowPrimary else Color(prefs.miniPlayerBorderColorArgb)).copy(alpha = 0.65f),
                                        (if (ambientOn) glowSecondary else Color(prefs.miniPlayerBorderColorArgb)).copy(alpha = 0.45f)
                                    )
                                ),
                                shape = shape
                            )
                        } else Modifier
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
                        val artSize = prefs.miniPlayerArtworkSizeDp.coerceIn(32f, (baseHeight.value - 10f).coerceAtLeast(36f)).dp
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
                                        .background(Color(0xFF0A0A10))
                                        .border(1.dp, glowPrimary.copy(alpha = 0.8f), CircleShape)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(itemGap))
                    }

                    if (prefs.miniPlayerShowTitle || prefs.miniPlayerShowArtist) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (prefs.miniPlayerShowTitle) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (prefs.miniPlayerShowArtist) {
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
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    AnimatedVisibility(
                        visible = controlsVisible || !prefs.miniPlayerAutoHideControls,
                        enter = fadeIn(tween(fadeAnimMs)),
                        exit = fadeOut(tween(fadeAnimMs))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy((itemGap.value * 0.35f).coerceIn(1f, 6f).dp)
                        ) {
                            if (prefs.miniPlayerShowNextPrev) {
                                AudioMiniButton(
                                    icon = Icons.Rounded.SkipPrevious,
                                    contentDescription = "Previous track",
                                    tint = tokens.textPrimary,
                                    size = 34.dp,
                                    onClick = {
                                        registerInteraction()
                                        onPrevious()
                                    },
                                    testTag = "audio_mini_prev"
                                )
                            }
                            if (prefs.miniPlayerShowPlayPause) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(listOf(glowPrimary, glowSecondary))
                                        )
                                        .clickable {
                                            registerInteraction()
                                            onTogglePlayPause()
                                        }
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
                            }
                            if (prefs.miniPlayerShowNextPrev) {
                                AudioMiniButton(
                                    icon = Icons.Rounded.SkipNext,
                                    contentDescription = "Next track",
                                    tint = tokens.textPrimary,
                                    size = 34.dp,
                                    onClick = {
                                        registerInteraction()
                                        onNext()
                                    },
                                    testTag = "audio_mini_next"
                                )
                            }
                            if (!prefs.miniPlayerCompactLayout && prefs.miniPlayerShowExpand) {
                                AudioMiniButton(
                                    icon = Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = "Open Audio Mode",
                                    tint = tokens.textPrimary,
                                    size = 34.dp,
                                    onClick = onExpand,
                                    testTag = "audio_mini_expand"
                                )
                            }
                            if (prefs.miniPlayerShowClose) {
                                AudioMiniButton(
                                    icon = Icons.Rounded.Close,
                                    contentDescription = "Dismiss audio mini-player",
                                    tint = tokens.textSecondary,
                                    size = 34.dp,
                                    onClick = onClose,
                                    testTag = "audio_mini_close"
                                )
                            }
                        }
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
