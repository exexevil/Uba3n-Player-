package com.example.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class AppIconVariant(
    val displayName: String,
    val aliasClassSuffix: String,
    val subtitle: String
) {
    ORIGINAL(
        displayName = "Diablo Signature",
        aliasClassSuffix = ".LauncherAliasOriginal",
        subtitle = "Obsidian blade badge with crimson-violet ring"
    ),
    DARK_ANIME(
        displayName = "Crimson Oni",
        aliasClassSuffix = ".LauncherAliasDarkAnime",
        subtitle = "Anime crimson crescent emblem in deep violet shadow"
    ),
    MINIMAL_DARK(
        displayName = "Minimal Obsidian",
        aliasClassSuffix = ".LauncherAliasMinimalDark",
        subtitle = "Stealth matte obsidian emblem with subtle ring"
    ),
    CRIMSON_NEON(
        displayName = "Crimson Neon",
        aliasClassSuffix = ".LauncherAliasCrimsonNeon",
        subtitle = "Electric scarlet core with glowing crimson crest"
    ),
    VIOLET_SHADOW(
        displayName = "Violet Shadow",
        aliasClassSuffix = ".LauncherAliasVioletShadow",
        subtitle = "Deep amethyst crest with electric violet aura"
    )
}

@Serializable
enum class GlassThemePreset(val displayName: String) {
    DIABLO_CRIMSON("Diablo Crimson"),
    MIDNIGHT_GLASS("Midnight Glass"),
    AURORA_GLASS("Aurora Glass"),
    OCEAN_GLASS("Ocean Glass"),
    PURPLE_NEBULA("Purple Nebula"),
    EMERALD_GLASS("Emerald Glass"),
    MINIMAL_DARK("Minimal Dark"),
    CRYSTAL_LIGHT("Crystal Light"),
    CUSTOM("Custom Glass")
}

@Serializable
enum class IconAppearance(val displayName: String) {
    FILLED("Filled"),
    OUTLINED("Outlined"),
    DUOTONE("Duotone")
}

