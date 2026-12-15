package com.example.domain.model

import kotlinx.serialization.Serializable
import java.util.Locale

@Serializable
enum class MediaType {
    VIDEO,
    AUDIO
}

@Serializable
data class MediaItemModel(
    val id: Long,
    val mediaKey: String,
    val contentUri: String,
    val type: MediaType,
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
    val folderName: String = "Device",
    val folderPath: String = "",
    val mimeType: String = "",
    val playbackPositionMs: Long = 0L,
    val lastPlayedAt: Long = 0L,
    val playCount: Int = 0,
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false,
    val isLiked: Boolean = false,
    val isDisliked: Boolean = false
) {
    val progressFraction: Float
        get() = if (durationMs > 0L && playbackPositionMs > 0L) {
            (playbackPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val resolutionLabel: String?
        get() = if (width > 0 && height > 0) {
            when {
                height >= 2160 || width >= 3840 -> "4K"
                height >= 1440 || width >= 2560 -> "2K"
                height >= 1080 || width >= 1920 -> "1080p"
                height >= 720 || width >= 1280 -> "720p"
                else -> "${width}×${height}"
            }
        } else {
            null
        }

    val formattedDuration: String
        get() = formatDurationMs(durationMs)

    val formattedSize: String
        get() = formatFileSize(sizeBytes)
}

fun formatDurationMs(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSeconds = ms / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
        else -> "$bytes B"
    }
}

@Serializable
enum class MediaSortOption(val label: String) {
    NAME_ASC("Name (A–Z)"),
    DATE_DESC("Date Added"),
    DURATION_DESC("Duration"),
    SIZE_DESC("File Size"),
    RECENTLY_PLAYED("Recently Played")
}

enum class LibraryFilter(val label: String) {
    ALL("All"),
    CONTINUE_WATCHING("Continue Watching"),
    RECENTLY_PLAYED("Recently Played"),
    FAVORITES("Favorites"),
    WATCH_HISTORY("Watch History"),
    FOLDERS("Folders")
}

enum class AudioSection(val label: String) {
    ALL_SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    FOLDERS("Folders"),
    FAVORITES("Favorites"),
    RECENTLY_PLAYED("Recent")
}

data class FolderGroup(
    val name: String,
    val path: String,
    val itemCount: Int,
    val totalDurationMs: Long,
    val previewUri: String?
)

data class AudioAlbumGroup(
    val album: String,
    val artist: String,
    val albumId: Long,
    val trackCount: Int,
    val previewUri: String?
)

data class AudioArtistGroup(
    val artist: String,
    val trackCount: Int,
    val albumCount: Int,
    val previewUri: String?
)

data class PlaylistWithItems(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val items: List<MediaItemModel>
)

@Serializable
data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

enum class SubtitleSourceType {
    OFF,
    EMBEDDED,
    LOCAL_FILE,
    DOWNLOADED,
    MANUAL_SAF
}

data class SubtitleOption(
    val id: String,
    val label: String,
    val language: String,
    val sourceType: SubtitleSourceType,
    val filePath: String? = null,
    val trackGroupIndex: Int = -1,
    val trackIndex: Int = -1
)

@Serializable
data class OnlineSubtitleResult(
    val id: String,
    val fileId: Long,
    val title: String,
    val releaseName: String,
    val language: String,
    val downloadCount: Int = 0,
    val rating: Double = 0.0,
    val fileName: String = ""
)
