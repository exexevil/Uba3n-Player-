package com.example.playback

import android.app.Activity
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.graphics.drawable.Icon
import android.os.Build
import android.util.Rational
import androidx.annotation.RequiresApi
import com.example.domain.model.MediaType
import com.example.domain.model.PipAspectRatioOption
import com.example.domain.model.PlayerPreferences

object PipController {
    const val ACTION_PIP_PLAY_PAUSE = "com.example.diablo.ACTION_PIP_PLAY_PAUSE"
    const val ACTION_PIP_PREV = "com.example.diablo.ACTION_PIP_PREV"
    const val ACTION_PIP_NEXT = "com.example.diablo.ACTION_PIP_NEXT"

    fun shouldAutoEnterPip(
        playback: PlaybackUiState,
        prefs: PlayerPreferences
    ): Boolean {
        val current = playback.currentItem ?: return false
        return prefs.pipEnabled &&
            prefs.autoEnterPip &&
            playback.displayMode == PlayerDisplayMode.FULL_VIDEO &&
            current.type == MediaType.VIDEO &&
            !playback.preferAudioModeOnExpand &&
            playback.isPlaying
    }

    fun shouldEnterPipOnBack(
        playback: PlaybackUiState,
        prefs: PlayerPreferences
    ): Boolean = shouldAutoEnterPip(playback, prefs)

    fun resolveAspectRatio(
        videoWidth: Int,
        videoHeight: Int,
        option: PipAspectRatioOption
    ): Pair<Int, Int> {
        val rawNum: Int
        val rawDen: Int
        if (option == PipAspectRatioOption.AUTO && videoWidth > 0 && videoHeight > 0) {
            rawNum = videoWidth
            rawDen = videoHeight
        } else {
            rawNum = option.width
            rawDen = option.height
        }
        val ratio = rawNum.toFloat() / rawDen.coerceAtLeast(1).toFloat()
        // Android PiP rejects aspect ratios outside [1/2.39, 2.39/1].
        return when {
            ratio < (100f / 239f) -> 100 to 239
            ratio > (239f / 100f) -> 239 to 100
            else -> rawNum to rawDen.coerceAtLeast(1)
        }
    }

    fun supportsPip(context: Context): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }

    fun updatePipParams(
        activity: Activity,
        playback: PlaybackUiState,
        prefs: PlayerPreferences,
        sourceRect: Rect?
    ) {
        if (!supportsPip(activity)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val params = buildPipParams(activity, playback, prefs, sourceRect)
                activity.setPictureInPictureParams(params)
            }
        }
    }

    fun enterPip(
        activity: Activity?,
        playback: PlaybackUiState,
        prefs: PlayerPreferences,
        sourceRect: Rect?
    ): Boolean {
        if (activity == null || !prefs.pipEnabled || !supportsPip(activity)) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return runCatching {
            val params = buildPipParams(activity, playback, prefs, sourceRect)
            activity.enterPictureInPictureMode(params)
        }.getOrDefault(false)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun buildPipParams(
        context: Context,
        playback: PlaybackUiState,
        prefs: PlayerPreferences,
        sourceRect: Rect?
    ): PictureInPictureParams {
        val (num, den) = resolveAspectRatio(
            videoWidth = playback.videoWidth,
            videoHeight = playback.videoHeight,
            option = prefs.pipAspectRatio
        )
        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(num, den))
            .setActions(buildRemoteActions(context, playback.isPlaying, prefs))

        if (sourceRect != null && !sourceRect.isEmpty && sourceRect.width() > 0 && sourceRect.height() > 0) {
            builder.setSourceRectHint(sourceRect)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(shouldAutoEnterPip(playback, prefs))
            builder.setSeamlessResizeEnabled(true)
        }
        return builder.build()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun buildRemoteActions(
        context: Context,
        isPlaying: Boolean,
        prefs: PlayerPreferences
    ): List<RemoteAction> {
        val actions = mutableListOf<RemoteAction>()

        if (prefs.pipShowNextPrev) {
            val prevIntent = PendingIntent.getBroadcast(
                context,
                101,
                Intent(ACTION_PIP_PREV).setPackage(context.packageName),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            actions += RemoteAction(
                Icon.createWithResource(context, android.R.drawable.ic_media_previous),
                "Previous",
                "Previous video",
                prevIntent
            )
        }

        if (prefs.pipShowPlayPause) {
            val playPauseIntent = PendingIntent.getBroadcast(
                context,
                102,
                Intent(ACTION_PIP_PLAY_PAUSE).setPackage(context.packageName),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val iconRes = if (isPlaying) {
                android.R.drawable.ic_media_pause
            } else {
                android.R.drawable.ic_media_play
            }
            val label = if (isPlaying) "Pause" else "Play"
            actions += RemoteAction(
                Icon.createWithResource(context, iconRes),
                label,
                label,
                playPauseIntent
            )
        }

        if (prefs.pipShowNextPrev) {
            val nextIntent = PendingIntent.getBroadcast(
                context,
                103,
                Intent(ACTION_PIP_NEXT).setPackage(context.packageName),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            actions += RemoteAction(
                Icon.createWithResource(context, android.R.drawable.ic_media_next),
                "Next",
                "Next video",
                nextIntent
            )
        }

        return actions
    }
}