@Serializable
data class GlassThemeConfig(
    val id: String = "preset_diablo_crimson",
    val name: String = "Diablo Crimson",
    val preset: GlassThemePreset = GlassThemePreset.DIABLO_CRIMSON,
    val isLight: Boolean = false,
    val primaryAccentArgb: Long = 0xFFDC2626,
    val secondaryAccentArgb: Long = 0xFF8B5CF6,
    val backgroundArgb: Long = 0xFF06060A,
    val glassTransparency: Float = 0.13f,
    val blurIntensity: Float = 22f,
    val borderOpacity: Float = 0.22f,
    val cornerRadiusDp: Float = 22f,
    val shadowIntensity: Float = 0.34f,
    val ambientInfluence: Float = 0.78f,
    val iconAppearance: IconAppearance = IconAppearance.FILLED
) {
    companion object {
        fun fromPreset(preset: GlassThemePreset): GlassThemeConfig = when (preset) {
            GlassThemePreset.DIABLO_CRIMSON -> GlassThemeConfig(
                id = "preset_diablo_crimson",
                name = preset.displayName,
                preset = preset,
                isLight = false,
                primaryAccentArgb = 0xFFDC2626,
                secondaryAccentArgb = 0xFF8B5CF6,
                backgroundArgb = 0xFF06060A,
                glassTransparency = 0.13f,
                blurIntensity = 22f,
                borderOpacity = 0.22f,
                cornerRadiusDp = 22f,
                shadowIntensity = 0.34f,
                ambientInfluence = 0.78f
            )
            GlassThemePreset.MIDNIGHT_GLASS -> GlassThemeConfig(
                id = "preset_midnight",
                name = preset.displayName,
                preset = preset,
                isLight = false,
                primaryAccentArgb = 0xFF38BDF8,
                secondaryAccentArgb = 0xFFA855F7,
                backgroundArgb = 0xFF070912,
                glassTransparency = 0.13f,
                blurIntensity = 22f,
                borderOpacity = 0.22f,
                cornerRadiusDp = 22f,
                shadowIntensity = 0.36f,
                ambientInfluence = 0.75f
            )
            GlassThemePreset.AURORA_GLASS -> GlassThemeConfig(
                id = "preset_aurora",
                name = preset.displayName,
                preset = preset,
                isLight = false,
                primaryAccentArgb = 0xFF34D399,
                secondaryAccentArgb = 0xFF818CF8,
                backgroundArgb = 0xFF060E14,
                glassTransparency = 0.15f,
                blurIntensity = 24f,
                borderOpacity = 0.26f,
                cornerRadiusDp = 24f,
                shadowIntensity = 0.34f,
                ambientInfluence = 0.82f
            )
            GlassThemePreset.OCEAN_GLASS -> GlassThemeConfig(
                id = "preset_ocean",
                name = preset.displayName,
                preset = preset,
                isLight = false,
                primaryAccentArgb = 0xFF22D3EE,
                secondaryAccentArgb = 0xFF3B82F6,
                backgroundArgb = 0xFF040D19,
                glassTransparency = 0.16f,
                blurIntensity = 22f,
                borderOpacity = 0.24f,
                cornerRadiusDp = 20f,
                shadowIntensity = 0.32f,
                ambientInfluence = 0.78f
            )
            GlassThemePreset.PURPLE_NEBULA -> GlassThemeConfig(
                id = "preset_nebula",
                name = preset.displayName,
                preset = preset,
                isLight = false,
                primaryAccentArgb = 0xFFC084FC,
                secondaryAccentArgb = 0xFFF472B6,
                backgroundArgb = 0xFF0B0616,
                glassTransparency = 0.15f,
                blurIntensity = 26f,
                borderOpacity = 0.25f,
                cornerRadiusDp = 24f,
                shadowIntensity = 0.38f,
                ambientInfluence = 0.85f
            )
            GlassThemePreset.EMERALD_GLASS -> GlassThemeConfig(
                id = "preset_emerald",
                name = preset.displayName,
                preset = preset,
                isLight = false,
                primaryAccentArgb = 0xFF10B981,
                secondaryAccentArgb = 0xFF2DD4BF,
                backgroundArgb = 0xFF05110E,
                glassTransparency = 0.14f,
                blurIntensity = 20f,
                borderOpacity = 0.23f,
                cornerRadiusDp = 20f,
                shadowIntensity = 0.30f,
                ambientInfluence = 0.70f
            )
            GlassThemePreset.MINIMAL_DARK -> GlassThemeConfig(
                id = "preset_minimal_dark",
                name = preset.displayName,
                preset = preset,
                isLight = false,
                primaryAccentArgb = 0xFFE2E8F0,
                secondaryAccentArgb = 0xFF94A3B8,
                backgroundArgb = 0xFF09090B,
                glassTransparency = 0.09f,
                blurIntensity = 16f,
                borderOpacity = 0.16f,
                cornerRadiusDp = 16f,
                shadowIntensity = 0.22f,
                ambientInfluence = 0.40f
            )
            GlassThemePreset.CRYSTAL_LIGHT -> GlassThemeConfig(
                id = "preset_crystal_light",
                name = preset.displayName,
                preset = preset,
                isLight = true,
                primaryAccentArgb = 0xFF0284C7,
                secondaryAccentArgb = 0xFF7C3AED,
                backgroundArgb = 0xFFF1F5F9,
                glassTransparency = 0.62f,
                blurIntensity = 24f,
                borderOpacity = 0.45f,
                cornerRadiusDp = 22f,
                shadowIntensity = 0.18f,
                ambientInfluence = 0.55f
            )
            GlassThemePreset.CUSTOM -> fromPreset(GlassThemePreset.DIABLO_CRIMSON).copy(
                id = "custom_active",
                name = "Custom Glass",
                preset = GlassThemePreset.CUSTOM
            )
        }
    }
}

