package com.example.playback

import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.MediaLibraryRepository
import com.example.domain.model.LastWatchedMediaSnapshot
import com.example.domain.model.MediaItemModel
import com.example.domain.model.MediaType
import com.example.domain.model.PlayerOrientationMode
import com.example.domain.model.PlayerPreferences
import com.example.domain.model.SubtitleOption
import com.example.domain.model.SubtitleSourceType
import com.example.domain.model.VideoAspectRatioMode
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong

enum class PlayerDisplayMode {
    HIDDEN,
    FULL_VIDEO,
    AUDIO_MODE,
    MINI_PLAYER
}

data class AudioTrackOption(
    val id: String,
    val label: String,
    val language: String,
    val groupIndex: Int,
    val trackIndex: Int,
    val isSelected: Boolean
)

data class PlaybackProgressState(
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedPositionMs: Long = 0L
)

data class PlaybackUiState(
    val currentItem: MediaItemModel? = null,
    val queue: List<MediaItemModel> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val hasRenderedFirstFrame: Boolean = false,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val shuffleEnabled: Boolean = true,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val displayMode: PlayerDisplayMode = PlayerDisplayMode.HIDDEN,
    val preferAudioModeOnExpand: Boolean = false,
    val isFullscreen: Boolean = false,
    val orientationMode: PlayerOrientationMode = PlayerOrientationMode.PORTRAIT,
    val isControlsLocked: Boolean = false,
    val aspectRatio: VideoAspectRatioMode = VideoAspectRatioMode.FIT,
    val audioTracks: List<AudioTrackOption> = emptyList(),
    val embeddedSubtitles: List<SubtitleOption> = emptyList(),
    val selectedEmbeddedSubtitleId: String? = null,
    val audioMiniBannerDismissed: Boolean = false,
    val errorMessage: String? = null
)

object QueueShuffleHelper {
    fun buildUpcomingQueue(
        current: MediaItemModel,
        before: List<MediaItemModel>,
        currentAfter: List<MediaItemModel>,
        originalPool: List<MediaItemModel>,
        shuffleEnabled: Boolean
    ): List<MediaItemModel> {
        val excludedKeys = (before.map { it.mediaKey } + current.mediaKey).toSet()
        return if (shuffleEnabled) {
            val pool = (currentAfter + originalPool)
                .distinctBy { it.mediaKey }
                .filterNot { it.mediaKey in excludedKeys }
            val shuffled = pool.shuffled().toMutableList()
            if (shuffled.size > 1 && shuffled.first().mediaKey == current.mediaKey) {
                val swapIdx = shuffled.indexOfFirst { it.mediaKey != current.mediaKey }
                if (swapIdx > 0) {
                    val tmp = shuffled[0]
                    shuffled[0] = shuffled[swapIdx]
                    shuffled[swapIdx] = tmp
                }
            }
            before + current + shuffled
        } else {
            val baseOrder = if (originalPool.isNotEmpty()) originalPool else (before + current + currentAfter)
            val seqIdx = baseOrder.indexOfFirst { it.mediaKey == current.mediaKey }
            val orderedCandidates = if (seqIdx >= 0) {
                baseOrder.subList(seqIdx + 1, baseOrder.size) + baseOrder.subList(0, seqIdx)
            } else {
                baseOrder
            }
            val restoredAfter = orderedCandidates
                .distinctBy { it.mediaKey }
                .filterNot { it.mediaKey in excludedKeys }
            before + current + restoredAfter
        }
    }
}

