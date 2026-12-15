package com.example.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class GestureCategory(val displayName: String) {
    VIDEO_PLAYER("Video Player"),
    VIDEO_MINI_PLAYER("Video Mini-Player"),
    AUDIO_MINI_PLAYER("Audio Mini-Player"),
    LIBRARY("Library & Cards"),
    NAVIGATION("Navigation & Action Bar")
}

@Serializable
enum class GestureZone(val displayName: String) {
    FULL_AREA("Full Area"),
    LEFT_SIDE("Left Side"),
    CENTER("Center"),
    RIGHT_SIDE("Right Side"),
    EDGES("Edges")
}

@Serializable
enum class GestureAction(val displayName: String) {
    NONE("Disabled / None"),
    TOGGLE_CONTROLS("Toggle Controls"),
    PLAY_PAUSE("Play / Pause"),
    SEEK_FORWARD("Seek Forward"),
    SEEK_BACKWARD("Seek Backward"),
    SCRUB_SEEK("Horizontal Seek Scrub"),
    NEXT_TRACK("Next Item"),
    PREVIOUS_TRACK("Previous Item"),
    ENTER_FULLSCREEN("Enter Fullscreen"),
    EXIT_FULLSCREEN("Exit Fullscreen"),
    TOGGLE_FULLSCREEN("Toggle Fullscreen"),
    MINIMIZE_TO_MINI_PLAYER("Minimize to Mini-Player"),
    TOGGLE_ORIENTATION("Toggle Portrait / Landscape"),
    TOGGLE_LOCK("Lock / Unlock Controls"),
    TOGGLE_MUTE("Toggle Mute"),
    CYCLE_ASPECT_RATIO("Cycle Aspect Ratio"),
    ADJUST_BRIGHTNESS("Adjust Brightness"),
    ADJUST_VOLUME("Adjust Volume"),
    TEMP_SPEED_BOOST("Temporary Speed Boost"),
    ZOOM_VIDEO("Pinch Zoom Video"),
    EXPAND_MAIN_PLAYER("Expand Player"),
    EXPAND_FULLSCREEN("Expand Fullscreen"),
    CLOSE_MINI_PLAYER("Close Mini-Player"),
    OPEN_QUICK_SETTINGS("Mini-Player Quick Settings"),
    FLOAT_OVER_APPS("Float Over Other Apps"),
    TOGGLE_AUDIO_MODE("Switch to Audio Mode"),
    DRAG_MOVE("Drag Position"),
    RESIZE_CORNER("Drag / Pinch Resize"),
    TOGGLE_FAVORITE("Toggle Favorite"),
    PLAY_NEXT("Play Next"),
    ADD_TO_QUEUE("Add to Queue"),
    OPEN_PLAYLIST_PICKER("Add to Playlist"),
    OPEN_CARD_MENU("Open Options Menu"),
    PLAY_VIDEO_ITEM("Play Video"),
    OPEN_INFO("File Info"),
    HIDE_ITEM("Hide from Library"),
    SWITCH_NEXT_TAB("Swipe Tabs"),
    CUSTOMIZE_ACTION_BAR("Customize Action Bar")
}

@Serializable
data class GestureRuleConfig(
    val enabled: Boolean = true,
    val action: GestureAction = GestureAction.NONE,
    val sensitivity: Float = 1.0f,
    val thresholdDp: Float = 20f,
    val swipeDistanceDp: Float = 48f,
    val seekDurationSec: Int = 10,
    val longPressDelayMs: Long = 420L,
    val longPressSpeedMultiplier: Float = 2.0f,
    val activationZone: GestureZone = GestureZone.FULL_AREA,
    val showVisualFeedback: Boolean = true,
    val hapticFeedback: Boolean = true
) {
    val seekSeconds: Int
        get() = seekDurationSec

    val visualFeedback: Boolean
        get() = showVisualFeedback
}

