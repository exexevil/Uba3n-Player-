package com.example.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class VideoPlayerActionId(val displayName: String, val description: String) {
    EXIT_PLAYER("Back / Exit", "Return to media library"),
    PREVIOUS("Previous", "Jump to previous queued video"),
    SEEK_BACKWARD("Seek Back", "Jump backward by configured interval"),
    PLAY_PAUSE("Play / Pause", "Toggle active video playback"),
    SEEK_FORWARD("Seek Forward", "Jump forward by configured interval"),
    NEXT("Next", "Jump to next queued video"),
    SPEED("Playback Speed", "Open playback rate selector (0.25x–3.0x)"),
    ASPECT_RATIO("Aspect Ratio", "Cycle video framing mode"),
    ROTATE_ORIENTATION("Rotate", "Switch between portrait and landscape"),
    FULLSCREEN("Fullscreen", "Toggle immersive fullscreen"),
    LOCK("Lock Controls", "Prevent accidental touches while watching"),
    PIP("Picture-in-Picture", "Minimize into native system PiP"),
    AUDIO_TRACK("Audio Track", "Choose embedded audio language stream"),
    SUBTITLES("Subtitles", "Open subtitle track & style sheet"),
    QUEUE("Up Next Queue", "View and reorder upcoming queue"),
    AUDIO_MODE("Audio Mode", "Switch to background vinyl audio player"),
    REPEAT_MODE("Repeat Mode", "Cycle Off / Repeat All / Repeat One"),
    SHUFFLE("Shuffle", "Toggle smart queue shuffle")
}

@Serializable
enum class PlayerControlZone(val displayName: String) {
    TOP_LEFT("Top Left"),
    TOP_RIGHT("Top Right"),
    CENTER("Main Center"),
    SECONDARY("Secondary Row"),
    BOTTOM_LEFT("Bottom Left"),
    BOTTOM_RIGHT("Bottom Right"),
    LEFT_SIDE("Left Side"),
    RIGHT_SIDE("Right Side")
}

@Serializable
data class PlayerControlActionItem(
    val id: VideoPlayerActionId,
    val zone: PlayerControlZone,
    val visible: Boolean = true,
    val enabled: Boolean = true,
    val order: Int = 0,
    val showInPortrait: Boolean = true,
    val showInFullscreen: Boolean = true
)

@Serializable
enum class PlayerButtonShape(val displayName: String) {
    CIRCLE("Circle"),
    ROUNDED_SQUARE("Rounded"),
    PILL("Pill"),
    MINIMAL_ICON("Icon Only")
}

@Serializable
data class PlayerButtonStyleConfig(
    val buttonSizeDp: Float = 38f,
    val centerPlaySizeDp: Float = 58f,
    val iconSizeDp: Float = 20f,
    val buttonSpacingDp: Float = 8f,
    val rowSpacingDp: Float = 8f,
    val shape: PlayerButtonShape = PlayerButtonShape.CIRCLE,
    val cornerRadiusDp: Float = 14f,
    val backgroundColorArgb: Long = 0xFF141420,
    val backgroundOpacity: Float = 0.42f,
    val borderColorArgb: Long = 0xFFFFFFFF,
    val borderOpacity: Float = 0.22f,
    val borderWidthDp: Float = 1.0f,
    val iconColorArgb: Long = 0xFFFFFFFF,
    val activeTintColorArgb: Long = 0xFFDC2626,
    val useThemeAccentForActive: Boolean = true,
    val useGlow: Boolean = true,
    val glowIntensity: Float = 0.65f,
    val pressedScale: Float = 0.90f
)

@Serializable
enum class SeekBarTrackShape(val displayName: String) {
    CAPSULE("Capsule"),
    ROUNDED("Rounded"),
    FLAT("Flat")
}

@Serializable
enum class SeekBarTimePosition(val displayName: String) {
    INLINE("Inline"),
    ABOVE("Above"),
    BELOW("Below")
}

