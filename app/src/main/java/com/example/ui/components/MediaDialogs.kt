package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.MediaItemModel
import com.example.domain.model.PlaylistWithItems
import com.example.ui.theme.LocalGlassTokens

@Composable
fun AddToPlaylistDialog(
    target: MediaItemModel,
    playlists: List<PlaylistWithItems>,
    onAddToExisting: (Long) -> Unit,
    onCreateAndAdd: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to Playlist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = target.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalGlassTokens.current.textSecondary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        placeholder = { Text("New playlist name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = "Create and add",
                        onClick = {
                            if (newName.isNotBlank()) {
                                onCreateAndAdd(newName)
                                onDismiss()
                            }
                        }
                    )
                }
                if (playlists.isNotEmpty()) {
                    LazyColumn(modifier = Modifier.height(180.dp)) {
                        items(playlists, key = { it.id }) { pl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAddToExisting(pl.id)
                                        onDismiss()
                                    }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.PlaylistAdd,
                                    contentDescription = null,
                                    tint = LocalGlassTokens.current.primaryAccent
                                )
                                Spacer(modifier = Modifier.padding(6.dp))
                                Text("${pl.name} (${pl.items.size})", modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun MediaFileInfoDialog(
    item: MediaItemModel,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Media Details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                InfoRow("Title", item.title)
                InfoRow("File", item.displayName)
                InfoRow("Folder", "${item.folderName} (${item.folderPath})")
                InfoRow("Duration", item.formattedDuration)
                InfoRow("File Size", item.formattedSize)
                item.resolutionLabel?.let { InfoRow("Resolution", "$it (${item.width}×${item.height})") }
                if (item.artist.isNotBlank()) InfoRow("Artist", item.artist)
                if (item.album.isNotBlank()) InfoRow("Album", item.album)
                InfoRow("MIME Type", item.mimeType)
                InfoRow("Plays", "${item.playCount}")
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = LocalGlassTokens.current.textSecondary
        )
        Spacer(modifier = Modifier.padding(horizontal = 6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = LocalGlassTokens.current.textPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}