@Serializable
enum class GestureId(
    val category: GestureCategory,
    val title: String,
    val description: String,
    val allowedActions: List<GestureAction>
) {
    VIDEO_SINGLE_TAP(
        category = GestureCategory.VIDEO_PLAYER,
        title = "Single Tap",
        description = "Tap once anywhere on the video surface",
        allowedActions = listOf(
            GestureAction.TOGGLE_CONTROLS,
            GestureAction.PLAY_PAUSE,
            GestureAction.NONE
        )
    ),
    VIDEO_DOUBLE_TAP_LEFT(
        category = GestureCategory.VIDEO_PLAYER,
        title = "Double Tap (Left)",
        description = "Double-tap the left third of the video viewport",
        allowedActions = listOf(
            GestureAction.SEEK_BACKWARD,
            GestureAction.PREVIOUS_TRACK,
            GestureAction.PLAY_PAUSE,
            GestureAction.NONE
        )
    ),
    VIDEO_DOUBLE_TAP_CENTER(
        category = GestureCategory.VIDEO_PLAYER,
        title = "Double Tap (Center)",
        description = "Double-tap the center zone of the video viewport",
        allowedActions = listOf(
            GestureAction.PLAY_PAUSE,
            GestureAction.TOGGLE_FULLSCREEN,
            GestureAction.TOGGLE_CONTROLS,
            GestureAction.TOGGLE_ORIENTATION,
            GestureAction.NONE
        )
    ),
    VIDEO_DOUBLE_TAP_RIGHT(
        category = GestureCategory.VIDEO_PLAYER,
        title = "Double Tap (Right)",
        description = "Double-tap the right third of the video viewport",
        allowedActions = listOf(
            GestureAction.SEEK_FORWARD,
            GestureAction.NEXT_TRACK,
            GestureAction.PLAY_PAUSE,
            GestureAction.NONE
        )
    ),
    VIDEO_LONG_PRESS(
        category = GestureCategory.VIDEO_PLAYER,
        title = "Long Press Speed Boost",
        description = "Hold on video to temporarily boost playback speed",
        allowedActions = listOf(
            GestureAction.TEMP_SPEED_BOOST,
            GestureAction.TOGGLE_LOCK,
            GestureAction.NONE
        )
    ),
    VIDEO_TWO_FINGER_TAP(
        category = GestureCategory.VIDEO_PLAYER,
        title = "Two-Finger Tap",
        description = "Tap simultaneously with two fingers during playback",
        allowedActions = listOf(
            GestureAction.PLAY_PAUSE,
            GestureAction.TOGGLE_LOCK,
            GestureAction.TOGGLE_MUTE,
            GestureAction.CYCLE_ASPECT_RATIO,
            GestureAction.NONE
        )
    ),
    VIDEO_PINCH_ZOOM(
        category = GestureCategory.VIDEO_PLAYER,
        title = "Pinch Zoom",
        description = "Pinch in or out to scale the video frame",
        allowedActions = listOf(
            GestureAction.ZOOM_VIDEO,
            GestureAction.NONE
        )
    ),
    VIDEO_HORIZONTAL_SWIPE(
        category = GestureCategory.VIDEO_PLAYER,
        title = "Horizontal Scrub Seek",
        description = "Drag left or right across the video to scrub playback position",
        allowedActions = listOf(
            GestureAction.SCRUB_SEEK,
            GestureAction.SEEK_FORWARD,
            GestureAction.SEEK_BACKWARD,
            GestureAction.NONE
        )
    ),
    VIDEO_VERTICAL_LEFT_EDGE(
        category = GestureCategory.VIDEO_PLAYER,
        title = "Vertical Drag (Left Edge)",
        description = "Slide up or down on the left side of the video",
        allowedActions = listOf(
            GestureAction.ADJUST_BRIGHTNESS,
            GestureAction.ADJUST_VOLUME,
            GestureAction.NONE
        )
    ),
    VIDEO_VERTICAL_RIGHT_EDGE(
        category = GestureCategory.VIDEO_PLAYER,
        title = "Vertical Drag (Right Edge)",
        description = "Slide up or down on the right side of the video",
        allowedActions = listOf(
            GestureAction.ADJUST_VOLUME,
            GestureAction.ADJUST_BRIGHTNESS,
            GestureAction.NONE
        )
    ),
    VIDEO_SWIPE_UP(
        category = GestureCategory.VIDEO_PLAYER,
        title = "Center Swipe Up",
        description = "Swipe upward near the center of the video",
        allowedActions = listOf(
            GestureAction.ENTER_FULLSCREEN,
            GestureAction.TOGGLE_FULLSCREEN,
            GestureAction.TOGGLE_ORIENTATION,
            GestureAction.NONE
        )
    ),
    VIDEO_SWIPE_DOWN(
        category = GestureCategory.VIDEO_PLAYER,
        title = "Center Swipe Down",
        description = "Swipe downward near the center of the video",
        allowedActions = listOf(
            GestureAction.MINIMIZE_TO_MINI_PLAYER,
            GestureAction.EXIT_FULLSCREEN,
            GestureAction.TOGGLE_ORIENTATION,
            GestureAction.NONE
        )
    ),

    // Video Mini-Player
    MINI_VIDEO_SINGLE_TAP(
        category = GestureCategory.VIDEO_MINI_PLAYER,
        title = "Mini-Video Single Tap",
        description = "Tap the floating video mini-player when controls are visible",
        allowedActions = listOf(
            GestureAction.TOGGLE_CONTROLS,
            GestureAction.PLAY_PAUSE,
            GestureAction.EXPAND_MAIN_PLAYER,
            GestureAction.NONE
        )
    ),
    MINI_VIDEO_DOUBLE_TAP(
        category = GestureCategory.VIDEO_MINI_PLAYER,
        title = "Mini-Video Double Tap",
        description = "Double-tap the floating video mini-player",
        allowedActions = listOf(
            GestureAction.EXPAND_MAIN_PLAYER,
            GestureAction.PLAY_PAUSE,
            GestureAction.TOGGLE_MUTE,
            GestureAction.NONE
        )
    ),
    MINI_VIDEO_LONG_PRESS(
        category = GestureCategory.VIDEO_MINI_PLAYER,
        title = "Mini-Video Long Press",
        description = "Hold on the floating video mini-player",
        allowedActions = listOf(
            GestureAction.OPEN_QUICK_SETTINGS,
            GestureAction.FLOAT_OVER_APPS,
            GestureAction.EXPAND_MAIN_PLAYER,
            GestureAction.NONE
        )
    ),
    MINI_VIDEO_DRAG_MOVE(
        category = GestureCategory.VIDEO_MINI_PLAYER,
        title = "Mini-Video Drag Move",
        description = "Drag the floating video mini-player anywhere inside safe bounds",
        allowedActions = listOf(
            GestureAction.DRAG_MOVE,
            GestureAction.NONE
        )
    ),
    MINI_VIDEO_DRAG_RESIZE(
        category = GestureCategory.VIDEO_MINI_PLAYER,
        title = "Mini-Video Corner Resize",
        description = "Drag corner handles to freely resize the floating video window",
        allowedActions = listOf(
            GestureAction.RESIZE_CORNER,
            GestureAction.NONE
        )
    ),
    MINI_VIDEO_PINCH_RESIZE(
        category = GestureCategory.VIDEO_MINI_PLAYER,
        title = "Mini-Video Pinch Resize",
        description = "Pinch with two fingers directly on the floating video mini-player",
        allowedActions = listOf(
            GestureAction.RESIZE_CORNER,
            GestureAction.NONE
        )
    ),
    MINI_VIDEO_SWIPE_LEFT(
        category = GestureCategory.VIDEO_MINI_PLAYER,
        title = "Mini-Video Swipe Left",
        description = "Swipe left on mini-player when free drag is disabled",
        allowedActions = listOf(
            GestureAction.NEXT_TRACK,
            GestureAction.SEEK_BACKWARD,
            GestureAction.CLOSE_MINI_PLAYER,
            GestureAction.NONE
        )
    ),
    MINI_VIDEO_SWIPE_RIGHT(
        category = GestureCategory.VIDEO_MINI_PLAYER,
        title = "Mini-Video Swipe Right",
        description = "Swipe right on mini-player when free drag is disabled",
        allowedActions = listOf(
            GestureAction.PREVIOUS_TRACK,
            GestureAction.SEEK_FORWARD,
            GestureAction.CLOSE_MINI_PLAYER,
            GestureAction.NONE
        )
    ),
    MINI_VIDEO_SWIPE_UP(
        category = GestureCategory.VIDEO_MINI_PLAYER,
        title = "Mini-Video Swipe Up",
        description = "Swipe up on mini-player when free drag is disabled",
        allowedActions = listOf(
            GestureAction.EXPAND_MAIN_PLAYER,
            GestureAction.EXPAND_FULLSCREEN,
            GestureAction.NONE
        )
    ),
    MINI_VIDEO_SWIPE_DOWN(
        category = GestureCategory.VIDEO_MINI_PLAYER,
        title = "Mini-Video Swipe Down",
        description = "Swipe down on mini-player when free drag is disabled",
        allowedActions = listOf(
            GestureAction.CLOSE_MINI_PLAYER,
            GestureAction.TOGGLE_MUTE,
            GestureAction.NONE
        )
    ),

    // Audio Mini-Player
    MINI_AUDIO_SINGLE_TAP(
        category = GestureCategory.AUDIO_MINI_PLAYER,
        title = "Audio Mini Single Tap",
        description = "Tap the docked audio mini-player bar",
        allowedActions = listOf(
            GestureAction.EXPAND_MAIN_PLAYER,
            GestureAction.PLAY_PAUSE,
            GestureAction.TOGGLE_CONTROLS,
            GestureAction.NONE
        )
    ),
    MINI_AUDIO_DOUBLE_TAP(
        category = GestureCategory.AUDIO_MINI_PLAYER,
        title = "Audio Mini Double Tap",
        description = "Double-tap the docked audio mini-player bar",
        allowedActions = listOf(
            GestureAction.PLAY_PAUSE,
            GestureAction.NEXT_TRACK,
            GestureAction.EXPAND_MAIN_PLAYER,
            GestureAction.NONE
        )
    ),
    MINI_AUDIO_LONG_PRESS(
        category = GestureCategory.AUDIO_MINI_PLAYER,
        title = "Audio Mini Long Press",
        description = "Hold on the audio mini-player bar",
        allowedActions = listOf(
            GestureAction.OPEN_QUICK_SETTINGS,
            GestureAction.TOGGLE_AUDIO_MODE,
            GestureAction.NONE
        )
    ),
    MINI_AUDIO_SWIPE_LEFT(
        category = GestureCategory.AUDIO_MINI_PLAYER,
        title = "Audio Mini Swipe Left",
        description = "Swipe left across the audio mini-player",
        allowedActions = listOf(
            GestureAction.NEXT_TRACK,
            GestureAction.SEEK_FORWARD,
            GestureAction.NONE
        )
    ),
    MINI_AUDIO_SWIPE_RIGHT(
        category = GestureCategory.AUDIO_MINI_PLAYER,
        title = "Audio Mini Swipe Right",
        description = "Swipe right across the audio mini-player",
        allowedActions = listOf(
            GestureAction.PREVIOUS_TRACK,
            GestureAction.SEEK_BACKWARD,
            GestureAction.NONE
        )
    ),
    MINI_AUDIO_SWIPE_UP(
        category = GestureCategory.AUDIO_MINI_PLAYER,
        title = "Audio Mini Swipe Up",
        description = "Swipe up on the audio mini-player",
        allowedActions = listOf(
            GestureAction.EXPAND_MAIN_PLAYER,
            GestureAction.NONE
        )
    ),
    MINI_AUDIO_SWIPE_DOWN(
        category = GestureCategory.AUDIO_MINI_PLAYER,
        title = "Audio Mini Swipe Down",
        description = "Swipe down on the audio mini-player",
        allowedActions = listOf(
            GestureAction.CLOSE_MINI_PLAYER,
            GestureAction.NONE
        )
    ),

    // Library & Cards
    LIBRARY_CARD_DOUBLE_TAP(
        category = GestureCategory.LIBRARY,
        title = "Video Card Double Tap",
        description = "Double-tap a video card in Library or Videos tab",
        allowedActions = listOf(
            GestureAction.TOGGLE_FAVORITE,
            GestureAction.PLAY_NEXT,
            GestureAction.ADD_TO_QUEUE,
            GestureAction.PLAY_VIDEO_ITEM,
            GestureAction.NONE
        )
    ),
    LIBRARY_CARD_LONG_PRESS(
        category = GestureCategory.LIBRARY,
        title = "Video Card Long Press",
        description = "Press and hold on a video card",
        allowedActions = listOf(
            GestureAction.OPEN_CARD_MENU,
            GestureAction.OPEN_PLAYLIST_PICKER,
            GestureAction.OPEN_INFO,
            GestureAction.NONE
        )
    ),
    LIBRARY_CARD_SWIPE_LEFT(
        category = GestureCategory.LIBRARY,
        title = "Video Card Swipe Left",
        description = "Swipe a video card horizontally to the left",
        allowedActions = listOf(
            GestureAction.ADD_TO_QUEUE,
            GestureAction.PLAY_NEXT,
            GestureAction.HIDE_ITEM,
            GestureAction.NONE
        )
    ),
    LIBRARY_CARD_SWIPE_RIGHT(
        category = GestureCategory.LIBRARY,
        title = "Video Card Swipe Right",
        description = "Swipe a video card horizontally to the right",
        allowedActions = listOf(
            GestureAction.PLAY_NEXT,
            GestureAction.TOGGLE_FAVORITE,
            GestureAction.OPEN_PLAYLIST_PICKER,
            GestureAction.NONE
        )
    ),

    // Navigation & Action Bar
    NAV_BAR_SWIPE_TABS(
        category = GestureCategory.NAVIGATION,
        title = "Navigation Bar Swipe",
        description = "Swipe left or right across the bottom glass bar to switch tabs",
        allowedActions = listOf(
            GestureAction.SWITCH_NEXT_TAB,
            GestureAction.NONE
        )
    ),
    ACTION_BAR_LONG_PRESS_CUSTOMIZE(
        category = GestureCategory.NAVIGATION,
        title = "Action Bar Long Press",
        description = "Hold any action pill below the player to customize the action bar",
        allowedActions = listOf(
            GestureAction.CUSTOMIZE_ACTION_BAR,
            GestureAction.NONE
        )
    );

    fun defaultRule(): GestureRuleConfig = when (this) {
        VIDEO_SINGLE_TAP -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.TOGGLE_CONTROLS,
            activationZone = GestureZone.FULL_AREA
        )
        VIDEO_DOUBLE_TAP_LEFT -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.SEEK_BACKWARD,
            seekDurationSec = 10,
            activationZone = GestureZone.LEFT_SIDE
        )
        VIDEO_DOUBLE_TAP_CENTER -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.PLAY_PAUSE,
            activationZone = GestureZone.CENTER
        )
        VIDEO_DOUBLE_TAP_RIGHT -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.SEEK_FORWARD,
            seekDurationSec = 10,
            activationZone = GestureZone.RIGHT_SIDE
        )
        VIDEO_LONG_PRESS -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.TEMP_SPEED_BOOST,
            longPressDelayMs = 420L,
            longPressSpeedMultiplier = 2.0f,
            activationZone = GestureZone.FULL_AREA
        )
        VIDEO_TWO_FINGER_TAP -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.PLAY_PAUSE,
            activationZone = GestureZone.FULL_AREA
        )
        VIDEO_PINCH_ZOOM -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.ZOOM_VIDEO,
            sensitivity = 1.0f,
            activationZone = GestureZone.FULL_AREA
        )
        VIDEO_HORIZONTAL_SWIPE -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.SCRUB_SEEK,
            thresholdDp = 24f,
            swipeDistanceDp = 56f,
            seekDurationSec = 10,
            activationZone = GestureZone.FULL_AREA
        )
        VIDEO_VERTICAL_LEFT_EDGE -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.ADJUST_BRIGHTNESS,
            thresholdDp = 20f,
            activationZone = GestureZone.LEFT_SIDE
        )
        VIDEO_VERTICAL_RIGHT_EDGE -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.ADJUST_VOLUME,
            thresholdDp = 20f,
            activationZone = GestureZone.RIGHT_SIDE
        )
        VIDEO_SWIPE_UP -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.ENTER_FULLSCREEN,
            swipeDistanceDp = 52f,
            activationZone = GestureZone.CENTER
        )
        VIDEO_SWIPE_DOWN -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.MINIMIZE_TO_MINI_PLAYER,
            swipeDistanceDp = 56f,
            activationZone = GestureZone.CENTER
        )
        MINI_VIDEO_SINGLE_TAP -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.TOGGLE_CONTROLS
        )
        MINI_VIDEO_DOUBLE_TAP -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.EXPAND_MAIN_PLAYER
        )
        MINI_VIDEO_LONG_PRESS -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.OPEN_QUICK_SETTINGS
        )
        MINI_VIDEO_DRAG_MOVE -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.DRAG_MOVE
        )
        MINI_VIDEO_DRAG_RESIZE -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.RESIZE_CORNER
        )
        MINI_VIDEO_PINCH_RESIZE -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.RESIZE_CORNER
        )
        MINI_VIDEO_SWIPE_LEFT -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.NEXT_TRACK,
            swipeDistanceDp = 44f
        )
        MINI_VIDEO_SWIPE_RIGHT -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.PREVIOUS_TRACK,
            swipeDistanceDp = 44f
        )
        MINI_VIDEO_SWIPE_UP -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.EXPAND_MAIN_PLAYER,
            swipeDistanceDp = 44f
        )
        MINI_VIDEO_SWIPE_DOWN -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.CLOSE_MINI_PLAYER,
            swipeDistanceDp = 48f
        )
        MINI_AUDIO_SINGLE_TAP -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.EXPAND_MAIN_PLAYER
        )
        MINI_AUDIO_DOUBLE_TAP -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.PLAY_PAUSE
        )
        MINI_AUDIO_LONG_PRESS -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.OPEN_QUICK_SETTINGS
        )
        MINI_AUDIO_SWIPE_LEFT -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.NEXT_TRACK,
            swipeDistanceDp = 44f
        )
        MINI_AUDIO_SWIPE_RIGHT -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.PREVIOUS_TRACK,
            swipeDistanceDp = 44f
        )
        MINI_AUDIO_SWIPE_UP -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.EXPAND_MAIN_PLAYER,
            swipeDistanceDp = 42f
        )
        MINI_AUDIO_SWIPE_DOWN -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.CLOSE_MINI_PLAYER,
            swipeDistanceDp = 46f
        )
        LIBRARY_CARD_DOUBLE_TAP -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.TOGGLE_FAVORITE
        )
        LIBRARY_CARD_LONG_PRESS -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.OPEN_CARD_MENU
        )
        LIBRARY_CARD_SWIPE_LEFT -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.ADD_TO_QUEUE,
            swipeDistanceDp = 64f
        )
        LIBRARY_CARD_SWIPE_RIGHT -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.PLAY_NEXT,
            swipeDistanceDp = 64f
        )
        NAV_BAR_SWIPE_TABS -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.SWITCH_NEXT_TAB,
            swipeDistanceDp = 42f
        )
        ACTION_BAR_LONG_PRESS_CUSTOMIZE -> GestureRuleConfig(
            enabled = true,
            action = GestureAction.CUSTOMIZE_ACTION_BAR
        )
    }

    companion object {
        val VIDEO_LONG_PRESS_SPEED: GestureId
            get() = VIDEO_LONG_PRESS

        val VIDEO_HORIZONTAL_SCRUB: GestureId
            get() = VIDEO_HORIZONTAL_SWIPE
    }
}