@Serializable
enum class AmbientPosition(val displayName: String) {
    TOP("Top Glow"),
    BEHIND("Centered Behind"),
    SURROUND("Full Surround"),
    BOTTOM("Bottom Wash")
}

@Serializable
enum class AmbientColorMode(val displayName: String) {
    AUTOMATIC("Automatic"),
    DYNAMIC_ONLY("Dynamic Thumbnail"),
    STATIC_CUSTOM("Static Custom")
}

@Serializable
enum class AmbientPalettePreset(
    val displayName: String,
    val primaryArgb: Long,
    val secondaryArgb: Long
) {
    CRIMSON_VIOLET("Crimson & Violet", 0xFFDC2626, 0xFF8B5CF6),
    BLUE_PURPLE("Blue & Purple", 0xFF38BDF8, 0xFFA855F7),
    CYAN_DEEP_BLUE("Cyan & Deep Blue", 0xFF22D3EE, 0xFF2563EB),
    PINK_MAGENTA("Pink & Magenta", 0xFFF43F5E, 0xFFD946EF),
    EMERALD_TEAL("Emerald & Teal", 0xFF10B981, 0xFF14B8A6)
}

@Serializable
data class AmbientLightingConfig(
    val enabled: Boolean = true,
    val intensity: Float = 0.72f,
    val blurAmountDp: Float = 42f,
    val glowSpread: Float = 1.15f,
    val brightness: Float = 0.85f,
    val animationSpeed: Float = 1.0f,
    val position: AmbientPosition = AmbientPosition.TOP,
    val dynamicColorExtraction: Boolean = true,
    val staticPrimaryArgb: Long = 0xFFDC2626,
    val staticSecondaryArgb: Long = 0xFF8B5CF6,
    val palettePreset: AmbientPalettePreset = AmbientPalettePreset.CRIMSON_VIOLET,
    val colorMode: AmbientColorMode = AmbientColorMode.AUTOMATIC,
    val videoSpecificLighting: Boolean = true,
    val libraryCardLighting: Boolean = true,
    val fullscreenLighting: Boolean = true
)

@Serializable
enum class MiniPlayerProgressStyle(val displayName: String) {
    GLOW_LINE("Glow Line"),
    SOLID_BAR("Solid Bar"),
    PILL_TRACK("Pill Track"),
    HIDDEN("Hidden")
}

@Serializable
enum class MiniPlayerPosition(val displayName: String) {
    ABOVE_NAV_CENTER("Floating Center"),
    COMPACT_WIDE("Full Width Dock"),
    COMPACT_LEFT("Compact Left"),
    COMPACT_RIGHT("Compact Right")
}

@Serializable
enum class MiniPlayerLayoutMode(val displayName: String) {
    COMPACT("Compact"),
    EXPANDED("Expanded")
}

@Serializable
enum class MiniPlayerAnimationStyle(val displayName: String) {
    SPRING_FLOAT("Spring Float"),
    SLIDE_SMOOTH("Smooth Slide"),
    SCALE_FADE("Scale & Fade")
}

@Serializable
enum class MiniPlayerSizePreset(val displayName: String, val widthDp: Float, val heightDp: Float) {
    COMPACT("Compact", 184f, 108f),
    SMALL("Small", 220f, 128f),
    MEDIUM("Medium", 264f, 152f),
    LARGE("Large", 312f, 180f),
    EXTRA_LARGE("Extra Large", 356f, 206f),
    CUSTOM("Custom", 264f, 152f)
}

@Serializable
enum class MiniPlayerAlignment(val displayName: String) {
    FREE("Free"),
    TOP_LEFT("Top Left"),
    TOP_CENTER("Top Center"),
    TOP_RIGHT("Top Right"),
    LEFT("Left"),
    RIGHT("Right"),
    BOTTOM_LEFT("Bottom Left"),
    BOTTOM_CENTER("Bottom Center"),
    BOTTOM_RIGHT("Bottom Right")
}

/**
 * Preserved solely so legacy V1 backup files deserialize cleanly without breaking imports.
 * Floating video mini-players were replaced by native Android Picture-in-Picture.
 */
