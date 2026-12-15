package com.example.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.database.CustomThemeEntity
import com.example.data.database.LuminaDao
import com.example.data.database.MediaStateEntity
import com.example.data.database.PlaylistEntity
import com.example.data.preferences.SettingsRepository
import com.example.domain.model.BackupMediaStateRecord
import com.example.domain.model.BackupPlaylistRecord
import com.example.domain.model.LuminaBackupV1
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LocalBackupFileInfo(
    val fileName: String,
    val absolutePath: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long
)

data class BackupRestorePreview(
    val backup: LuminaBackupV1,
    val sourceLabel: String
)

class BackupManager(
    private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val dao: LuminaDao
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private val backupDir: File by lazy {
        File(context.filesDir, "backups").apply { mkdirs() }
    }

    suspend fun createBackupPayload(): LuminaBackupV1 = withContext(Dispatchers.IO) {
        val snapshot = settingsRepository.getSnapshot()
        val customThemes = dao.getCustomThemesOnce().mapNotNull { entity ->
            runCatching {
                json.decodeFromString<com.example.domain.model.GlassThemeConfig>(entity.configJson)
            }.getOrNull()
        }
        val playlists = dao.getPlaylistsOnce().map { pl ->
            val items = dao.getPlaylistItemsOnce(pl.id).sortedBy { it.position }
            BackupPlaylistRecord(
                name = pl.name,
                createdAt = pl.createdAt,
                itemKeys = items.map { it.mediaKey }
            )
        }
        val mediaStates = dao.getAllMediaStatesOnce().map { st ->
            BackupMediaStateRecord(
                mediaKey = st.mediaKey,
                isFavorite = st.isFavorite,
                isHidden = st.isHidden,
                isLiked = st.isLiked,
                isDisliked = st.isDisliked,
                playbackPositionMs = st.playbackPositionMs,
                lastPlayedAt = st.lastPlayedAt,
                playCount = st.playCount
            )
        }
        LuminaBackupV1(
            formatVersion = LuminaBackupV1.CURRENT_FORMAT_VERSION,
            exportedAtEpochMs = System.currentTimeMillis(),
            settings = snapshot,
            savedThemes = customThemes,
            playlists = playlists,
            mediaStates = mediaStates
        )
    }

    suspend fun exportToLocalStorage(): Result<LocalBackupFileInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = createBackupPayload()
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val file = File(backupDir, "diablo_backup_$stamp.json")
            file.writeText(json.encodeToString(payload))
            LocalBackupFileInfo(
                fileName = file.name,
                absolutePath = file.absolutePath,
                sizeBytes = file.length(),
                lastModifiedMs = file.lastModified()
            )
        }
    }

    suspend fun listLocalBackups(): List<LocalBackupFileInfo> = withContext(Dispatchers.IO) {
        backupDir.listFiles()
            ?.filter { it.isFile && it.extension.equals("json", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?.map {
                LocalBackupFileInfo(
                    fileName = it.name,
                    absolutePath = it.absolutePath,
                    sizeBytes = it.length(),
                    lastModifiedMs = it.lastModified()
                )
            }
            .orEmpty()
    }

    suspend fun deleteLocalBackup(path: String) = withContext(Dispatchers.IO) {
        runCatching { File(path).takeIf { it.exists() }?.delete() }
    }

    fun buildShareBackupIntent(path: String): Intent? {
        val file = File(path)
        if (!file.exists()) return null
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Diablo Settings Backup")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    suspend fun exportToSafUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = createBackupPayload()
            val encoded = json.encodeToString(payload)
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { writer ->
                writer.write(encoded)
            } ?: error("Unable to open destination file for writing.")
        }
    }

    suspend fun parseAndValidateFromSafUri(uri: Uri): Result<BackupRestorePreview> =
        withContext(Dispatchers.IO) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                    it.readText()
                } ?: error("Unable to read selected backup file.")
                val backup = validateBackupJson(raw)
                BackupRestorePreview(backup = backup, sourceLabel = "Selected Backup File")
            }
        }

    suspend fun parseAndValidateFromLocalFile(path: String): Result<BackupRestorePreview> =
        withContext(Dispatchers.IO) {
            runCatching {
                val file = File(path)
                if (!file.exists()) error("Backup file no longer exists.")
                val backup = validateBackupJson(file.readText())
                BackupRestorePreview(backup = backup, sourceLabel = file.name)
            }
        }

    fun validateBackupJson(rawJson: String): LuminaBackupV1 {
        if (rawJson.isBlank()) {
            error("Backup file is empty or corrupted.")
        }
        val parsed = runCatching {
            json.decodeFromString<LuminaBackupV1>(rawJson)
        }.getOrElse {
            error("Corrupted or invalid 𝑫𝒊𝒂𝒃𝒍𝒐 backup JSON.")
        }
        if (parsed.formatVersion > LuminaBackupV1.CURRENT_FORMAT_VERSION || parsed.formatVersion <= 0) {
            error("Unsupported backup format version (${parsed.formatVersion}). Please update 𝑫𝒊𝒂𝒃𝒍𝒐.")
        }
        return parsed
    }

    suspend fun encodeBackupToJson(): String = withContext(Dispatchers.IO) {
        json.encodeToString(createBackupPayload())
    }

    suspend fun applyRestore(backup: LuminaBackupV1): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            settingsRepository.restoreAll(backup.settings)

            if (backup.savedThemes.isNotEmpty()) {
                val themeEntities = backup.savedThemes.map { theme ->
                    CustomThemeEntity(
                        id = theme.id,
                        name = theme.name,
                        configJson = json.encodeToString(theme)
                    )
                }
                dao.upsertCustomThemes(themeEntities)
            }

            if (backup.mediaStates.isNotEmpty()) {
                val stateEntities = backup.mediaStates.map { rec ->
                    MediaStateEntity(
                        mediaKey = rec.mediaKey,
                        isFavorite = rec.isFavorite,
                        isHidden = rec.isHidden,
                        isLiked = rec.isLiked,
                        isDisliked = rec.isDisliked,
                        playbackPositionMs = rec.playbackPositionMs,
                        lastPlayedAt = rec.lastPlayedAt,
                        playCount = rec.playCount
                    )
                }
                dao.upsertMediaStates(stateEntities)
            }

            if (backup.playlists.isNotEmpty()) {
                val existingNames = dao.getPlaylistsOnce().associateBy { it.name.lowercase() }
                for (pl in backup.playlists) {
                    val existing = existingNames[pl.name.lowercase()]
                    val targetId = existing?.id ?: dao.insertPlaylist(
                        PlaylistEntity(name = pl.name, createdAt = pl.createdAt)
                    )
                    dao.replacePlaylistItems(targetId, pl.itemKeys)
                }
            }
        }
    }
}
