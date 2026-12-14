package com.example.subtitles

import android.content.ContentUris
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.data.database.DownloadedSubtitleEntity
import com.example.data.database.LuminaDao
import com.example.domain.model.MediaItemModel
import com.example.domain.model.OnlineSubtitleResult
import com.example.domain.model.SubtitleCue
import com.example.domain.model.SubtitleOption
import com.example.domain.model.SubtitleSourceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

sealed class OnlineSubtitleSearchResult {
    data class Success(val results: List<OnlineSubtitleResult>) : OnlineSubtitleSearchResult()
    data class MissingApiKey(val message: String) : OnlineSubtitleSearchResult()
    data class Error(val message: String) : OnlineSubtitleSearchResult()
}

class SubtitleRepository(
    private val context: Context,
    private val dao: LuminaDao
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val subtitleRootDir: File by lazy {
        File(context.filesDir, "subtitles").apply { mkdirs() }
    }

    suspend fun findLocalAndDownloadedSubtitles(item: MediaItemModel): List<SubtitleOption> =
        withContext(Dispatchers.IO) {
            val options = mutableListOf<SubtitleOption>()

            // 1. App-managed downloaded subtitles associated with this media
            val downloaded = dao.getDownloadedSubtitlesOnce(item.mediaKey)
            for (sub in downloaded) {
                val file = File(sub.localFilePath)
                if (file.exists() && file.length() > 0L) {
                    options.add(
                        SubtitleOption(
                            id = "dl_${sub.id}",
                            label = "${sub.title} (${sub.language.uppercase()})",
                            language = sub.language,
                            sourceType = SubtitleSourceType.DOWNLOADED,
                            filePath = file.absolutePath
                        )
                    )
                }
            }

            // 2. Scan MediaStore.Files for matching filename, similar name, or same folder .srt/.vtt/.ass/.ssa
            val videoBaseName = item.displayName.substringBeforeLast('.').lowercase()
            val normalizedTitle = item.title.lowercase()
            val targetFolder = item.folderName.lowercase()

            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Files.getContentUri("external")
            }

            val projection = buildList {
                add(MediaStore.Files.FileColumns._ID)
                add(MediaStore.Files.FileColumns.DISPLAY_NAME)
                add(MediaStore.Files.FileColumns.MIME_TYPE)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    add(MediaStore.Files.FileColumns.RELATIVE_PATH)
                    add(MediaStore.Files.FileColumns.BUCKET_DISPLAY_NAME)
                }
            }.toTypedArray()

            val selection = "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.srt' OR " +
                "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.vtt' OR " +
                "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.ass' OR " +
                "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.ssa'"

            runCatching {
                context.contentResolver.query(collection, projection, selection, null, null)?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
                    val bucketCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Files.FileColumns.BUCKET_DISPLAY_NAME)
                    } else -1
                    val relCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Files.FileColumns.RELATIVE_PATH)
                    } else -1

                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val name = cursor.getString(nameCol) ?: continue
                        val subBase = name.substringBeforeLast('.').lowercase()
                        val bucket = if (bucketCol >= 0) cursor.getString(bucketCol)?.lowercase().orEmpty() else ""
                        val rel = if (relCol >= 0) cursor.getString(relCol)?.lowercase().orEmpty() else ""

                        val exactMatch = subBase == videoBaseName || subBase.startsWith("$videoBaseName.")
                        val similarMatch = videoBaseName.length >= 4 &&
                            (subBase.contains(videoBaseName.take(8)) || normalizedTitle.contains(subBase.take(8)))
                        val sameFolder = targetFolder.isNotBlank() &&
                            (bucket == targetFolder || rel.contains(targetFolder))

                        if (exactMatch || similarMatch || sameFolder) {
                            val subUri = ContentUris.withAppendedId(collection, id)
                            val ext = name.substringAfterLast('.', "srt").uppercase()
                            val tag = if (exactMatch) "Matched" else if (sameFolder) "Folder" else "Similar"
                            options.add(
                                SubtitleOption(
                                    id = "local_$id",
                                    label = "$name [$tag • $ext]",
                                    language = guessLanguageFromFilename(name),
                                    sourceType = SubtitleSourceType.LOCAL_FILE,
                                    filePath = subUri.toString()
                                )
                            )
                        }
                    }
                }
            }

            options.distinctBy { it.filePath ?: it.id }
        }

    suspend fun loadSubtitleCues(option: SubtitleOption): List<SubtitleCue> = withContext(Dispatchers.IO) {
        val path = option.filePath ?: return@withContext emptyList()
        val ext = path.substringAfterLast('.', "srt")
        val content = runCatching {
            if (path.startsWith("content://") || path.startsWith("file://")) {
                context.contentResolver.openInputStream(Uri.parse(path))?.bufferedReader()?.use { it.readText() }
            } else {
                File(path).takeIf { it.exists() }?.readText()
            }
        }.getOrNull().orEmpty()
        SubtitleCueParser.parse(content, ext)
    }

    suspend fun importLocalSubtitleFromUri(mediaKey: String, uri: Uri): Result<SubtitleOption> =
        withContext(Dispatchers.IO) {
            runCatching {
                var displayName = "subtitle.srt"
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { c ->
                        if (c.moveToFirst()) {
                            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (idx >= 0) displayName = c.getString(idx) ?: displayName
                        }
                    }

                val rawText = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Could not read subtitle file.")
                val ext = displayName.substringAfterLast('.', "srt").lowercase()
                if (!SubtitleCueParser.isValidSubtitleContent(rawText, ext)) {
                    error("Unsupported or corrupted subtitle file format.")
                }

                val mediaDir = File(subtitleRootDir, sanitizeKey(mediaKey)).apply { mkdirs() }
                val dest = File(mediaDir, "${System.currentTimeMillis()}_$displayName")
                dest.writeText(rawText)

                val lang = guessLanguageFromFilename(displayName)
                val insertedId = dao.insertDownloadedSubtitle(
                    DownloadedSubtitleEntity(
                        mediaKey = mediaKey,
                        title = displayName.substringBeforeLast('.'),
                        language = lang,
                        releaseName = "Imported local file",
                        localFilePath = dest.absolutePath
                    )
                )

                SubtitleOption(
                    id = "dl_$insertedId",
                    label = displayName,
                    language = lang,
                    sourceType = SubtitleSourceType.DOWNLOADED,
                    filePath = dest.absolutePath
                )
            }
        }

    suspend fun searchOnlineSubtitles(
        query: String,
        languageCode: String,
        apiKey: String
    ): OnlineSubtitleSearchResult = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext OnlineSubtitleSearchResult.MissingApiKey(
                "Configure your OpenSubtitles REST API key in Subtitle Settings to search official online subtitles."
            )
        }
        if (!isNetworkAvailable()) {
            return@withContext OnlineSubtitleSearchResult.Error(
                "No network connection. Connect to Wi-Fi or mobile data and try again."
            )
        }
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) {
            return@withContext OnlineSubtitleSearchResult.Error("Enter a video title to search.")
        }

        runCatching {
            val encodedQuery = URLEncoder.encode(cleanQuery, "UTF-8")
            val langParam = languageCode.trim().lowercase().ifBlank { "en" }
            val url = "https://api.opensubtitles.com/api/v1/subtitles?query=$encodedQuery&languages=$langParam"
            val req = Request.Builder()
                .url(url)
                .header("Api-Key", apiKey.trim())
                .header("User-Agent", "LuminaMediaPlayer v1.0")
                .header("Accept", "application/json")
                .get()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val code = resp.code
                    val msg = when (code) {
                        401, 403 -> "OpenSubtitles API key was rejected (HTTP $code). Verify your key in Settings."
                        429 -> "OpenSubtitles rate limit reached (HTTP 429). Please wait a moment and retry."
                        else -> "Subtitle service returned HTTP $code."
                    }
                    return@withContext OnlineSubtitleSearchResult.Error(msg)
                }
                val body = resp.body?.string().orEmpty()
                val json = JSONObject(body)
                val dataArray = json.optJSONArray("data")
                val parsed = mutableListOf<OnlineSubtitleResult>()
                if (dataArray != null) {
                    for (i in 0 until dataArray.length()) {
                        val item = dataArray.optJSONObject(i) ?: continue
                        val attrs = item.optJSONObject("attributes") ?: continue
                        val files = attrs.optJSONArray("files")
                        val firstFile = if (files != null && files.length() > 0) files.optJSONObject(0) else null
                        val fileId = firstFile?.optLong("file_id") ?: continue
                        val fileName = firstFile.optString("file_name", "$cleanQuery.srt")
                        val feature = attrs.optJSONObject("feature_details")
                        val title = feature?.optString("title")?.ifBlank { cleanQuery } ?: cleanQuery
                        val release = attrs.optString("release", fileName)
                        val lang = attrs.optString("language", langParam)
                        val downloads = attrs.optInt("download_count", 0)
                        val rating = attrs.optDouble("ratings", 0.0)

                        parsed.add(
                            OnlineSubtitleResult(
                                id = item.optString("id", "$fileId"),
                                fileId = fileId,
                                title = title,
                                releaseName = release,
                                language = lang,
                                downloadCount = downloads,
                                rating = rating,
                                fileName = fileName
                            )
                        )
                    }
                }
                OnlineSubtitleSearchResult.Success(parsed)
            }
        }.getOrElse { ex ->
            OnlineSubtitleSearchResult.Error("Subtitle search failed: ${ex.localizedMessage ?: "Unknown error"}")
        }
    }

    suspend fun downloadAndSaveOnlineSubtitle(
        mediaKey: String,
        result: OnlineSubtitleResult,
        apiKey: String
    ): Result<SubtitleOption> = withContext(Dispatchers.IO) {
        runCatching {
            if (apiKey.isBlank()) error("OpenSubtitles API key is required.")
            if (!isNetworkAvailable()) error("No network connection available.")

            val payload = JSONObject().put("file_id", result.fileId).toString()
            val req = Request.Builder()
                .url("https://api.opensubtitles.com/api/v1/download")
                .header("Api-Key", apiKey.trim())
                .header("User-Agent", "LuminaMediaPlayer v1.0")
                .header("Accept", "application/json")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            val downloadLink = httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Download request failed (HTTP ${resp.code}).")
                val json = JSONObject(resp.body?.string().orEmpty())
                json.optString("link").takeIf { it.startsWith("https://") }
                    ?: error("No valid download link returned.")
            }

            val fileReq = Request.Builder()
                .url(downloadLink)
                .header("User-Agent", "LuminaMediaPlayer v1.0")
                .get()
                .build()

            val rawSubtitle = httpClient.newCall(fileReq).execute().use { resp ->
                if (!resp.isSuccessful) error("Subtitle file download failed (HTTP ${resp.code}).")
                resp.body?.string().orEmpty()
            }

            val ext = result.fileName.substringAfterLast('.', "srt").lowercase()
            if (!SubtitleCueParser.isValidSubtitleContent(rawSubtitle, ext)) {
                error("Downloaded file failed subtitle validation.")
            }

            val mediaDir = File(subtitleRootDir, sanitizeKey(mediaKey)).apply { mkdirs() }
            val safeName = result.fileName.ifBlank { "${result.title}.${result.language}.srt" }
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val dest = File(mediaDir, safeName)
            dest.writeText(rawSubtitle)

            val insertedId = dao.insertDownloadedSubtitle(
                DownloadedSubtitleEntity(
                    mediaKey = mediaKey,
                    title = result.title,
                    language = result.language,
                    releaseName = result.releaseName,
                    localFilePath = dest.absolutePath
                )
            )

            SubtitleOption(
                id = "dl_$insertedId",
                label = "${result.title} (${result.language.uppercase()})",
                language = result.language,
                sourceType = SubtitleSourceType.DOWNLOADED,
                filePath = dest.absolutePath
            )
        }
    }

    suspend fun removeDownloadedSubtitle(option: SubtitleOption) = withContext(Dispatchers.IO) {
        val dbId = option.id.removePrefix("dl_").toLongOrNull() ?: return@withContext
        option.filePath?.let { path ->
            runCatching { File(path).takeIf { it.exists() }?.delete() }
        }
        dao.deleteDownloadedSubtitle(dbId)
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun sanitizeKey(key: String): String =
        key.replace(Regex("[^a-zA-Z0-9_-]"), "_")

    private fun guessLanguageFromFilename(name: String): String {
        val tokens = name.lowercase().split('.', '_', '-', ' ')
        val known = setOf("en", "eng", "es", "spa", "fr", "fre", "de", "ger", "ja", "jpn", "ko", "kor", "ar", "ara", "pt", "hi", "zh")
        return tokens.firstOrNull { it in known }?.take(2) ?: "en"
    }
}
