package com.example

import android.app.PictureInPictureParams
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.playback.LuminaPlaybackService
import com.example.playback.PlayerDisplayMode
import com.example.ui.LuminaRootApp
import com.example.ui.LuminaViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: LuminaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            LuminaRootApp(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.onPermissionsResult()
        viewModel.onAppResumed()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            viewModel.onAppBackgrounded()
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val pb = viewModel.playbackState.value
        val miniCfg = viewModel.settings.value.miniPlayer
        val prefs = viewModel.settings.value.playerPrefs
        if (miniCfg.crossAppOverlayEnabled && viewModel.overlayManager.canDrawOverlays() && pb.currentItem != null) {
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (prefs.autoEnterPip &&
                pb.displayMode == PlayerDisplayMode.FULL_VIDEO &&
                pb.isPlaying
            ) {
                runCatching {
                    val w = pb.videoWidth.takeIf { it > 0 } ?: 16
                    val h = pb.videoHeight.takeIf { it > 0 } ?: 9
                    val aspectRatio = Rational(w, h).coerceIn(Rational(100, 239), Rational(239, 100))
                    val params = PictureInPictureParams.Builder()
                        .setAspectRatio(aspectRatio)
                        .build()
                    enterPictureInPictureMode(params)
                }
            }
        }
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
