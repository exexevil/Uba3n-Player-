package com.example.data.repository

import android.net.Uri
import com.example.data.database.CustomThemeEntity
import com.example.data.database.LuminaDao
import com.example.data.database.MediaStateEntity
import com.example.data.database.PlaylistEntity
import com.example.data.database.PlaylistItemEntity
import com.example.data.database.toCatalogEntity
import com.example.data.mediastore.MediaDeleteResult
import com.example.data.mediastore.MediaPermissionsState
import com.example.data.mediastore.MediaStoreRepository
import com.example.data.sync.MediaCatalogDiff
import com.example.data.sync.MediaSyncUiStatus
import com.example.domain.model.GlassThemeConfig
import com.example.domain.model.MediaItemModel
import com.example.domain.model.MediaType
import com.example.domain.model.PlaylistWithItems
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class MediaLibraryRepository(
    private val mediaStoreRepository: MediaStoreRepository,
    private val dao: LuminaDao
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val syncMutex = Mutex()

    private val _permissionsState = MutableStateFlow(mediaStoreRepository.checkPermissions())
    private val _isScanning = MutableStateFlow(false)
    private val _syncStatus = MutableStateFlow(MediaSyncUiStatus())

    val permissionsState: StateFlow<MediaPermissionsState> = _permissionsState.asStateFlow()
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()
    val syncStatus: StateFlow<MediaSyncUiStatus> = _syncStatus.asStateFlow()

    val mediaStatesFlow: Flow<Map<String, MediaStateEntity>> = dao.observeAllMediaStates()
        .map { list -> list.associateBy { it.mediaKey } }

    // Room-first instant catalog streams merged with live playback/favorite/hidden user state.
    val videosFlow: Flow<List<MediaItemModel>> = combine(
        dao.observeMediaCatalogByType(MediaType.VIDEO.name),
        mediaStatesFlow
    ) { cached, states ->
        cached.map { entity ->
            val model = entity.toDomainModel()
            mergeState(model, states[model.mediaKey])
        }
    }

    val audioFlow: Flow<List<MediaItemModel>> = combine(
        dao.observeMediaCatalogByType(MediaType.AUDIO.name),
        mediaStatesFlow
    ) { cached, states ->
        cached.map { entity ->
            val model = entity.toDomainModel()
            mergeState(model, states[model.mediaKey])
        }
    }

    val allMediaFlow: Flow<List<MediaItemModel>> = combine(videosFlow, audioFlow) { v, a -> v + a }

    val playlistsFlow: Flow<List<PlaylistWithItems>> = combine(
        dao.observePlaylists(),
        dao.observeAllPlaylistItems(),
        allMediaFlow
    ) { playlists, crossRefs, allMedia ->
        val mediaByKey = allMedia.associateBy { it.mediaKey }
        val itemsByPlaylist = crossRefs.groupBy { it.playlistId }
        playlists.map { pl ->
            val resolved = itemsByPlaylist[pl.id]
                .orEmpty()
                .sortedBy { it.position }
                .mapNotNull { mediaByKey[it.mediaKey] }
            PlaylistWithItems(
                id = pl.id,
                name = pl.name,
                createdAt = pl.createdAt,
                items = resolved
            )
        }
    }

    val savedThemesFlow: Flow<List<GlassThemeConfig>> = dao.observeCustomThemes().map { entities ->
        entities.mapNotNull { entity ->
            runCatching { json.decodeFromString<GlassThemeConfig>(entity.configJson) }.getOrNull()
        }
    }

    fun observeMediaStoreChanges(): Flow<Unit> = mediaStoreRepository.observeMediaStoreChanges()

    fun refreshPermissions(): MediaPermissionsState {
        val state = mediaStoreRepository.checkPermissions()
        _permissionsState.value = state
        return state
    }

    suspend fun refreshLibrary() = syncMutex.withLock {
        _isScanning.value = true
        _syncStatus.value = _syncStatus.value.copy(isSyncing = true, errorMessage = null)
        try {
            val perms = refreshPermissions()
            val (videos, audio) = coroutineScope {
                val videoJob = async(Dispatchers.IO) { mediaStoreRepository.scanVideos() }
                val audioJob = async(Dispatchers.IO) { mediaStoreRepository.scanAudio() }
                videoJob.await() to audioJob.await()
            }

            val existingCatalog = withContext(Dispatchers.IO) {
                dao.getAllMediaCatalogOnce()
            }

            // Revalidate any previously persisted SAF items; prune only if missing/revoked.
            val staleSafKeys = withContext(Dispatchers.IO) {
                existingCatalog
                    .filter { it.mediaKey.startsWith("saf:") && !mediaStoreRepository.isMediaUriAccessible(it.contentUri) }
                    .map { it.mediaKey }
            }

            val nowMs = System.currentTimeMillis()
            val diff = MediaCatalogDiff.compute(
                existing = existingCatalog,
                scanned = videos + audio,
                hasVideoPermission = perms.hasVideoPermission,
                hasAudioPermission = perms.hasAudioPermission,
                nowMs = nowMs
            )

            val allDeletes = (diff.deleteKeys + staleSafKeys).distinct()
            if (diff.upserts.isNotEmpty() || allDeletes.isNotEmpty()) {
                withContext(Dispatchers.IO) {
                    dao.applyCatalogDiff(diff.upserts, allDeletes)
                }
            }

            _syncStatus.value = MediaSyncUiStatus(
                isSyncing = false,
                lastSyncedAtMs = nowMs,
                lastAdded = diff.addedCount,
                lastUpdated = diff.updatedCount,
                lastRemoved = allDeletes.size,
                errorMessage = null
            )
        } catch (t: Throwable) {
            _syncStatus.value = _syncStatus.value.copy(
                isSyncing = false,
                errorMessage = t.localizedMessage ?: "Library sync failed."
            )
        } finally {
            _isScanning.value = false
        }
    }

    suspend fun importExternalUri(uri: Uri): MediaItemModel? {
        val model = mediaStoreRepository.inspectExternalUri(uri) ?: return null
        withContext(Dispatchers.IO) {
            dao.upsertMediaCatalog(listOf(model.toCatalogEntity()))
        }
        val existingState = dao.getMediaState(model.mediaKey)
        return mergeState(model, existingState)
    }

    fun isMediaAccessible(item: MediaItemModel): Boolean =
        mediaStoreRepository.isMediaUriAccessible(item.contentUri)

    suspend fun updatePlaybackProgress(mediaKey: String, positionMs: Long, markPlayed: Boolean = false) {
        val current = dao.getMediaState(mediaKey) ?: MediaStateEntity(mediaKey = mediaKey)
        dao.upsertMediaState(
            current.copy(
                playbackPositionMs = positionMs.coerceAtLeast(0L),
                lastPlayedAt = if (markPlayed) System.currentTimeMillis() else current.lastPlayedAt,
                playCount = if (markPlayed) current.playCount + 1 else current.playCount
            )
        )
    }

    suspend fun toggleFavorite(mediaKey: String) {
        val current = dao.getMediaState(mediaKey) ?: MediaStateEntity(mediaKey = mediaKey)
        dao.upsertMediaState(current.copy(isFavorite = !current.isFavorite))
    }

    suspend fun toggleLike(mediaKey: String) {
        val current = dao.getMediaState(mediaKey) ?: MediaStateEntity(mediaKey = mediaKey)
        val nextLike = !current.isLiked
        dao.upsertMediaState(
            current.copy(
                isLiked = nextLike,
                isDisliked = if (nextLike) false else current.isDisliked
            )
        )
    }

    suspend fun toggleDislike(mediaKey: String) {
        val current = dao.getMediaState(mediaKey) ?: MediaStateEntity(mediaKey = mediaKey)
        val nextDislike = !current.isDisliked
        dao.upsertMediaState(
            current.copy(
                isDisliked = nextDislike,
                isLiked = if (nextDislike) false else current.isLiked
            )
        )
    }

    suspend fun setHidden(mediaKey: String, hidden: Boolean) {
        val current = dao.getMediaState(mediaKey) ?: MediaStateEntity(mediaKey = mediaKey)
        dao.upsertMediaState(current.copy(isHidden = hidden))
    }

    suspend fun unhideAll() {
        dao.unhideAllMedia()
    }

    suspend fun deleteMedia(item: MediaItemModel): MediaDeleteResult {
        val result = mediaStoreRepository.deleteMediaItem(item)
        if (result is MediaDeleteResult.Deleted) {
            onMediaDeletedConfirmed(item)
        } else if (result is MediaDeleteResult.FallbackHideOnly) {
            setHidden(item.mediaKey, true)
        }
        return result
    }

    suspend fun onMediaDeletedConfirmed(item: MediaItemModel) {
        withContext(Dispatchers.IO) {
            dao.deleteMediaCatalogByKeys(listOf(item.mediaKey))
        }
        setHidden(item.mediaKey, true)
    }

    // --- Playlists ---
    suspend fun createPlaylist(name: String, initialKeys: List<String> = emptyList()): Long {
        val cleanName = name.trim().ifBlank { "New Playlist" }
        val id = dao.insertPlaylist(PlaylistEntity(name = cleanName))
        if (initialKeys.isNotEmpty()) {
            dao.replacePlaylistItems(id, initialKeys)
        }
        return id
    }

    suspend fun renamePlaylist(playlistId: Long, newName: String) {
        val clean = newName.trim()
        if (clean.isNotEmpty()) {
            dao.renamePlaylist(playlistId, clean)
        }
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.deletePlaylist(playlistId)
    }

    suspend fun addToPlaylist(playlistId: Long, mediaKey: String) {
        val nextPos = dao.getMaxPlaylistPosition(playlistId) + 1
        dao.upsertPlaylistItem(
            PlaylistItemEntity(
                playlistId = playlistId,
                mediaKey = mediaKey,
                position = nextPos
            )
        )
    }

    suspend fun removeFromPlaylist(playlistId: Long, mediaKey: String) {
        dao.removePlaylistItem(playlistId, mediaKey)
    }

    suspend fun reorderPlaylist(playlistId: Long, orderedKeys: List<String>) {
        dao.replacePlaylistItems(playlistId, orderedKeys)
    }

    // --- Custom Themes ---
    suspend fun saveCustomTheme(config: GlassThemeConfig) {
        val id = config.id.ifBlank { "custom_${System.currentTimeMillis()}" }
        val normalized = config.copy(id = id)
        dao.upsertCustomTheme(
            CustomThemeEntity(
                id = id,
                name = normalized.name,
                configJson = json.encodeToString(normalized)
            )
        )
    }

    suspend fun deleteCustomTheme(themeId: String) {
        dao.deleteCustomTheme(themeId)
    }

    private fun mergeState(item: MediaItemModel, state: MediaStateEntity?): MediaItemModel {
        if (state == null) return item
        return item.copy(
            playbackPositionMs = state.playbackPositionMs,
            lastPlayedAt = state.lastPlayedAt,
            playCount = state.playCount,
            isFavorite = state.isFavorite,
            isHidden = state.isHidden,
            isLiked = state.isLiked,
            isDisliked = state.isDisliked
        )
    }
}
