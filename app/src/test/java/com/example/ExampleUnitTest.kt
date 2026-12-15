package com.example

import com.example.data.database.toCatalogEntity
import com.example.data.sync.MediaCatalogDiff
import com.example.domain.model.AnimationQuality
import com.example.domain.model.AppIconVariant
import com.example.domain.model.AudioMiniPlayerPreset
import com.example.domain.model.AudioModePreferences
import com.example.domain.model.EqualizerConfig
import com.example.domain.model.EqualizerPreset
import com.example.domain.model.GestureAction
import com.example.domain.model.GestureConflictDetector
import com.example.domain.model.GestureId
import com.example.domain.model.GesturePreferencesConfig
import com.example.domain.model.GestureZone
import com.example.domain.model.GlassThemeConfig
import com.example.domain.model.GlassThemePreset
import com.example.domain.model.LastWatchedMediaSnapshot
import com.example.domain.model.LuminaBackupV1
import com.example.domain.model.LuminaSettingsSnapshot
import com.example.domain.model.MediaItemModel
import com.example.domain.model.MediaType
import com.example.domain.model.MiniPlayerConfig
import com.example.domain.model.MiniPlayerLayoutMode
import com.example.domain.model.MiniPlayerSizePreset
import com.example.domain.model.NavBarConfig
import com.example.domain.model.NavTabIconStyle
import com.example.domain.model.PerformancePreferences
import com.example.domain.model.PipAspectRatioOption
import com.example.domain.model.PlaybackActionBarConfig
import com.example.domain.model.PlaybackActionId
import com.example.domain.model.PlayerButtonShape
import com.example.domain.model.PlayerButtonStyleConfig
import com.example.domain.model.PlayerControlZone
import com.example.domain.model.PlayerOrientationMode
import com.example.domain.model.PlayerPreferences
import com.example.domain.model.PlayerSeekBarStyleConfig
import com.example.domain.model.StartupAnimationConfig
import com.example.domain.model.StartupAnimationStyle
import com.example.domain.model.VideoPlayerActionId
import com.example.domain.model.VideoPlayerActionRegistry
import com.example.domain.model.VideoPlayerCustomizationConfig
import com.example.domain.model.formatDurationMs
import com.example.domain.model.formatFileSize
import com.example.gestures.effectiveSwipeDistancePx
import com.example.gestures.effectiveThresholdPx
import com.example.gestures.matches
import com.example.playback.PipController
import com.example.playback.PlaybackUiState
import com.example.playback.PlayerDisplayMode
import com.example.playback.QueueShuffleHelper
import com.example.subtitles.SubtitleCueParser
import com.example.ui.ContinueWatchingResolver
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun subtitleParser_parsesSrtVttAss_andAppliesDelay() {
        val srt = """
            1
            00:00:01,000 --> 00:00:04,000
            <i>Hello Diablo</i>

            2
            00:00:05,500 --> 00:00:08,000
            Second line
        """.trimIndent()
        val srtCues = SubtitleCueParser.parse(srt, "srt")
        assertEquals(2, srtCues.size)
        assertEquals("Hello Diablo", srtCues[0].text)
        assertEquals("Hello Diablo", SubtitleCueParser.findActiveCueText(srtCues, 2000L, 0L))
        assertNull(SubtitleCueParser.findActiveCueText(srtCues, 2000L, 1500L))
        assertEquals("Hello Diablo", SubtitleCueParser.findActiveCueText(srtCues, 3000L, 1500L))

        val vtt = """
            WEBVTT

            00:02.000 --> 00:05.000
            WebVTT cue
        """.trimIndent()
        val vttCues = SubtitleCueParser.parse(vtt, "vtt")
        assertEquals(1, vttCues.size)
        assertEquals("WebVTT cue", vttCues[0].text)

        val ass = """
            [Script Info]
            Title: Sample

            [Events]
            Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
            Dialogue: 0,0:00:02.00,0:00:05.00,Default,,0,0,0,,{\pos(320,240)}Line one\NLine two
        """.trimIndent()
        val assCues = SubtitleCueParser.parse(ass, "ass")
        assertEquals(1, assCues.size)
        assertEquals("Line one\nLine two", assCues[0].text)

        assertFalse(SubtitleCueParser.isValidSubtitleContent("<html><body>404</body></html>", "srt"))
        assertTrue(SubtitleCueParser.isValidSubtitleContent(srt, "srt"))
    }

    @Test
    fun backupPayload_roundTripPreservesAllSettingsAndVersion() {
        val modifiedGestures = GesturePreferencesConfig().withUpdatedRule(
            GestureId.VIDEO_LONG_PRESS,
            GestureId.VIDEO_LONG_PRESS.defaultRule().copy(longPressSpeedMultiplier = 2.5f)
        )
        val payload = LuminaBackupV1(
            formatVersion = LuminaBackupV1.CURRENT_FORMAT_VERSION,
            settings = LuminaSettingsSnapshot(
                theme = GlassThemeConfig.fromPreset(GlassThemePreset.AURORA_GLASS),
                equalizer = EqualizerConfig(
                    enabled = true,
                    preset = EqualizerPreset.BASS_BOOST,
                    bandLevelsMb = EqualizerPreset.BASS_BOOST.bandOffsetsMb,
                    channelBalance = -0.35f,
                    crossfadeEnabled = true
                ),
                performance = PerformancePreferences(
                    animationQuality = AnimationQuality.BALANCED,
                    ambientIntensityCap = 0.75f,
                    thumbnailCacheMb = 128
                ),
                appIcon = AppIconVariant.CRIMSON_NEON,
                navBar = NavBarConfig(
                    enabledTabs = listOf("videos", "library", "settings"),
                    showLabels = false,
                    barHeightDp = 60f,
                    tabIconStyles = mapOf("videos" to NavTabIconStyle.GLOW.name)
                ),
                actionBar = PlaybackActionBarConfig(
                    actionOrder = listOf(PlaybackActionId.SAVE, PlaybackActionId.LIKE),
                    disabledActions = setOf(PlaybackActionId.DISLIKE)
                ),
                gestures = modifiedGestures
            )
        )
        val encoded = json.encodeToString(payload)
        val decoded = json.decodeFromString<LuminaBackupV1>(encoded)
        assertEquals(1, decoded.formatVersion)
        assertEquals(GlassThemePreset.AURORA_GLASS, decoded.settings.theme.preset)
        assertEquals("Aurora Glass", decoded.settings.theme.name)
        assertTrue(decoded.settings.equalizer.enabled)
        assertEquals(EqualizerPreset.BASS_BOOST, decoded.settings.equalizer.preset)
        assertEquals(-0.35f, decoded.settings.equalizer.channelBalance, 0.001f)
        assertEquals(AnimationQuality.BALANCED, decoded.settings.performance.animationQuality)
        assertEquals(128, decoded.settings.performance.thumbnailCacheMb)
        assertEquals(AppIconVariant.CRIMSON_NEON, decoded.settings.appIcon)
        assertEquals(listOf("videos", "library", "settings"), decoded.settings.navBar.resolvedTabKeys())
        assertEquals(NavTabIconStyle.GLOW, decoded.settings.navBar.iconStyleFor("videos"))
        assertTrue(PlaybackActionId.DISLIKE in decoded.settings.actionBar.disabledActions)
        assertEquals(
            2.5f,
            decoded.settings.gestures.resolve(GestureId.VIDEO_LONG_PRESS).longPressSpeedMultiplier,
            0.001f
        )
    }

    @Test
    fun legacySettingsJson_decodesSafelyWithDefaultNewFields() {
        val legacyBackupJson = """
            {
              "formatVersion": 1,
              "settings": {
                "miniPlayer": {
                  "sizeScale": 1.05,
                  "heightDp": 74.0,
                  "cornerRadiusDp": 18.0,
                  "layoutMode": "EXPANDED"
                },
                "audioModePrefs": {
                  "rotatingArtwork": false,
                  "ambientBackdrop": true
                }
              }
            }
        """.trimIndent()
        val decodedBackup = json.decodeFromString<LuminaBackupV1>(legacyBackupJson)
        assertEquals(1.05f, decodedBackup.settings.miniPlayer.sizeScale, 0.001f)
        assertEquals(MiniPlayerLayoutMode.EXPANDED, decodedBackup.settings.miniPlayer.layoutMode)
        assertEquals(MiniPlayerSizePreset.MEDIUM, decodedBackup.settings.miniPlayer.sizePreset)
        assertFalse(decodedBackup.settings.audioModePrefs.rotatingArtwork)
        assertTrue(decodedBackup.settings.audioModePrefs.miniPlayerShowArtwork)
        assertEquals(AudioMiniPlayerPreset.PREMIUM_GLASS, decodedBackup.settings.audioModePrefs.miniPlayerPreset)
        assertEquals(AppIconVariant.ORIGINAL, decodedBackup.settings.appIcon)
        assertEquals(EqualizerPreset.NORMAL, decodedBackup.settings.equalizer.preset)
        assertEquals(AnimationQuality.ULTRA, decodedBackup.settings.performance.animationQuality)
    }

    @Test
    fun diabloThemeAndAppIconVariants_defaultsAndCountMatchSpecification() {
        val defaultTheme = GlassThemeConfig()
        assertEquals(GlassThemePreset.DIABLO_CRIMSON, defaultTheme.preset)
        assertEquals(0xFF06060A, defaultTheme.backgroundArgb)
        assertEquals(0xFFDC2626, defaultTheme.primaryAccentArgb)
        assertEquals(0xFF8B5CF6, defaultTheme.secondaryAccentArgb)

        val builtIn = GlassThemePreset.entries.filter { it != GlassThemePreset.CUSTOM }
        assertEquals(8, builtIn.size)
        val configs = builtIn.map { GlassThemeConfig.fromPreset(it) }
        assertEquals(8, configs.map { it.id }.distinct().size)
        assertTrue(configs.first { it.preset == GlassThemePreset.CRYSTAL_LIGHT }.isLight)
        assertFalse(configs.first { it.preset == GlassThemePreset.DIABLO_CRIMSON }.isLight)

        assertEquals(5, AppIconVariant.entries.size)
        assertEquals(5, AppIconVariant.entries.map { it.aliasClassSuffix }.distinct().size)
    }

    @Test
    fun pipController_autoEnterRulesAndAspectRatioClampingBehaveProperly() {
        val sampleVideo = MediaItemModel(
            id = 1L,
            mediaKey = "v1",
            contentUri = "content://v1",
            type = MediaType.VIDEO,
            title = "Trailer",
            displayName = "trailer.mp4"
        )
        val sampleAudio = sampleVideo.copy(id = 2L, mediaKey = "a1", type = MediaType.AUDIO)

        val playingVideoState = PlaybackUiState(
            currentItem = sampleVideo,
            isPlaying = true,
            displayMode = PlayerDisplayMode.FULL_VIDEO,
            preferAudioModeOnExpand = false
        )
        val pausedVideoState = playingVideoState.copy(isPlaying = false)
        val audioState = playingVideoState.copy(currentItem = sampleAudio)
        val defaultPrefs = PlayerPreferences()

        assertTrue(defaultPrefs.pipEnabled)
        assertTrue(defaultPrefs.autoEnterPip)
        assertEquals(PlayerOrientationMode.PORTRAIT, defaultPrefs.preferredOrientation)
        assertTrue(PipController.shouldAutoEnterPip(playingVideoState, defaultPrefs))
        assertTrue(PipController.shouldEnterPipOnBack(playingVideoState, defaultPrefs))
        assertFalse(PipController.shouldAutoEnterPip(pausedVideoState, defaultPrefs))
        assertFalse(PipController.shouldAutoEnterPip(audioState, defaultPrefs))
        assertFalse(PipController.shouldAutoEnterPip(playingVideoState, defaultPrefs.copy(pipEnabled = false)))
        assertFalse(PipController.shouldAutoEnterPip(playingVideoState, defaultPrefs.copy(autoEnterPip = false)))

        val (wideW, wideH) = PipController.resolveAspectRatio(4000, 1000, PipAspectRatioOption.AUTO)
        assertTrue(wideW.toFloat() / wideH.toFloat() <= 2.391f)

        val (tallW, tallH) = PipController.resolveAspectRatio(400, 2000, PipAspectRatioOption.AUTO)
        assertTrue(tallW.toFloat() / tallH.toFloat() >= (100f / 239f) - 0.001f)

        assertEquals(1 to 1, PipController.resolveAspectRatio(1920, 1080, PipAspectRatioOption.SQUARE))
    }

    @Test
    fun equalizerAndNavBarAndAudioMiniPresets_enforceSafetyInvariants() {
        assertEquals(10, EqualizerPreset.entries.size)
        val eq = EqualizerConfig(
            enabled = true,
            preset = EqualizerPreset.ROCK,
            bandLevelsMb = EqualizerPreset.ROCK.bandOffsetsMb
        )
        val fiveBands = eq.normalizedBands(5)
        assertEquals(5, fiveBands.size)
        assertEquals(500, fiveBands[0])
        assertEquals(8, eq.normalizedBands(8).size)

        val emptyNav = NavBarConfig(enabledTabs = emptyList())
        assertEquals(listOf("library"), emptyNav.resolvedTabKeys())
        val reorderedNav = NavBarConfig(enabledTabs = listOf("settings", "audio", "unknown"))
        assertEquals(listOf("settings", "audio"), reorderedNav.resolvedTabKeys())

        val audioPrefs = AudioModePreferences()
        assertEquals(1300L, audioPrefs.miniPlayerAutoHideDelayMs)
        AudioMiniPlayerPreset.entries.forEach { preset ->
            val applied = audioPrefs.applyPreset(preset)
            assertEquals(preset, applied.miniPlayerPreset)
        }
    }

    @Test
    fun gestureConfigAndConflictDetector_detectAndFixOverlaps_andCheckZones() {
        val defaults = GesturePreferencesConfig()
        assertTrue(defaults.masterEnabled)
        assertTrue(GestureConflictDetector.detectConflicts(defaults).isEmpty())

        val conflicted = defaults
            .withUpdatedRule(
                GestureId.VIDEO_DOUBLE_TAP_CENTER,
                defaults.resolve(GestureId.VIDEO_DOUBLE_TAP_CENTER).copy(action = GestureAction.TOGGLE_CONTROLS)
            )
            .withUpdatedRule(
                GestureId.VIDEO_HORIZONTAL_SWIPE,
                defaults.resolve(GestureId.VIDEO_HORIZONTAL_SWIPE).copy(thresholdDp = 9f)
            )

        val detected = GestureConflictDetector.detectConflicts(conflicted)
        assertEquals(2, detected.size)

        var fixed = conflicted
        detected.forEach { conflict ->
            fixed = conflict.applyFix(fixed)
        }
        assertTrue(GestureConflictDetector.detectConflicts(fixed).isEmpty())

        assertTrue(GestureZone.LEFT_SIDE.matches(x = 50f, width = 400f))
        assertFalse(GestureZone.LEFT_SIDE.matches(x = 250f, width = 400f))
        assertTrue(GestureZone.CENTER.matches(x = 200f, width = 400f))
        assertTrue(GestureZone.RIGHT_SIDE.matches(x = 350f, width = 400f))
        assertTrue(GestureZone.EDGES.matches(x = 20f, width = 400f))

        val highSensRule = defaults.resolve(GestureId.VIDEO_HORIZONTAL_SWIPE)
            .copy(thresholdDp = 28f, swipeDistanceDp = 100f, sensitivity = 2.0f)
        assertTrue(highSensRule.effectiveThresholdPx(density = 2f) < 30f)
        assertEquals(100f, highSensRule.effectiveSwipeDistancePx(density = 2f), 0.01f)
    }

    @Test
    fun playbackActionBarConfig_filtersDisabledAndPreservesOrderAndMissingDefaults() {
        val config = PlaybackActionBarConfig(
            actionOrder = listOf(PlaybackActionId.SHARE, PlaybackActionId.LIKE, PlaybackActionId.SAVE),
            disabledActions = setOf(PlaybackActionId.SAVE, PlaybackActionId.HIDE)
        )
        val allOrdered = config.resolvedAllOrderedActions()
        assertEquals(PlaybackActionId.entries.size, allOrdered.size)
        assertEquals(PlaybackActionId.SHARE, allOrdered[0])
        assertEquals(PlaybackActionId.LIKE, allOrdered[1])

        val visible = config.resolvedVisibleActions()
        assertFalse(PlaybackActionId.SAVE in visible)
        assertFalse(PlaybackActionId.HIDE in visible)
        assertEquals(PlaybackActionId.SHARE, visible.first())
    }

    @Test
    fun queueShuffleHelper_preservesCurrentItem_andRestoresSequentialOrderWhenDisabled() {
        val items = (1..6).map { i ->
            MediaItemModel(
                id = i.toLong(),
                mediaKey = "video:$i",
                contentUri = "content://media/$i",
                type = MediaType.VIDEO,
                title = "Video $i",
                displayName = "video_$i.mp4"
            )
        }
        val current = items[1]
        val before = listOf(items[0])
        val after = listOf(items[2], items[3], items[4], items[5])

        val shuffled = QueueShuffleHelper.buildUpcomingQueue(
            current = current,
            before = before,
            currentAfter = after,
            originalPool = items,
            shuffleEnabled = true
        )
        assertEquals(items.size, shuffled.size)
        assertEquals("video:1", shuffled[0].mediaKey)
        assertEquals("video:2", shuffled[1].mediaKey)
        assertEquals(items.map { it.mediaKey }.toSet(), shuffled.map { it.mediaKey }.toSet())

        val restored = QueueShuffleHelper.buildUpcomingQueue(
            current = current,
            before = before,
            currentAfter = shuffled.drop(2),
            originalPool = items,
            shuffleEnabled = false
        )
        assertEquals(listOf("video:1", "video:2", "video:3", "video:4", "video:5", "video:6"), restored.map { it.mediaKey })
    }

    @Test
    fun continueWatchingResolver_selectsResumableVideo_andRespectsSessionDismissal() {
        val finished = MediaItemModel(
            id = 1L,
            mediaKey = "v1",
            contentUri = "content://v1",
            type = MediaType.VIDEO,
            title = "Finished",
            displayName = "v1.mp4",
            durationMs = 100_000L,
            playbackPositionMs = 99_000L,
            lastPlayedAt = 5000L
        )
        val resumable = MediaItemModel(
            id = 2L,
            mediaKey = "v2",
            contentUri = "content://v2",
            type = MediaType.VIDEO,
            title = "Half Watched",
            displayName = "v2.mp4",
            durationMs = 120_000L,
            playbackPositionMs = 45_000L,
            lastPlayedAt = 3000L
        )
        val hidden = resumable.copy(id = 3L, mediaKey = "v3", isHidden = true, lastPlayedAt = 9000L)

        val snapshot = LastWatchedMediaSnapshot(
            mediaKey = "v2",
            contentUri = "content://v2",
            title = "Half Watched",
            positionMs = 52_000L,
            durationMs = 120_000L,
            updatedAtMs = 6000L
        )

        val candidate = ContinueWatchingResolver.resolve(
            videos = listOf(finished, resumable, hidden),
            lastWatched = snapshot,
            dismissedInSession = false,
            isAccessible = { true }
        )
        assertNotNull(candidate)
        assertEquals("v2", candidate!!.item.mediaKey)
        assertEquals(52_000L, candidate.positionMs)

        val dismissedCandidate = ContinueWatchingResolver.resolve(
            videos = listOf(finished, resumable, hidden),
            lastWatched = snapshot,
            dismissedInSession = true,
            isAccessible = { true }
        )
        assertNull(dismissedCandidate)
        assertEquals(45_000L, resumable.playbackPositionMs)
    }

    @Test
    fun mediaModel_formatsDurationSizeResolutionAndProgress() {
        val item = MediaItemModel(
            id = 42L,
            mediaKey = "video:42",
            contentUri = "content://media/external/video/media/42",
            type = MediaType.VIDEO,
            title = "Cinema Demo",
            displayName = "cinema_demo.mp4",
            durationMs = 3_723_000L,
            sizeBytes = 1_610_612_736L,
            width = 3840,
            height = 2160,
            playbackPositionMs = 1_861_500L
        )
        assertEquals("1:02:03", item.formattedDuration)
        assertEquals("1.50 GB", item.formattedSize)
        assertEquals("4K", item.resolutionLabel)
        assertEquals(0.5f, item.progressFraction, 0.01f)
        assertEquals("0:00", formatDurationMs(0L))
        assertEquals("512 B", formatFileSize(512L))
    }

    @Test
    fun videoPlayerCustomization_supportsAllActionsZonesReorderingSpeedPresetsAndBackup() {
        val base = VideoPlayerCustomizationConfig()
        assertEquals(1300L, base.autoHide.delayMs)
        assertEquals(VideoPlayerActionId.entries.size, base.normalized().actions.size)
        assertEquals(18, VideoPlayerActionRegistry.allActionIds.size)

        val moved = base
            .withMovedToZone(VideoPlayerActionId.SHUFFLE, PlayerControlZone.RIGHT_SIDE)
            .withUpdatedItem(VideoPlayerActionId.SHUFFLE) { it.copy(visible = true, enabled = true) }
        val rightActions = moved.actionsFor(PlayerControlZone.RIGHT_SIDE, isFullscreen = false)
        assertTrue(rightActions.any { it.id == VideoPlayerActionId.SHUFFLE })

        val reordered = moved.withReorderedInZone(PlayerControlZone.CENTER, VideoPlayerActionId.NEXT, -2)
        val centerIds = reordered.actionsFor(PlayerControlZone.CENTER, isFullscreen = false).map { it.id }
        assertTrue(centerIds.indexOf(VideoPlayerActionId.NEXT) < centerIds.indexOf(VideoPlayerActionId.SEEK_FORWARD))

        val styled = reordered.copy(
            buttonStyle = PlayerButtonStyleConfig(shape = PlayerButtonShape.ROUNDED_SQUARE, buttonSizeDp = 46f),
            seekBarStyle = PlayerSeekBarStyleConfig(trackThicknessDp = 7f, showTimeLabels = true),
            speedPresets = listOf(2.5f, 0.25f, 1.0f, 1.0f),
            showVideoTitleInTopBar = false
        )
        assertEquals(listOf(0.25f, 1.0f, 2.5f), styled.resolvedSpeedPresets())

        val snapshot = LuminaSettingsSnapshot(
            videoPlayerCustomization = styled,
            startupAnimation = StartupAnimationConfig(enabled = false, style = StartupAnimationStyle.CRIMSON_PULSE)
        )
        val encoded = json.encodeToString(LuminaBackupV1(settings = snapshot))
        val decoded = json.decodeFromString<LuminaBackupV1>(encoded)
        assertEquals(PlayerButtonShape.ROUNDED_SQUARE, decoded.settings.videoPlayerCustomization.buttonStyle.shape)
        assertEquals(7f, decoded.settings.videoPlayerCustomization.seekBarStyle.trackThicknessDp, 0.01f)
        assertFalse(decoded.settings.videoPlayerCustomization.showVideoTitleInTopBar)
        assertFalse(decoded.settings.startupAnimation.enabled)
        assertEquals(StartupAnimationStyle.CRIMSON_PULSE, decoded.settings.startupAnimation.style)
    }

    @Test
    fun mediaCatalogDiff_incrementalSyncPreservesSafAndUnpermittedTypes() {
        val v1 = MediaItemModel(
            id = 1L,
            mediaKey = "video:1",
            contentUri = "content://media/external/video/media/1",
            type = MediaType.VIDEO,
            title = "Clip One",
            displayName = "clip1.mp4",
            sizeBytes = 1024L,
            durationMs = 15_000L
        )
        val v2 = v1.copy(id = 2L, mediaKey = "video:2", contentUri = "content://media/external/video/media/2", title = "Clip Two")
        val a1 = MediaItemModel(
            id = 10L,
            mediaKey = "audio:10",
            contentUri = "content://media/external/audio/media/10",
            type = MediaType.AUDIO,
            title = "Track Ten",
            displayName = "track10.mp3"
        )
        val saf = v1.copy(id = 99L, mediaKey = "saf:content://doc/99", contentUri = "content://doc/99", title = "Picked File")

        val initialDiff = MediaCatalogDiff.compute(
            existing = emptyList(),
            scanned = listOf(v1, a1),
            hasVideoPermission = true,
            hasAudioPermission = true
        )
        assertEquals(2, initialDiff.addedCount)
        assertEquals(0, initialDiff.removedCount)

        val existingEntities = listOf(v1.toCatalogEntity(), v2.toCatalogEntity(), a1.toCatalogEntity(), saf.toCatalogEntity())

        // No-op re-scan produces zero writes
        val noop = MediaCatalogDiff.compute(
            existing = existingEntities,
            scanned = listOf(v1, v2, a1),
            hasVideoPermission = true,
            hasAudioPermission = true
        )
        assertFalse(noop.hasChanges)

        // Update v1 title, remove v2, deny audio permission (so a1 is NOT deleted!), saf is preserved
        val v1Edited = v1.copy(title = "Clip One Renamed")
        val incremental = MediaCatalogDiff.compute(
            existing = existingEntities,
            scanned = listOf(v1Edited),
            hasVideoPermission = true,
            hasAudioPermission = false
        )
        assertEquals(0, incremental.addedCount)
        assertEquals(1, incremental.updatedCount)
        assertEquals(listOf("video:2"), incremental.deleteKeys)
        assertEquals("Clip One Renamed", incremental.upserts.single().title)
    }
}