@Serializable
data class MiniPlayerConfig(
    val sizeScale: Float = 1.0f,
    val widthFraction: Float = 0.96f,
    val heightDp: Float = 68f,
    val cornerRadiusDp: Float = 20f,
    val backgroundTransparency: Float = 0.22f,
    val blurAmountDp: Float = 24f,
    val borderThicknessDp: Float = 1.0f,
    val borderColorArgb: Long = 0xFFFFFFFF,
    val useAmbientBorder: Boolean = true,
    val ambientGlowIntensity: Float = 0.75f,
    val showThumbnail: Boolean = true,
    val progressStyle: MiniPlayerProgressStyle = MiniPlayerProgressStyle.GLOW_LINE,
    val showProgressIndicator: Boolean = true,
    val ambientLighting: Boolean = true,
    val showPlayPause: Boolean = true,
    val showNextPrev: Boolean = false,
    val showClose: Boolean = true,
    val showExpand: Boolean = true,
    val layoutMode: MiniPlayerLayoutMode = MiniPlayerLayoutMode.COMPACT,
    val position: MiniPlayerPosition = MiniPlayerPosition.ABOVE_NAV_CENTER,
    val animationStyle: MiniPlayerAnimationStyle = MiniPlayerAnimationStyle.SPRING_FLOAT,
    val crossAppOverlayEnabled: Boolean = false,
    val overlayX: Int = 36,
    val overlayY: Int = 220,
    val autoHideControlsEnabled: Boolean = true,
    val autoHideDelayMs: Long = 1300L,
    val controlsFadeInEnabled: Boolean = true,
    val controlsFadeOutEnabled: Boolean = true,
    val controlsAnimationDurationMs: Int = 220,
    val sizePreset: MiniPlayerSizePreset = MiniPlayerSizePreset.MEDIUM,
    val customWidthDp: Float = 264f,
    val customHeightDp: Float = 152f,
    val minWidthDp: Float = 156f,
    val maxWidthDp: Float = 380f,
    val minHeightDp: Float = 96f,
    val maxHeightDp: Float = 310f,
    val aspectRatioLocked: Boolean = true,
    val resizeHandleSizeDp: Float = 26f,
    val freePositionEnabled: Boolean = true,
    val alignmentPreset: MiniPlayerAlignment = MiniPlayerAlignment.BOTTOM_RIGHT,
    val edgeSnapEnabled: Boolean = true,
    val edgeMarginDp: Float = 12f,
    val rememberLastPosition: Boolean = true,
    val savedPosXDp: Float = -1f,
    val savedPosYDp: Float = -1f,
    val shadowIntensity: Float = 0.55f,
    val useDynamicAmbientGlow: Boolean = true,
    val ambientGlowPrimaryArgb: Long = 0xFFDC2626,
    val ambientGlowSecondaryArgb: Long = 0xFF8B5CF6
)

@Serializable
enum class NavBarStyle(val displayName: String) {
    FLOATING_PILL("Floating Glass Pill"),
    DOCKED_GLASS("Docked Bar"),
    COMPACT_CAPSULE("Compact Capsule")
}

@Serializable
enum class NavIndicatorStyle(val displayName: String) {
    GLOW_PILL("Glowing Pill"),
    DOT_UNDER("Accent Dot"),
    GLASS_CAPSULE("Frosted Capsule"),
    BORDER_RING("Accent Ring")
}

@Serializable
enum class NavTabIconStyle(val displayName: String) {
    DEFAULT("Default"),
    FILLED("Always Filled"),
    OUTLINED("Minimal Outlined"),
    BOLD("Large Active"),
    GLOW("Ambient Halo")
}

