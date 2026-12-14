package com.example.ui.player

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.example.domain.model.SubtitleSourceType
import com.example.ui.LuminaViewModel
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassSurface
import com.example.ui.playlists.TextPromptDialog
import com.example.ui.theme.LocalGlassTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueBottomSheet(
    viewModel: LuminaViewModel,
    onDismiss: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    var showSavePrompt by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.surfaceGlassStrong
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Playback Queue", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                    Text("${playbackState.queue.size} items", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { viewModel.playback.toggleShuffle() }) {
                        Icon(
                            Icons.Rounded.Shuffle,
                            contentDescription = "Toggle Shuffle",
                            tint = if (playbackState.shuffleEnabled) tokens.primaryAccent else tokens.textSecondary
                        )
                    }
                    IconButton(onClick = { viewModel.playback.cycleRepeatMode() }) {
                        Icon(
                            if (playbackState.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = "Cycle Repeat",
                            tint = if (playbackState.repeatMode != Player.REPEAT_MODE_OFF) tokens.primaryAccent else tokens.textSecondary
                        )
                    }
                    IconButton(onClick = { showSavePrompt = true }) {
                        Icon(Icons.Rounded.Save, contentDescription = "Save queue as playlist", tint = tokens.primaryAccent)
                    }
                    IconButton(onClick = {
                        viewModel.playback.clearQueue()
                        onDismiss()
                    }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Clear Queue", tint = tokens.textSecondary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.height(340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(playbackState.queue, key = { idx, it -> "${idx}_${it.mediaKey}" }) { index, item ->
                    val isCurrent = index == playbackState.currentIndex
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        accentBorderColor = if (isCurrent) tokens.primaryAccent else null,
                        onClick = { viewModel.playback.jumpToQueueIndex(index) }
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
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isCurrent) tokens.primaryAccent else tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.folderName} • ${item.formattedDuration}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                            }
                            IconButton(
                                enabled = index > 0,
                                onClick = { viewModel.playback.moveQueueItem(index, index - 1) }
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                            }
                            IconButton(
                                enabled = index < playbackState.queue.lastIndex,
                                onClick = { viewModel.playback.moveQueueItem(index, index + 1) }
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
                            }
                            IconButton(
                                onClick = { viewModel.playback.removeFromQueue(index) }
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove from queue")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSavePrompt) {
        TextPromptDialog(
            title = "Save Queue as Playlist",
            initialValue = "Queue Mix",
            placeholder = "Playlist name",
            confirmLabel = "Save",
            onConfirm = {
                viewModel.saveQueueAsPlaylist(it)
                showSavePrompt = false
            },
            onDismiss = { showSavePrompt = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubtitleManagerSheet(
    viewModel: LuminaViewModel,
    onDismiss: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val subtitleState by viewModel.subtitleState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchTitle by remember(playbackState.currentItem?.mediaKey) {
        mutableStateOf(playbackState.currentItem?.title.orEmpty())
    }
    var selectedLang by remember(settings.subtitleStyle.preferredLanguage) {
        mutableStateOf(settings.subtitleStyle.preferredLanguage)
    }

    val safSubtitleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importSubtitleFile(uri)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.surfaceGlassStrong
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Subtitles & Appearance",
                style = MaterialTheme.typography.titleLarge,
                color = tokens.textPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))

            TabRow(selectedTabIndex = selectedTab, containerColor = Color.Transparent) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Tracks") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Online") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Style") })
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (selectedTab) {
                0 -> {
                    Column(
                        modifier = Modifier
                            .height(340.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { safSubtitleLauncher.launch(arrayOf("*/*")) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("import_local_subtitle_button")
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Import .SRT / .VTT / .ASS File")
                        }

                        val isOff = subtitleState.activeExternalOption == null &&
                            playbackState.selectedEmbeddedSubtitleId == null
                        SubtitleTrackRow(
                            title = "Off",
                            subtitle = "Disable subtitles",
                            selected = isOff,
                            onClick = { viewModel.selectSubtitleOption(null) }
                        )

                        if (playbackState.embeddedSubtitles.isNotEmpty()) {
                            Text("Embedded Subtitles", style = MaterialTheme.typography.labelLarge, color = tokens.primaryAccent)
                            playbackState.embeddedSubtitles.forEach { opt ->
                                SubtitleTrackRow(
                                    title = opt.label,
                                    subtitle = "Embedded • ${opt.language.uppercase()}",
                                    selected = playbackState.selectedEmbeddedSubtitleId == opt.id,
                                    onClick = { viewModel.selectSubtitleOption(opt) }
                                )
                            }
                        }

                        val localFiles = subtitleState.availableLocalAndDownloaded
                            .filter { it.sourceType == SubtitleSourceType.LOCAL_FILE }
                        if (localFiles.isNotEmpty()) {
                            Text("Local Subtitles", style = MaterialTheme.typography.labelLarge, color = tokens.primaryAccent)
                            localFiles.forEach { opt ->
                                SubtitleTrackRow(
                                    title = opt.label,
                                    subtitle = "Device Storage • ${opt.language.uppercase()}",
                                    selected = subtitleState.activeExternalOption?.id == opt.id,
                                    onClick = { viewModel.selectSubtitleOption(opt) }
                                )
                            }
                        }

                        val downloaded = subtitleState.availableLocalAndDownloaded
                            .filter { it.sourceType == SubtitleSourceType.DOWNLOADED }
                        if (downloaded.isNotEmpty()) {
                            Text("Downloaded / Imported", style = MaterialTheme.typography.labelLarge, color = tokens.primaryAccent)
                            downloaded.forEach { opt ->
                                SubtitleTrackRow(
                                    title = opt.label,
                                    subtitle = "App Subtitle Library • ${opt.language.uppercase()}",
                                    selected = subtitleState.activeExternalOption?.id == opt.id,
                                    onClick = { viewModel.selectSubtitleOption(opt) },
                                    onDelete = { viewModel.removeDownloadedSubtitle(opt) }
                                )
                            }
                        }
                    }
                }
                1 -> {
                    Column(
                        modifier = Modifier.height(360.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = searchTitle,
                                onValueChange = { searchTitle = it },
                                label = { Text("Video Title") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = selectedLang,
                                onValueChange = { selectedLang = it.take(5) },
                                label = { Text("Lang") },
                                singleLine = true,
                                modifier = Modifier.width(76.dp)
                            )
                        }

                        Button(
                            onClick = { viewModel.searchOnlineSubtitles(searchTitle, selectedLang) },
                            enabled = !subtitleState.isSearchingOnline,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_online_subtitles_button")
                        ) {
                            if (subtitleState.isSearchingOnline) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Searching OpenSubtitles…")
                            } else {
                                Icon(Icons.Rounded.Search, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Search OpenSubtitles API")
                            }
                        }

                        subtitleState.onlineStatusMessage?.let { msg ->
                            Text(msg, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(subtitleState.onlineSearchResults, key = { it.id }) { res ->
                                GlassSurface(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(res.releaseName.ifBlank { res.title }, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${res.language.uppercase()} • ${res.downloadCount} downloads", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                                        }
                                        IconButton(
                                            enabled = !subtitleState.isDownloadingOnline,
                                            onClick = { viewModel.downloadOnlineSubtitle(res) }
                                        ) {
                                            Icon(Icons.Rounded.Download, contentDescription = "Download subtitle", tint = tokens.primaryAccent)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    val style = settings.subtitleStyle
                    Column(
                        modifier = Modifier
                            .height(360.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Font Size: ${style.fontSizeSp.toInt()} sp", color = tokens.textPrimary)
                        Slider(
                            value = style.fontSizeSp,
                            onValueChange = { viewModel.updateSubtitleStyle(style.copy(fontSizeSp = it)) },
                            valueRange = 12f..32f
                        )

                        Text("Background Opacity: ${(style.backgroundOpacity * 100).toInt()}%", color = tokens.textPrimary)
                        Slider(
                            value = style.backgroundOpacity,
                            onValueChange = { viewModel.updateSubtitleStyle(style.copy(backgroundOpacity = it)) },
                            valueRange = 0f..0.9f
                        )

                        Text("Vertical Position: ${(style.verticalPositionFraction * 100).toInt()}%", color = tokens.textPrimary)
                        Slider(
                            value = style.verticalPositionFraction,
                            onValueChange = { viewModel.updateSubtitleStyle(style.copy(verticalPositionFraction = it)) },
                            valueRange = 0.55f..0.95f
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Outline / Drop Shadow", color = tokens.textPrimary)
                            Switch(
                                checked = style.outlineEnabled,
                                onCheckedChange = { viewModel.updateSubtitleStyle(style.copy(outlineEnabled = it)) }
                            )
                        }

                        Text("Timing Delay: ${style.delayMs} ms", color = tokens.textPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassChip(
                                label = "-250ms",
                                selected = false,
                                leadingIcon = Icons.Rounded.Remove,
                                onClick = { viewModel.updateSubtitleStyle(style.copy(delayMs = style.delayMs - 250L)) }
                            )
                            GlassChip(
                                label = "0ms",
                                selected = style.delayMs == 0L,
                                onClick = { viewModel.updateSubtitleStyle(style.copy(delayMs = 0L)) }
                            )
                            GlassChip(
                                label = "+250ms",
                                selected = false,
                                leadingIcon = Icons.Rounded.Add,
                                onClick = { viewModel.updateSubtitleStyle(style.copy(delayMs = style.delayMs + 250L)) }
                            )
                        }

                        Text("Text Color", color = tokens.textPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "White" to 0xFFFFFFFFL,
                                "Yellow" to 0xFFFDE047L,
                                "Cyan" to 0xFF38BDF8L,
                                "Mint" to 0xFF34D399L
                            ).forEach { (label, argb) ->
                                GlassChip(
                                    label = label,
                                    selected = style.textColorArgb == argb,
                                    onClick = { viewModel.updateSubtitleStyle(style.copy(textColorArgb = argb)) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubtitleTrackRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val tokens = LocalGlassTokens.current
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        accentBorderColor = if (selected) tokens.primaryAccent else null,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = tokens.textPrimary, fontWeight = FontWeight.Medium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
            }
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = tokens.primaryAccent)
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Remove subtitle", tint = tokens.textSecondary)
                }
            }
        }
    }
}
