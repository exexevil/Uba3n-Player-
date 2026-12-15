package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.backup.BackupManager
import com.example.data.database.LuminaDatabase
import com.example.data.mediastore.MediaStoreRepository
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.MediaLibraryRepository
import com.example.domain.model.LibraryPreferences
import com.example.domain.model.MediaItemModel
import com.example.domain.model.MediaSortOption
import com.example.domain.model.MediaType
import com.example.domain.model.SystemUiPreferences
import com.example.playback.PlaybackController
import com.example.playback.PlayerDisplayMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpgradeFeaturesRobolectricTest {

    @Test
    fun `settingsRepository and backupManager persist systemUiPrefs and extended libraryPrefs`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LuminaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val settingsRepo = SettingsRepository(context)
            val backupManager = BackupManager(context, settingsRepo, db.luminaDao())

            val customLib = LibraryPreferences(
                compactCards = true,
                showDateInfo = false,
                showFileSize = false,
                showResolution = false,
                autoScanOnLaunch = false,
                defaultSortOption = MediaSortOption.NAME_ASC,
                cardCornerRadiusDp = 14f,
                showThumbnailDuration = false,
                showThumbnailProgress = false,
                ambientHeaderLighting = false
            )
            val customSystemUi = SystemUiPreferences(showSystemStatusBar = false)

            settingsRepo.updateLibraryPrefs(customLib)
            settingsRepo.updateSystemUiPrefs(customSystemUi)

            val rawBackup = backupManager.encodeBackupToJson()
            val parsed = backupManager.validateBackupJson(rawBackup)

            settingsRepo.updateLibraryPrefs(LibraryPreferences())
            settingsRepo.updateSystemUiPrefs(SystemUiPreferences())
            backupManager.applyRestore(parsed).getOrThrow()

            val restored = settingsRepo.settingsFlow.first()
            assertFalse(restored.systemUiPrefs.showSystemStatusBar)
            assertEquals(MediaSortOption.NAME_ASC, restored.libraryPrefs.defaultSortOption)
            assertEquals(14f, restored.libraryPrefs.cardCornerRadiusDp, 0.01f)
            assertFalse(restored.libraryPrefs.showThumbnailDuration)
            assertFalse(restored.libraryPrefs.showThumbnailProgress)
            assertFalse(restored.libraryPrefs.ambientHeaderLighting)
            assertTrue(restored.libraryPrefs.compactCards)
        } finally {
            db.close()
        }
    }

    @Test
    fun `playbackController transitions cleanly across minimize and system PiP return or dismiss`() = runTest(UnconfinedTestDispatcher()) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LuminaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val mediaStoreRepo = MediaStoreRepository(context)
            val libraryRepo = MediaLibraryRepository(mediaStoreRepo, db.luminaDao())
            val settingsRepo = SettingsRepository(context)
            val playbackController = PlaybackController(
                context = context,
                libraryRepository = libraryRepo,
                scope = backgroundScope,
                settingsRepository = settingsRepo
            )

            val video = MediaItemModel(
                id = 77L,
                mediaKey = "video:77",
                contentUri = "content://media/external/video/media/77",
                type = MediaType.VIDEO,
                title = "Diablo Demo Clip",
                displayName = "diablo_demo.mp4",
                durationMs = 120_000L
            )

            playbackController.playFromLibrary(video, listOf(video), openAsAudioMode = false)
            assertEquals(PlayerDisplayMode.FULL_VIDEO, playbackController.state.value.displayMode)
            assertNotNull(playbackController.state.value.currentItem)

            playbackController.setFullscreen(true)
            playbackController.minimizeToMiniPlayer()
            assertEquals(PlayerDisplayMode.MINI_PLAYER, playbackController.state.value.displayMode)
            assertFalse(playbackController.state.value.isFullscreen)
            assertFalse(playbackController.state.value.preferAudioModeOnExpand)
            assertEquals("video:77", playbackController.state.value.currentItem?.mediaKey)

            playbackController.expandFromMiniPlayer()
            assertEquals(PlayerDisplayMode.FULL_VIDEO, playbackController.state.value.displayMode)

            playbackController.setFullscreen(true)
            playbackController.onReturnedFromSystemPip()
            assertEquals(PlayerDisplayMode.MINI_PLAYER, playbackController.state.value.displayMode)
            assertFalse(playbackController.state.value.isFullscreen)
            assertEquals("video:77", playbackController.state.value.currentItem?.mediaKey)

            playbackController.onSystemPipDismissed()
            assertEquals(PlayerDisplayMode.HIDDEN, playbackController.state.value.displayMode)
            assertFalse(playbackController.state.value.isPlaying)
        } finally {
            db.close()
        }
    }
}