@Serializable
data class NavBarConfig(
    val glassTransparency: Float = 0.20f,
    val blurIntensity: Float = 22f,
    val cornerRadiusDp: Float = 28f,
    val iconSizeDp: Float = 22f,
    val style: NavBarStyle = NavBarStyle.FLOATING_PILL,
    val indicatorStyle: NavIndicatorStyle = NavIndicatorStyle.GLOW_PILL,
    val backgroundArgb: Long = 0xFF0E0E15,
    val ambientInfluence: Boolean = true,
    val enabledTabs: List<String> = DEFAULT_TAB_ORDER,
    val showLabels: Boolean = true,
    val barHeightDp: Float = 66f,
    val itemSpacingDp: Float = 4f,
    val tabIconStyles: Map<String, String> = emptyMap()
) {
    fun resolvedTabKeys(): List<String> {
        val valid = enabledTabs.filter { it in DEFAULT_TAB_ORDER }.distinct()
        return valid.ifEmpty { listOf(DEFAULT_TAB_ORDER.first()) }
    }

    fun allOrderedTabKeys(): List<String> {
        return (enabledTabs.filter { it in DEFAULT_TAB_ORDER } + DEFAULT_TAB_ORDER).distinct()
    }

    fun iconStyleFor(routeKey: String): NavTabIconStyle {
        val raw = tabIconStyles[routeKey] ?: return NavTabIconStyle.DEFAULT
        return NavTabIconStyle.entries.firstOrNull { it.name == raw } ?: NavTabIconStyle.DEFAULT
    }

    companion object {
        val DEFAULT_TAB_ORDER = listOf("library", "videos", "audio", "playlists", "settings")
    }
}

@Serializable
data class SubtitleStyleConfig(
    val fontSizeSp: Float = 18f,
    val textColorArgb: Long = 0xFFFFFFFF,
    val backgroundOpacity: Float = 0.45f,
    val outlineEnabled: Boolean = true,
    val verticalPositionFraction: Float = 0.86f,
    val delayMs: Long = 0L,
    val preferredLanguage: String = "en"
)

@Serializable
enum class VideoAspectRatioMode(val displayName: String) {
    FIT("Fit"),
    ZOOM("Fill / Zoom"),
    STRETCH("Stretch"),
    SIXTEEN_NINE("16:9"),
    FOUR_THREE("4:3")
}

@Serializable
enum class PlayerOrientationMode(val displayName: String) {
    PORTRAIT("Portrait"),
    LANDSCAPE("Landscape")
}

@Serializable
enum class PipAspectRatioOption(val displayName: String, val width: Int, val height: Int) {
    AUTO("Auto (Video Aspect)", 16, 9),
    SIXTEEN_NINE("16:9 Widescreen", 16, 9),
    FOUR_THREE("4:3 Classic", 4, 3),
    SQUARE("1:1 Square", 1, 1)
}

@Serializable
data class PlayerPreferences(
    val defaultAspectRatio: VideoAspectRatioMode = VideoAspectRatioMode.FIT,
    val defaultSpeed: Float = 1.0f,
    val rememberPosition: Boolean = true,
    val autoPlayNext: Boolean = true,
    val smartShuffleEnabled: Boolean = true,
    val swipeGesturesEnabled: Boolean = true,
    val doubleTapSeekSeconds: Int = 10,
    val pipEnabled: Boolean = true,
    val autoEnterPip: Boolean = true,
    val pipShowPlayPause: Boolean = true,
    val pipShowNextPrev: Boolean = true,
    val pipAspectRatio: PipAspectRatioOption = PipAspectRatioOption.AUTO,
    val keepScreenOn: Boolean = true,
    val rememberOrientationPreference: Boolean = false,
    val preferredOrientation: PlayerOrientationMode = PlayerOrientationMode.PORTRAIT
)

@Serializable
enum class AudioMiniPlayerPreset(val displayName: String) {
    DARK_GLASS("Dark Glass"),
    PREMIUM_GLASS("Premium Glass"),
    MINIMAL_BAR("Minimal Bar"),
    ROUNDED_PILL("Rounded Pill"),
    ARTWORK_AMBIENT("Artwork Ambient")
}