@Serializable
data class PlayerSeekBarStyleConfig(
    val visible: Boolean = true,
    val trackThicknessDp: Float = 4f,
    val thumbSizeDp: Float = 14f,
    val trackShape: SeekBarTrackShape = SeekBarTrackShape.CAPSULE,
    val useThemeAccent: Boolean = true,
    val activeTrackColorArgb: Long = 0xFFDC2626,
    val inactiveTrackColorArgb: Long = 0xFFFFFFFF,
    val inactiveTrackOpacity: Float = 0.28f,
    val bufferedTrackOpacity: Float = 0.36f,
    val thumbColorArgb: Long = 0xFFFFFFFF,
    val showTimeLabels: Boolean = true,
    val showCurrentTime: Boolean = true,
    val showTotalDuration: Boolean = true,
    val timePosition: SeekBarTimePosition = SeekBarTimePosition.INLINE,
    val glowEnabled: Boolean = true
)

@Serializable
data class PlayerAutoHideConfig(
    val enabled: Boolean = true,
    val delayMs: Long = 1300L,
    val fadeInMs: Int = 180,
    val fadeOutMs: Int = 220,
    val keepVisibleWhilePaused: Boolean = true
)

@Serializable
data class VideoPlayerCustomizationConfig(
    val actions: List<PlayerControlActionItem> = VideoPlayerActionRegistry.defaultItems(),
    val buttonStyle: PlayerButtonStyleConfig = PlayerButtonStyleConfig(),
    val seekBarStyle: PlayerSeekBarStyleConfig = PlayerSeekBarStyleConfig(),
    val autoHide: PlayerAutoHideConfig = PlayerAutoHideConfig(),
    val speedPresets: List<Float> = DEFAULT_SPEED_PRESETS,
    val showVideoTitleInTopBar: Boolean = true
) {
    fun normalized(): VideoPlayerCustomizationConfig {
        val byId = actions.distinctBy { it.id }.associateBy { it.id }
        val defaults = VideoPlayerActionRegistry.defaultItems()
        val merged = defaults.map { def -> byId[def.id] ?: def }
        val reindexed = merged
            .groupBy { it.zone }
            .flatMap { (_, list) ->
                list.sortedBy { it.order }.mapIndexed { idx, item -> item.copy(order = idx) }
            }
        return copy(
            actions = reindexed,
            speedPresets = resolvedSpeedPresets()
        )
    }

    fun actionsFor(zone: PlayerControlZone, isFullscreen: Boolean): List<PlayerControlActionItem> {
        return normalized().actions
            .asSequence()
            .filter { it.zone == zone && it.visible && it.enabled }
            .filter { if (isFullscreen) it.showInFullscreen else it.showInPortrait }
            .sortedBy { it.order }
            .toList()
    }

    fun allOrderedActions(): List<PlayerControlActionItem> {
        return normalized().actions.sortedWith(
            compareBy<PlayerControlActionItem> { it.zone.ordinal }.thenBy { it.order }
        )
    }

    fun withUpdatedItem(
        actionId: VideoPlayerActionId,
        transform: (PlayerControlActionItem) -> PlayerControlActionItem
    ): VideoPlayerCustomizationConfig {
        val norm = normalized()
        val updated = norm.actions.map { if (it.id == actionId) transform(it) else it }
        return norm.copy(actions = updated).normalized()
    }

    fun withMovedToZone(
        actionId: VideoPlayerActionId,
        targetZone: PlayerControlZone
    ): VideoPlayerCustomizationConfig {
        val norm = normalized()
        val nextOrder = (norm.actions.filter { it.zone == targetZone }.maxOfOrNull { it.order } ?: -1) + 1
        return norm.withUpdatedItem(actionId) {
            it.copy(
                zone = targetZone,
                order = nextOrder,
                showInPortrait = true,
                showInFullscreen = true
            )
        }
    }

    fun withReorderedInZone(
        zone: PlayerControlZone,
        actionId: VideoPlayerActionId,
        moveDelta: Int
    ): VideoPlayerCustomizationConfig {
        val norm = normalized()
        val zoneItems = norm.actions
            .filter { it.zone == zone }
            .sortedBy { it.order }
            .toMutableList()
        val idx = zoneItems.indexOfFirst { it.id == actionId }
        if (idx < 0) return norm
        val targetIdx = (idx + moveDelta).coerceIn(0, zoneItems.lastIndex)
        if (idx == targetIdx) return norm
        val moved = zoneItems.removeAt(idx)
        zoneItems.add(targetIdx, moved)
        val updatedZone = zoneItems.mapIndexed { i, item -> item.copy(order = i) }.associateBy { it.id }
        val merged = norm.actions.map { updatedZone[it.id] ?: it }
        return norm.copy(actions = merged)
    }

    fun resolvedSpeedPresets(): List<Float> {
        val valid = speedPresets
            .map { ((it * 100f).toInt() / 100f).coerceIn(0.25f, 3.0f) }
            .distinct()
            .sorted()
        return valid.ifEmpty { DEFAULT_SPEED_PRESETS }
    }

    companion object {
        val ALL_SPEED_CANDIDATES = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f)
        val DEFAULT_SPEED_PRESETS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    }
}

