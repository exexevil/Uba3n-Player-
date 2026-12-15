package com.example

import com.example.domain.model.GestureAction
import com.example.domain.model.GestureConflictDetector
import com.example.domain.model.GestureId
import com.example.domain.model.GesturePreferencesConfig
import com.example.domain.model.LibraryFilter
import com.example.domain.model.LibraryPreferences
import com.example.domain.model.LuminaBackupV1
import com.example.domain.model.LuminaSettingsSnapshot
import com.example.domain.model.MediaItemModel
import com.example.domain.model.MediaSortOption
import com.example.domain.model.MediaType
import com.example.domain.model.SystemUiPreferences
import com.example.gestures.VideoMinimizeGestureMath
import com.example.ui.sortMedia
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpgradeFeaturesUnitTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun libraryFilter_orderAndLabelsMatchYoutubeStyleRedesign() {
        assertEquals(
            listOf(
                LibraryFilter.ALL,
                LibraryFilter.CONTINUE_WATCHING,
                LibraryFilter.RECENTLY_PLAYED,
                LibraryFilter.FAVORITES,
                LibraryFilter.WATCH_HISTORY,
                LibraryFilter.FOLDERS
            ),
            LibraryFilter.entries
        )
        assertEquals(
            listOf("All", "Continue Watching", "Recently Played", "Favorites", "Watch History", "Folders"),
            LibraryFilter.entries.map { it.label }
        )
    }

    @Test
    fun legacyBackupJson_defaultsSystemUiAndExtendedLibraryPreferencesSafely() {
        val legacyJson = """
            {
              "formatVersion": 1,
              "settings": {
                "libraryPrefs": {
                  "compactCards": true,
                  "showFileSize": false
                }
              }
            }
        """.trimIndent()
        val decoded = json.decodeFromString<LuminaBackupV1>(legacyJson)
        assertTrue(decoded.settings.systemUiPrefs.showSystemStatusBar)
        assertTrue(decoded.settings.libraryPrefs.compactCards)
        assertFalse(decoded.settings.libraryPrefs.showFileSize)
        assertEquals(MediaSortOption.DATE_DESC, decoded.settings.libraryPrefs.defaultSortOption)
        assertEquals(22f, decoded.settings.libraryPrefs.cardCornerRadiusDp, 0.01f)
        assertTrue(decoded.settings.libraryPrefs.showThumbnailDuration)
        assertTrue(decoded.settings.libraryPrefs.showThumbnailProgress)
        assertTrue(decoded.settings.libraryPrefs.ambientHeaderLighting)
    }

    @Test
    fun backupPayload_roundTripsSystemUiAndExtendedLibraryPreferences() {
        val snapshot = LuminaSettingsSnapshot(
            libraryPrefs = LibraryPreferences(
                compactCards = true,
                showDateInfo = false,
                showFileSize = false,
                showResolution = false,
                autoScanOnLaunch = false,
                defaultSortOption = MediaSortOption.DURATION_DESC,
                cardCornerRadiusDp = 16f,
                showThumbnailDuration = false,
                showThumbnailProgress = false,
                ambientHeaderLighting = false
            ),
            systemUiPrefs = SystemUiPreferences(showSystemStatusBar = false)
        )
        val encoded = json.encodeToString(LuminaBackupV1(settings = snapshot))
        val decoded = json.decodeFromString<LuminaBackupV1>(encoded)
        assertFalse(decoded.settings.systemUiPrefs.showSystemStatusBar)
        assertEquals(MediaSortOption.DURATION_DESC, decoded.settings.libraryPrefs.defaultSortOption)
        assertEquals(16f, decoded.settings.libraryPrefs.cardCornerRadiusDp, 0.01f)
        assertFalse(decoded.settings.libraryPrefs.showThumbnailDuration)
        assertFalse(decoded.settings.libraryPrefs.showThumbnailProgress)
        assertFalse(decoded.settings.libraryPrefs.ambientHeaderLighting)
    }

    @Test
    fun sortMedia_ordersCorrectlyAcrossAllSortOptions() {
        val alpha = MediaItemModel(
            id = 1L,
            mediaKey = "v1",
            contentUri = "content://v1",
            type = MediaType.VIDEO,
            title = "Alpha",
            displayName = "alpha.mp4",
            durationMs = 10_000L,
            sizeBytes = 5_000L,
            dateAddedSec = 100L,
            lastPlayedAt = 300L
        )
        val beta = alpha.copy(
            id = 2L,
            mediaKey = "v2",
            title = "Beta",
            durationMs = 60_000L,
            sizeBytes = 1_000L,
            dateAddedSec = 300L,
            lastPlayedAt = 100L
        )
        val gamma = alpha.copy(
            id = 3L,
            mediaKey = "v3",
            title = "Gamma",
            durationMs = 30_000L,
            sizeBytes = 9_000L,
            dateAddedSec = 200L,
            lastPlayedAt = 500L
        )
        val input = listOf(gamma, alpha, beta)

        assertEquals(listOf("v1", "v2", "v3"), sortMedia(input, MediaSortOption.NAME_ASC).map { it.mediaKey })
        assertEquals(listOf("v2", "v3", "v1"), sortMedia(input, MediaSortOption.DATE_DESC).map { it.mediaKey })
        assertEquals(listOf("v2", "v3", "v1"), sortMedia(input, MediaSortOption.DURATION_DESC).map { it.mediaKey })
        assertEquals(listOf("v3", "v1", "v2"), sortMedia(input, MediaSortOption.SIZE_DESC).map { it.mediaKey })
        assertEquals(listOf("v3", "v1", "v2"), sortMedia(input, MediaSortOption.RECENTLY_PLAYED).map { it.mediaKey })
    }

    @Test
    fun videoMinimizeGestureMath_computesProgressAndCommitRulesAccurately() {
        assertEquals(0f, VideoMinimizeGestureMath.computeDragProgress(-40f, 2000f), 0.001f)
        assertEquals(0f, VideoMinimizeGestureMath.computeDragProgress(100f, 0f), 0.001f)
        assertEquals(0.5f, VideoMinimizeGestureMath.computeDragProgress(440f, 2000f), 0.01f)
        assertEquals(1f, VideoMinimizeGestureMath.computeDragProgress(2000f, 2000f), 0.001f)

        assertFalse(
            VideoMinimizeGestureMath.shouldCommitMinimize(
                totalDyPx = -20f,
                velocityYPxPerSec = 1200f,
                thresholdPx = 80f,
                containerHeightPx = 1000f
            )
        )
        assertFalse(
            VideoMinimizeGestureMath.shouldCommitMinimize(
                totalDyPx = 60f,
                velocityYPxPerSec = 150f,
                thresholdPx = 100f,
                containerHeightPx = 1000f
            )
        )
        assertTrue(
            VideoMinimizeGestureMath.shouldCommitMinimize(
                totalDyPx = 180f,
                velocityYPxPerSec = 50f,
                thresholdPx = 80f,
                containerHeightPx = 1000f
            )
        )
        assertTrue(
            VideoMinimizeGestureMath.shouldCommitMinimize(
                totalDyPx = 30f,
                velocityYPxPerSec = 800f,
                thresholdPx = 80f,
                containerHeightPx = 1000f
            )
        )
    }

    @Test
    fun gestureConfig_supportsEnterPipAndMinimizeToMiniPlayerOnSwipeDownWithoutConflicts() {
        val swipeDownAllowed = GestureId.VIDEO_SWIPE_DOWN.allowedActions
        assertTrue(GestureAction.MINIMIZE_TO_MINI_PLAYER in swipeDownAllowed)
        assertTrue(GestureAction.ENTER_PIP in swipeDownAllowed)

        val defaults = GesturePreferencesConfig()
        assertEquals(
            GestureAction.EXIT_FULLSCREEN,
            defaults.resolve(GestureId.VIDEO_SWIPE_DOWN).action
        )
        val withMinimizeSwipe = defaults.withUpdatedRule(
            GestureId.VIDEO_SWIPE_DOWN,
            defaults.resolve(GestureId.VIDEO_SWIPE_DOWN).copy(action = GestureAction.MINIMIZE_TO_MINI_PLAYER)
        )
        assertEquals(GestureAction.MINIMIZE_TO_MINI_PLAYER, withMinimizeSwipe.resolve(GestureId.VIDEO_SWIPE_DOWN).action)
        assertTrue(GestureConflictDetector.detectConflicts(withMinimizeSwipe).isEmpty())

        val withPipSwipe = defaults.withUpdatedRule(
            GestureId.VIDEO_SWIPE_DOWN,
            defaults.resolve(GestureId.VIDEO_SWIPE_DOWN).copy(action = GestureAction.ENTER_PIP)
        )
        assertEquals(GestureAction.ENTER_PIP, withPipSwipe.resolve(GestureId.VIDEO_SWIPE_DOWN).action)
        assertTrue(GestureConflictDetector.detectConflicts(withPipSwipe).isEmpty())
    }
}
