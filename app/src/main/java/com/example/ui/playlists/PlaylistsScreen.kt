package com.example.ui.playlists

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.MediaType
import com.example.ui.LuminaViewModel
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassPillButton
import com.example.ui.components.GlassSurface
import com.example.ui.theme.LocalGlassTokens

@Composable
fun PlaylistsScreen(
    viewModel: LuminaViewModel,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val allVideos by viewModel.allVideos.collectAsStateWithLifecycle()
    val allAudio by viewModel.allAudio.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

    var selectedPlaylistId by remember { mutableStateOf<Long?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showSaveQueueDialog by remember { mutableStateOf(false) }
    var renameTargetId by remember { mutableStateOf<Long?>(null) }
    var renameInitialText by remember { mutableStateOf("") }
    var showAddMediaPickerForId by remember { mutableStateOf<Long?>(null) }

    val selectedPlaylist = remember(playlists, selectedPlaylistId) {
        playlists.firstOrNull { it.id == selectedPlaylistId }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(
                WindowInsets.statusBars
                    .union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Top)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (selectedPlaylist != null) {
                    GlassIconButton(
                        icon = Icons.Rounded.ArrowBack,
                        contentDescription = "Back to playlists",
                        onClick = { selectedPlaylistId = null }
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Column {
                    Text(
                        text = selectedPlaylist?.name ?: "Playlists",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = selectedPlaylist?.let { "${it.items.size} items" }
                            ?: "${playlists.size} custom playlists",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (selectedPlaylist == null) {
                    if (playbackState.queue.isNotEmpty()) {
                        GlassIconButton(
                            icon = Icons.Rounded.Save,
                            contentDescription = "Save current queue as playlist",
                            onClick = { showSaveQueueDialog = true },
                            testTag = "save_queue_playlist_button"
                        )
                    }
                    GlassIconButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = "Create playlist",
                        onClick = { showCreateDialog = true },
                        testTag = "create_playlist_button"
                    )
                } else {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        contentDescription = "Add media to playlist",
                        onClick = { showAddMediaPickerForId = selectedPlaylist.id },
                        testTag = "playlist_add_media_button"
                    )
                    GlassIconButton(
                        icon = Icons.Rounded.Edit,
                        contentDescription = "Rename playlist",
                        onClick = {
                            renameTargetId = selectedPlaylist.id
                            renameInitialText = selectedPlaylist.name
                        }
                    )
                }
            }
        }

        if (selectedPlaylist == null) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = bottomContentPadding + 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (playlists.isEmpty()) {
                    item {
                        GlassSurface(modifier = Modifier.fillMaxWidth(), strong = true) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                    contentDescription = null,
                                    tint = tokens.primaryAccent,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "No Custom Playlists Yet",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = tokens.textPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Mix local videos and audio tracks into reusable playlists or save your active playback queue.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                GlassChip(
                                    label = "New Playlist",
                                    selected = true,
                                    leadingIcon = Icons.Rounded.Add,
                                    onClick = { showCreateDialog = true }
                                )
                            }
                        }
                    }
                } else {
                    items(playlists, key = { it.id }) { playlist ->
                        GlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("playlist_card_${playlist.id}"),
                            onClick = { selectedPlaylistId = playlist.id }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                    contentDescription = null,
                                    tint = tokens.primaryAccent,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = playlist.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = tokens.textPrimary
                                    )
                                    Text(
                                        text = "${playlist.items.size} items",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        viewModel.playback.playPlaylist(playlist.items, 0, shuffle = false)
                                    }
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play playlist", tint = tokens.primaryAccent)
                                }
                                IconButton(
                                    onClick = { viewModel.deletePlaylist(playlist.id) }
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete playlist", tint = tokens.textSecondary)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = bottomContentPadding + 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedPlaylist.items.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlassPillButton(
                                onClick = { viewModel.playback.playPlaylist(selectedPlaylist.items, 0, shuffle = false) },
                                accent = true,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = tokens.textPrimary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Play All", color = tokens.textPrimary)
                            }
                            GlassPillButton(
                                onClick = { viewModel.playback.playPlaylist(selectedPlaylist.items, 0, shuffle = true) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = tokens.primaryAccent)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Shuffle", color = tokens.textPrimary)
                            }
                        }
                    }
                }

                itemsIndexed(selectedPlaylist.items, key = { _, item -> item.mediaKey }) { index, item ->
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { viewModel.playback.playPlaylist(selectedPlaylist.items, index, shuffle = false) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${if (item.type == MediaType.VIDEO) "Video" else "Audio"} • ${item.formattedDuration}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                            }
                            IconButton(
                                enabled = index > 0,
                                onClick = { viewModel.movePlaylistItem(selectedPlaylist, index, index - 1) }
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                            }
                            IconButton(
                                enabled = index < selectedPlaylist.items.lastIndex,
                                onClick = { viewModel.movePlaylistItem(selectedPlaylist, index, index + 1) }
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
                            }
                            IconButton(
                                onClick = { viewModel.removeFromPlaylist(selectedPlaylist.id, item.mediaKey) }
                            ) {
                                Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = "Remove item")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        TextPromptDialog(
            title = "Create Playlist",
            initialValue = "",
            placeholder = "Midnight Mix",
            confirmLabel = "Create",
            onConfirm = {
                viewModel.createPlaylist(it)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    if (showSaveQueueDialog) {
        TextPromptDialog(
            title = "Save Queue as Playlist",
            initialValue = "Active Queue",
            placeholder = "Playlist name",
            confirmLabel = "Save",
            onConfirm = {
                viewModel.saveQueueAsPlaylist(it)
                showSaveQueueDialog = false
            },
            onDismiss = { showSaveQueueDialog = false }
        )
    }

    if (renameTargetId != null) {
        TextPromptDialog(
            title = "Rename Playlist",
            initialValue = renameInitialText,
            placeholder = "Playlist name",
            confirmLabel = "Rename",
            onConfirm = {
                viewModel.renamePlaylist(renameTargetId!!, it)
                renameTargetId = null
            },
            onDismiss = { renameTargetId = null }
        )
    }

    if (showAddMediaPickerForId != null) {
        val targetId = showAddMediaPickerForId!!
        val combined = remember(allVideos, allAudio) {
            (allVideos + allAudio).filter { !it.isHidden }
        }
        var selectedKeys by remember { mutableStateOf(setOf<String>()) }
        AlertDialog(
            onDismissRequest = { showAddMediaPickerForId = null },
            title = { Text("Add Video or Audio") },
            text = {
                if (combined.isEmpty()) {
                    Text("No local videos or audio tracks indexed yet.")
                } else {
                    LazyColumn(modifier = Modifier.height(320.dp)) {
                        items(combined, key = { it.mediaKey }) { media ->
                            val checked = media.mediaKey in selectedKeys
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        selectedKeys = if (isChecked) {
                                            selectedKeys + media.mediaKey
                                        } else {
                                            selectedKeys - media.mediaKey
                                        }
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(media.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${media.type.name} • ${media.formattedDuration}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedKeys.forEach { key -> viewModel.addToPlaylist(targetId, key) }
                        showAddMediaPickerForId = null
                    }
                ) { Text("Add (${selectedKeys.size})") }
            },
            dismissButton = {
                TextButton(onClick = { showAddMediaPickerForId = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun TextPromptDialog(
    title: String,
    initialValue: String,
    placeholder: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var value by remember(initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                placeholder = { Text(placeholder) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(value) }) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
