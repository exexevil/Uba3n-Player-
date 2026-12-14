package com.example.playback

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.MainActivity
import com.example.R
import com.example.domain.model.MediaItemModel
import com.example.domain.model.MediaType
import com.example.domain.model.MiniPlayerConfig
import com.example.domain.model.MiniPlayerGeometry
import com.example.domain.model.MiniPlayerSizePreset
import kotlin.math.abs

@OptIn(UnstableApi::class)
class CrossAppOverlayManager(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val autoHideRunnable = Runnable { setControlsVisible(visible = false, animate = true) }

    private var rootView: FrameLayout? = null
    private var playerView: PlayerView? = null
    private var controlsContainer: LinearLayout? = null
    private var resizeHandleView: View? = null
    private var playPauseBtn: ImageButton? = null
    private var titleView: TextView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var isAudioOnlyOverlay: Boolean = false
    private var currentConfig: MiniPlayerConfig = MiniPlayerConfig()
    private var controlsVisible: Boolean = true

    val isShowing: Boolean
        get() = rootView != null

    fun canDrawOverlays(): Boolean = Settings.canDrawOverlays(context)

    fun buildOverlayPermissionIntent(): Intent {
        return Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    @SuppressLint("ClickableViewAccessibility", "InflateParams")
    fun showOrUpdateOverlay(
        player: Player?,
        item: MediaItemModel,
        isAudioMode: Boolean,
        isPlaying: Boolean,
        config: MiniPlayerConfig,
        onTogglePlayPause: () -> Unit,
        onExpandToApp: () -> Unit,
        onCloseOverlay: () -> Unit,
        onPositionChanged: (Int, Int) -> Unit,
        onSizeChanged: (Float, Float) -> Unit = { _, _ -> }
    ) {
        if (!canDrawOverlays()) return
        currentConfig = config
        isAudioOnlyOverlay = isAudioMode || item.type == MediaType.AUDIO

        if (rootView != null) {
            updateContent(player, item, isPlaying)
            return
        }

        val density = context.resources.displayMetrics.density
        val displayMetrics = context.resources.displayMetrics

        val baseWidthDp = if (isAudioOnlyOverlay) {
            268f * config.sizeScale
        } else if (config.sizePreset == MiniPlayerSizePreset.CUSTOM) {
            config.customWidthDp
        } else {
            config.sizePreset.widthDp
        }
        val baseHeightDp = if (isAudioOnlyOverlay) {
            76f
        } else if (config.sizePreset == MiniPlayerSizePreset.CUSTOM) {
            config.customHeightDp
        } else {
            config.sizePreset.heightDp
        }

        val initialWidthPx = (baseWidthDp * density).toInt()
            .coerceIn((164f * density).toInt(), (displayMetrics.widthPixels - 24).coerceAtLeast(200))
        val initialHeightPx = (baseHeightDp * density).toInt()
            .coerceIn((72f * density).toInt(), (displayMetrics.heightPixels * 0.55f).toInt())

        val cornerPx = config.cornerRadiusDp.coerceIn(10f, 28f) * density
        val borderWidthPx = config.borderThicknessDp.coerceIn(0.5f, 3f) * density

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            initialWidthPx,
            initialHeightPx,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = config.overlayX.coerceIn(12, (displayMetrics.widthPixels - initialWidthPx - 12).coerceAtLeast(12))
            y = config.overlayY.coerceIn(48, (displayMetrics.heightPixels - initialHeightPx - 96).coerceAtLeast(48))
        }
        layoutParams = params

        val container = FrameLayout(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = cornerPx
                setColor(Color.argb(232, 13, 18, 34))
                val borderColor = if (config.useAmbientBorder) {
                    Color.argb(178, 56, 189, 248)
                } else {
                    config.borderColorArgb.toInt()
                }
                setStroke(borderWidthPx.toInt().coerceAtLeast(1), borderColor)
            }
            clipToOutline = true
            elevation = (14f * config.shadowIntensity.coerceIn(0.1f, 1f)) * density
            alpha = 0f
            scaleX = 0.92f
            scaleY = 0.92f
        }

        if (!isAudioOnlyOverlay) {
            val pv = LayoutInflater.from(context)
                .inflate(R.layout.lumina_overlay_player_view, container, false) as PlayerView
            pv.layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            pv.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
            pv.player = player
            playerView = pv
            container.addView(pv)
        }

        val controlsBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((10 * density).toInt(), (6 * density).toInt(), (10 * density).toInt(), (6 * density).toInt())
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.argb(0, 7, 9, 18), Color.argb(215, 7, 9, 18))
            )
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
        }
        controlsContainer = controlsBar

        val titleTv = TextView(context).apply {
            text = item.title
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleView = titleTv
        controlsBar.addView(titleTv)

        val btnSize = (34 * density).toInt()
        val ppBtn = createOverlayIconButton(
            resId = if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
            contentDesc = if (isPlaying) "Pause" else "Play",
            sizePx = btnSize
        ) {
            scheduleAutoHide()
            onTogglePlayPause()
        }
        playPauseBtn = ppBtn
        controlsBar.addView(ppBtn)

        val expandBtn = createOverlayIconButton(
            resId = android.R.drawable.ic_menu_crop,
            contentDesc = "Expand Lumina",
            sizePx = btnSize
        ) {
            hideOverlay()
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(LuminaPlaybackService.EXTRA_OPEN_PLAYER, true)
            }
            context.startActivity(intent)
            onExpandToApp()
        }
        controlsBar.addView(expandBtn)

        val closeBtn = createOverlayIconButton(
            resId = android.R.drawable.ic_menu_close_clear_cancel,
            contentDesc = "Close floating player",
            sizePx = btnSize
        ) {
            hideOverlay()
            onCloseOverlay()
        }
        controlsBar.addView(closeBtn)

        container.addView(controlsBar)

        if (!isAudioOnlyOverlay) {
            val handlePx = (config.resizeHandleSizeDp.coerceIn(18f, 40f) * density).toInt()
            val handle = View(context).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.argb(190, 56, 189, 248))
                    setStroke((1.5f * density).toInt(), Color.WHITE)
                }
                layoutParams = FrameLayout.LayoutParams(handlePx / 2, handlePx / 2, Gravity.BOTTOM or Gravity.END).apply {
                    rightMargin = (6 * density).toInt()
                    bottomMargin = (6 * density).toInt()
                }
                contentDescription = "Resize floating video"
            }
            resizeHandleView = handle
            var resizeStartW = initialWidthPx
            var resizeStartH = initialHeightPx
            var resizeTouchX = 0f
            var resizeTouchY = 0f
            handle.setOnTouchListener { _, event ->
                val lp = layoutParams ?: return@setOnTouchListener false
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        resizeStartW = lp.width
                        resizeStartH = lp.height
                        resizeTouchX = event.rawX
                        resizeTouchY = event.rawY
                        cancelAutoHide()
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val deltaXDp = (event.rawX - resizeTouchX) / density
                        val deltaYDp = (event.rawY - resizeTouchY) / density
                        val (newW, newH) = MiniPlayerGeometry.clampSize(
                            desiredWidthDp = (resizeStartW / density) + deltaXDp,
                            desiredHeightDp = (resizeStartH / density) + deltaYDp,
                            config = currentConfig,
                            maxAvailableWidthDp = (displayMetrics.widthPixels - 24) / density,
                            maxAvailableHeightDp = (displayMetrics.heightPixels - 96) / density
                        )
                        lp.width = (newW * density).toInt()
                        lp.height = (newH * density).toInt()
                        runCatching { windowManager.updateViewLayout(container, lp) }
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        onSizeChanged(lp.width / density, lp.height / density)
                        scheduleAutoHide()
                        true
                    }
                    else -> false
                }
            }
            container.addView(handle)
        }

        val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
        var startX = 0
        var startY = 0
        var touchStartX = 0f
        var touchStartY = 0f
        var isDragging = false

        container.setOnTouchListener { _, event ->
            val lp = layoutParams ?: return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = lp.x
                    startY = lp.y
                    touchStartX = event.rawX
                    touchStartY = event.rawY
                    isDragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchStartX).toInt()
                    val dy = (event.rawY - touchStartY).toInt()
                    if (!isDragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                        isDragging = true
                    }
                    if (isDragging) {
                        val maxW = (displayMetrics.widthPixels - lp.width - 8).coerceAtLeast(8)
                        val maxH = (displayMetrics.heightPixels - lp.height - 24).coerceAtLeast(24)
                        lp.x = (startX + dx).coerceIn(8, maxW)
                        lp.y = (startY + dy).coerceIn(24, maxH)
                        runCatching { windowManager.updateViewLayout(container, lp) }
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (isDragging) {
                        onPositionChanged(lp.x, lp.y)
                        scheduleAutoHide()
                    } else {
                        setControlsVisible(visible = !controlsVisible || !currentConfig.autoHideControlsEnabled, animate = true)
                        if (controlsVisible) scheduleAutoHide()
                    }
                    true
                }
                else -> false
            }
        }

        runCatching {
            windowManager.addView(container, params)
            rootView = container
            controlsVisible = true
            container.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(220L)
                .start()
            scheduleAutoHide()
        }
    }

    fun updateContent(player: Player?, item: MediaItemModel?, isPlaying: Boolean) {
        if (rootView == null) return
        if (item == null) {
            hideOverlay()
            return
        }
        titleView?.text = item.title
        playPauseBtn?.setImageResource(
            if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        )
        playerView?.let { pv ->
            if (pv.player !== player) {
                pv.player = player
            }
        }
    }

    fun hideOverlay() {
        cancelAutoHide()
        playerView?.player = null
        playerView = null
        controlsContainer = null
        resizeHandleView = null
        playPauseBtn = null
        titleView = null
        layoutParams = null
        rootView?.let { view ->
            runCatching { windowManager.removeViewImmediate(view) }
        }
        rootView = null
    }

    private fun scheduleAutoHide() {
        cancelAutoHide()
        if (currentConfig.autoHideControlsEnabled && rootView != null) {
            mainHandler.postDelayed(autoHideRunnable, currentConfig.resolvedAutoHideDelayMs())
        }
    }

    private fun cancelAutoHide() {
        mainHandler.removeCallbacks(autoHideRunnable)
    }

    private fun setControlsVisible(visible: Boolean, animate: Boolean) {
        controlsVisible = visible
        val duration = if (animate) currentConfig.controlsAnimationDurationMs.toLong().coerceIn(80L, 600L) else 0L
        listOfNotNull(controlsContainer, resizeHandleView).forEach { view ->
            view.animate().cancel()
            if (visible) {
                view.visibility = View.VISIBLE
                if (animate && currentConfig.controlsFadeInEnabled) {
                    view.animate().alpha(1f).setDuration(duration).start()
                } else {
                    view.alpha = 1f
                }
            } else {
                if (animate && currentConfig.controlsFadeOutEnabled) {
                    view.animate()
                        .alpha(0f)
                        .setDuration(duration)
                        .withEndAction { view.visibility = View.GONE }
                        .start()
                } else {
                    view.alpha = 0f
                    view.visibility = View.GONE
                }
            }
        }
    }

    private fun createOverlayIconButton(
        resId: Int,
        contentDesc: String,
        sizePx: Int,
        onClick: () -> Unit
    ): ImageButton {
        return ImageButton(context).apply {
            setImageResource(resId)
            contentDescription = contentDesc
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setColorFilter(Color.WHITE)
            setBackgroundColor(Color.TRANSPARENT)
            layoutParams = LinearLayout.LayoutParams(sizePx, sizePx)
            setOnClickListener { onClick() }
        }
    }
}
