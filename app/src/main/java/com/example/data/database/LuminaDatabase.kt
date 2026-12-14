package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        MediaStateEntity::class,
        PlaylistEntity::class,
        PlaylistItemEntity::class,
        CustomThemeEntity::class,
        DownloadedSubtitleEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LuminaDatabase : RoomDatabase() {
    abstract fun luminaDao(): LuminaDao

    companion object {
        @Volatile
        private var instance: LuminaDatabase? = null

        fun getInstance(context: Context): LuminaDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LuminaDatabase::class.java,
                    "lumina_media.db"
                ).build().also { instance = it }
            }
        }
    }
}
