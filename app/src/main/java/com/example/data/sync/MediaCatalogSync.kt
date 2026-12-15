package com.example.data.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.LuminaApplication
import com.example.data.database.MediaCatalogEntity
import com.example.data.database.toCatalogEntity
import com.example.domain.model.MediaItemModel
import com.example.domain.model.MediaType

data class MediaCatalogDiffResult(
    val upserts: List<MediaCatalogEntity>,
    val deleteKeys: List<String>,
    val addedCount: Int,
    val updatedCount: Int,
    val removedCount: Int
) {
    val hasChanges: Boolean get() = upserts.isNotEmpty() || deleteKeys.isNotEmpty()
}

data class MediaSyncUiStatus(
    val isSyncing: Boolean = false,
    val lastSyncedAtMs: Long = 0L,
    val lastAdded: Int = 0,
    val lastUpdated: Int = 0,
    val lastRemoved: Int = 0,
    val errorMessage: String? = null
)

object MediaCatalogDiff {
    fun compute(
        existing: List<MediaCatalogEntity>,
        scanned: List<MediaItemModel>,
        hasVideoPermission: Boolean,
        hasAudioPermission: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): MediaCatalogDiffResult {
        val existingByKey = existing.associateBy { it.mediaKey }
        val scannedByKey = scanned.associateBy { it.mediaKey }

        val upserts = mutableListOf<MediaCatalogEntity>()
        var addedCount = 0
        var updatedCount = 0

        for (item in scannedByKey.values) {
            val candidate = item.toCatalogEntity(nowMs)
            val prev = existingByKey[item.mediaKey]
            if (prev == null) {
                addedCount++
                upserts.add(candidate)
            } else if (!prev.hasSameMetadataAs(candidate)) {
                updatedCount++
                upserts.add(candidate)
            }
        }

        val deleteKeys = mutableListOf<String>()
        for (old in existing) {
            // Preserve user-picked SAF documents even when MediaStore re-indexes.
            if (old.mediaKey.startsWith("saf:")) continue
            // Never purge cached media whose permission was not granted.
            val allowedByPerm = when (old.type) {
                MediaType.VIDEO.name -> hasVideoPermission
                MediaType.AUDIO.name -> hasAudioPermission
                else -> false
            }
            if (allowedByPerm && old.mediaKey !in scannedByKey) {
                deleteKeys.add(old.mediaKey)
            }
        }

        return MediaCatalogDiffResult(
            upserts = upserts,
            deleteKeys = deleteKeys,
            addedCount = addedCount,
            updatedCount = updatedCount,
            removedCount = deleteKeys.size
        )
    }
}

class MediaSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? LuminaApplication ?: return Result.failure()
        return runCatching {
            app.libraryRepository.refreshLibrary()
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "diablo_media_sync"

        fun enqueue(context: Context) {
            runCatching {
                val request = OneTimeWorkRequestBuilder<MediaSyncWorker>().build()
                WorkManager.getInstance(context.applicationContext)
                    .enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.KEEP, request)
            }
        }
    }
}