@Serializable
data class GesturePreferencesConfig(
    val masterEnabled: Boolean = true,
    val rules: Map<GestureId, GestureRuleConfig> = GestureId.entries.associateWith { it.defaultRule() }
) {
    fun ruleFor(id: GestureId): GestureRuleConfig = rules[id] ?: id.defaultRule()

    fun resolve(id: GestureId): GestureRuleConfig = ruleFor(id)

    fun withUpdatedRule(id: GestureId, rule: GestureRuleConfig): GesturePreferencesConfig {
        return copy(rules = rules + (id to rule))
    }

    fun resetRule(id: GestureId): GesturePreferencesConfig {
        return copy(rules = rules + (id to id.defaultRule()))
    }
}

data class GestureConflict(
    val id: String,
    val title: String,
    val description: String,
    private val fix: (GesturePreferencesConfig) -> GesturePreferencesConfig
) {
    fun applyFix(config: GesturePreferencesConfig): GesturePreferencesConfig = fix(config)
}

object GestureConflictDetector {
    fun detect(config: GesturePreferencesConfig): List<GestureConflict> = detectConflicts(config)

    fun detectConflicts(config: GesturePreferencesConfig): List<GestureConflict> {
        if (!config.masterEnabled) return emptyList()
        val conflicts = mutableListOf<GestureConflict>()

        val singleTap = config.ruleFor(GestureId.VIDEO_SINGLE_TAP)
        val doubleTapCenter = config.ruleFor(GestureId.VIDEO_DOUBLE_TAP_CENTER)
        if (singleTap.enabled && doubleTapCenter.enabled &&
            singleTap.action != GestureAction.NONE &&
            singleTap.action == doubleTapCenter.action
        ) {
            conflicts += GestureConflict(
                id = "tap_center_duplicate",
                title = "Single Tap & Center Double-Tap Overlap",
                description = "Both map to ${singleTap.action.displayName}. Restore Center Double-Tap to Play/Pause.",
                fix = { cfg ->
                    cfg.withUpdatedRule(
                        GestureId.VIDEO_DOUBLE_TAP_CENTER,
                        GestureId.VIDEO_DOUBLE_TAP_CENTER.defaultRule()
                    )
                }
            )
        }

        val horizontalSwipe = config.ruleFor(GestureId.VIDEO_HORIZONTAL_SWIPE)
        if (horizontalSwipe.enabled && horizontalSwipe.thresholdDp < 14f) {
            conflicts += GestureConflict(
                id = "horizontal_threshold_low",
                title = "Low Horizontal Swipe Threshold (${horizontalSwipe.thresholdDp.toInt()} dp)",
                description = "Values under 14 dp can trigger accidental scrubs or fight system back gestures.",
                fix = { cfg ->
                    val current = cfg.ruleFor(GestureId.VIDEO_HORIZONTAL_SWIPE)
                    cfg.withUpdatedRule(
                        GestureId.VIDEO_HORIZONTAL_SWIPE,
                        current.copy(thresholdDp = maxOf(current.thresholdDp, 22f))
                    )
                }
            )
        }

        val leftEdge = config.ruleFor(GestureId.VIDEO_VERTICAL_LEFT_EDGE)
        val rightEdge = config.ruleFor(GestureId.VIDEO_VERTICAL_RIGHT_EDGE)
        if (leftEdge.enabled && rightEdge.enabled &&
            leftEdge.action != GestureAction.NONE &&
            leftEdge.action == rightEdge.action &&
            leftEdge.activationZone == rightEdge.activationZone
        ) {
            conflicts += GestureConflict(
                id = "vertical_edges_duplicate",
                title = "Left & Right Vertical Edges Overlap",
                description = "Both edges share ${leftEdge.activationZone.displayName} and ${leftEdge.action.displayName}.",
                fix = { cfg ->
                    cfg.withUpdatedRule(
                        GestureId.VIDEO_VERTICAL_LEFT_EDGE,
                        GestureId.VIDEO_VERTICAL_LEFT_EDGE.defaultRule()
                    ).withUpdatedRule(
                        GestureId.VIDEO_VERTICAL_RIGHT_EDGE,
                        GestureId.VIDEO_VERTICAL_RIGHT_EDGE.defaultRule()
                    )
                }
            )
        }

        val swipeUp = config.ruleFor(GestureId.VIDEO_SWIPE_UP)
        val swipeDown = config.ruleFor(GestureId.VIDEO_SWIPE_DOWN)
        if (swipeUp.enabled && swipeDown.enabled &&
            swipeUp.action != GestureAction.NONE &&
            swipeUp.action == swipeDown.action
        ) {
            conflicts += GestureConflict(
                id = "vertical_swipe_duplicate",
                title = "Swipe Up & Swipe Down Map to Same Action",
                description = "Both vertical center swipes perform ${swipeUp.action.displayName}.",
                fix = { cfg ->
                    cfg.withUpdatedRule(
                        GestureId.VIDEO_SWIPE_DOWN,
                        GestureId.VIDEO_SWIPE_DOWN.defaultRule()
                    )
                }
            )
        }

        return conflicts
    }
}
