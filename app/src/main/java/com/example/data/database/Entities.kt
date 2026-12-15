package com.example.data.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.MediaItemModel
import com.example.domain.model.MediaType

@Entity(
    tableName = "media_catalog",
    indices = [
        Index(value = ["type"], name = "index_media_catalog_type"),
        Index(value = ["dateAddedSec"], name = "index_media_catalog_dateAddedSec"),
        Index(value = ["folderName"], name = "index_media_catalog_folderName")
    ]
)
data class MediaCatalogEntity(
    @PrimaryKey val mediaKey: String,
    val id: Long,
    val contentUri: String,
    val type: String,
    val title: String,
    val displayName: String,
    val artist: String = "",
    val album: String = "",
    val albumId: Long = 0L,
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val dateAddedSec: Long = 0L,
    val folderName: String = "Internal",
    val folderPath: String = "",
    val mimeType: String = "",
    val lastSyncedAtMs: Long = 0L
) {
    fun toDomainModel(): MediaItemModel = MediaItemModel(
        id = id,
        mediaKey = mediaKey,
        contentUri = contentUri,
        type = if (type == MediaType.AUDIO.name) MediaType.AUDIO else MediaType.VIDEO,
        title = title,
        displayName = displayName,
        artist = artist,
        album = album,
        albumId = albumId,
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        width = width,
        height = height,
        dateAddedSec = dateAddedSec,
        folderName = folderName,
        folderPath = folderPath,
        mimeType = mimeType
    )

    fun hasSameMetadataAs(other: MediaCatalogEntity): Boolean {
        return id == other.id &&
            contentUri == other.contentUri &&
            type == other.type &&
            title == other.title &&
            displayName == other.displayName &&
            artist == other.artist &&
            album == other.album &&
            albumId == other.albumId &&
            durationMs == other.durationMs &&
            sizeBytes == other.sizeBytes &&
            width == other.width &&
            height == other.height &&
            dateAddedSec == other.dateAddedSec &&
            folderName == other.folderName &&
            folderPath == other.folderPath &&
            mimeType == other.mimeType
    }
}

fun MediaItemModel.toCatalogEntity(syncedAtMs: Long = System.currentTimeMillis()): MediaCatalogEntity =
    MediaCatalogEntity(
        mediaKey = mediaKey,
        id = id,
        contentUri = contentUri,
        type = type.name,
        title = title,
        displayName = displayName,
        artist = artist,
        album = album,
        albumId = albumId,
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        width = width,
        height = height,
        dateAddedSec = dateAddedSec,
        folderName = folderName,
        folderPath = folderPath,
        mimeType = mimeType,
        lastSyncedAtMs = syncedAtMs
    )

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
