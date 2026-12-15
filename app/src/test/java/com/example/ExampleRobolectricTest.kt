package com.example

import android.content.Context
import android.graphics.drawable.LayerDrawable
import androidx.core.content.ContextCompat
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.backup.BackupManager
import com.example.data.database.LuminaDatabase
import com.example.data.database.toCatalogEntity
import com.example.data.preferences.SettingsRepository
import com.example.domain.model.AppIconVariant
import com.example.domain.model.MediaItemModel
import com.example.domain.model.MediaType
import com.example.domain.model.PlayerButtonShape
import com.example.domain.model.StartupAnimationConfig
import com.example.domain.model.StartupAnimationStyle
import com.example.domain.model.VideoPlayerActionId
import com.example.domain.model.VideoPlayerCustomizationConfig
import com.example.ui.settings.AppIconApplyResult
import com.example.ui.settings.AppIconManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("𝑫𝒊𝒂𝒃𝒍𝒐", appName)
    }

    @Test
    fun `appIconManager manifest aliases and preview drawables are safe and never LayerDrawable`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        AppIconVariant.entries.forEach { variant ->
            assertTrue(
                "Manifest alias missing for ${variant.name}",
                AppIconManager.hasDeclaredAlias(context, variant)
            )
            val spec = AppIconManager.previewSpec(variant)
            val (bgRes, fgRes) = AppIconManager.previewDrawableRes(variant)
            assertEquals(spec.backgroundRes, bgRes)
            assertEquals(spec.foregroundRes, fgRes)
            val bgDrawable = ContextCompat.getDrawable(context, bgRes)
            val fgDrawable = ContextCompat.getDrawable(context, fgRes)
            assertNotNull("Background preview drawable null for ${variant.name}", bgDrawable)
            assertNotNull("Foreground preview drawable null for ${variant.name}", fgDrawable)
            assertFalse(
                "Background preview drawable must not be LayerDrawable",
                bgDrawable is LayerDrawable
            )
            assertFalse(
                "Foreground preview drawable must not be LayerDrawable (<layer-list> breaks Compose painterResource)",
                fgDrawable is LayerDrawable
            )
        }

        val applyResult = AppIconManager.applyIconVariant(context, AppIconVariant.CRIMSON_NEON)
        assertTrue(applyResult is AppIconApplyResult.Success)
        assertEquals(AppIconVariant.CRIMSON_NEON, AppIconManager.getActiveVariant(context))
    }

    @Test
    fun `room database migration 1 to 2 preserves v1 user data and supports media catalog`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = File(context.cacheDir, "migration_test_${System.nanoTime()}.db")
        if (dbFile.exists()) dbFile.delete()

        // Create authentic Version 1 SQLite database and insert existing user records
        val v1Config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbFile.absolutePath)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `media_states` (
                            `mediaKey` TEXT NOT NULL,
                            `isFavorite` INTEGER NOT NULL,
                            `isHidden` INTEGER NOT NULL,
                            `isLiked` INTEGER NOT NULL,
                            `isDisliked` INTEGER NOT NULL,
                            `playbackPositionMs` INTEGER NOT NULL,
                            `lastPlayedAt` INTEGER NOT NULL,
                            `playCount` INTEGER NOT NULL,
                            PRIMARY KEY(`mediaKey`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `playlists` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `name` TEXT NOT NULL,
                            `createdAt` INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `playlist_items` (
                            `playlistId` INTEGER NOT NULL,
                            `mediaKey` TEXT NOT NULL,
                            `position` INTEGER NOT NULL,
                            `addedAt` INTEGER NOT NULL,
                            PRIMARY KEY(`playlistId`, `mediaKey`),
                            FOREIGN KEY(`playlistId`) REFERENCES `playlists`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                        )
                        """.trimIndent()
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_playlist_items_playlistId` ON `playlist_items` (`playlistId`)")
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `custom_themes` (
                            `id` TEXT NOT NULL,
                            `name` TEXT NOT NULL,
                            `configJson` TEXT NOT NULL,
                            `updatedAt` INTEGER NOT NULL,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `downloaded_subtitles` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `mediaKey` TEXT NOT NULL,
                            `title` TEXT NOT NULL,
                            `language` TEXT NOT NULL,
                            `releaseName` TEXT NOT NULL,
                            `localFilePath` TEXT NOT NULL,
                            `downloadedAt` INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL("INSERT INTO `media_states` VALUES ('video:7', 1, 0, 1, 0, 42000, 123456, 3)")
                    db.execSQL("INSERT INTO `playlists` (`id`, `name`, `createdAt`) VALUES (10, 'Favorites Night', 1000)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        FrameworkSQLiteOpenHelperFactory().create(v1Config).writableDatabase.close()

        // Open with Room v2 + MIGRATION_1_2 and verify schema validation & preserved v1 rows
        val migratedDb = Room.databaseBuilder(context, LuminaDatabase::class.java, dbFile.absolutePath)
            .addMigrations(LuminaDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()

        try {
            val dao = migratedDb.luminaDao()
            val preservedState = dao.getMediaState("video:7")
            assertNotNull(preservedState)
            assertTrue(preservedState!!.isFavorite)
            assertEquals(42000L, preservedState.playbackPositionMs)

            val playlists = dao.getPlaylistsOnce()
            assertEquals(1, playlists.size)
            assertEquals("Favorites Night", playlists.first().name)

            val sampleVideo = MediaItemModel(
                id = 7L,
                mediaKey = "video:7",
                contentUri = "content://media/external/video/media/7",
                type = MediaType.VIDEO,
                title = "Migrated Clip",
                displayName = "migrated.mp4",
                durationMs = 95_000L
            )
            dao.applyCatalogDiff(listOf(sampleVideo.toCatalogEntity()), emptyList())
            val videos = dao.observeMediaCatalogByType(MediaType.VIDEO.name).first()
            assertEquals(1, videos.size)
            assertEquals("Migrated Clip", videos.first().title)
        } finally {
            migratedDb.close()
            dbFile.delete()
        }
    }

    @Test
    fun `settingsRepository and backupManager round-trip player customization and startup config`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LuminaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val settingsRepo = SettingsRepository(context)
            val backupManager = BackupManager(context, settingsRepo, db.luminaDao())

            val customPlayer = VideoPlayerCustomizationConfig().let {
                it.copy(
                    buttonStyle = it.buttonStyle.copy(shape = PlayerButtonShape.PILL, buttonSizeDp = 42f),
                    autoHide = it.autoHide.copy(delayMs = 2100L),
                    speedPresets = listOf(0.5f, 1.0f, 1.5f, 2.5f)
                ).withUpdatedItem(VideoPlayerActionId.SHUFFLE) { action -> action.copy(visible = true) }
            }
            val customStartup = StartupAnimationConfig(enabled = false, style = StartupAnimationStyle.MINIMAL_FADE)

            settingsRepo.updateVideoPlayerCustomization(customPlayer)
            settingsRepo.updateStartupAnimation(customStartup)

            val rawBackup = backupManager.encodeBackupToJson()
            val parsed = backupManager.validateBackupJson(rawBackup)

            // Reset settings, then restore from backup
            settingsRepo.updateVideoPlayerCustomization(VideoPlayerCustomizationConfig())
            settingsRepo.updateStartupAnimation(StartupAnimationConfig())
            backupManager.applyRestore(parsed).getOrThrow()

            val restored = settingsRepo.settingsFlow.first()
            assertEquals(PlayerButtonShape.PILL, restored.videoPlayerCustomization.buttonStyle.shape)
            assertEquals(2100L, restored.videoPlayerCustomization.autoHide.delayMs)
            assertEquals(listOf(0.5f, 1.0f, 1.5f, 2.5f), restored.videoPlayerCustomization.resolvedSpeedPresets())
            assertFalse(restored.startupAnimation.enabled)
            assertEquals(StartupAnimationStyle.MINIMAL_FADE, restored.startupAnimation.style)
        } finally {
            db.close()
        }
    }
}