object VideoPlayerActionRegistry {
    val allActionIds: List<VideoPlayerActionId> = VideoPlayerActionId.entries

    fun defaultItems(): List<PlayerControlActionItem> = listOf(
        // Top Left
        PlayerControlActionItem(VideoPlayerActionId.EXIT_PLAYER, PlayerControlZone.TOP_LEFT, order = 0),
        // Top Right
        PlayerControlActionItem(VideoPlayerActionId.AUDIO_MODE, PlayerControlZone.TOP_RIGHT, order = 0),
        PlayerControlActionItem(VideoPlayerActionId.PIP, PlayerControlZone.TOP_RIGHT, order = 1),
        PlayerControlActionItem(VideoPlayerActionId.LOCK, PlayerControlZone.TOP_RIGHT, order = 2),
        // Center Transport
        PlayerControlActionItem(VideoPlayerActionId.PREVIOUS, PlayerControlZone.CENTER, order = 0),
        PlayerControlActionItem(VideoPlayerActionId.SEEK_BACKWARD, PlayerControlZone.CENTER, order = 1),
        PlayerControlActionItem(VideoPlayerActionId.PLAY_PAUSE, PlayerControlZone.CENTER, order = 2),
        PlayerControlActionItem(VideoPlayerActionId.SEEK_FORWARD, PlayerControlZone.CENTER, order = 3),
        PlayerControlActionItem(VideoPlayerActionId.NEXT, PlayerControlZone.CENTER, order = 4),
        // Bottom Left
        PlayerControlActionItem(
            VideoPlayerActionId.SUBTITLES,
            PlayerControlZone.BOTTOM_LEFT,
            order = 0,
            showInPortrait = false,
            showInFullscreen = true
        ),
        PlayerControlActionItem(
            VideoPlayerActionId.AUDIO_TRACK,
            PlayerControlZone.BOTTOM_LEFT,
            order = 1,
            showInPortrait = false,
            showInFullscreen = true
        ),
        PlayerControlActionItem(
            VideoPlayerActionId.QUEUE,
            PlayerControlZone.BOTTOM_LEFT,
            order = 2,
            showInPortrait = false,
            showInFullscreen = true
        ),
        PlayerControlActionItem(VideoPlayerActionId.SPEED, PlayerControlZone.BOTTOM_LEFT, order = 3),
        PlayerControlActionItem(VideoPlayerActionId.ASPECT_RATIO, PlayerControlZone.BOTTOM_LEFT, order = 4),
        // Bottom Right
        PlayerControlActionItem(VideoPlayerActionId.ROTATE_ORIENTATION, PlayerControlZone.BOTTOM_RIGHT, order = 0),
        PlayerControlActionItem(VideoPlayerActionId.FULLSCREEN, PlayerControlZone.BOTTOM_RIGHT, order = 1),
        // Optional Secondary actions (hidden from overlay by default; shown in portrait quick bar or user-enabled)
        PlayerControlActionItem(
            VideoPlayerActionId.REPEAT_MODE,
            PlayerControlZone.SECONDARY,
            visible = false,
            order = 0
        ),
        PlayerControlActionItem(
            VideoPlayerActionId.SHUFFLE,
            PlayerControlZone.SECONDARY,
            visible = false,
            order = 1
        )
    )
}

@Serializable
enum class StartupAnimationStyle(val displayName: String, val durationMs: Int) {
    CINEMATIC_ECLIPSE("Cinematic Eclipse", 1050),
    CRIMSON_PULSE("Crimson Pulse", 820),
    MINIMAL_FADE("Minimal Fade", 480)
}

@Serializable
data class StartupAnimationConfig(
    val enabled: Boolean = true,
    val style: StartupAnimationStyle = StartupAnimationStyle.CINEMATIC_ECLIPSE
)
