package com.example.subtitles

import com.example.domain.model.SubtitleCue

object SubtitleCueParser {

    fun parse(rawContent: String, extensionHint: String = "srt"): List<SubtitleCue> {
        val text = rawContent.removePrefix("\uFEFF").replace("\r\n", "\n").replace("\r", "\n")
        if (text.isBlank()) return emptyList()
        val ext = extensionHint.lowercase().trimStart('.')
        return when {
            ext == "ass" || ext == "ssa" || text.contains("[Script Info]", ignoreCase = true) ->
                parseAss(text)
            ext == "vtt" || text.trimStart().startsWith("WEBVTT", ignoreCase = true) ->
                parseVttOrSrt(text, isVtt = true)
            else ->
                parseVttOrSrt(text, isVtt = false)
        }.sortedBy { it.startMs }
    }

    fun isValidSubtitleContent(rawContent: String, extensionHint: String = "srt"): Boolean {
        val trimmed = rawContent.trimStart()
        if (trimmed.startsWith("<!DOCTYPE", ignoreCase = true) ||
            trimmed.startsWith("<html", ignoreCase = true)
        ) {
            return false
        }
        return parse(rawContent, extensionHint).isNotEmpty()
    }

    fun findActiveCueText(cues: List<SubtitleCue>, positionMs: Long, delayMs: Long): String? {
        if (cues.isEmpty()) return null
        val effectivePos = positionMs - delayMs
        if (effectivePos < 0L) return null

        val active = cues.filter { effectivePos in it.startMs..it.endMs }
        if (active.isEmpty()) return null
        return active.joinToString("\n") { it.text }
    }

    private fun parseVttOrSrt(text: String, isVtt: Boolean): List<SubtitleCue> {
        val blocks = text.split(Regex("\n\\s*\n"))
        val cues = mutableListOf<SubtitleCue>()
        val timeRegex = Regex(
            """(\d{1,2}:)?(\d{2}):(\d{2})[.,](\d{3})\s*-->\s*(\d{1,2}:)?(\d{2}):(\d{2})[.,](\d{3})"""
        )

        for (block in blocks) {
            val lines = block.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
            if (lines.isEmpty()) continue
            if (isVtt && lines.first().startsWith("WEBVTT", ignoreCase = true)) continue
            if (lines.first().startsWith("NOTE", ignoreCase = true)) continue

            val timingLineIdx = lines.indexOfFirst { timeRegex.containsMatchIn(it) }
            if (timingLineIdx < 0) continue

            val match = timeRegex.find(lines[timingLineIdx]) ?: continue
            val startMs = toMillis(
                hours = match.groupValues[1].trimEnd(':').toLongOrNull() ?: 0L,
                minutes = match.groupValues[2].toLong(),
                seconds = match.groupValues[3].toLong(),
                millis = match.groupValues[4].toLong()
            )
            val endMs = toMillis(
                hours = match.groupValues[5].trimEnd(':').toLongOrNull() ?: 0L,
                minutes = match.groupValues[6].toLong(),
                seconds = match.groupValues[7].toLong(),
                millis = match.groupValues[8].toLong()
            )
            val captionBody = lines.drop(timingLineIdx + 1)
                .joinToString("\n")
                .let(::cleanMarkup)
                .trim()

            if (captionBody.isNotEmpty() && endMs >= startMs) {
                cues.add(SubtitleCue(startMs = startMs, endMs = endMs, text = captionBody))
            }
        }
        return cues
    }

    private fun parseAss(text: String): List<SubtitleCue> {
        val cues = mutableListOf<SubtitleCue>()
        var formatFields: List<String> = emptyList()
        var inEvents = false

        for (rawLine in text.lines()) {
            val line = rawLine.trim()
            if (line.startsWith("[")) {
                inEvents = line.equals("[Events]", ignoreCase = true)
                continue
            }
            if (!inEvents) continue
            if (line.startsWith("Format:", ignoreCase = true)) {
                formatFields = line.substringAfter(":")
                    .split(",")
                    .map { it.trim().lowercase() }
                continue
            }
            if (line.startsWith("Dialogue:", ignoreCase = true)) {
                val payload = line.substringAfter(":").trimStart()
                val fieldCount = if (formatFields.isNotEmpty()) formatFields.size else 10
                val parts = payload.split(",", limit = fieldCount)
                if (parts.size < 4) continue

                val startIdx = formatFields.indexOf("start").takeIf { it >= 0 } ?: 1
                val endIdx = formatFields.indexOf("end").takeIf { it >= 0 } ?: 2
                val textIdx = formatFields.indexOf("text").takeIf { it >= 0 } ?: (parts.lastIndex)

                val startMs = parseAssTimestamp(parts.getOrNull(startIdx).orEmpty()) ?: continue
                val endMs = parseAssTimestamp(parts.getOrNull(endIdx).orEmpty()) ?: continue
                val rawDialogue = parts.getOrNull(textIdx).orEmpty()
                val cleaned = rawDialogue
                    .replace("\\N", "\n")
                    .replace("\\n", "\n")
                    .replace("\\h", " ")
                    .replace(Regex("\\{[^}]*\\}"), "")
                    .let(::cleanMarkup)
                    .trim()

                if (cleaned.isNotEmpty() && endMs >= startMs) {
                    cues.add(SubtitleCue(startMs = startMs, endMs = endMs, text = cleaned))
                }
            }
        }
        return cues
    }

    private fun parseAssTimestamp(ts: String): Long? {
        val match = Regex("""(\d+):(\d{2}):(\d{2})[.,](\d{2,3})""").find(ts.trim()) ?: return null
        val h = match.groupValues[1].toLongOrNull() ?: return null
        val m = match.groupValues[2].toLongOrNull() ?: return null
        val s = match.groupValues[3].toLongOrNull() ?: return null
        val frac = match.groupValues[4]
        val ms = if (frac.length == 2) frac.toLong() * 10L else frac.toLong()
        return toMillis(h, m, s, ms)
    }

    private fun toMillis(hours: Long, minutes: Long, seconds: Long, millis: Long): Long {
        return hours * 3_600_000L + minutes * 60_000L + seconds * 1_000L + millis
    }

    private fun cleanMarkup(input: String): String {
        return input
            .replace(Regex("</?(i|b|u|font|c|v|ruby|rt)[^>]*>", RegexOption.IGNORE_CASE), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
    }
}