@OptIn(UnstableApi::class)
class PlaybackController(
    private val context: Context,
    private val libraryRepository: MediaLibraryRepository,
    private val scope: CoroutineScope,
    private val settingsRepository: SettingsRepository? = null
) {
    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val _progressState = MutableStateFlow(PlaybackProgressState())
    val progressState: StateFlow<PlaybackProgressState> = _progressState.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var attachedController: MediaController? = null
    private var pendingAction: ((MediaController) -> Unit)? = null
    private var progressJob: Job? = null
    private var playLaunchJob: Job? = null
    private val playRequestSeq = AtomicLong(0L)
    private var lastSavedPositionAtMs: Long = 0L
    private var playerPrefs: PlayerPreferences = PlayerPreferences()
    private var originalOrderedPool: List<MediaItemModel> = emptyList()

    val playerOrNull: Player? get() = controller

    fun updatePreferences(prefs: PlayerPreferences) {
        playerPrefs = prefs
        _state.update {
            if (it.currentItem == null) {
                it.copy(
                    aspectRatio = prefs.defaultAspectRatio,
                    playbackSpeed = prefs.defaultSpeed,
                    shuffleEnabled = prefs.smartShuffleEnabled
                )
            } else {
                it
            }
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(
            context,
            ComponentName(context, LuminaPlaybackService::class.java)
        )
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching {
                val mc = future.get()
                controller = mc
                attachPlayerListener(mc)
                syncFromPlayer(mc)
                pendingAction?.invoke(mc)
                pendingAction = null
                startProgressLoop()
            }
        }, MoreExecutors.directExecutor())
    }

    fun disconnect() {
        progressJob?.cancel()
        progressJob = null
        playLaunchJob?.cancel()
        playLaunchJob = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
        attachedController = null
    }

    fun playFromLibrary(
        selected: MediaItemModel,
        eligiblePool: List<MediaItemModel>,
        smartShuffle: Boolean = playerPrefs.smartShuffleEnabled,
        openAsAudioMode: Boolean = selected.type == MediaType.AUDIO,
        overrideStartPositionMs: Long? = null
    ) {
        val requestId = playRequestSeq.incrementAndGet()
        playLaunchJob?.cancel()

        val cleanPool = eligiblePool
            .filter { !it.isHidden }
            .distinctBy { it.mediaKey }
        originalOrderedPool = if (cleanPool.any { it.mediaKey == selected.mediaKey }) {
            cleanPool
        } else {
            listOf(selected) + cleanPool
        }

        val selectedSeqIndex = originalOrderedPool.indexOfFirst { it.mediaKey == selected.mediaKey }
        val sequentialRest = if (selectedSeqIndex >= 0) {
            originalOrderedPool.subList(selectedSeqIndex + 1, originalOrderedPool.size) +
                originalOrderedPool.subList(0, selectedSeqIndex)
        } else {
            originalOrderedPool.filter { it.mediaKey != selected.mediaKey }
        }.filter { it.mediaKey != selected.mediaKey }

        val orderedRest = if (smartShuffle) sequentialRest.shuffled() else sequentialRest
        val newQueue = listOf(selected) + orderedRest

        val startPosition = overrideStartPositionMs?.coerceAtLeast(0L) ?: if (
            playerPrefs.rememberPosition &&
            selected.playbackPositionMs > 1500L &&
            (selected.durationMs <= 0L || selected.playbackPositionMs < selected.durationMs - 4000L)
        ) {
            selected.playbackPositionMs
        } else {
            0L
        }

        val initialOrientation = if (playerPrefs.rememberOrientationPreference) {
            playerPrefs.preferredOrientation
        } else {
            PlayerOrientationMode.PORTRAIT
        }

        // Optimistically open the player immediately on frame 0 without blocking Main thread on disk IO.
        _progressState.value = PlaybackProgressState(
            currentPositionMs = startPosition,
            durationMs = selected.durationMs,
            bufferedPositionMs = startPosition
        )
        _state.update {
            it.copy(
                currentItem = selected,
                queue = newQueue,
                currentIndex = 0,
                isBuffering = true,
                hasRenderedFirstFrame = openAsAudioMode,
                shuffleEnabled = smartShuffle,
                displayMode = if (openAsAudioMode) PlayerDisplayMode.AUDIO_MODE else PlayerDisplayMode.FULL_VIDEO,
                preferAudioModeOnExpand = openAsAudioMode,
                audioMiniBannerDismissed = false,
                isControlsLocked = false,
                isFullscreen = false,
                orientationMode = initialOrientation,
                errorMessage = null,
                videoWidth = selected.width,
                videoHeight = selected.height
            )
        }

        playLaunchJob = scope.launch {
            val accessible = withContext(Dispatchers.IO) {
                libraryRepository.isMediaAccessible(selected)
            }
            if (playRequestSeq.get() != requestId) return@launch
            if (!accessible) {
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        displayMode = PlayerDisplayMode.HIDDEN,
                        currentItem = null,
                        errorMessage = "This file could not be opened. It may have been moved or deleted."
                    )
                }
                return@launch
            }

            withController { mc ->
                if (playRequestSeq.get() != requestId) return@withController
                val mediaItems = newQueue.map { toMedia3Item(it) }
                mc.setMediaItems(mediaItems, 0, startPosition)
                mc.repeatMode = _state.value.repeatMode
                mc.shuffleModeEnabled = false
                mc.playbackParameters = PlaybackParameters(_state.value.playbackSpeed)
                mc.prepare()
                mc.play()
            }

            withContext(Dispatchers.IO) {
                libraryRepository.updatePlaybackProgress(selected.mediaKey, startPosition, markPlayed = true)
                saveLastWatchedSnapshot(selected, startPosition)
            }
        }
    }

    fun playRecommendation(item: MediaItemModel, fallbackPool: List<MediaItemModel>) {
        val queue = _state.value.queue
        val existingIdx = queue.indexOfFirst { it.mediaKey == item.mediaKey }
        if (existingIdx >= 0) {
            jumpToQueueIndex(existingIdx)
        } else {
            playFromLibrary(
                selected = item,
                eligiblePool = fallbackPool,
                smartShuffle = _state.value.shuffleEnabled,
                openAsAudioMode = false
            )
        }
    }

    fun playPlaylist(
        items: List<MediaItemModel>,
        startIndex: Int = 0,
        shuffle: Boolean = false
    ) {
        scope.launch {
            val valid = withContext(Dispatchers.IO) {
                items.filter { libraryRepository.isMediaAccessible(it) }.distinctBy { it.mediaKey }
            }
            if (valid.isEmpty()) {
                _state.update { it.copy(errorMessage = "No playable files available in this playlist.") }
                return@launch
            }
            val first = valid.getOrElse(startIndex) { valid.first() }
            playFromLibrary(
                selected = first,
                eligiblePool = valid,
                smartShuffle = shuffle,
                openAsAudioMode = first.type == MediaType.AUDIO
            )
        }
    }

    fun togglePlayPause() {
        withController { mc ->
            if (mc.isPlaying) mc.pause() else mc.play()
        }
    }

    fun seekTo(positionMs: Long) {
        withController { mc ->
            val maxDur = mc.duration.takeIf { it > 0L }
                ?: _progressState.value.durationMs.takeIf { it > 0L }
                ?: Long.MAX_VALUE
            val clamped = positionMs.coerceIn(0L, maxDur)
            mc.seekTo(clamped)
            _progressState.update { it.copy(currentPositionMs = clamped) }
        }
    }

    fun seekBy(deltaMs: Long) {
        withController { mc ->
            val maxDur = mc.duration.takeIf { it > 0L }
                ?: _progressState.value.durationMs.takeIf { it > 0L }
                ?: Long.MAX_VALUE
            val target = (mc.currentPosition + deltaMs).coerceIn(0L, maxDur)
            mc.seekTo(target)
            _progressState.update { it.copy(currentPositionMs = target) }
        }
    }

    fun nextTrack() {
        withController { mc ->
            if (mc.hasNextMediaItem()) {
                mc.seekToNextMediaItem()
                mc.play()
            } else if (_state.value.queue.size > 1 && _state.value.repeatMode == Player.REPEAT_MODE_ALL) {
                mc.seekTo(0, 0L)
                mc.play()
            }
        }
    }

    fun previousTrack() {
        withController { mc ->
            if (mc.currentPosition > 3500L) {
                mc.seekTo(0L)
                _progressState.update { it.copy(currentPositionMs = 0L) }
            } else if (mc.hasPreviousMediaItem()) {
                mc.seekToPreviousMediaItem()
                mc.play()
            } else {
                mc.seekTo(0L)
                _progressState.update { it.copy(currentPositionMs = 0L) }
            }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 3.0f)
        _state.update { it.copy(playbackSpeed = clamped) }
        withController { mc ->
            mc.playbackParameters = PlaybackParameters(clamped)
        }
    }

    fun cycleRepeatMode() {
        val nextMode = when (_state.value.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        _state.update { it.copy(repeatMode = nextMode) }
        withController { mc ->
            mc.repeatMode = nextMode
        }
    }

    fun toggleShuffle() {
        val nextShuffle = !_state.value.shuffleEnabled
        val queue = _state.value.queue
        val idx = _state.value.currentIndex
        if (queue.isEmpty() || idx !in queue.indices) {
            _state.update { it.copy(shuffleEnabled = nextShuffle) }
            return
        }
        val current = queue[idx]
        val before = queue.subList(0, idx)
        val after = queue.subList(idx + 1, queue.size)
        val updatedQueue = QueueShuffleHelper.buildUpcomingQueue(
            current = current,
            before = before,
            currentAfter = after,
            originalPool = originalOrderedPool,
            shuffleEnabled = nextShuffle
        )
        val newAfter = updatedQueue.subList(idx + 1, updatedQueue.size)

        _state.update { it.copy(shuffleEnabled = nextShuffle, queue = updatedQueue) }
        withController { mc ->
            if (mc.mediaItemCount > idx + 1) {
                mc.removeMediaItems(idx + 1, mc.mediaItemCount)
            }
            if (newAfter.isNotEmpty()) {
                mc.addMediaItems(newAfter.map { toMedia3Item(it) })
            }
        }
    }

    fun playNextInQueue(item: MediaItemModel) {
        val queue = _state.value.queue.toMutableList()
        if (queue.isEmpty()) {
            playFromLibrary(item, listOf(item))
            return
        }
        val currentIdx = _state.value.currentIndex.coerceAtLeast(0)
        val existingIdx = queue.indexOfFirst { it.mediaKey == item.mediaKey }
        if (existingIdx == currentIdx) return

        var adjustedCurrent = currentIdx
        if (existingIdx >= 0) {
            queue.removeAt(existingIdx)
            if (existingIdx < adjustedCurrent) adjustedCurrent--
        }
        val insertIndex = (adjustedCurrent + 1).coerceAtMost(queue.size)
        queue.add(insertIndex, item)
        rebuildControllerQueuePreservingCurrent(queue, adjustedCurrent)
    }

    fun addToQueue(item: MediaItemModel) {
        val queue = _state.value.queue.toMutableList()
        if (queue.isEmpty()) {
            playFromLibrary(item, listOf(item))
            return
        }
        if (queue.any { it.mediaKey == item.mediaKey }) return
        queue.add(item)
        _state.update { it.copy(queue = queue) }
        withController { mc ->
            mc.addMediaItem(toMedia3Item(item))
        }
    }

    fun removeFromQueue(index: Int) {
        val queue = _state.value.queue.toMutableList()
        if (index !in queue.indices) return
        val currentIdx = _state.value.currentIndex
        if (queue.size == 1) {
            clearQueue()
            return
        }
        queue.removeAt(index)
        val newCurrent = when {
            index < currentIdx -> currentIdx - 1
            index == currentIdx -> currentIdx.coerceAtMost(queue.lastIndex)
            else -> currentIdx
        }
        if (index == currentIdx) {
            _state.update {
                it.copy(
                    queue = queue,
                    currentIndex = newCurrent,
                    currentItem = queue.getOrNull(newCurrent),
                    hasRenderedFirstFrame = false
                )
            }
            withController { mc ->
                mc.removeMediaItem(index)
                if (!mc.isPlaying) mc.play()
            }
        } else {
            _state.update { it.copy(queue = queue, currentIndex = newCurrent) }
            withController { mc ->
                mc.removeMediaItem(index)
            }
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val queue = _state.value.queue.toMutableList()
        if (fromIndex !in queue.indices || toIndex !in queue.indices || fromIndex == toIndex) return
        val currentIdx = _state.value.currentIndex
        val item = queue.removeAt(fromIndex)
        queue.add(toIndex, item)
        val newCurrent = when {
            fromIndex == currentIdx -> toIndex
            fromIndex < currentIdx && toIndex >= currentIdx -> currentIdx - 1
            fromIndex > currentIdx && toIndex <= currentIdx -> currentIdx + 1
            else -> currentIdx
        }
        _state.update { it.copy(queue = queue, currentIndex = newCurrent) }
        withController { mc ->
            mc.moveMediaItem(fromIndex, toIndex)
        }
    }

    fun jumpToQueueIndex(index: Int) {
        val queue = _state.value.queue
        if (index !in queue.indices) return
        val target = queue[index]
        _progressState.value = PlaybackProgressState(0L, target.durationMs, 0L)
        _state.update {
            it.copy(
                currentIndex = index,
                currentItem = target,
                isBuffering = true,
                hasRenderedFirstFrame = target.type == MediaType.AUDIO,
                videoWidth = target.width,
                videoHeight = target.height
            )
        }
        withController { mc ->
            mc.seekTo(index, 0L)
            mc.play()
        }
    }

    fun clearQueue() {
        persistCurrentPositionNow()
        playRequestSeq.incrementAndGet()
        playLaunchJob?.cancel()
        withController { mc ->
            mc.stop()
            mc.clearMediaItems()
        }
        _progressState.value = PlaybackProgressState()
        _state.update {
            it.copy(
                currentItem = null,
                queue = emptyList(),
                currentIndex = -1,
                isPlaying = false,
                isBuffering = false,
                hasRenderedFirstFrame = false,
                displayMode = PlayerDisplayMode.HIDDEN,
                isFullscreen = false,
                orientationMode = PlayerOrientationMode.PORTRAIT
            )
        }
    }

    fun switchToAudioMode() {
        if (_state.value.currentItem == null) return
        _state.update {
            it.copy(
                displayMode = PlayerDisplayMode.AUDIO_MODE,
                preferAudioModeOnExpand = true,
                audioMiniBannerDismissed = false,
                isFullscreen = false
            )
        }
    }

    fun switchToVideoMode() {
        if (_state.value.currentItem == null) return
        _state.update {
            it.copy(
                displayMode = PlayerDisplayMode.FULL_VIDEO,
                preferAudioModeOnExpand = false,
                audioMiniBannerDismissed = false
            )
        }
    }

    fun minimizeToMiniPlayer() {
        val current = _state.value.currentItem ?: return
        val wasAudio = _state.value.displayMode == PlayerDisplayMode.AUDIO_MODE || current.type == MediaType.AUDIO
        _state.update {
            it.copy(
                displayMode = PlayerDisplayMode.MINI_PLAYER,
                preferAudioModeOnExpand = wasAudio,
                audioMiniBannerDismissed = false,
                isFullscreen = false,
                isControlsLocked = false,
                orientationMode = PlayerOrientationMode.PORTRAIT
            )
        }
    }

    fun onReturnedFromSystemPip() {
        val current = _state.value.currentItem ?: return
        if (current.type == MediaType.VIDEO && !_state.value.preferAudioModeOnExpand) {
            _state.update {
                it.copy(
                    displayMode = PlayerDisplayMode.MINI_PLAYER,
                    preferAudioModeOnExpand = false,
                    audioMiniBannerDismissed = false,
                    isFullscreen = false,
                    isControlsLocked = false,
                    orientationMode = PlayerOrientationMode.PORTRAIT
                )
            }
        }
    }

    fun onSystemPipDismissed() {
        val current = _state.value.currentItem ?: return
        if (current.type == MediaType.VIDEO && !_state.value.preferAudioModeOnExpand) {
            persistCurrentPositionNow()
            withController { mc ->
                if (mc.isPlaying) mc.pause()
            }
            _state.update {
                it.copy(
                    displayMode = PlayerDisplayMode.HIDDEN,
                    isPlaying = false,
                    isFullscreen = false,
                    isControlsLocked = false,
                    orientationMode = PlayerOrientationMode.PORTRAIT
                )
            }
        }
    }

    fun exitVideoPlayer(pausePlayback: Boolean = true) {
        if (pausePlayback) {
            persistCurrentPositionNow()
            withController { mc ->
                if (mc.isPlaying) mc.pause()
            }
        }
        _state.update {
            it.copy(
                displayMode = PlayerDisplayMode.HIDDEN,
                isFullscreen = false,
                isControlsLocked = false,
                orientationMode = PlayerOrientationMode.PORTRAIT
            )
        }
    }

    fun expandFromMiniPlayer() {
        val current = _state.value.currentItem ?: return
        val openAudio = _state.value.preferAudioModeOnExpand || current.type == MediaType.AUDIO
        _state.update {
            it.copy(
                displayMode = if (openAudio) PlayerDisplayMode.AUDIO_MODE else PlayerDisplayMode.FULL_VIDEO,
                audioMiniBannerDismissed = false
            )
        }
    }

    fun dismissAudioMiniPlayerBanner(keepPlaying: Boolean) {
        if (keepPlaying) {
            _state.update {
                it.copy(
                    displayMode = PlayerDisplayMode.MINI_PLAYER,
                    preferAudioModeOnExpand = true,
                    audioMiniBannerDismissed = true
                )
            }
        } else {
            clearQueue()
        }
    }

    fun restoreAudioMiniPlayerBanner() {
        val current = _state.value.currentItem ?: return
        if (current.type == MediaType.AUDIO || _state.value.preferAudioModeOnExpand) {
            _state.update {
                it.copy(
                    displayMode = PlayerDisplayMode.MINI_PLAYER,
                    audioMiniBannerDismissed = false
                )
            }
        }
    }

    fun closeMiniPlayer() {
        clearQueue()
    }

    fun setFullscreen(fullscreen: Boolean) {
        _state.update { it.copy(isFullscreen = fullscreen) }
    }

    fun setOrientationMode(mode: PlayerOrientationMode) {
        _state.update { it.copy(orientationMode = mode) }
    }

    fun toggleOrientationMode() {
        _state.update {
            val next = if (it.orientationMode == PlayerOrientationMode.PORTRAIT) {
                PlayerOrientationMode.LANDSCAPE
            } else {
                PlayerOrientationMode.PORTRAIT
            }
            it.copy(orientationMode = next)
        }
    }

    fun toggleControlsLocked() {
        _state.update { it.copy(isControlsLocked = !it.isControlsLocked) }
    }

    fun cycleAspectRatio() {
        val modes = VideoAspectRatioMode.entries
        val next = modes[(modes.indexOf(_state.value.aspectRatio) + 1) % modes.size]
        _state.update { it.copy(aspectRatio = next) }
    }

    fun setAspectRatio(mode: VideoAspectRatioMode) {
        _state.update { it.copy(aspectRatio = mode) }
    }

    fun selectAudioTrack(option: AudioTrackOption) {
        withController { mc ->
            val groups = mc.currentTracks.groups
            if (option.groupIndex in groups.indices) {
                val trackGroup = groups[option.groupIndex].mediaTrackGroup
                mc.trackSelectionParameters = mc.trackSelectionParameters.buildUpon()
                    .setOverrideForType(TrackSelectionOverride(trackGroup, option.trackIndex))
                    .build()
            }
        }
    }

    fun selectEmbeddedSubtitle(option: SubtitleOption?) {
        _state.update { it.copy(selectedEmbeddedSubtitleId = option?.id) }
        withController { mc ->
            val builder = mc.trackSelectionParameters.buildUpon()
            if (option == null || option.sourceType == SubtitleSourceType.OFF) {
                builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            } else {
                builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                val groups = mc.currentTracks.groups
                if (option.trackGroupIndex in groups.indices) {
                    val tg = groups[option.trackGroupIndex].mediaTrackGroup
                    builder.setOverrideForType(TrackSelectionOverride(tg, option.trackIndex))
                }
            }
            mc.trackSelectionParameters = builder.build()
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun syncMetadataUpdates(allMedia: List<MediaItemModel>) {
        val byKey = allMedia.associateBy { it.mediaKey }
        _state.update { state ->
            val updatedCurrent = state.currentItem?.let { byKey[it.mediaKey] ?: it }
            val updatedQueue = state.queue.map { byKey[it.mediaKey] ?: it }
            if (updatedCurrent == state.currentItem && updatedQueue == state.queue) {
                state
            } else {
                state.copy(currentItem = updatedCurrent, queue = updatedQueue)
            }
        }
    }

    private fun rebuildControllerQueuePreservingCurrent(newQueue: List<MediaItemModel>, currentIdx: Int) {
        _state.update { it.copy(queue = newQueue, currentIndex = currentIdx) }
        withController { mc ->
            if (mc.mediaItemCount > currentIdx + 1) {
                mc.removeMediaItems(currentIdx + 1, mc.mediaItemCount)
            }
            if (currentIdx > 0) {
                mc.removeMediaItems(0, currentIdx)
            }
            val before = newQueue.subList(0, currentIdx)
            val after = newQueue.subList(currentIdx + 1, newQueue.size)
            if (before.isNotEmpty()) {
                mc.addMediaItems(0, before.map { toMedia3Item(it) })
            }
            if (after.isNotEmpty()) {
                mc.addMediaItems(after.map { toMedia3Item(it) })
            }
        }
    }

    private fun withController(action: (MediaController) -> Unit) {
        val mc = controller
        if (mc != null) {
            action(mc)
        } else {
            pendingAction = action
            connect()
        }
    }

    private fun attachPlayerListener(mc: MediaController) {
        if (attachedController === mc) return
        attachedController = mc
        mc.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying) }
                if (!isPlaying) {
                    persistCurrentPositionNow()
                }
            }

            override fun onRenderedFirstFrame() {
                _state.update { it.copy(hasRenderedFirstFrame = true, isBuffering = false) }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val buffering = playbackState == Player.STATE_BUFFERING
                val dur = mc.duration.takeIf { d -> d > 0L } ?: _progressState.value.durationMs
                val pos = mc.currentPosition.coerceAtLeast(0L)
                _progressState.update {
                    it.copy(
                        currentPositionMs = pos,
                        durationMs = dur,
                        bufferedPositionMs = mc.bufferedPosition.coerceAtLeast(0L)
                    )
                }
                _state.update {
                    val markReadyAudio = playbackState == Player.STATE_READY &&
                        (it.currentItem?.type == MediaType.AUDIO || it.displayMode == PlayerDisplayMode.AUDIO_MODE)
                    it.copy(
                        isBuffering = buffering,
                        hasRenderedFirstFrame = it.hasRenderedFirstFrame || markReadyAudio
                    )
                }
                if (playbackState == Player.STATE_ENDED) {
                    persistPositionForCurrent(0L)
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val mediaId = mediaItem?.mediaId ?: return
                val current = _state.value.currentItem
                val queue = _state.value.queue
                val idx = queue.indexOfFirst { it.mediaKey == mediaId }
                if (idx >= 0) {
                    val item = queue[idx]
                    val isDifferent = current?.mediaKey != item.mediaKey
                    val pos = mc.currentPosition.coerceAtLeast(0L)
                    val dur = mc.duration.takeIf { it > 0L } ?: item.durationMs
                    _progressState.value = PlaybackProgressState(
                        currentPositionMs = pos,
                        durationMs = dur,
                        bufferedPositionMs = mc.bufferedPosition.coerceAtLeast(0L)
                    )
                    _state.update {
                        it.copy(
                            currentIndex = idx,
                            currentItem = item,
                            hasRenderedFirstFrame = if (isDifferent) item.type == MediaType.AUDIO else it.hasRenderedFirstFrame,
                            videoWidth = item.width,
                            videoHeight = item.height
                        )
                    }
                    if (isDifferent) {
                        scope.launch(Dispatchers.IO) {
                            libraryRepository.updatePlaybackProgress(item.mediaKey, 0L, markPlayed = true)
                            saveLastWatchedSnapshot(item, 0L)
                        }
                    }
                }
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    _state.update {
                        it.copy(
                            videoWidth = videoSize.width,
                            videoHeight = videoSize.height
                        )
                    }
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                parseTracks(tracks)
            }

            override fun onPlayerError(error: PlaybackException) {
                val failedTitle = _state.value.currentItem?.title ?: "Media"
                _state.update {
                    it.copy(
                        errorMessage = "Unable to play \"$failedTitle\": ${error.errorCodeName}.",
                        isPlaying = false,
                        isBuffering = false
                    )
                }
                if (mc.hasNextMediaItem() && playerPrefs.autoPlayNext) {
                    mc.seekToNextMediaItem()
                    mc.prepare()
                    mc.play()
                }
            }
        })
    }

    private fun parseTracks(tracks: Tracks) {
        val audioList = mutableListOf<AudioTrackOption>()
        val textList = mutableListOf<SubtitleOption>()

        tracks.groups.forEachIndexed { groupIdx, group ->
            when (group.type) {
                C.TRACK_TYPE_AUDIO -> {
                    for (i in 0 until group.length) {
                        val format = group.getTrackFormat(i)
                        val lang = format.language ?: "und"
                        val label = format.label
                            ?: "${lang.uppercase()} Audio ${audioList.size + 1}"
                        audioList.add(
                            AudioTrackOption(
                                id = "audio_${groupIdx}_$i",
                                label = label,
                                language = lang,
                                groupIndex = groupIdx,
                                trackIndex = i,
                                isSelected = group.isTrackSelected(i)
                            )
                        )
                    }
                }
                C.TRACK_TYPE_TEXT -> {
                    for (i in 0 until group.length) {
                        val format = group.getTrackFormat(i)
                        val lang = format.language ?: "und"
                        val label = format.label ?: "Track ${textList.size + 1} (${lang.uppercase()})"
                        textList.add(
                            SubtitleOption(
                                id = "emb_${groupIdx}_$i",
                                label = label,
                                language = lang,
                                sourceType = SubtitleSourceType.EMBEDDED,
                                trackGroupIndex = groupIdx,
                                trackIndex = i
                            )
                        )
                    }
                }
            }
        }
        _state.update {
            if (it.audioTracks == audioList && it.embeddedSubtitles == textList) {
                it
            } else {
                it.copy(
                    audioTracks = audioList,
                    embeddedSubtitles = textList
                )
            }
        }
    }

    private fun syncFromPlayer(mc: MediaController) {
        val dur = mc.duration.takeIf { d -> d > 0L } ?: _progressState.value.durationMs
        _progressState.value = PlaybackProgressState(
            currentPositionMs = mc.currentPosition.coerceAtLeast(0L),
            durationMs = dur,
            bufferedPositionMs = mc.bufferedPosition.coerceAtLeast(0L)
        )
        _state.update {
            it.copy(
                isPlaying = mc.isPlaying,
                playbackSpeed = mc.playbackParameters.speed,
                repeatMode = mc.repeatMode
            )
        }
        parseTracks(mc.currentTracks)
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch(Dispatchers.Main.immediate) {
            while (isActive) {
                val mc = controller
                val ui = _state.value
                val isVisible = ui.displayMode != PlayerDisplayMode.HIDDEN
                if (mc != null && ui.currentItem != null) {
                    val pos = mc.currentPosition.coerceAtLeast(0L)
                    val dur = mc.duration.takeIf { d -> d > 0L } ?: _progressState.value.durationMs
                    val buf = mc.bufferedPosition.coerceAtLeast(0L)
                    val prev = _progressState.value
                    if (prev.currentPositionMs != pos || prev.durationMs != dur || prev.bufferedPositionMs != buf) {
                        _progressState.value = PlaybackProgressState(
                            currentPositionMs = pos,
                            durationMs = dur,
                            bufferedPositionMs = buf
                        )
                    }
                    if (ui.isPlaying != mc.isPlaying) {
                        _state.update { it.copy(isPlaying = mc.isPlaying) }
                    }
                    val now = System.currentTimeMillis()
                    if (mc.isPlaying && now - lastSavedPositionAtMs > 5000L) {
                        lastSavedPositionAtMs = now
                        persistPositionForCurrent(pos)
                    }
                }
                val delayMs = when {
                    mc != null && mc.isPlaying && isVisible -> 160L
                    mc != null && mc.isPlaying -> 450L
                    else -> 650L
                }
                delay(delayMs)
            }
        }
    }

    private fun persistCurrentPositionNow() {
        val pos = controller?.currentPosition?.coerceAtLeast(0L) ?: _progressState.value.currentPositionMs
        persistPositionForCurrent(pos)
    }

    private fun persistPositionForCurrent(pos: Long) {
        val current = _state.value.currentItem ?: return
        val dur = _progressState.value.durationMs.takeIf { it > 0L } ?: current.durationMs
        scope.launch(Dispatchers.IO) {
            libraryRepository.updatePlaybackProgress(current.mediaKey, pos, markPlayed = false)
            saveLastWatchedSnapshot(current.copy(durationMs = dur), pos)
        }
    }

    private suspend fun saveLastWatchedSnapshot(item: MediaItemModel, posMs: Long) {
        if (item.type != MediaType.VIDEO) return
        settingsRepository?.updateLastWatched(
            LastWatchedMediaSnapshot(
                mediaKey = item.mediaKey,
                contentUri = item.contentUri,
                title = item.title,
                positionMs = posMs.coerceAtLeast(0L),
                durationMs = item.durationMs,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    private fun toMedia3Item(item: MediaItemModel): MediaItem {
        val artworkUri = if (item.type == MediaType.AUDIO && item.albumId > 0L) {
            ContentUris.withAppendedId(
                Uri.parse("content://media/external/audio/albumart"),
                item.albumId
            )
        } else {
            Uri.parse(item.contentUri)
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(item.title)
            .setArtist(item.artist.ifBlank { item.folderName })
            .setAlbumTitle(item.album.ifBlank { "Diablo Media" })
            .setArtworkUri(artworkUri)
            .build()
        return MediaItem.Builder()
            .setMediaId(item.mediaKey)
            .setUri(Uri.parse(item.contentUri))
            .setMediaMetadata(metadata)
            .build()
    }
}
