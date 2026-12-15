package com.example.ui.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.formatFileSize
import com.example.ui.LuminaViewModel
import com.example.ui.components.GlassSurface
import com.example.ui.theme.LocalGlassTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BackupRestoreScreen(
    viewModel: LuminaViewModel,
    bottomContentPadding: Dp
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val backupState by viewModel.backupState.collectAsStateWithLifecycle()

    val safExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToSaf(uri)
        }
    }

    val safImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectBackupFromSaf(uri)
        }
    }

    val driveConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { res ->
        viewModel.onDriveConsentResult(res.data)
    }

    LaunchedEffect(backupState.pendingDriveConsent) {
        val pending = backupState.pendingDriveConsent ?: return@LaunchedEffect
        viewModel.consumePendingDriveConsent()
        driveConsentLauncher.launch(IntentSenderRequest.Builder(pending.intentSender).build())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = bottomContentPadding + 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassSurface(modifier = Modifier.fillMaxWidth(), strong = true) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("What Is Backed Up", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                Text(
                    "Backups include themes, custom themes, ambient lighting, equalizer, audio mini-player, navigation bar, PiP, player & subtitle preferences, playlists, and playback metadata (format v1). Local video and audio files remain in their original device storage.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
        }

        if (backupState.isBusy) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text("Processing backup…", color = tokens.textPrimary)
            }
        }

        backupState.statusMessage?.let { msg ->
            GlassSurface(modifier = Modifier.fillMaxWidth(), accentBorderColor = tokens.primaryAccent) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textPrimary,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // 1. Local & SAF Backup
        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Local & Storage Access Framework", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { viewModel.exportLocalBackup() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("backup_export_local_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Local")
                    }
                    OutlinedButton(
                        onClick = {
                            val name = "diablo_backup_${SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())}.json"
                            safExportLauncher.launch(name)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("backup_export_saf_button")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export SAF")
                    }
                }
                OutlinedButton(
                    onClick = { safImportLauncher.launch(arrayOf("application/json", "*/*")) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backup_import_saf_button")
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import & Restore via SAF")
                }
            }
        }

        // 2. Google Drive AppData Backup
        GlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Google Drive Backup (AppData)", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                Text(
                    "Uses Google OAuth AuthorizationClient with drive.appdata scope. Requires a configured Google Cloud OAuth 2.0 Android client for your package & SHA-1.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { viewModel.startDriveBackup("upload") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("drive_backup_upload_button")
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Drive Backup")
                    }
                    OutlinedButton(
                        onClick = { viewModel.startDriveBackup("restore") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("drive_backup_restore_button")
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Drive Restore")
                    }
                }
            }
        }

        // 3. Saved Local Backups
        if (backupState.localBackups.isNotEmpty()) {
            Text("Saved Local Backups", style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
            backupState.localBackups.forEach { file ->
                GlassSurface(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(file.fileName, color = tokens.textPrimary, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(formatFileSize(file.sizeBytes), style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                        }
                        IconButton(onClick = { viewModel.inspectLocalBackupForRestore(file.absolutePath) }) {
                            Icon(Icons.Rounded.Restore, contentDescription = "Restore backup", tint = tokens.primaryAccent)
                        }
                        IconButton(onClick = {
                            viewModel.buildShareBackupIntent(file.absolutePath)?.let { intent ->
                                context.startActivity(Intent.createChooser(intent, "Share Backup"))
                            }
                        }) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share backup", tint = tokens.textSecondary)
                        }
                        IconButton(onClick = { viewModel.deleteLocalBackup(file.absolutePath) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete backup", tint = tokens.textSecondary)
                        }
                    }
                }
            }
        }
    }

    backupState.pendingRestorePreview?.let { preview ->
        val dateText = SimpleDateFormat("MMM d, yyyy HH:mm", Locale.getDefault())
            .format(Date(preview.backup.exportedAtEpochMs))
        AlertDialog(
            onDismissRequest = { viewModel.dismissRestorePreview() },
            title = { Text("Confirm Backup Restore") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Source: ${preview.sourceLabel}")
                    Text("Format Version: v${preview.backup.formatVersion}")
                    Text("Exported: $dateText")
                    Text("Theme: ${preview.backup.settings.theme.name}")
                    Text("Saved Custom Themes: ${preview.backup.savedThemes.size}")
                    Text("Playlists: ${preview.backup.playlists.size}")
                    Text("Media Metadata Records: ${preview.backup.mediaStates.size}")
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        preview.backup.mediaBackupNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.confirmRestoreBackup() },
                    modifier = Modifier.testTag("confirm_restore_button")
                ) { Text("Restore Settings") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissRestorePreview() }) { Text("Cancel") }
            }
        )
    }
}