@Serializable
data class AudioModePreferences(
    val rotatingArtwork: Boolean = true,
    val ambientBackdrop: Boolean = true,
    val continueInBackground: Boolean = true,
    val showPlaybackSpeedChip: Boolean = true,
    val miniPlayerPreset: AudioMiniPlayerPreset = AudioMiniPlayerPreset.PREMIUM_GLASS,
    val miniPlayerHeightDp: Float = 72f,
    val miniPlayerCornerRadiusDp: Float = 26f,
    val miniPlayerArtworkSizeDp: Float = 46f,
    val miniPlayerItemSpacingDp: Float = 10f,
    val miniPlayerTransparency: Float = 0.20f,
    val miniPlayerBlurDp: Float = 24f,
    val miniPlayerShowArtwork: Boolean = true,
    val miniPlayerSpinArtwork: Boolean = true,
    val miniPlayerShowTitle: Boolean = true,
    val miniPlayerShowArtist: Boolean = true,
    val miniPlayerShowPlayPause: Boolean = true,
    val miniPlayerShowNextPrev: Boolean = true,
    val miniPlayerShowClose: Boolean = true,
    val miniPlayerShowExpand: Boolean = true,
    val miniPlayerShowProgress: Boolean = true,
    val miniPlayerAccentBorder: Boolean = true,
    val miniPlayerTapToExpand: Boolean = true,
    val miniPlayerDismissKeepsPlayback: Boolean = true,
    val miniPlayerUseDynamicColors: Boolean = true,
    val miniPlayerUseGradient: Boolean = true,
    val miniPlayerCustomAccentArgb: Long = 0xFFDC2626,
    val miniPlayerCompactLayout: Boolean = false,
    val miniPlayerWidthFraction: Float = 0.94f,
    val miniPlayerPosition: MiniPlayerPosition = MiniPlayerPosition.ABOVE_NAV_CENTER,
    val miniPlayerBorderThicknessDp: Float = 1.0f,
    val miniPlayerBorderColorArgb: Long = 0xFFFFFFFF,
    val miniPlayerGlowIntensity: Float = 0.85f,
    val miniPlayerAutoHideControls: Boolean = true,
    val miniPlayerAutoHideDelayMs: Long = 1300L,
    val miniPlayerFadeAnimationDurationMs: Int = 220
) {
    fun applyPreset(preset: AudioMiniPlayerPreset): AudioModePreferences = when (preset) {
        AudioMiniPlayerPreset.DARK_GLASS -> copy(
            miniPlayerPreset = preset,
            miniPlayerHeightDp = 70f,
            miniPlayerCornerRadiusDp = 20f,
            miniPlayerTransparency = 0.14f,
            miniPlayerUseGradient = false,
            miniPlayerAccentBorder = true,
            miniPlayerGlowIntensity = 0.45f,
            miniPlayerCompactLayout = false
        )
        AudioMiniPlayerPreset.PREMIUM_GLASS -> copy(
            miniPlayerPreset = preset,
            miniPlayerHeightDp = 74f,
            miniPlayerCornerRadiusDp = 26f,
            miniPlayerTransparency = 0.22f,
            miniPlayerUseGradient = true,
            miniPlayerUseDynamicColors = true,
            miniPlayerAccentBorder = true,
            miniPlayerGlowIntensity = 0.85f,
            miniPlayerCompactLayout = false
        )
        AudioMiniPlayerPreset.MINIMAL_BAR -> copy(
            miniPlayerPreset = preset,
            miniPlayerHeightDp = 62f,
            miniPlayerCornerRadiusDp = 16f,
            miniPlayerTransparency = 0.12f,
            miniPlayerUseGradient = false,
            miniPlayerAccentBorder = false,
            miniPlayerShowNextPrev = false,
            miniPlayerCompactLayout = true
        )
        AudioMiniPlayerPreset.ROUNDED_PILL -> copy(
            miniPlayerPreset = preset,
            miniPlayerHeightDp = 68f,
            miniPlayerCornerRadiusDp = 36f,
            miniPlayerTransparency = 0.24f,
            miniPlayerUseGradient = true,
            miniPlayerAccentBorder = true,
            miniPlayerGlowIntensity = 0.75f,
            miniPlayerCompactLayout = false
        )
        AudioMiniPlayerPreset.ARTWORK_AMBIENT -> copy(
            miniPlayerPreset = preset,
            miniPlayerHeightDp = 78f,
            miniPlayerCornerRadiusDp = 24f,
            miniPlayerArtworkSizeDp = 52f,
            miniPlayerUseDynamicColors = true,
            miniPlayerUseGradient = true,
            miniPlayerAccentBorder = true,
            miniPlayerGlowIntensity = 1.0f,
            miniPlayerCompactLayout = false
        )
    }
}

