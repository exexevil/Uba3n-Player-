package com.example.ui.search

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.LibraryFilter
import com.example.ui.LuminaViewModel
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassSurface
import com.example.ui.components.LuminaTab
import com.example.ui.theme.LocalGlassTokens

@Composable
fun UniversalSearchOverlay(
    viewModel: LuminaViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val allVideos by viewModel.allVideos.collectAsStateWithLifecycle()
    val allAudio by viewModel.allAudio.collectAsStateWithLifecycle()
    val artists by viewModel.audioArtists.collectAsStateWithLifecycle()
    val albums by viewModel.audioAlbums.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val videoFolders by viewModel.videoFolders.collectAsStateWithLifecycle()
    val audioFolders by viewModel.audioFolders.collectAsStateWithLifecycle()

    val q = query.trim()
    val matchingVideos = remember(allVideos, q) {
        allVideos.filter { !it.isHidden && (q.isEmpty() || it.title.contains(q, true) || it.folderName.contains(q, true)) }
            .take(15)
    }
    val matchingAudio = remember(allAudio, q) {
        allAudio.filter { !it.isHidden && (q.isEmpty() || it.title.contains(q, true) || it.artist.contains(q, true) || it.album.contains(q, true)) }
            .take(15)
    }
    val matchingArtists = remember(artists, q) {
        if (q.isEmpty()) emptyList() else artists.filter { it.artist.contains(q, true) }.take(8)
    }
    val matchingAlbums = remember(albums, q) {
        if (q.isEmpty()) emptyList() else albums.filter { it.album.contains(q, true) }.take(8)
    }
    val matchingPlaylists = remember(playlists, q) {
        if (q.isEmpty()) playlists.take(5) else playlists.filter { it.name.contains(q, true) }.take(8)
    }
    val matchingFolders = remember(videoFolders, audioFolders, q) {
        val combined = (videoFolders + audioFolders).distinctBy { it.name }
        if (q.isEmpty()) emptyList() else combined.filter { it.name.contains(q, true) }.take(8)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.background.copy(alpha = 0.96f))
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { viewModel.setSearchQuery(it) },
                placeholder = { Text("Search videos, audio, artists, albums, playlists, folders…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("universal_search_input")
            )
            Spacer(modifier = Modifier.width(8.dp))
            GlassIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Close search",
                onClick = onClose,
                testTag = "close_search_button"
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (matchingVideos.isNotEmpty()) {
                item { SectionHeader("Videos (${matchingVideos.size})") }
                items(matchingVideos, key = { "sv_${it.mediaKey}" }) { video ->
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onClose()
                            viewModel.playVideo(video, matchingVideos)
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = tokens.primaryAccent)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(video.title, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${video.folderName} • ${video.formattedDuration}", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                            }
                            IconButton(onClick = {
                                context.startActivity(Intent.createChooser(viewModel.buildShareMediaIntent(video), "Share"))
                            }) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = tokens.primaryAccent)
                            }
                        }
                    }
                }
            }

            if (matchingAudio.isNotEmpty()) {
                item { SectionHeader("Audio (${matchingAudio.size})") }
                items(matchingAudio, key = { "sa_${it.mediaKey}" }) { track ->
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onClose()
                            viewModel.playAudio(track, matchingAudio)
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = tokens.secondaryAccent)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${track.artist} • ${track.album}", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                            }
                        }
                    }
                }
            }

            if (matchingArtists.isNotEmpty()) {
                item { SectionHeader("Artists") }
                items(matchingArtists, key = { "sar_${it.artist}" }) { art ->
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onClose()
                            viewModel.selectTab(LuminaTab.AUDIO)
                        }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = tokens.primaryAccent)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("${art.artist} (${art.trackCount} songs)", color = tokens.textPrimary)
                        }
                    }
                }
            }

            if (matchingAlbums.isNotEmpty()) {
                item { SectionHeader("Albums") }
                items(matchingAlbums, key = { "sal_${it.album}" }) { alb ->
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onClose()
                            viewModel.selectTab(LuminaTab.AUDIO)
                        }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Album, contentDescription = null, tint = tokens.primaryAccent)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("${alb.album} • ${alb.artist}", color = tokens.textPrimary)
                        }
                    }
                }
            }

            if (matchingPlaylists.isNotEmpty()) {
                item { SectionHeader("Playlists") }
                items(matchingPlaylists, key = { "spl_${it.id}" }) { pl ->
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onClose()
                            viewModel.selectTab(LuminaTab.PLAYLISTS)
                        }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = tokens.primaryAccent)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("${pl.name} (${pl.items.size} items)", color = tokens.textPrimary)
                        }
                    }
                }
            }

            if (matchingFolders.isNotEmpty()) {
                item { SectionHeader("Folders") }
                items(matchingFolders, key = { "sf_${it.name}" }) { folder ->
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            viewModel.setLibraryFilter(LibraryFilter.FOLDERS)
                            viewModel.setSelectedFolder(folder.name)
                            onClose()
                            viewModel.selectTab(LuminaTab.LIBRARY)
                        }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = tokens.primaryAccent)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("${folder.name} (${folder.itemCount} items)", color = tokens.textPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    val tokens = LocalGlassTokens.current
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = tokens.primaryAccent,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}
