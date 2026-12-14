package com.example

import com.example.domain.model.GlassThemeConfig
import com.example.domain.model.GlassThemePreset
import com.example.domain.model.LuminaBackupV1
import com.example.domain.model.LuminaSettingsSnapshot
import com.example.domain.model.MediaItemModel
import com.example.domain.model.MediaType
import com.example.domain.model.formatDurationMs
import com.example.domain.model.formatFileSize
import com.example.subtitles.SubtitleCueParser
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun subtitleParser_parsesSrtVttAss_andAppliesDelay() {
        val srt = """
            1
            00:00:01,000 --> 00:00:04,000
            <i>Hello Lumina</i>

            2
            00:00:05,500 --> 00:00:08,000
            Second line
        """.trimIndent()
        val srtCues = SubtitleCueParser.parse(srt, "srt")
        assertEquals(2, srtCues.size)
        assertEquals("Hello Lumina", srtCues[0].text)
        assertEquals("Hello Lumina", SubtitleCueParser.findActiveCueText(srtCues, 2000L, 0L))
        assertNull(SubtitleCueParser.findActiveCueText(srtCues, 2000L, 1500L))
        assertEquals("Hello Lumina", SubtitleCueParser.findActiveCueText(srtCues, 3000L, 1500L))

        val vtt = """
            WEBVTT

            00:02.000 --> 00:05.000
            WebVTT cue
        """.trimIndent()
        val vttCues = SubtitleCueParser.parse(vtt, "vtt")
        assertEquals(1, vttCues.size)
        assertEquals("WebVTT cue", vttCues[0].text)

        val ass = """
            [Script Info]
            Title: Sample

            [Events]
            Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
            Dialogue: 0,0:00:02.00,0:00:05.00,Default,,0,0,0,,{\pos(320,240)}Line one\NLine two
        """.trimIndent()
        val assCues = SubtitleCueParser.parse(ass, "ass")
        assertEquals(1, assCues.size)
        assertEquals("Line one\nLine two", assCues[0].text)

        assertFalse(SubtitleCueParser.isValidSubtitleContent("<html><body>404</body></html>", "srt"))
        assertTrue(SubtitleCueParser.isValidSubtitleContent(srt, "srt"))
    }

    @Test
    fun backupPayload_roundTripPreservesAllSettingsAndVersion() {
        val payload = LuminaBackupV1(
            formatVersion = LuminaBackupV1.CURRENT_FORMAT_VERSION,
            settings = LuminaSettingsSnapshot(
                theme = GlassThemeConfig.fromPreset(GlassThemePreset.AURORA_GLASS)
            )
        )
        val encoded = json.encodeToString(payload)
        val decoded = json.decodeFromString<LuminaBackupV1>(encoded)
        assertEquals(1, decoded.formatVersion)
        assertEquals(GlassThemePreset.AURORA_GLASS, decoded.settings.theme.preset)
        assertEquals("Aurora Glass", decoded.settings.theme.name)
    }

    @Test
    fun mediaModel_formatsDurationSizeResolutionAndProgress() {
        val item = MediaItemModel(
            id = 42L,
            mediaKey = "video:42",
            contentUri = "content://media/external/video/media/42",
            type = MediaType.VIDEO,
            title = "Cinema Demo",
            displayName = "cinema_demo.mp4",
            durationMs = 3_723_000L,
            sizeBytes = 1_610_612_736L,
            width = 3840,
            height = 2160,
            playbackPositionMs = 1_861_500L
        )
        assertEquals("1:02:03", item.formattedDuration)
        assertEquals("1.50 GB", item.formattedSize)
        assertEquals("4K", item.resolutionLabel)
        assertEquals(0.5f, item.progressFraction, 0.01f)
        assertEquals("0:00", formatDurationMs(0L))
        assertEquals("512 B", formatFileSize(512L))
    }

    @Test
    fun themePresets_allSevenBuiltInPresetsHaveDistinctConfigurations() {
        val builtIn = GlassThemePreset.entries.filter { it != GlassThemePreset.CUSTOM }
        assertEquals(7, builtIn.size)
        val configs = builtIn.map { GlassThemeConfig.fromPreset(it) }
        assertEquals(7, configs.map { it.id }.distinct().size)
        assertTrue(configs.first { it.preset == GlassThemePreset.CRYSTAL_LIGHT }.isLight)
        assertFalse(configs.first { it.preset == GlassThemePreset.MIDNIGHT_GLASS }.isLight)
    }
}