@Serializable
enum class EqualizerPreset(
    val displayName: String,
    val bandOffsetsMb: List<Int>
) {
    NORMAL("Normal", listOf(0, 0, 0, 0, 0)),
    BALANCED("Balanced", listOf(150, 50, 0, 100, 200)),
    BASS_BOOST("Bass Boost", listOf(650, 450, 100, 0, 100)),
    TREBLE_BOOST("Treble Boost", listOf(0, 0, 150, 450, 700)),
    VOCAL("Vocal", listOf(-200, 100, 450, 400, 100)),
    CLASSICAL("Classical", listOf(350, 200, -100, 250, 400)),
    ROCK("Rock", listOf(500, 250, -150, 300, 550)),
    POP("Pop", listOf(-100, 250, 450, 200, -100)),
    JAZZ("Jazz", listOf(350, 150, -150, 250, 400)),
    CUSTOM("Custom", listOf(0, 0, 0, 0, 0))
}

@Serializable
data class EqualizerConfig(
    val enabled: Boolean = false,
    val preset: EqualizerPreset = EqualizerPreset.NORMAL,
    val bandLevelsMb: List<Int> = EqualizerPreset.NORMAL.bandOffsetsMb,
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0,
    val preampGainMb: Int = 0,
    val channelBalance: Float = 0f,
    val crossfadeEnabled: Boolean = false,
    val crossfadeMs: Int = 1500,
    val gaplessEnabled: Boolean = true
) {
    fun normalizedBands(bandCount: Int): List<Int> {
        val count = bandCount.coerceAtLeast(1)
        val src = if (preset != EqualizerPreset.CUSTOM && bandLevelsMb.isEmpty()) {
            preset.bandOffsetsMb
        } else {
            bandLevelsMb
        }
        if (src.isEmpty()) return List(count) { 0 }
        return List(count) { idx ->
            val mapped = ((idx.toFloat() / count.coerceAtLeast(1)) * src.size).toInt().coerceIn(0, src.lastIndex)
            src[mapped].coerceIn(-1500, 1500)
        }
    }
}

@Serializable
enum class AnimationQuality(val displayName: String, val durationScale: Float) {
    REDUCED("Reduced Motion", 0.55f),
    BALANCED("Balanced", 0.85f),
    ULTRA("Ultra Smooth", 1.0f)
}

@Serializable
data class PerformancePreferences(
    val animationQuality: AnimationQuality = AnimationQuality.ULTRA,
    val ambientIntensityCap: Float = 1.0f,
    val thumbnailCacheMb: Int = 96,
    val smoothOpeningTransitions: Boolean = true
)

@Serializable
enum class PlaybackActionId(val displayName: String) {
    LIKE("Like"),
    DISLIKE("Dislike"),
    SAVE("Save"),
    PLAYLIST("Playlist"),
    SHARE("Share"),
    HIDE("Hide"),
    AUDIO_MODE("Audio Mode"),
    INFO("Info")
}

