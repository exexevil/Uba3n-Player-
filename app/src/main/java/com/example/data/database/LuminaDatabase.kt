package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        MediaCatalogEntity::class,
        MediaStateEntity::class,
        PlaylistEntity::class,
        PlaylistItemEntity::class,
        CustomThemeEntity::class,
        DownloadedSubtitleEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class LuminaDatabase : RoomDatabase() {
    abstract fun luminaDao(): LuminaDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `media_catalog` (
                        `mediaKey` TEXT NOT NULL,
                        `id` INTEGER NOT NULL,
                        `contentUri` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `artist` TEXT NOT NULL,
                        `album` TEXT NOT NULL,
                        `albumId` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `sizeBytes` INTEGER NOT NULL,
                        `width` INTEGER NOT NULL,
                        `height` INTEGER NOT NULL,
                        `dateAddedSec` INTEGER NOT NULL,
                        `folderName` TEXT NOT NULL,
                        `folderPath` TEXT NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `lastSyncedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`mediaKey`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_media_catalog_type` ON `media_catalog` (`type`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_media_catalog_dateAddedSec` ON `media_catalog` (`dateAddedSec`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_media_catalog_folderName` ON `media_catalog` (`folderName`)"
                )
            }
        }

        @Volatile
        private var instance: LuminaDatabase? = null

        fun getInstance(context: Context): LuminaDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LuminaDatabase::class.java,
                    "lumina_media.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
