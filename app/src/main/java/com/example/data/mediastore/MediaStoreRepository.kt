package com.example.data.mediastore

import android.Manifest
import android.app.RecoverableSecurityException
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.IntentSender
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import com.example.domain.model.MediaItemModel
import com.example.domain.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.io.File

sealed class MediaDeleteResult {
    data object Deleted : MediaDeleteResult()
    data class RequiresConfirmation(val intentSender: IntentSender, val item: MediaItemModel) : MediaDeleteResult()
    data object FallbackHideOnly : MediaDeleteResult()
    data class Error(val message: String) : MediaDeleteResult()
}

data class MediaPermissionsState(
    val hasVideoPermission: Boolean,
    val hasAudioPermission: Boolean
) {
    val hasAnyMediaPermission: Boolean get() = hasVideoPermission || hasAudioPermission
    val hasAllMediaPermissions: Boolean get() = hasVideoPermission && hasAudioPermission
}

class MediaStoreRepository(private val context: Context) {

    fun checkPermissions(): MediaPermissionsState {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val video = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_VIDEO
            ) == PackageManager.PERMISSION_GRANTED
            val audio = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            MediaPermissionsState(hasVideoPermission = video, hasAudioPermission = audio)
        } else {
            val storage = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            MediaPermissionsState(hasVideoPermission = storage, hasAudioPermission = storage)
        }
    }

    fun observeMediaStoreChanges(): Flow<Unit> = callbackFlow {
        val handler = Handler(Looper.getMainLooper())
        val observer = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        val resolver = context.contentResolver
        resolver.registerContentObserver(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true, observer)
        resolver.registerContentObserver(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true, observer)
        trySend(Unit)
        awaitClose {
            resolver.unregisterContentObserver(observer)
        }
    }

    suspend fun scanVideos(): List<MediaItemModel> = withContext(Dispatchers.IO) {
        if (!checkPermissions().hasVideoPermission) return@withContext emptyList()
        val result = mutableListOf<MediaItemModel>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Video.Media._ID)
            add(MediaStore.Video.Media.TITLE)
            add(MediaStore.Video.Media.DISPLAY_NAME)
            add(MediaStore.Video.Media.DURATION)
            add(MediaStore.Video.Media.SIZE)
            add(MediaStore.Video.Media.WIDTH)
            add(MediaStore.Video.Media.HEIGHT)
            add(MediaStore.Video.Media.DATE_ADDED)
            add(MediaStore.Video.Media.MIME_TYPE)
            add(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Video.Media.RELATIVE_PATH)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.Video.Media.DATA)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Video.Media.ARTIST)
                add(MediaStore.Video.Media.ALBUM)
            }
        }.toTypedArray()

        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"
        runCatching {
            context.contentResolver.query(collection, projection, null, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
                val bucketCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val pathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
                } else {
                    @Suppress("DEPRECATION")
                    cursor.getColumnIndex(MediaStore.Video.Media.DATA)
                }
                val artistCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Video.Media.ARTIST)
                } else -1
                val albumCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Video.Media.ALBUM)
                } else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val displayName = cursor.getString(nameCol) ?: "Video $id"
                    val rawTitle = cursor.getString(titleCol)
                    val title = if (!rawTitle.isNullOrBlank()) rawTitle else displayName.substringBeforeLast('.')
                    val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                    val bucket = if (bucketCol >= 0) cursor.getString(bucketCol) else null
                    val rawPath = if (pathCol >= 0) cursor.getString(pathCol) else null
                    val folderPath = extractFolderPath(rawPath, bucket)
                    val folderName = bucket ?: folderPath.trimEnd('/').substringAfterLast('/').ifBlank { "Videos" }

                    result.add(
                        MediaItemModel(
                            id = id,
                            mediaKey = "video:$id",
                            contentUri = uri.toString(),
                            type = MediaType.VIDEO,
                            title = title,
                            displayName = displayName,
                            artist = if (artistCol >= 0) cursor.getString(artistCol).orEmpty() else "",
                            album = if (albumCol >= 0) cursor.getString(albumCol).orEmpty() else "",
                            durationMs = cursor.getLong(durCol).coerceAtLeast(0L),
                            sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L),
                            width = cursor.getInt(widthCol).coerceAtLeast(0),
                            height = cursor.getInt(heightCol).coerceAtLeast(0),
                            dateAddedSec = cursor.getLong(dateCol).coerceAtLeast(0L),
                            folderName = folderName,
                            folderPath = folderPath,
                            mimeType = cursor.getString(mimeCol) ?: "video/*"
                        )
                    )
                }
            }
        }
        result
    }

    suspend fun scanAudio(): List<MediaItemModel> = withContext(Dispatchers.IO) {
        if (!checkPermissions().hasAudioPermission) return@withContext emptyList()
        val result = mutableListOf<MediaItemModel>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.IS_MUSIC)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.Audio.Media.DATA)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.DURATION} > 1000"
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        runCatching {
            context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val bucketCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
                } else -1
                val pathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else {
                    @Suppress("DEPRECATION")
                    cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                }

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val displayName = cursor.getString(nameCol) ?: "Track $id"
                    val rawTitle = cursor.getString(titleCol)
                    val title = if (!rawTitle.isNullOrBlank()) rawTitle else displayName.substringBeforeLast('.')
                    val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    val rawArtist = if (artistCol >= 0) cursor.getString(artistCol) else null
                    val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") "Unknown Artist" else rawArtist
                    val rawAlbum = if (albumCol >= 0) cursor.getString(albumCol) else null
                    val album = if (rawAlbum.isNullOrBlank() || rawAlbum == "<unknown>") "Singles & Local" else rawAlbum
                    val albumId = if (albumIdCol >= 0) cursor.getLong(albumIdCol) else 0L
                    val bucket = if (bucketCol >= 0) cursor.getString(bucketCol) else null
                    val rawPath = if (pathCol >= 0) cursor.getString(pathCol) else null
                    val folderPath = extractFolderPath(rawPath, bucket)
                    val folderName = bucket ?: folderPath.trimEnd('/').substringAfterLast('/').ifBlank { "Music" }

                    result.add(
                        MediaItemModel(
                            id = id,
                            mediaKey = "audio:$id",
                            contentUri = uri.toString(),
                            type = MediaType.AUDIO,
                            title = title,
                            displayName = displayName,
                            artist = artist,
                            album = album,
                            albumId = albumId,
                            durationMs = cursor.getLong(durCol).coerceAtLeast(0L),
                            sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L),
                            dateAddedSec = cursor.getLong(dateCol).coerceAtLeast(0L),
                            folderName = folderName,
                            folderPath = folderPath,
                            mimeType = cursor.getString(mimeCol) ?: "audio/*"
                        )
                    )
                }
            }
        }
        result
    }

    suspend fun inspectExternalUri(uri: Uri): MediaItemModel? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver: ContentResolver = context.contentResolver
            val mime = resolver.getType(uri) ?: "video/*"
            val isAudio = mime.startsWith("audio/")
            var displayName = uri.lastPathSegment ?: "External Media"
            var sizeBytes = 0L

            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { c ->
                    if (c.moveToFirst()) {
                        val nIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sIdx = c.getColumnIndex(OpenableColumns.SIZE)
                        if (nIdx >= 0) displayName = c.getString(nIdx) ?: displayName
                        if (sIdx >= 0) sizeBytes = c.getLong(sIdx)
                    }
                }

            var durationMs = 0L
            var width = 0
            var height = 0
            var artist = ""
            var album = ""
            var title = displayName.substringBeforeLast('.')

            val retriever = MediaMetadataRetriever()
            runCatching {
                retriever.setDataSource(context, uri)
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty()
                album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM).orEmpty()
                val metaTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                if (!metaTitle.isNullOrBlank()) title = metaTitle
            }
            runCatching { retriever.release() }

            val keyHash = uri.toString().hashCode().toLong()
            MediaItemModel(
                id = keyHash,
                mediaKey = "saf:$uri",
                contentUri = uri.toString(),
                type = if (isAudio) MediaType.AUDIO else MediaType.VIDEO,
                title = title,
                displayName = displayName,
                artist = artist,
                album = album,
                durationMs = durationMs,
                sizeBytes = sizeBytes,
                width = width,
                height = height,
                dateAddedSec = System.currentTimeMillis() / 1000L,
                folderName = "Opened Files",
                folderPath = "Picked/",
                mimeType = mime
            )
        }.getOrNull()
    }

    fun isMediaUriAccessible(uriString: String): Boolean {
        return runCatching {
            val uri = Uri.parse(uriString)
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
        }.getOrDefault(false)
    }

    suspend fun deleteMediaItem(item: MediaItemModel): MediaDeleteResult = withContext(Dispatchers.IO) {
        val uri = runCatching { Uri.parse(item.contentUri) }.getOrNull()
            ?: return@withContext MediaDeleteResult.Error("Invalid media URI.")

        if (item.mediaKey.startsWith("saf:")) {
            val deleted = runCatching {
                DocumentsContract.deleteDocument(context.contentResolver, uri)
            }.getOrDefault(false)
            return@withContext if (deleted) MediaDeleteResult.Deleted else MediaDeleteResult.FallbackHideOnly
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return@withContext runCatching {
                val pending = MediaStore.createDeleteRequest(context.contentResolver, listOf(uri))
                MediaDeleteResult.RequiresConfirmation(pending.intentSender, item)
            }.getOrElse {
                MediaDeleteResult.FallbackHideOnly
            }
        }

        return@withContext try {
            val rows = context.contentResolver.delete(uri, null, null)
            if (rows > 0) MediaDeleteResult.Deleted else MediaDeleteResult.FallbackHideOnly
        } catch (sec: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && sec is RecoverableSecurityException) {
                MediaDeleteResult.RequiresConfirmation(sec.userAction.actionIntent.intentSender, item)
            } else {
                MediaDeleteResult.FallbackHideOnly
            }
        } catch (t: Throwable) {
            MediaDeleteResult.Error(t.localizedMessage ?: "Failed to delete file.")
        }
    }

    private fun extractFolderPath(rawPath: String?, bucket: String?): String {
        if (rawPath.isNullOrBlank()) return bucket?.let { "$it/" } ?: "Internal/"
        return if (rawPath.startsWith("/")) {
            File(rawPath).parent?.plus("/") ?: "Internal/"
        } else {
            rawPath
        }
    }
}
