package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.ambient.AmbientColorEngine
import com.example.backup.BackupManager
import com.example.backup.GoogleDriveBackupClient
import com.example.data.database.LuminaDatabase
import com.example.data.mediastore.MediaStoreRepository
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.MediaLibraryRepository
import com.example.playback.AudioEffectsController
import com.example.playback.PlaybackController
import com.example.subtitles.SubtitleRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class LuminaApplication : Application(), ImageLoaderFactory {

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val database: LuminaDatabase by lazy { LuminaDatabase.getInstance(this) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }
    val mediaStoreRepository: MediaStoreRepository by lazy { MediaStoreRepository(this) }
    val libraryRepository: MediaLibraryRepository by lazy {
        MediaLibraryRepository(mediaStoreRepository, database.luminaDao())
    }
    val ambientColorEngine: AmbientColorEngine by lazy { AmbientColorEngine(this) }
    val subtitleRepository: SubtitleRepository by lazy {
        SubtitleRepository(this, database.luminaDao())
    }
    val backupManager: BackupManager by lazy {
        BackupManager(this, settingsRepository, database.luminaDao())
    }
    val googleDriveClient: GoogleDriveBackupClient by lazy { GoogleDriveBackupClient(this) }
    val audioEffectsController: AudioEffectsController by lazy {
        AudioEffectsController(appScope, settingsRepository)
    }
    val playbackController: PlaybackController by lazy {
        PlaybackController(this, libraryRepository, appScope, settingsRepository)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(VideoFrameDecoder.Factory())
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.22)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("diablo_image_cache"))
                    .maxSizeBytes(96L * 1024L * 1024L)
                    .build()
            }
            .crossfade(true)
            .build()
    }
}
