package com.example

import com.example.domain.model.AudioModePreferences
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
import com.example.domain.model.MiniPlayerAlignment
import com.example.domain.model.MiniPlayerConfig
import com.example.domain.model.MiniPlayerGeometry
import com.example.domain.model.MiniPlayerLayoutMode
import com.example.domain.model.MiniPlayerSizePreset
import com.example.domain.model.PlaybackActionBarConfig
import com.example.domain.model.PlaybackActionId
import com.example.domain.model.PlayerOrientationMode
import com.example.domain.model.PlayerPreferences
import com.example.domain.model.formatDurationMs
import com.example.domain.model.formatFileSize
import com.example.gestures.effectiveSwipeDistancePx
import com.example.gestures.effectiveThresholdPx
import com.example.gestures.matches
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
            <i>Hello Lumina</i>

            2
            00:00:05,500 --> 00:00:08,000
            Second line
        """.trimIndent()
        val srtCues = SubtitleCueParser.parse(srt, "srt")
        assertEquals(2, srtCues.size)
        assertEquals("Hello Lumina", srtCues[0].text)
        assertEquals("Hello Lumina", SubtitleCueParser.findActiveCueText(srtCues, 2000L, 0L))
        assertNull(SubtitleCueParser.findActiveCueText(srtCues, 2000L, 1500L))
        assertEquals("Hello Lumina", SubtitleCueParser.findActiveCueText(srtCues, 3000L, 1500L))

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
                miniPlayer = MiniPlayerConfig(
                    layoutMode = MiniPlayerLayoutMode.EXPANDED,
                    widthFraction = 0.88f,
                    autoHideDelayMs = 1500L,
                    sizePreset = MiniPlayerSizePreset.LARGE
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
        assertEquals(MiniPlayerLayoutMode.EXPANDED, decoded.settings.miniPlayer.layoutMode)
        assertEquals(0.88f, decoded.settings.miniPlayer.widthFraction, 0.001f)
        assertEquals(1500L, decoded.settings.miniPlayer.autoHideDelayMs)
        assertEquals(MiniPlayerSizePreset.LARGE, decoded.settings.miniPlayer.sizePreset)
        assertTrue(PlaybackActionId.DISLIKE in decoded.settings.actionBar.disabledActions)
        assertEquals(
            2.5f,
            decoded.settings.gestures.resolve(GestureId.VIDEO_LONG_PRESS).longPressSpeedMultiplier,
            0.001f
        )
    }

    @Test
    fun legacySettingsJson_decodesSafelyWithDefaultNewFields() {
        val legacyMiniJson = """{"sizeScale":1.05,"heightDp":74.0,"cornerRadiusDp":18.0}"""
        val decodedMini = json.decodeFromString<MiniPlayerConfig>(legacyMiniJson)
        assertEquals(1.05f, decodedMini.sizeScale, 0.001f)
        assertEquals(0.96f, decodedMini.widthFraction, 0.001f)
        assertEquals(MiniPlayerLayoutMode.COMPACT, decodedMini.layoutMode)
        assertFalse(decodedMini.crossAppOverlayEnabled)
        assertTrue(decodedMini.autoHideControlsEnabled)
        assertEquals(1300L, decodedMini.autoHideDelayMs)
        assertEquals(1300L, decodedMini.resolvedAutoHideDelayMs())
        assertEquals(MiniPlayerSizePreset.MEDIUM, decodedMini.sizePreset)

        val legacyAudioJson = """{"rotatingArtwork":false,"ambientBackdrop":true}"""
        val decodedAudio = json.decodeFromString<AudioModePreferences>(legacyAudioJson)
        assertFalse(decodedAudio.rotatingArtwork)
        assertTrue(decodedAudio.miniPlayerShowArtwork)
        assertEquals(72f, decodedAudio.miniPlayerHeightDp, 0.01f)
        assertTrue(decodedAudio.miniPlayerAutoHideControls)
        assertEquals(1300L, decodedAudio.miniPlayerAutoHideDelayMs)
        assertEquals(0.94f, decodedAudio.miniPlayerWidthFraction, 0.001f)
    }

    @Test
    fun playerPreferencesAndMiniPlayerDefaults_strictlyEnforcePortraitAnd1300MsAutoHide() {
        val playerPrefs = PlayerPreferences()
        assertEquals(PlayerOrientationMode.PORTRAIT, playerPrefs.preferredOrientation)
        assertFalse(playerPrefs.rememberOrientationPreference)

        val miniConfig = MiniPlayerConfig()
        assertTrue(miniConfig.autoHideControlsEnabled)
        assertEquals(1300L, miniConfig.autoHideDelayMs)
        assertEquals(1300L, miniConfig.resolvedAutoHideDelayMs())
        assertEquals(500L, miniConfig.copy(autoHideDelayMs = 100L).resolvedAutoHideDelayMs())
        assertEquals(10_000L, miniConfig.copy(autoHideDelayMs = 30_000L).resolvedAutoHideDelayMs())

        val audioPrefs = AudioModePreferences()
        assertTrue(audioPrefs.miniPlayerAutoHideControls)
        assertEquals(1300L, audioPrefs.miniPlayerAutoHideDelayMs)
    }

    @Test
    fun miniPlayerGeometry_clampsAspectLockedSizes_snapsEdges_andRespectsSmallContainers() {
        val config = MiniPlayerConfig(
            minWidthDp = 156f,
            maxWidthDp = 380f,
            minHeightDp = 96f,
            maxHeightDp = 310f,
            aspectRatioLocked = true,
            edgeMarginDp = 12f
        )

        val (lockedW, lockedH) = MiniPlayerGeometry.clampSize(
            desiredWidthDp = 320f,
            desiredHeightDp = 180f,
            config = config,
            maxAvailableWidthDp = 412f,
            maxAvailableHeightDp = 820f,
            videoAspectRatio = 16f / 9f
        )
        assertEquals(16f / 9f, lockedW / lockedH, 0.05f)

        val (freeW, freeH) = MiniPlayerGeometry.clampSize(
            desiredWidthDp = 240f,
            desiredHeightDp = 210f,
            config = config.copy(aspectRatioLocked = false),
            maxAvailableWidthDp = 412f,
            maxAvailableHeightDp = 820f,
            videoAspectRatio = 16f / 9f
        )
        assertEquals(240f, freeW, 0.01f)
        assertEquals(210f, freeH, 0.01f)

        // Small preview container should clamp cleanly inside available bounds
        val bounds = MiniPlayerGeometry.resolveInitialBounds(
            config = config.copy(
                sizePreset = MiniPlayerSizePreset.EXTRA_LARGE,
                alignmentPreset = MiniPlayerAlignment.BOTTOM_RIGHT,
                rememberLastPosition = false
            ),
            containerWidthDp = 300f,
            containerHeightDp = 200f,
            topSafeDp = 8f,
            bottomSafeDp = 8f,
            videoAspectRatio = 16f / 9f
        )
        assertTrue(bounds.widthDp <= 300f - 24f + 0.1f)
        assertTrue(bounds.heightDp <= 184f)
        assertTrue(bounds.offsetXDp >= 12f)
        assertTrue(bounds.offsetYDp >= 20f)

        val (snappedLeftX, _) = MiniPlayerGeometry.clampPosition(
            xDp = 42f,
            yDp = 120f,
            widthDp = 220f,
            heightDp = 128f,
            config = config,
            containerWidthDp = 412f,
            containerHeightDp = 892f,
            topSafeDp = 32f,
            bottomSafeDp = 88f,
            snapToEdge = true
        )
        assertEquals(12f, snappedLeftX, 0.01f)

        val (snappedRightX, clampedY) = MiniPlayerGeometry.clampPosition(
            xDp = 250f,
            yDp = 999f,
            widthDp = 220f,
            heightDp = 128f,
            config = config,
            containerWidthDp = 412f,
            containerHeightDp = 892f,
            topSafeDp = 32f,
            bottomSafeDp = 88f,
            snapToEdge = true
        )
        assertEquals(412f - 220f - 12f, snappedRightX, 0.01f)
        assertEquals(892f - 88f - 128f - 12f, clampedY, 0.01f)
    }

    @Test
    fun gestureConfigAndConflictDetector_detectAndFixOverlaps_andCheckZones() {
        val defaults = GesturePreferencesConfig()
        assertTrue(defaults.masterEnabled)
        assertTrue(GestureConflictDetector.detectConflicts(defaults).isEmpty())

        // Create duplicate single-tap & double-tap center plus overly low horizontal threshold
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

        // Verify zone matching & density-scaled thresholds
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
        val current = items[1] // video:2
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
        // Original playback progress on the model stays untouched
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
    fun themePresets_allSevenBuiltInPresetsHaveDistinctConfigurations() {
        val builtIn = GlassThemePreset.entries.filter { it != GlassThemePreset.CUSTOM }
        assertEquals(7, builtIn.size)
        val configs = builtIn.map { GlassThemeConfig.fromPreset(it) }
        assertEquals(7, configs.map { it.id }.distinct().size)
        assertTrue(configs.first { it.preset == GlassThemePreset.CRYSTAL_LIGHT }.isLight)
        assertFalse(configs.first { it.preset == GlassThemePreset.MIDNIGHT_GLASS }.isLight)
    }
}
