package com.example.backup

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed class DriveAuthOutcome {
    data class Authorized(val accessToken: String) : DriveAuthOutcome()
    data class NeedsConsent(val pendingIntent: PendingIntent) : DriveAuthOutcome()
    data class Failed(val message: String) : DriveAuthOutcome()
}

data class DriveBackupMetadata(
    val fileId: String,
    val name: String,
    val modifiedTime: String,
    val sizeBytes: Long
)

class GoogleDriveBackupClient(private val context: Context) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val driveAppDataScope = Scope("https://www.googleapis.com/auth/drive.appdata")

    suspend fun requestDriveAuthorization(): DriveAuthOutcome {
        return try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(driveAppDataScope))
                .build()

            val result: AuthorizationResult = suspendCancellableCoroutine { cont ->
                Identity.getAuthorizationClient(context)
                    .authorize(request)
                    .addOnSuccessListener { authResult -> cont.resume(authResult) }
                    .addOnFailureListener { ex -> cont.resumeWithException(ex) }
            }

            if (result.hasResolution()) {
                val pending = result.pendingIntent
                if (pending != null) {
                    DriveAuthOutcome.NeedsConsent(pending)
                } else {
                    DriveAuthOutcome.Failed("Google Drive authorization requires user consent, but no resolution intent was provided.")
                }
            } else {
                val token = result.accessToken
                if (!token.isNullOrBlank()) {
                    DriveAuthOutcome.Authorized(token)
                } else {
                    DriveAuthOutcome.Failed("No Google Drive access token returned. Verify Google OAuth client configuration in Google Cloud Console.")
                }
            }
        } catch (ex: Throwable) {
            DriveAuthOutcome.Failed(
                "Google Drive authorization unavailable (${ex.localizedMessage ?: "Play Services / OAuth client not configured"})."
            )
        }
    }

    fun extractTokenFromConsentResult(data: Intent?): Result<String> {
        return runCatching {
            val authResult = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            authResult.accessToken?.takeIf { it.isNotBlank() }
                ?: error("Authorization completed without an access token.")
        }
    }

    suspend fun uploadBackupToAppData(accessToken: String, backupJson: String): Result<DriveBackupMetadata> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fileName = "lumina_settings_backup_v1.json"
                val existing = findLatestBackupFile(accessToken).getOrNull()

                val metadataJson = JSONObject().apply {
                    put("name", fileName)
                    if (existing == null) {
                        put("parents", org.json.JSONArray().put("appDataFolder"))
                    }
                }.toString()

                val multipart = MultipartBody.Builder()
                    .setType("multipart/related".toMediaType())
                    .addPart(metadataJson.toRequestBody("application/json; charset=UTF-8".toMediaType()))
                    .addPart(backupJson.toRequestBody("application/json; charset=UTF-8".toMediaType()))
                    .build()

                val request = if (existing != null) {
                    Request.Builder()
                        .url("https://www.googleapis.com/upload/drive/v3/files/${existing.fileId}?uploadType=multipart&fields=id,name,modifiedTime,size")
                        .header("Authorization", "Bearer $accessToken")
                        .patch(multipart)
                        .build()
                } else {
                    Request.Builder()
                        .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name,modifiedTime,size")
                        .header("Authorization", "Bearer $accessToken")
                        .post(multipart)
                        .build()
                }

                httpClient.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        error("Google Drive upload failed (HTTP ${resp.code}).")
                    }
                    val obj = JSONObject(resp.body?.string().orEmpty())
                    DriveBackupMetadata(
                        fileId = obj.optString("id"),
                        name = obj.optString("name", fileName),
                        modifiedTime = obj.optString("modifiedTime"),
                        sizeBytes = obj.optString("size").toLongOrNull() ?: backupJson.length.toLong()
                    )
                }
            }
        }

    suspend fun findLatestBackupFile(accessToken: String): Result<DriveBackupMetadata?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = "https://www.googleapis.com/drive/v3/files" +
                    "?spaces=appDataFolder" +
                    "&q=name%3D'lumina_settings_backup_v1.json'+and+trashed%3Dfalse" +
                    "&fields=files(id,name,modifiedTime,size)" +
                    "&orderBy=modifiedTime%20desc"

                val req = Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        error("Google Drive query failed (HTTP ${resp.code}).")
                    }
                    val obj = JSONObject(resp.body?.string().orEmpty())
                    val files = obj.optJSONArray("files")
                    val first = if (files != null && files.length() > 0) files.optJSONObject(0) else null
                    first?.let {
                        DriveBackupMetadata(
                            fileId = it.optString("id"),
                            name = it.optString("name"),
                            modifiedTime = it.optString("modifiedTime"),
                            sizeBytes = it.optString("size").toLongOrNull() ?: 0L
                        )
                    }
                }
            }
        }

    suspend fun downloadBackupFile(accessToken: String, fileId: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url("https://www.googleapis.com/drive/v3/files/$fileId?alt=media")
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        error("Google Drive download failed (HTTP ${resp.code}).")
                    }
                    resp.body?.string().orEmpty()
                }
            }
        }
}
