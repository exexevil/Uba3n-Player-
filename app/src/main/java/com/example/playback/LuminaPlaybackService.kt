package com.example.playback

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.LuminaApplication
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class LuminaPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var effectsController: AudioEffectsController? = null

    private val crossfadeRunnable = object : Runnable {
        override fun run() {
            val player = mediaSession?.player ?: return
            val cfg = effectsController?.config?.value
            if (cfg == null || !cfg.crossfadeEnabled || !player.isPlaying) {
                if (player.volume < 0.99f) {
                    player.volume = 1f
                }
                return
            }
            val dur = player.duration
            val pos = player.currentPosition
            val remaining = if (dur > 0L) dur - pos else Long.MAX_VALUE
            val fadeWindow = cfg.crossfadeMs.toLong().coerceIn(400L, 6000L)
            val targetVol = when {
                remaining in 0L..fadeWindow -> (remaining.toFloat() / fadeWindow.toFloat()).coerceIn(0.15f, 1f)
                pos in 0L..(fadeWindow / 2L) -> (pos.toFloat() / (fadeWindow / 2f).coerceAtLeast(1f)).coerceIn(0.35f, 1f)
                else -> 1f
            }
            if (kotlin.math.abs(player.volume - targetVol) > 0.02f) {
                player.volume = targetVol
            }
            mainHandler.postDelayed(this, 140L)
        }
    }

    private fun refreshCrossfadeLoop() {
        mainHandler.removeCallbacks(crossfadeRunnable)
        val player = mediaSession?.player ?: return
        val cfg = effectsController?.config?.value
        if (cfg != null && cfg.crossfadeEnabled && player.isPlaying) {
            mainHandler.post(crossfadeRunnable)
        } else if (player.volume < 0.99f) {
            player.volume = 1f
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        val app = application as? LuminaApplication
        val fx = app?.audioEffectsController
        effectsController = fx

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink? {
                val processors = fx?.let { arrayOf(it.balanceAudioProcessor) } ?: emptyArray()
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(processors)
                    .build()
            }
        }.apply {
            setEnableDecoderFallback(true)
        }

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 4_000,
                /* maxBufferMs = */ 15_000,
                /* bufferForPlaybackMs = */ 250,
                /* bufferForPlaybackAfterRebufferMs = */ 500
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val player = ExoPlayer.Builder(this, renderersFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        fx?.attachToSession(player.audioSessionId)
        fx?.setSleepPauseHandler {
            mainHandler.post {
                player.pause()
            }
        }

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                fx?.attachToSession(audioSessionId)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                refreshCrossfadeLoop()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && fx?.consumeStopAfterCurrentTrack() == true) {
                    player.pause()
                    player.seekTo(0L)
                }
                if (fx?.config?.value?.gaplessEnabled == false) {
                    player.volume = 0.85f
                } else {
                    player.volume = 1f
                }
                refreshCrossfadeLoop()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && fx?.consumeStopAfterCurrentTrack() == true) {
                    player.pause()
                }
                refreshCrossfadeLoop()
            }
        })

        fx?.config?.let { cfgFlow ->
            serviceScope.launch {
                cfgFlow
                    .map { it.crossfadeEnabled }
                    .distinctUntilChanged()
                    .collect { refreshCrossfadeLoop() }
            }
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_PLAYER, true)
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPendingIntent)
            .build()

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(CHANNEL_ID)
            .setChannelName(R.string.playback_notification_channel_name)
            .build()
        setMediaNotificationProvider(notificationProvider)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(crossfadeRunnable)
        serviceScope.cancel()
        effectsController?.setSleepPauseHandler(null)
        effectsController?.detachSession()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.playback_notification_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.playback_notification_channel_desc)
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    companion object {
        const val CHANNEL_ID = "lumina_playback_channel"
        const val EXTRA_OPEN_PLAYER = "extra_open_player"
    }
}
