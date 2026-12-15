package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.domain.model.MediaType
import com.example.domain.model.PipAspectRatioOption
import com.example.playback.LuminaPlaybackService
import com.example.playback.PipController
import com.example.playback.PlayerDisplayMode
import com.example.ui.LuminaRootApp
import com.example.ui.LuminaViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private data class PipParamsKey(
    val mediaKey: String?,
    val displayMode: PlayerDisplayMode,
    val isPlaying: Boolean,
    val videoWidth: Int,
    val videoHeight: Int,
    val pipEnabled: Boolean,
    val autoEnterPip: Boolean,
    val pipShowPlayPause: Boolean,
    val pipShowNextPrev: Boolean,
    val pipAspectRatio: PipAspectRatioOption
)

class MainActivity : ComponentActivity() {

    private val viewModel: LuminaViewModel by viewModels()
    private val isInPipModeFlow = MutableStateFlow(false)
    private var latestVideoSourceRect: Rect? = null
    private var exitingPipPendingLifecycleStop = false

    private val pipActionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                PipController.ACTION_PIP_PLAY_PAUSE -> viewModel.playback.togglePlayPause()
                PipController.ACTION_PIP_PREV -> viewModel.playback.previousTrack()
                PipController.ACTION_PIP_NEXT -> viewModel.playback.nextTrack()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val launchedWithDirectIntent = isDirectPlaybackIntent(intent)
        handleIncomingIntent(intent)

        val pipFilter = IntentFilter().apply {
            addAction(PipController.ACTION_PIP_PLAY_PAUSE)
            addAction(PipController.ACTION_PIP_PREV)
            addAction(PipController.ACTION_PIP_NEXT)
        }
        ContextCompat.registerReceiver(
            this,
            pipActionReceiver,
            pipFilter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        lifecycleScope.launch {
            combine(
                viewModel.playbackState,
                viewModel.settings
            ) { pb, settings ->
                val prefs = settings.playerPrefs
                Triple(
                    PipParamsKey(
                        mediaKey = pb.currentItem?.mediaKey,
                        displayMode = pb.displayMode,
                        isPlaying = pb.isPlaying,
                        videoWidth = pb.videoWidth,
                        videoHeight = pb.videoHeight,
                        pipEnabled = prefs.pipEnabled,
                        autoEnterPip = prefs.autoEnterPip,
                        pipShowPlayPause = prefs.pipShowPlayPause,
                        pipShowNextPrev = prefs.pipShowNextPrev,
                        pipAspectRatio = prefs.pipAspectRatio
                    ),
                    pb,
                    prefs
                )
            }
                .distinctUntilChanged { old, new -> old.first == new.first }
                .collect { (_, pb, prefs) ->
                    if (pb.displayMode == PlayerDisplayMode.FULL_VIDEO && prefs.pipEnabled) {
                        PipController.updatePipParams(
                            activity = this@MainActivity,
                            playback = pb,
                            prefs = prefs,
                            sourceRect = latestVideoSourceRect
                        )
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        PipController.updatePipParams(
                            activity = this@MainActivity,
                            playback = pb,
                            prefs = prefs,
                            sourceRect = null
                        )
                    }
                }
        }

        val allowColdStartupAnimation = savedInstanceState == null && !launchedWithDirectIntent
        setContent {
            val pipMode by isInPipModeFlow.collectAsStateWithLifecycle()
            LuminaRootApp(
                viewModel = viewModel,
                isInPipMode = pipMode,
                allowColdStartupAnimation = allowColdStartupAnimation,
                onEnterPip = { triggerManualPip() },
                onVideoBoundsChanged = { rect -> latestVideoSourceRect = rect }
            )
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(pipActionReceiver) }
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        exitingPipPendingLifecycleStop = false
        viewModel.onPermissionsResult()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            val pb = viewModel.playbackState.value
            val inPip = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                isInPictureInPictureMode
            } else {
                isInPipModeFlow.value
            }
            if (!inPip && exitingPipPendingLifecycleStop) {
                exitingPipPendingLifecycleStop = false
                viewModel.playback.onSystemPipDismissed()
                return
            }
            // Pause standalone video if the user backgrounded without PiP or Audio Mode.
            if (!inPip &&
                (pb.displayMode == PlayerDisplayMode.FULL_VIDEO || pb.displayMode == PlayerDisplayMode.MINI_PLAYER) &&
                pb.currentItem?.type == MediaType.VIDEO &&
                !pb.preferAudioModeOnExpand
            ) {
                viewModel.playback.playerOrNull?.let { player ->
                    if (player.isPlaying) player.pause()
                }
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT in Build.VERSION_CODES.O until Build.VERSION_CODES.S) {
            val pb = viewModel.playbackState.value
            val prefs = viewModel.settings.value.playerPrefs
            if (PipController.shouldAutoEnterPip(pb, prefs)) {
                triggerManualPip()
            }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        val wasInPip = isInPipModeFlow.value
        isInPipModeFlow.value = isInPictureInPictureMode
        if (isInPictureInPictureMode) {
            exitingPipPendingLifecycleStop = false
        } else if (wasInPip) {
            exitingPipPendingLifecycleStop = true
            viewModel.playback.onReturnedFromSystemPip()
        }
    }

    private fun triggerManualPip() {
        PipController.enterPip(
            activity = this,
            playback = viewModel.playbackState.value,
            prefs = viewModel.settings.value.playerPrefs,
            sourceRect = latestVideoSourceRect
        )
    }

    private fun isDirectPlaybackIntent(intent: Intent?): Boolean {
        if (intent == null) return false
        return intent.getBooleanExtra(LuminaPlaybackService.EXTRA_OPEN_PLAYER, false) ||
            (intent.action == Intent.ACTION_VIEW && intent.data != null)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(LuminaPlaybackService.EXTRA_OPEN_PLAYER, false)) {
            viewModel.playback.expandFromMiniPlayer()
            return
        }
        if (intent.action == Intent.ACTION_VIEW) {
            intent.data?.let { uri ->
                viewModel.openExternalUri(uri)
            }
        }
    }
}
