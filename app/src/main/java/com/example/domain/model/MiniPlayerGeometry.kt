package com.example.domain.model

data class MiniPlayerBounds(
    val widthDp: Float,
    val heightDp: Float,
    val offsetXDp: Float,
    val offsetYDp: Float
)

object MiniPlayerGeometry {

    fun clampSize(
        desiredWidthDp: Float,
        desiredHeightDp: Float,
        config: MiniPlayerConfig,
        maxAvailableWidthDp: Float,
        maxAvailableHeightDp: Float,
        videoAspectRatio: Float? = null
    ): Pair<Float, Float> {
        val safeMaxW = minOf(config.maxWidthDp, maxAvailableWidthDp).coerceAtLeast(80f)
        val safeMinW = config.minWidthDp.coerceAtMost(safeMaxW).coerceAtLeast(64f)
        val safeMaxH = minOf(config.maxHeightDp, maxAvailableHeightDp).coerceAtLeast(64f)
        val safeMinH = config.minHeightDp.coerceAtMost(safeMaxH).coerceAtLeast(48f)

        if (!config.aspectRatioLocked) {
            return desiredWidthDp.coerceIn(safeMinW, safeMaxW) to
                desiredHeightDp.coerceIn(safeMinH, safeMaxH)
        }

        val ratio = (videoAspectRatio?.takeIf { it > 0.25f && it < 4f } ?: (16f / 9f))
        var w = desiredWidthDp.coerceIn(safeMinW, safeMaxW)
        var h = w / ratio

        if (h > safeMaxH) {
            h = safeMaxH
            w = (h * ratio).coerceIn(safeMinW, safeMaxW)
            h = (w / ratio).coerceIn(safeMinH, safeMaxH)
        } else if (h < safeMinH) {
            h = safeMinH
            w = (h * ratio).coerceIn(safeMinW, safeMaxW)
            h = (w / ratio).coerceIn(safeMinH, safeMaxH)
        }

        return w to h
    }

    fun clampPosition(
        xDp: Float,
        yDp: Float,
        widthDp: Float,
        heightDp: Float,
        config: MiniPlayerConfig,
        containerWidthDp: Float,
        containerHeightDp: Float,
        topSafeDp: Float = 8f,
        bottomSafeDp: Float = 8f,
        snapToEdge: Boolean = false
    ): Pair<Float, Float> {
        val margin = config.edgeMarginDp.coerceAtLeast(0f)
        val minX = margin
        val maxX = (containerWidthDp - widthDp - margin).coerceAtLeast(minX)
        val minY = topSafeDp + margin
        val maxY = (containerHeightDp - bottomSafeDp - heightDp - margin).coerceAtLeast(minY)

        val clampedX = xDp.coerceIn(minX, maxX)
        val clampedY = yDp.coerceIn(minY, maxY)

        val finalX = if (snapToEdge) {
            if ((clampedX - minX) <= (maxX - clampedX)) minX else maxX
        } else {
            clampedX
        }

        return finalX to clampedY
    }

    fun resolveInitialBounds(
        config: MiniPlayerConfig,
        containerWidthDp: Float,
        containerHeightDp: Float,
        topSafeDp: Float = 8f,
        bottomSafeDp: Float = 8f,
        videoAspectRatio: Float? = null
    ): MiniPlayerBounds {
        val margin = config.edgeMarginDp.coerceAtLeast(0f)
        val maxAvailW = (containerWidthDp - margin * 2f).coerceAtLeast(80f)
        val maxAvailH = (containerHeightDp - topSafeDp - bottomSafeDp - margin * 2f).coerceAtLeast(64f)

        val desiredW = if (config.sizePreset == MiniPlayerSizePreset.CUSTOM) {
            config.customWidthDp
        } else {
            config.sizePreset.widthDp
        }
        val desiredH = if (config.sizePreset == MiniPlayerSizePreset.CUSTOM) {
            config.customHeightDp
        } else {
            config.sizePreset.heightDp
        }

        val (widthDp, heightDp) = clampSize(
            desiredWidthDp = desiredW,
            desiredHeightDp = desiredH,
            config = config,
            maxAvailableWidthDp = maxAvailW,
            maxAvailableHeightDp = maxAvailH,
            videoAspectRatio = videoAspectRatio
        )

        val minX = margin
        val maxX = (containerWidthDp - widthDp - margin).coerceAtLeast(minX)
        val centerX = (minX + maxX) / 2f
        val minY = topSafeDp + margin
        val maxY = (containerHeightDp - bottomSafeDp - heightDp - margin).coerceAtLeast(minY)
        val centerY = (minY + maxY) / 2f

        val (rawX, rawY) = if (
            config.rememberLastPosition &&
            config.savedPosXDp >= 0f &&
            config.savedPosYDp >= 0f
        ) {
            config.savedPosXDp to config.savedPosYDp
        } else {
            when (config.alignmentPreset) {
                MiniPlayerAlignment.TOP_LEFT -> minX to minY
                MiniPlayerAlignment.TOP_CENTER -> centerX to minY
                MiniPlayerAlignment.TOP_RIGHT -> maxX to minY
                MiniPlayerAlignment.LEFT -> minX to centerY
                MiniPlayerAlignment.RIGHT -> maxX to centerY
                MiniPlayerAlignment.BOTTOM_LEFT -> minX to maxY
                MiniPlayerAlignment.BOTTOM_CENTER -> centerX to maxY
                MiniPlayerAlignment.BOTTOM_RIGHT,
                MiniPlayerAlignment.FREE -> maxX to maxY
            }
        }

        val (offsetXDp, offsetYDp) = clampPosition(
            xDp = rawX,
            yDp = rawY,
            widthDp = widthDp,
            heightDp = heightDp,
            config = config,
            containerWidthDp = containerWidthDp,
            containerHeightDp = containerHeightDp,
            topSafeDp = topSafeDp,
            bottomSafeDp = bottomSafeDp,
            snapToEdge = false
        )

        return MiniPlayerBounds(
            widthDp = widthDp,
            heightDp = heightDp,
            offsetXDp = offsetXDp,
            offsetYDp = offsetYDp
        )
    }
}
