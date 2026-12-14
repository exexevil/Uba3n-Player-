package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.LuminaApplication
import com.example.ambient.AmbientColorEngine
import com.example.backup.BackupRestorePreview
import com.example.backup.DriveAuthOutcome
import com.example.backup.LocalBackupFileInfo
import com.example.data.mediastore.MediaPermissionsState
import com.example.domain.model.AmbientLightingConfig
import com.example.domain.model.AudioAlbumGroup
import com.example.domain.model.AudioArtistGroup
import com.example.domain.model.AudioModePreferences
import com.example.domain.model.AudioSection
import com.example.domain.model.FolderGroup
import com.example.domain.model.GesturePreferencesConfig
import com.example.domain.model.GlassThemeConfig
import com.example.domain.model.GlassThemePreset
import com.example.domain.model.LastWatchedMediaSnapshot
import com.example.domain.model.LibraryFilter
import com.example.domain.model.LibraryPreferences
import com.example.domain.model.LuminaSettingsSnapshot
import com.example.domain.model.MediaItemModel
import com.example.domain.model.MediaSortOption
import com.example.domain.model.MediaType
import com.example.domain.model.MiniPlayerConfig
import com.example.domain.model.MiniPlayerSizePreset
import com.example.domain.model.NavBarConfig
import com.example.domain.model.OnlineSubtitleResult
import com.example.domain.model.PlaybackActionBarConfig
import com.example.domain.model.PlayerPreferences
import com.example.domain.model.PlaylistWithItems
import com.example.domain.model.SubtitleCue
import com.example.domain.model.SubtitleOption
import com.example.domain.model.SubtitleSourceType
import com.example.domain.model.SubtitleStyleConfig
import com.example.playback.CrossAppOverlayManager
import com.example.playback.PlaybackController
import com.example.playback.PlaybackUiState
import com.example.playback.PlayerDisplayMode
import com.example.subtitles.OnlineSubtitleSearchResult
import com.example.ui.components.LuminaTab
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ContinueWatchingCandidate(
    val item: MediaItemModel,
    val positionMs: Long,
    val durationMs: Long
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

object ContinueWatchingResolver {
    fun resolve(
        videos: List<MediaItemModel>,
        lastWatched: LastWatchedMediaSnapshot?,
        dismissedInSession: Boolean,
        isAccessible: (MediaItemModel) -> Boolean
    ): ContinueWatchingCandidate? {
        if (dismissedInSession || videos.isEmpty()) return null
        val visible = videos.filter { !it.isHidden && it.type == MediaType.VIDEO }

        if (lastWatched != null && lastWatched.mediaKey.isNotBlank()) {
            val match = visible.firstOrNull { it.mediaKey == lastWatched.mediaKey }
            if (match != null && isAccessible(match)) {
                val pos = maxOf(match.playbackPositionMs, lastWatched.positionMs)
                val dur = match.durationMs.takeIf { it > 0L } ?: lastWatched.durationMs
                if (isResumable(pos, dur)) {
                    return ContinueWatchingCandidate(match, pos, dur)
                }
            }
        }

        val fallback = visible
            .filter { item ->
                isAccessible(item) && isResumable(item.playbackPositionMs, item.durationMs)
            }
            .sortedByDescending { it.lastPlayedAt }
            .firstOrNull()

        return fallback?.let {
            ContinueWatchingCandidate(it, it.playbackPositionMs, it.durationMs)
        }
    }

    private fun isResumable(positionMs: Long, durationMs: Long): Boolean {
        if (positionMs <= 1500L) return false
        return durationMs <= 0L || positionMs < durationMs - 4000L
    }
}

data class SubtitleUiState(
    val availableLocalAndDownloaded: List<SubtitleOption> = emptyList(),
    val activeExternalOption: SubtitleOption? = null,
    val activeCues: List<SubtitleCue> = emptyList(),
    val onlineSearchResults: List<OnlineSubtitleResult> = emptyList(),
    val isSearchingOnline: Boolean = false,
    val isDownloadingOnline: Boolean = false,
    val onlineStatusMessage: String? = null
)

data class BackupUiState(
    val localBackups: List<LocalBackupFileInfo> = emptyList(),
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val pendingRestorePreview: BackupRestorePreview? = null,
    val driveConnectedToken: String? = null,
    val pendingDriveConsent: android.app.PendingIntent? = null,
    val pendingDriveAction: String? = null // "upload" or "restore"
)

data class LibraryUiFilters(
    val filter: LibraryFilter = LibraryFilter.ALL,
    val sortOption: MediaSortOption = MediaSortOption.DATE_DESC,
    val selectedFolder: String? = null,
    val audioSection: AudioSection = AudioSection.ALL_SONGS
)

@OptIn(FlowPreview::class)
class LuminaViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as LuminaApplication
    val libraryRepo = app.libraryRepository
    val settingsRepo = app.settingsRepository
    val playback: PlaybackController = app.playbackController
    val ambientEngine: AmbientColorEngine = app.ambientColorEngine
    val overlayManager = CrossAppOverlayManager(app)
    private val subtitleRepo = app.subtitleRepository
    private val backupManager = app.backupManager
    private val driveClient = app.googleDriveClient

    val settings: StateFlow<LuminaSettingsSnapshot> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LuminaSettingsSnapshot())

    val playbackState: StateFlow<PlaybackUiState> = playback.state
    val permissionsState: StateFlow<MediaPermissionsState> = libraryRepo.permissionsState
    val isScanning: StateFlow<Boolean> = libraryRepo.isScanning

    val allVideos: StateFlow<List<MediaItemModel>> = libraryRepo.videosFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allAudio: StateFlow<List<MediaItemModel>> = libraryRepo.audioFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val playlists: StateFlow<List<PlaylistWithItems>> = libraryRepo.playlistsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val savedThemes: StateFlow<List<GlassThemeConfig>> = libraryRepo.savedThemesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedTab = MutableStateFlow(LuminaTab.LIBRARY)
    val selectedTab: StateFlow<LuminaTab> = _selectedTab.asStateFlow()

    private val _filters = MutableStateFlow(LibraryUiFilters())
    val filters: StateFlow<LibraryUiFilters> = _filters.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isUniversalSearchOpen = MutableStateFlow(false)
    val isUniversalSearchOpen: StateFlow<Boolean> = _isUniversalSearchOpen.asStateFlow()

    private val _subtitleState = MutableStateFlow(SubtitleUiState())
    val subtitleState: StateFlow<SubtitleUiState> = _subtitleState.asStateFlow()

    private val _backupState = MutableStateFlow(BackupUiState())
    val backupState: StateFlow<BackupUiState> = _backupState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _addToPlaylistTarget = MutableStateFlow<MediaItemModel?>(null)
    val addToPlaylistTarget: StateFlow<MediaItemModel?> = _addToPlaylistTarget.asStateFlow()

    private val _infoDialogTarget = MutableStateFlow<MediaItemModel?>(null)
    val infoDialogTarget: StateFlow<MediaItemModel?> = _infoDialogTarget.asStateFlow()

    private val _continueWatchingDismissedInSession = MutableStateFlow(false)
    val continueWatchingCandidate: StateFlow<ContinueWatchingCandidate?> = combine(
        allVideos,
        settingsRepo.lastWatchedFlow,
        _continueWatchingDismissedInSession
    ) { videos, snapshot, dismissed ->
        ContinueWatchingResolver.resolve(
            videos = videos,
            lastWatched = snapshot,
            dismissedInSession = dismissed,
            isAccessible = { item -> libraryRepo.isMediaAccessible(item) }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _hasOverlayPermission = MutableStateFlow(overlayManager.canDrawOverlays())
    val hasOverlayPermission: StateFlow<Boolean> = _hasOverlayPermission.asStateFlow()

    private val _showOverlayPermissionDialog = MutableStateFlow(false)
    val showOverlayPermissionDialog: StateFlow<Boolean> = _showOverlayPermissionDialog.asStateFlow()

    private val _showMiniPlayerQuickSettings = MutableStateFlow(false)
    val showMiniPlayerQuickSettings: StateFlow<Boolean> = _showMiniPlayerQuickSettings.asStateFlow()

    private var pendingOverlayAfterPermission = false

    val filteredVideos: StateFlow<List<MediaItemModel>> = combine(
        allVideos,
        _filters,
        _searchQuery
    ) { videos, f, query ->
        val visible = videos.filter { !it.isHidden }
        val filtered = when (f.filter) {
            LibraryFilter.ALL -> visible
            LibraryFilter.CONTINUE_WATCHING -> visible.filter { it.playbackPositionMs > 1500L && it.progressFraction < 0.96f }
            LibraryFilter.RECENTLY_PLAYED -> visible.filter { it.lastPlayedAt > 0L }.sortedByDescending { it.lastPlayedAt }
            LibraryFilter.FAVORITES -> visible.filter { it.isFavorite }
            LibraryFilter.WATCH_HISTORY -> visible.filter { it.playCount > 0 || it.lastPlayedAt > 0L }.sortedByDescending { it.lastPlayedAt }
            LibraryFilter.FOLDERS -> if (f.selectedFolder != null) visible.filter { it.folderName == f.selectedFolder } else visible
        }
        val searched = if (query.isBlank()) {
            filtered
        } else {
            filtered.filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.folderName.contains(query, ignoreCase = true) ||
                    it.artist.contains(query, ignoreCase = true)
            }
        }
        sortMedia(searched, f.sortOption)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredAudio: StateFlow<List<MediaItemModel>> = combine(
        allAudio,
        _filters,
        _searchQuery
    ) { tracks, f, query ->
        val visible = tracks.filter { !it.isHidden }
        val sectionFiltered = when (f.audioSection) {
            AudioSection.FAVORITES -> visible.filter { it.isFavorite }
            AudioSection.RECENTLY_PLAYED -> visible.filter { it.lastPlayedAt > 0L }.sortedByDescending { it.lastPlayedAt }
            AudioSection.FOLDERS -> if (f.selectedFolder != null) visible.filter { it.folderName == f.selectedFolder } else visible
            else -> visible
        }
        val searched = if (query.isBlank()) {
            sectionFiltered
        } else {
            sectionFiltered.filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.artist.contains(query, ignoreCase = true) ||
                    it.album.contains(query, ignoreCase = true)
            }
        }
        sortMedia(searched, f.sortOption)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val videoFolders: StateFlow<List<FolderGroup>> = allVideos.combine(_filters) { videos, _ ->
        videos.filter { !it.isHidden }
            .groupBy { it.folderName }
            .map { (name, items) ->
                FolderGroup(
                    name = name,
                    path = items.firstOrNull()?.folderPath.orEmpty(),
                    itemCount = items.size,
                    totalDurationMs = items.sumOf { it.durationMs },
                    previewUri = items.firstOrNull()?.contentUri
                )
            }
            .sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val audioFolders: StateFlow<List<FolderGroup>> = allAudio.combine(_filters) { tracks, _ ->
        tracks.filter { !it.isHidden }
            .groupBy { it.folderName }
            .map { (name, items) ->
                FolderGroup(
                    name = name,
                    path = items.firstOrNull()?.folderPath.orEmpty(),
                    itemCount = items.size,
                    totalDurationMs = items.sumOf { it.durationMs },
                    previewUri = items.firstOrNull()?.contentUri
                )
            }
            .sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val audioAlbums: StateFlow<List<AudioAlbumGroup>> = allAudio.combine(_filters) { tracks, _ ->
        tracks.filter { !it.isHidden }
            .groupBy { it.album }
            .map { (album, items) ->
                AudioAlbumGroup(
                    album = album,
                    artist = items.firstOrNull()?.artist.orEmpty(),
                    albumId = items.firstOrNull()?.albumId ?: 0L,
                    trackCount = items.size,
                    previewUri = items.firstOrNull()?.contentUri
                )
            }
            .sortedBy { it.album.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val audioArtists: StateFlow<List<AudioArtistGroup>> = allAudio.combine(_filters) { tracks, _ ->
        tracks.filter { !it.isHidden }
            .groupBy { it.artist }
            .map { (artist, items) ->
                AudioArtistGroup(
                    artist = artist,
                    trackCount = items.size,
                    albumCount = items.map { it.album }.distinct().size,
                    previewUri = items.firstOrNull()?.contentUri
                )
            }
            .sortedBy { it.artist.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var lastLoadedSubtitleMediaKey: String? = null

    init {
        playback.connect()

        viewModelScope.launch {
            settings.collect { snap ->
                playback.updatePreferences(snap.playerPrefs)
            }
        }

        viewModelScope.launch {
            libraryRepo.allMediaFlow.collect { all ->
                playback.syncMetadataUpdates(all)
            }
        }

        viewModelScope.launch {
            libraryRepo.observeMediaStoreChanges()
                .debounce(600L)
                .collect {
                    if (libraryRepo.refreshPermissions().hasAnyMediaPermission) {
                        libraryRepo.refreshLibrary()
                    }
                }
        }

        viewModelScope.launch {
            playbackState.collect { pb ->
                val item = pb.currentItem
                if (item != null && item.mediaKey != lastLoadedSubtitleMediaKey && item.type == MediaType.VIDEO) {
                    lastLoadedSubtitleMediaKey = item.mediaKey
                    loadSubtitlesForCurrentVideo(item)
                } else if (item == null) {
                    lastLoadedSubtitleMediaKey = null
                    _subtitleState.value = SubtitleUiState()
                }
                if (overlayManager.isShowing) {
                    overlayManager.updateContent(playback.playerOrNull, item, pb.isPlaying)
                }
            }
        }

        refreshLocalBackups()
    }

    fun onPermissionsResult() {
        val perm = libraryRepo.refreshPermissions()
        if (perm.hasAnyMediaPermission) {
            refreshLibrary()
        }
    }

    fun refreshLibrary() {
        viewModelScope.launch {
            libraryRepo.refreshLibrary()
        }
    }

    fun selectTab(tab: LuminaTab) {
        _selectedTab.value = tab
        _isUniversalSearchOpen.value = false
    }

    fun openUniversalSearch(open: Boolean) {
        _isUniversalSearchOpen.value = open
        if (!open) _searchQuery.value = ""
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun setLibraryFilter(filter: LibraryFilter) {
        _filters.update { it.copy(filter = filter, selectedFolder = null) }
    }

    fun setSortOption(option: MediaSortOption) {
        _filters.update { it.copy(sortOption = option) }
    }

    fun setSelectedFolder(folderName: String?) {
        _filters.update { it.copy(selectedFolder = folderName) }
    }

    fun setAudioSection(section: AudioSection) {
        _filters.update { it.copy(audioSection = section, selectedFolder = null) }
    }

    fun playVideo(item: MediaItemModel, pool: List<MediaItemModel> = filteredVideos.value) {
        _continueWatchingDismissedInSession.value = true
        val eligible = pool.ifEmpty { allVideos.value }
        playback.playFromLibrary(
            selected = item,
            eligiblePool = eligible,
            smartShuffle = settings.value.playerPrefs.smartShuffleEnabled,
            openAsAudioMode = false
        )
    }

    fun playRecommendation(item: MediaItemModel) {
        _continueWatchingDismissedInSession.value = true
        val pool = filteredVideos.value.ifEmpty { allVideos.value }
        playback.playRecommendation(item, pool)
    }

    fun resumeContinueWatching() {
        val candidate = continueWatchingCandidate.value ?: return
        _continueWatchingDismissedInSession.value = true
        if (!libraryRepo.isMediaAccessible(candidate.item)) {
            showMessage("Previously watched video is no longer available on device.")
            refreshLibrary()
            return
        }
        val pool = filteredVideos.value.ifEmpty { allVideos.value }
        playback.playFromLibrary(
            selected = candidate.item,
            eligiblePool = pool,
            smartShuffle = settings.value.playerPrefs.smartShuffleEnabled,
            openAsAudioMode = false,
            overrideStartPositionMs = candidate.positionMs
        )
    }

    fun dismissContinueWatchingForSession() {
        _continueWatchingDismissedInSession.value = true
    }

    fun playAudio(item: MediaItemModel, pool: List<MediaItemModel> = filteredAudio.value) {
        val eligible = pool.ifEmpty { allAudio.value }
        playback.playFromLibrary(
            selected = item,
            eligiblePool = eligible,
            smartShuffle = settings.value.playerPrefs.smartShuffleEnabled,
            openAsAudioMode = true
        )
    }

    fun openExternalUri(uri: Uri) {
        viewModelScope.launch {
            val item = libraryRepo.importExternalUri(uri)
            if (item == null) {
                showMessage("Could not open the selected media file.")
            } else {
                playback.playFromLibrary(
                    selected = item,
                    eligiblePool = listOf(item),
                    smartShuffle = false,
                    openAsAudioMode = item.type == MediaType.AUDIO
                )
            }
        }
    }

    fun toggleFavorite(mediaKey: String) {
        viewModelScope.launch { libraryRepo.toggleFavorite(mediaKey) }
    }

    fun toggleLike(mediaKey: String) {
        viewModelScope.launch { libraryRepo.toggleLike(mediaKey) }
    }

    fun toggleDislike(mediaKey: String) {
        viewModelScope.launch { libraryRepo.toggleDislike(mediaKey) }
    }

    fun hideMedia(item: MediaItemModel) {
        viewModelScope.launch {
            libraryRepo.setHidden(item.mediaKey, true)
            showMessage("\"${item.title}\" hidden from Library (file remains on device).")
        }
    }

    fun unhideAllMedia() {
        viewModelScope.launch {
            libraryRepo.unhideAll()
            showMessage("All hidden media restored to Library.")
        }
    }

    fun openAddToPlaylistDialog(item: MediaItemModel?) {
        _addToPlaylistTarget.value = item
    }

    fun openInfoDialog(item: MediaItemModel?) {
        _infoDialogTarget.value = item
    }

    fun buildShareMediaIntent(item: MediaItemModel): Intent {
        return Intent(Intent.ACTION_SEND).apply {
            type = item.mimeType.ifBlank { if (item.type == MediaType.VIDEO) "video/*" else "audio/*" }
            putExtra(Intent.EXTRA_STREAM, Uri.parse(item.contentUri))
            putExtra(Intent.EXTRA_SUBJECT, item.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    // --- Playlists ---
    fun createPlaylist(name: String, initialItems: List<MediaItemModel> = emptyList()) {
        viewModelScope.launch {
            libraryRepo.createPlaylist(name, initialItems.map { it.mediaKey })
            showMessage("Playlist \"$name\" created.")
        }
    }

    fun saveQueueAsPlaylist(name: String) {
        val items = playbackState.value.queue
        if (items.isEmpty()) {
            showMessage("Playback queue is empty.")
            return
        }
        createPlaylist(name, items)
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        viewModelScope.launch { libraryRepo.renamePlaylist(playlistId, newName) }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch { libraryRepo.deletePlaylist(playlistId) }
    }

    fun addToPlaylist(playlistId: Long, mediaKey: String) {
        viewModelScope.launch {
            libraryRepo.addToPlaylist(playlistId, mediaKey)
            showMessage("Added to playlist.")
        }
    }

    fun removeFromPlaylist(playlistId: Long, mediaKey: String) {
        viewModelScope.launch { libraryRepo.removeFromPlaylist(playlistId, mediaKey) }
    }

    fun movePlaylistItem(playlist: PlaylistWithItems, fromIndex: Int, toIndex: Int) {
        if (fromIndex !in playlist.items.indices || toIndex !in playlist.items.indices) return
        val mutable = playlist.items.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        viewModelScope.launch {
            libraryRepo.reorderPlaylist(playlist.id, mutable.map { it.mediaKey })
        }
    }

    // --- Subtitles ---
    fun loadSubtitlesForCurrentVideo(item: MediaItemModel) {
        viewModelScope.launch {
            val localSubs = subtitleRepo.findLocalAndDownloadedSubtitles(item)
            _subtitleState.update {
                it.copy(
                    availableLocalAndDownloaded = localSubs,
                    onlineSearchResults = emptyList(),
                    onlineStatusMessage = null
                )
            }
        }
    }

    fun selectSubtitleOption(option: SubtitleOption?) {
        if (option == null || option.sourceType == SubtitleSourceType.OFF) {
            playback.selectEmbeddedSubtitle(null)
            _subtitleState.update { it.copy(activeExternalOption = null, activeCues = emptyList()) }
            return
        }
        if (option.sourceType == SubtitleSourceType.EMBEDDED) {
            _subtitleState.update { it.copy(activeExternalOption = null, activeCues = emptyList()) }
            playback.selectEmbeddedSubtitle(option)
        } else {
            playback.selectEmbeddedSubtitle(null)
            viewModelScope.launch {
                val cues = subtitleRepo.loadSubtitleCues(option)
                _subtitleState.update {
                    it.copy(
                        activeExternalOption = option,
                        activeCues = cues
                    )
                }
                if (cues.isEmpty()) {
                    showMessage("No readable cues found in ${option.label}.")
                }
            }
        }
    }

    fun importSubtitleFile(uri: Uri) {
        val current = playbackState.value.currentItem ?: return
        viewModelScope.launch {
            val res = subtitleRepo.importLocalSubtitleFromUri(current.mediaKey, uri)
            res.onSuccess { opt ->
                loadSubtitlesForCurrentVideo(current)
                selectSubtitleOption(opt)
                showMessage("Subtitle imported: ${opt.label}")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Failed to import subtitle.")
            }
        }
    }

    fun searchOnlineSubtitles(query: String, language: String) {
        viewModelScope.launch {
            _subtitleState.update { it.copy(isSearchingOnline = true, onlineStatusMessage = null) }
            when (val res = subtitleRepo.searchOnlineSubtitles(query, language, settings.value.openSubtitlesApiKey)) {
                is OnlineSubtitleSearchResult.Success -> {
                    _subtitleState.update {
                        it.copy(
                            isSearchingOnline = false,
                            onlineSearchResults = res.results,
                            onlineStatusMessage = if (res.results.isEmpty()) "No matching subtitles found." else null
                        )
                    }
                }
                is OnlineSubtitleSearchResult.MissingApiKey -> {
                    _subtitleState.update {
                        it.copy(
                            isSearchingOnline = false,
                            onlineSearchResults = emptyList(),
                            onlineStatusMessage = res.message
                        )
                    }
                }
                is OnlineSubtitleSearchResult.Error -> {
                    _subtitleState.update {
                        it.copy(
                            isSearchingOnline = false,
                            onlineSearchResults = emptyList(),
                            onlineStatusMessage = res.message
                        )
                    }
                }
            }
        }
    }

    fun downloadOnlineSubtitle(result: OnlineSubtitleResult) {
        val current = playbackState.value.currentItem ?: return
        viewModelScope.launch {
            _subtitleState.update { it.copy(isDownloadingOnline = true) }
            val res = subtitleRepo.downloadAndSaveOnlineSubtitle(
                mediaKey = current.mediaKey,
                result = result,
                apiKey = settings.value.openSubtitlesApiKey
            )
            _subtitleState.update { it.copy(isDownloadingOnline = false) }
            res.onSuccess { opt ->
                loadSubtitlesForCurrentVideo(current)
                selectSubtitleOption(opt)
                showMessage("Downloaded & applied: ${opt.label}")
            }.onFailure { err ->
                _subtitleState.update { it.copy(onlineStatusMessage = err.localizedMessage) }
            }
        }
    }

    fun removeDownloadedSubtitle(option: SubtitleOption) {
        val current = playbackState.value.currentItem ?: return
        viewModelScope.launch {
            if (_subtitleState.value.activeExternalOption?.id == option.id) {
                selectSubtitleOption(null)
            }
            subtitleRepo.removeDownloadedSubtitle(option)
            loadSubtitlesForCurrentVideo(current)
        }
    }

    // --- Settings & Themes ---
    fun updateTheme(config: GlassThemeConfig) {
        viewModelScope.launch { settingsRepo.updateTheme(config) }
    }

    fun applyThemePreset(preset: GlassThemePreset) {
        updateTheme(GlassThemeConfig.fromPreset(preset))
    }

    fun saveCustomTheme(config: GlassThemeConfig, customName: String) {
        viewModelScope.launch {
            val saved = config.copy(
                id = "custom_${System.currentTimeMillis()}",
                name = customName.trim().ifBlank { "My Glass Theme" },
                preset = GlassThemePreset.CUSTOM
            )
            libraryRepo.saveCustomTheme(saved)
            settingsRepo.updateTheme(saved)
            showMessage("Theme \"${saved.name}\" saved & applied.")
        }
    }

    fun deleteSavedTheme(themeId: String) {
        viewModelScope.launch { libraryRepo.deleteCustomTheme(themeId) }
    }

    fun resetTheme() {
        viewModelScope.launch {
            settingsRepo.resetTheme()
            showMessage("Theme reset to Midnight Glass.")
        }
    }

    fun updateAmbient(config: AmbientLightingConfig) {
        viewModelScope.launch { settingsRepo.updateAmbient(config) }
    }

    fun updateMiniPlayer(config: MiniPlayerConfig) {
        viewModelScope.launch { settingsRepo.updateMiniPlayer(config) }
    }

    fun updateMiniPlayerBounds(
        widthDp: Float? = null,
        heightDp: Float? = null,
        posXDp: Float? = null,
        posYDp: Float? = null,
        commitPresetCustom: Boolean = false
    ) {
        val current = settings.value.miniPlayer
        val updated = current.copy(
            sizePreset = if (commitPresetCustom) MiniPlayerSizePreset.CUSTOM else current.sizePreset,
            customWidthDp = widthDp ?: current.customWidthDp,
            customHeightDp = heightDp ?: current.customHeightDp,
            savedPosXDp = posXDp ?: current.savedPosXDp,
            savedPosYDp = posYDp ?: current.savedPosYDp
        )
        viewModelScope.launch { settingsRepo.updateMiniPlayer(updated) }
    }

    fun openMiniPlayerQuickSettings(open: Boolean) {
        _showMiniPlayerQuickSettings.value = open
    }

    fun updateNavBar(config: NavBarConfig) {
        viewModelScope.launch { settingsRepo.updateNavBar(config) }
    }

    fun updateSubtitleStyle(config: SubtitleStyleConfig) {
        viewModelScope.launch { settingsRepo.updateSubtitleStyle(config) }
    }

    fun updatePlayerPrefs(config: PlayerPreferences) {
        viewModelScope.launch { settingsRepo.updatePlayerPrefs(config) }
    }

    fun updateAudioModePrefs(config: AudioModePreferences) {
        viewModelScope.launch { settingsRepo.updateAudioModePrefs(config) }
    }

    fun updateLibraryPrefs(config: LibraryPreferences) {
        viewModelScope.launch { settingsRepo.updateLibraryPrefs(config) }
    }

    fun updateActionBar(config: PlaybackActionBarConfig) {
        viewModelScope.launch { settingsRepo.updateActionBar(config) }
    }

    fun updateGestures(config: GesturePreferencesConfig) {
        viewModelScope.launch { settingsRepo.updateGestures(config) }
    }

    fun resetAllGestures() {
        viewModelScope.launch {
            settingsRepo.updateGestures(GesturePreferencesConfig())
            showMessage("All gestures reset to defaults.")
        }
    }

    fun updateOpenSubtitlesApiKey(apiKey: String) {
        viewModelScope.launch {
            settingsRepo.updateOpenSubtitlesApiKey(apiKey)
            showMessage("OpenSubtitles API key saved.")
        }
    }

    // --- Cross-App Floating Overlay ---
    fun refreshOverlayPermission() {
        _hasOverlayPermission.value = overlayManager.canDrawOverlays()
    }

    fun setCrossAppOverlayEnabled(enabled: Boolean) {
        if (enabled && !overlayManager.canDrawOverlays()) {
            pendingOverlayAfterPermission = true
            _showOverlayPermissionDialog.value = true
            return
        }
        viewModelScope.launch {
            settingsRepo.updateMiniPlayer(settings.value.miniPlayer.copy(crossAppOverlayEnabled = enabled))
        }
        if (!enabled) {
            overlayManager.hideOverlay()
        }
    }

    fun requestCrossAppFloatingOverlay() {
        refreshOverlayPermission()
        if (!overlayManager.canDrawOverlays()) {
            pendingOverlayAfterPermission = true
            _showOverlayPermissionDialog.value = true
            return
        }
        val pb = playbackState.value
        if (pb.currentItem == null) {
            showMessage("Start playing a video or audio track first.")
            return
        }
        viewModelScope.launch {
            settingsRepo.updateMiniPlayer(settings.value.miniPlayer.copy(crossAppOverlayEnabled = true))
        }
        playback.minimizeToMiniPlayer()
        showOverlayForCurrent()
    }

    fun dismissOverlayPermissionDialog(grantedNavigationStarted: Boolean) {
        _showOverlayPermissionDialog.value = false
        if (!grantedNavigationStarted) {
            pendingOverlayAfterPermission = false
        }
    }

    fun onAppResumed() {
        val canDraw = overlayManager.canDrawOverlays()
        _hasOverlayPermission.value = canDraw
        if (overlayManager.isShowing) {
            overlayManager.hideOverlay()
        }
        if (pendingOverlayAfterPermission) {
            pendingOverlayAfterPermission = false
            if (canDraw) {
                viewModelScope.launch {
                    settingsRepo.updateMiniPlayer(settings.value.miniPlayer.copy(crossAppOverlayEnabled = true))
                }
                showMessage("Floating over other apps enabled!")
            } else {
                viewModelScope.launch {
                    settingsRepo.updateMiniPlayer(settings.value.miniPlayer.copy(crossAppOverlayEnabled = false))
                }
                showMessage("Overlay permission not granted. Using in-app mini-player.")
            }
        }
    }

    fun onAppBackgrounded() {
        val pb = playbackState.value
        val cfg = settings.value.miniPlayer
        if (cfg.crossAppOverlayEnabled &&
            overlayManager.canDrawOverlays() &&
            pb.currentItem != null &&
            pb.displayMode != PlayerDisplayMode.HIDDEN &&
            (pb.isPlaying || pb.displayMode == PlayerDisplayMode.FULL_VIDEO || pb.displayMode == PlayerDisplayMode.MINI_PLAYER)
        ) {
            showOverlayForCurrent()
        }
    }

    private fun showOverlayForCurrent() {
        val pb = playbackState.value
        val item = pb.currentItem ?: return
        val cfg = settings.value.miniPlayer
        val isAudio = pb.preferAudioModeOnExpand || pb.displayMode == PlayerDisplayMode.AUDIO_MODE || item.type == MediaType.AUDIO
        overlayManager.showOrUpdateOverlay(
            player = playback.playerOrNull,
            item = item,
            isAudioMode = isAudio,
            isPlaying = pb.isPlaying,
            config = cfg,
            onTogglePlayPause = { playback.togglePlayPause() },
            onExpandToApp = { playback.expandFromMiniPlayer() },
            onCloseOverlay = { playback.closeMiniPlayer() },
            onPositionChanged = { x, y ->
                viewModelScope.launch {
                    settingsRepo.updateMiniPlayer(
                        settings.value.miniPlayer.copy(overlayX = x, overlayY = y)
                    )
                }
            },
            onSizeChanged = { widthDp, heightDp ->
                viewModelScope.launch {
                    settingsRepo.updateMiniPlayer(
                        settings.value.miniPlayer.copy(
                            sizePreset = MiniPlayerSizePreset.CUSTOM,
                            customWidthDp = widthDp,
                            customHeightDp = heightDp
                        )
                    )
                }
            }
        )
    }

    // --- Backup & Restore ---
    fun refreshLocalBackups() {
        viewModelScope.launch {
            val list = backupManager.listLocalBackups()
            _backupState.update { it.copy(localBackups = list) }
        }
    }

    fun exportLocalBackup() {
        viewModelScope.launch {
            _backupState.update { it.copy(isBusy = true, statusMessage = null) }
            backupManager.exportToLocalStorage().onSuccess { info ->
                refreshLocalBackups()
                _backupState.update {
                    it.copy(isBusy = false, statusMessage = "Saved backup: ${info.fileName}")
                }
            }.onFailure { err ->
                _backupState.update {
                    it.copy(isBusy = false, statusMessage = err.localizedMessage ?: "Export failed.")
                }
            }
        }
    }

    fun deleteLocalBackup(path: String) {
        viewModelScope.launch {
            backupManager.deleteLocalBackup(path)
            refreshLocalBackups()
        }
    }

    fun buildShareBackupIntent(path: String): Intent? = backupManager.buildShareBackupIntent(path)

    fun exportBackupToSaf(uri: Uri) {
        viewModelScope.launch {
            _backupState.update { it.copy(isBusy = true, statusMessage = null) }
            backupManager.exportToSafUri(uri).onSuccess {
                _backupState.update {
                    it.copy(isBusy = false, statusMessage = "Settings backup exported successfully.")
                }
            }.onFailure { err ->
                _backupState.update {
                    it.copy(isBusy = false, statusMessage = err.localizedMessage ?: "SAF export failed.")
                }
            }
        }
    }

    fun inspectBackupFromSaf(uri: Uri) {
        viewModelScope.launch {
            backupManager.parseAndValidateFromSafUri(uri).onSuccess { preview ->
                _backupState.update { it.copy(pendingRestorePreview = preview, statusMessage = null) }
            }.onFailure { err ->
                _backupState.update { it.copy(statusMessage = err.localizedMessage ?: "Invalid backup file.") }
            }
        }
    }

    fun inspectLocalBackupForRestore(path: String) {
        viewModelScope.launch {
            backupManager.parseAndValidateFromLocalFile(path).onSuccess { preview ->
                _backupState.update { it.copy(pendingRestorePreview = preview, statusMessage = null) }
            }.onFailure { err ->
                _backupState.update { it.copy(statusMessage = err.localizedMessage ?: "Invalid backup file.") }
            }
        }
    }

    fun confirmRestoreBackup() {
        val preview = _backupState.value.pendingRestorePreview ?: return
        viewModelScope.launch {
            _backupState.update { it.copy(isBusy = true, pendingRestorePreview = null) }
            backupManager.applyRestore(preview.backup).onSuccess {
                _backupState.update {
                    it.copy(isBusy = false, statusMessage = "Backup restored from ${preview.sourceLabel}.")
                }
            }.onFailure { err ->
                _backupState.update {
                    it.copy(isBusy = false, statusMessage = err.localizedMessage ?: "Restore failed.")
                }
            }
        }
    }

    fun dismissRestorePreview() {
        _backupState.update { it.copy(pendingRestorePreview = null) }
    }

    fun startDriveBackup(action: String) {
        viewModelScope.launch {
            _backupState.update { it.copy(isBusy = true, pendingDriveAction = action, statusMessage = null) }
            val existingToken = _backupState.value.driveConnectedToken
            if (existingToken != null) {
                executeDriveAction(existingToken, action)
                return@launch
            }
            when (val outcome = driveClient.requestDriveAuthorization()) {
                is DriveAuthOutcome.Authorized -> {
                    _backupState.update { it.copy(driveConnectedToken = outcome.accessToken) }
                    executeDriveAction(outcome.accessToken, action)
                }
                is DriveAuthOutcome.NeedsConsent -> {
                    _backupState.update {
                        it.copy(isBusy = false, pendingDriveConsent = outcome.pendingIntent)
                    }
                }
                is DriveAuthOutcome.Failed -> {
                    _backupState.update {
                        it.copy(isBusy = false, pendingDriveAction = null, statusMessage = outcome.message)
                    }
                }
            }
        }
    }

    fun consumePendingDriveConsent() {
        _backupState.update { it.copy(pendingDriveConsent = null) }
    }

    fun onDriveConsentResult(data: Intent?) {
        val action = _backupState.value.pendingDriveAction ?: "upload"
        driveClient.extractTokenFromConsentResult(data).onSuccess { token ->
            _backupState.update { it.copy(driveConnectedToken = token) }
            viewModelScope.launch { executeDriveAction(token, action) }
        }.onFailure { err ->
            _backupState.update {
                it.copy(
                    isBusy = false,
                    pendingDriveAction = null,
                    statusMessage = err.localizedMessage ?: "Google Drive authorization canceled."
                )
            }
        }
    }

    private suspend fun executeDriveAction(token: String, action: String) {
        if (action == "upload") {
            val payloadJson = backupManager.encodeBackupToJson()
            driveClient.uploadBackupToAppData(token, payloadJson).onSuccess { meta ->
                _backupState.update {
                    it.copy(
                        isBusy = false,
                        pendingDriveAction = null,
                        statusMessage = "Uploaded ${meta.name} to Google Drive AppData."
                    )
                }
            }.onFailure { err ->
                _backupState.update {
                    it.copy(
                        isBusy = false,
                        pendingDriveAction = null,
                        driveConnectedToken = null,
                        statusMessage = err.localizedMessage ?: "Google Drive upload failed."
                    )
                }
            }
        } else {
            driveClient.findLatestBackupFile(token).onSuccess { meta ->
                if (meta == null) {
                    _backupState.update {
                        it.copy(
                            isBusy = false,
                            pendingDriveAction = null,
                            statusMessage = "No Lumina backup found in your Google Drive."
                        )
                    }
                    return@onSuccess
                }
                driveClient.downloadBackupFile(token, meta.fileId).onSuccess { raw ->
                    val validated = runCatching { backupManager.validateBackupJson(raw) }
                    validated.onSuccess { backup ->
                        _backupState.update {
                            it.copy(
                                isBusy = false,
                                pendingDriveAction = null,
                                pendingRestorePreview = BackupRestorePreview(
                                    backup = backup,
                                    sourceLabel = "Google Drive (${meta.name})"
                                )
                            )
                        }
                    }.onFailure { err ->
                        _backupState.update {
                            it.copy(
                                isBusy = false,
                                pendingDriveAction = null,
                                statusMessage = err.localizedMessage ?: "Drive backup file invalid."
                            )
                        }
                    }
                }.onFailure { err ->
                    _backupState.update {
                        it.copy(
                            isBusy = false,
                            pendingDriveAction = null,
                            statusMessage = err.localizedMessage ?: "Google Drive download failed."
                        )
                    }
                }
            }.onFailure { err ->
                _backupState.update {
                    it.copy(
                        isBusy = false,
                        pendingDriveAction = null,
                        driveConnectedToken = null,
                        statusMessage = err.localizedMessage ?: "Google Drive lookup failed."
                    )
                }
            }
        }
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    private fun sortMedia(list: List<MediaItemModel>, sort: MediaSortOption): List<MediaItemModel> {
        return when (sort) {
            MediaSortOption.NAME_ASC -> list.sortedBy { it.title.lowercase() }
            MediaSortOption.DATE_DESC -> list.sortedByDescending { it.dateAddedSec }
            MediaSortOption.DURATION_DESC -> list.sortedByDescending { it.durationMs }
            MediaSortOption.SIZE_DESC -> list.sortedByDescending { it.sizeBytes }
            MediaSortOption.RECENTLY_PLAYED -> list.sortedWith(
                compareByDescending<MediaItemModel> { it.lastPlayedAt }.thenByDescending { it.dateAddedSec }
            )
        }
    }
}