@Serializable
data class PlaybackActionBarConfig(
    val actionOrder: List<PlaybackActionId> = PlaybackActionId.entries.toList(),
    val disabledActions: Set<PlaybackActionId> = emptySet(),
    val buttonHeightDp: Float = 40f,
    val iconSizeDp: Float = 18f,
    val itemSpacingDp: Float = 8f,
    val glassTransparency: Float = 0.18f,
    val blurAmountDp: Float = 20f,
    val borderColorArgb: Long = 0xFFFFFFFF,
    val useAmbientBorder: Boolean = true,
    val glowIntensity: Float = 0.65f
) {
    fun resolvedVisibleActions(): List<PlaybackActionId> {
        val ordered = (actionOrder + PlaybackActionId.entries).distinct()
        return ordered.filterNot { it in disabledActions }
    }

    fun resolvedAllOrderedActions(): List<PlaybackActionId> {
        return (actionOrder + PlaybackActionId.entries).distinct()
    }
}

@Serializable
data class LastWatchedMediaSnapshot(
    val mediaKey: String = "",
    val contentUri: String = "",
    val title: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val updatedAtMs: Long = 0L
)

@Serializable
data class SystemUiPreferences(
    val showSystemStatusBar: Boolean = true
)

@Serializable
data class LibraryPreferences(
    val compactCards: Boolean = false,
    val showDateInfo: Boolean = true,
    val showFileSize: Boolean = true,
    val showResolution: Boolean = true,
    val autoScanOnLaunch: Boolean = true,
    val defaultSortOption: MediaSortOption = MediaSortOption.DATE_DESC,
    val cardCornerRadiusDp: Float = 22f,
    val showThumbnailDuration: Boolean = true,
    val showThumbnailProgress: Boolean = true,
    val ambientHeaderLighting: Boolean = true
)

@Serializable
data class LuminaSettingsSnapshot(
    val theme: GlassThemeConfig = GlassThemeConfig(),
    val ambient: AmbientLightingConfig = AmbientLightingConfig(),
    val miniPlayer: MiniPlayerConfig = MiniPlayerConfig(),
    val navBar: NavBarConfig = NavBarConfig(),
    val subtitleStyle: SubtitleStyleConfig = SubtitleStyleConfig(),
    val playerPrefs: PlayerPreferences = PlayerPreferences(),
    val audioModePrefs: AudioModePreferences = AudioModePreferences(),
    val equalizer: EqualizerConfig = EqualizerConfig(),
    val performance: PerformancePreferences = PerformancePreferences(),
    val appIcon: AppIconVariant = AppIconVariant.ORIGINAL,
    val libraryPrefs: LibraryPreferences = LibraryPreferences(),
    val systemUiPrefs: SystemUiPreferences = SystemUiPreferences(),
    val actionBar: PlaybackActionBarConfig = PlaybackActionBarConfig(),
    val gestures: GesturePreferencesConfig = GesturePreferencesConfig(),
    val videoPlayerCustomization: VideoPlayerCustomizationConfig = VideoPlayerCustomizationConfig(),
    val startupAnimation: StartupAnimationConfig = StartupAnimationConfig(),
    val openSubtitlesApiKey: String = "",
    val driveAccountEmail: String = ""
)

@Serializable
data class BackupMediaStateRecord(
    val mediaKey: String,
    val isFavorite: Boolean,
    val isHidden: Boolean,
    val isLiked: Boolean,
    val isDisliked: Boolean,
    val playbackPositionMs: Long,
    val lastPlayedAt: Long,
    val playCount: Int
)

@Serializable
data class BackupPlaylistRecord(
    val name: String,
    val createdAt: Long,
    val itemKeys: List<String>
)

@Serializable
data class LuminaBackupV1(
    val formatVersion: Int = CURRENT_FORMAT_VERSION,
    val appId: String = "com.aistudio.luminaplayer.vxqkzm",
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
    val mediaBackupNotice: String = "Settings, themes, playlists, and playback metadata backup. Local video and audio files remain in original device storage.",
    val settings: LuminaSettingsSnapshot,
    val savedThemes: List<GlassThemeConfig> = emptyList(),
    val playlists: List<BackupPlaylistRecord> = emptyList(),
    val mediaStates: List<BackupMediaStateRecord> = emptyList()
) {
    companion object {
        const val CURRENT_FORMAT_VERSION = 1
    }
}
