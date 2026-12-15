package com.example.ambient

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import com.example.domain.model.MediaItemModel
import com.example.domain.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

data class AmbientPalette(
    val primary: Color,
    val secondary: Color,
    val darkAccent: Color
) {
    companion object {
        val Default = AmbientPalette(
            primary = Color(0xFFDC2626),
            secondary = Color(0xFF8B5CF6),
            darkAccent = Color(0xFF0A0610)
        )
    }
}

class AmbientColorEngine(private val context: Context) {

    private val cache = LruCache<String, AmbientPalette>(160)
    private val decodeSemaphore = Semaphore(3)

    fun clearCache() {
        cache.evictAll()
    }

    fun getCachedPalette(mediaKey: String): AmbientPalette? = cache.get(mediaKey)

    suspend fun getOrExtractPalette(item: MediaItemModel): AmbientPalette {
        cache.get(item.mediaKey)?.let { return it }

        return withContext(Dispatchers.IO) {
            cache.get(item.mediaKey)?.let { return@withContext it }

            decodeSemaphore.withPermit {
                cache.get(item.mediaKey)?.let { return@withPermit it }
                val bitmap = loadSmallThumbnail(item)
                val extracted = if (bitmap != null) {
                    extractFromBitmap(bitmap).also {
                        if (!bitmap.isRecycled) bitmap.recycle()
                    }
                } else {
                    fallbackPaletteForKey(item.mediaKey)
                }
                cache.put(item.mediaKey, extracted)
                extracted
            }
        }
    }

    private fun loadSmallThumbnail(item: MediaItemModel): Bitmap? {
        val uri = Uri.parse(item.contentUri)
        if (item.type == MediaType.VIDEO) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching {
                    return context.contentResolver.loadThumbnail(uri, Size(128, 72), null)
                }
            }
            val retriever = MediaMetadataRetriever()
            return try {
                retriever.setDataSource(context, uri)
                val frame = retriever.getFrameAtTime(
                    (item.durationMs * 1000L / 5L).coerceAtLeast(0L),
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                )
                frame?.let { scaleDown(it, 128) }
            } catch (_: Throwable) {
                null
            } finally {
                runCatching { retriever.release() }
            }
        } else {
            if (item.albumId > 0L) {
                runCatching {
                    val albumArtUri = ContentUris.withAppendedId(
                        Uri.parse("content://media/external/audio/albumart"),
                        item.albumId
                    )
                    context.contentResolver.openInputStream(albumArtUri)?.use { stream ->
                        val decoded = BitmapFactory.decodeStream(stream)
                        if (decoded != null) return scaleDown(decoded, 96)
                    }
                }
            }
            val retriever = MediaMetadataRetriever()
            return try {
                retriever.setDataSource(context, uri)
                val art = retriever.embeddedPicture
                art?.let { bytes ->
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let { scaleDown(it, 96) }
                }
            } catch (_: Throwable) {
                null
            } finally {
                runCatching { retriever.release() }
            }
        }
    }

    private fun scaleDown(source: Bitmap, maxDim: Int): Bitmap {
        val ratio = minOf(
            maxDim.toFloat() / source.width.coerceAtLeast(1),
            maxDim.toFloat() / source.height.coerceAtLeast(1),
            1f
        )
        if (ratio >= 0.95f) return source
        val targetW = (source.width * ratio).toInt().coerceAtLeast(16)
        val targetH = (source.height * ratio).toInt().coerceAtLeast(16)
        val scaled = Bitmap.createScaledBitmap(source, targetW, targetH, true)
        if (scaled != source && !source.isRecycled) source.recycle()
        return scaled
    }

    private fun extractFromBitmap(bitmap: Bitmap): AmbientPalette {
        val palette = Palette.from(bitmap)
            .maximumColorCount(12)
            .generate()

        val defaultPrimary = AmbientPalette.Default.primary.toArgb()
        val defaultSecondary = AmbientPalette.Default.secondary.toArgb()

        val rawPrimary = palette.vibrantSwatch?.rgb
            ?: palette.lightVibrantSwatch?.rgb
            ?: palette.dominantSwatch?.rgb
            ?: palette.mutedSwatch?.rgb
            ?: defaultPrimary

        val rawSecondary = palette.lightVibrantSwatch?.rgb?.takeIf { it != rawPrimary }
            ?: palette.darkVibrantSwatch?.rgb?.takeIf { it != rawPrimary }
            ?: palette.mutedSwatch?.rgb?.takeIf { it != rawPrimary }
            ?: shiftHue(rawPrimary, 42f)

        val rawDark = palette.darkVibrantSwatch?.rgb
            ?: palette.darkMutedSwatch?.rgb
            ?: ColorUtils.blendARGB(rawPrimary, android.graphics.Color.BLACK, 0.72f)

        return AmbientPalette(
            primary = normalizeAmbientColor(Color(rawPrimary)),
            secondary = normalizeAmbientColor(Color(rawSecondary)),
            darkAccent = Color(rawDark)
        )
    }

    private fun normalizeAmbientColor(color: Color): Color {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(color.toArgb(), hsl)
        hsl[1] = hsl[1].coerceIn(0.38f, 0.88f)
        hsl[2] = hsl[2].coerceIn(0.36f, 0.66f)
        return Color(ColorUtils.HSLToColor(hsl))
    }

    private fun shiftHue(argb: Int, degrees: Float): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(argb, hsl)
        hsl[0] = (hsl[0] + degrees) % 360f
        return ColorUtils.HSLToColor(hsl)
    }

    private fun fallbackPaletteForKey(key: String): AmbientPalette {
        val hue = ((key.hashCode() and 0x7FFFFFFF) % 360).toFloat()
        val primary = Color(ColorUtils.HSLToColor(floatArrayOf(hue, 0.65f, 0.54f)))
        val secondary = Color(ColorUtils.HSLToColor(floatArrayOf((hue + 48f) % 360f, 0.62f, 0.50f)))
        val dark = Color(ColorUtils.HSLToColor(floatArrayOf(hue, 0.45f, 0.14f)))
        return AmbientPalette(primary, secondary, dark)
    }
}
