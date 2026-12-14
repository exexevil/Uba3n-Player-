package com.example.data.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "media_states")
data class MediaStateEntity(
    @PrimaryKey val mediaKey: String,
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false,
    val isLiked: Boolean = false,
    val isDisliked: Boolean = false,
    val playbackPositionMs: Long = 0L,
    val lastPlayedAt: Long = 0L,
    val playCount: Int = 0
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_items",
    primaryKeys = ["playlistId", "mediaKey"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("playlistId")]
)
data class PlaylistItemEntity(
    val playlistId: Long,
    val mediaKey: String,
    val position: Int,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_themes")
data class CustomThemeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val configJson: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "downloaded_subtitles")
data class DownloadedSubtitleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val mediaKey: String,
    val title: String,
    val language: String,
    val releaseName: String,
    val localFilePath: String,
    val downloadedAt: Long = System.currentTimeMillis()
)
