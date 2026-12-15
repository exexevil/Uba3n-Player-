package com.example.ui.audio

import android.content.ContentUris
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.domain.model.AudioSection
import com.example.domain.model.MediaItemModel
import com.example.ui.LuminaViewModel
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassPillButton
import com.example.ui.components.GlassSurface
import com.example.ui.components.MediaPermissionEmptyCard
import com.example.ui.library.FolderGlassRow
import com.example.ui.theme.LocalGlassTokens

@Composable
fun AudioScreen(
    viewModel: LuminaViewModel,
    onOpenSearch: () -> Unit,
    onOpenSafMedia: () -> Unit,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val audioTracks by viewModel.filteredAudio.collectAsStateWithLifecycle()
    val allAudio by viewModel.allAudio.collectAsStateWithLifecycle()
    val albums by viewModel.audioAlbums.collectAsStateWithLifecycle()
    val artists by viewModel.audioArtists.collectAsStateWithLifecycle()
    val folders by viewModel.audioFolders.collectAsStateWithLifecycle()
    val permissions by viewModel.permissionsState.collectAsStateWithLifecycle()

    var selectedAlbum by remember { mutableStateOf<String?>(null) }
    var selectedArtist by remember { mutableStateOf<String?>(null) }

    val activeSongList = remember(audioTracks, allAudio, selectedAlbum, selectedArtist) {
        when {
            selectedAlbum != null -> allAudio.filter { !it.isHidden && it.album == selectedAlbum }
            selectedArtist != null -> allAudio.filter { !it.isHidden && it.artist == selectedArtist }
            else -> audioTracks
        }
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Audio",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )
                Text(
                    text = "${allAudio.count { !it.isHidden }} local tracks",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassIconButton(
                    icon = Icons.Rounded.FolderOpen,
                    contentDescription = "Open audio file",
                    onClick = onOpenSafMedia
                )
                GlassIconButton(
                    icon = Icons.Rounded.Search,
                    contentDescription = "Search audio",
                    onClick = onOpenSearch
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AudioSection.entries) { sec ->
                GlassChip(
                    label = sec.label,
                    selected = filters.audioSection == sec,
                    onClick = {
                        selectedAlbum = null
                        selectedArtist = null
                        viewModel.setAudioSection(sec)
                    },
                    testTag = "audio_section_${sec.name.lowercase()}"
                )
            }
        }

        if (selectedAlbum != null || selectedArtist != null || (filters.audioSection == AudioSection.FOLDERS && filters.selectedFolder != null)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassChip(
                    label = "Back",
                    selected = false,
                    leadingIcon = Icons.Rounded.ArrowBack,
                    onClick = {
                        selectedAlbum = null
                        selectedArtist = null
                        viewModel.setSelectedFolder(null)
                    }
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = selectedAlbum ?: selectedArtist ?: filters.selectedFolder.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary
                )
            }
        }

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
            if (!permissions.hasAudioPermission && allAudio.isEmpty()) {
                item {
                    MediaPermissionEmptyCard(
                        onPermissionsUpdated = { viewModel.onPermissionsResult() },
                        onOpenSafMedia = onOpenSafMedia
                    )
                }
            } else if (filters.audioSection == AudioSection.ALBUMS && selectedAlbum == null) {
                items(albums, key = { "alb_${it.album}" }) { album ->
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { selectedAlbum = album.album }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AudioArtworkThumbnail(albumId = album.albumId, size = 54.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = album.album,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${album.artist} • ${album.trackCount} tracks",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                            }
                            Icon(Icons.Rounded.Album, contentDescription = null, tint = tokens.primaryAccent)
                        }
                    }
                }
            } else if (filters.audioSection == AudioSection.ARTISTS && selectedArtist == null) {
                items(artists, key = { "art_${it.artist}" }) { artist ->
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { selectedArtist = artist.artist }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = tokens.primaryAccent,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = artist.artist,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = "${artist.trackCount} songs • ${artist.albumCount} albums",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary
                                )
                            }
                        }
                    }
                }
            } else if (filters.audioSection == AudioSection.FOLDERS && filters.selectedFolder == null) {
                items(folders, key = { "afold_${it.name}" }) { folder ->
                    FolderGlassRow(
                        folder = folder,
                        onClick = { viewModel.setSelectedFolder(folder.name) }
                    )
                }
            } else {
                if (activeSongList.isNotEmpty()) {
                    item(key = "audio_actions") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlassPillButton(
                                onClick = {
                                    viewModel.playback.playFromLibrary(
                                        selected = activeSongList.first(),
                                        eligiblePool = activeSongList,
                                        smartShuffle = false,
                                        openAsAudioMode = true
                                    )
                                },
                                accent = true,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = tokens.textPrimary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Play All", color = tokens.textPrimary, fontWeight = FontWeight.SemiBold)
                            }
                            GlassPillButton(
                                onClick = {
                                    val first = activeSongList.random()
                                    viewModel.playback.playFromLibrary(
                                        selected = first,
                                        eligiblePool = activeSongList,
                                        smartShuffle = true,
                                        openAsAudioMode = true
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = tokens.primaryAccent)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Shuffle", color = tokens.textPrimary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                if (activeSongList.isEmpty()) {
                    item {
                        GlassSurface(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = tokens.primaryAccent, modifier = Modifier.size(40.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("No audio tracks in this view", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                            }
                        }
                    }
                } else {
                    items(activeSongList, key = { it.mediaKey }) { track ->
                        AudioTrackRow(
                            item = track,
                            onPlay = { viewModel.playAudio(track, activeSongList) },
                            onToggleFavorite = { viewModel.toggleFavorite(track.mediaKey) },
                            onPlayNext = { viewModel.playback.playNextInQueue(track) },
                            onAddToQueue = { viewModel.playback.addToQueue(track) },
                            onAddToPlaylist = { viewModel.openAddToPlaylistDialog(track) },
                            onShare = {
                                context.startActivity(
                                    Intent.createChooser(viewModel.buildShareMediaIntent(track), "Share Audio")
                                )
                            },
                            onShowInfo = { viewModel.openInfoDialog(track) },
                            onHide = { viewModel.hideMedia(track) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AudioArtworkThumbnail(
    albumId: Long,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val artUri = remember(albumId) {
        if (albumId > 0L) {
            ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId)
        } else null
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.surfaceGlassStrong)
            .border(1.dp, tokens.borderGlass, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (artUri != null) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context).data(artUri).crossfade(true).build(),
                contentDescription = "Album artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                error = {
                    Image(
                        painter = painterResource(id = R.drawable.img_audio_vinyl_art_1797258694808),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.img_audio_vinyl_art_1797258694808),
                contentDescription = "Default artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun AudioTrackRow(
    item: MediaItemModel,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShare: () -> Unit,
    onShowInfo: () -> Unit,
    onHide: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    var menuOpen by remember { mutableStateOf(false) }

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("audio_row_${item.id}"),
        onClick = onPlay
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AudioArtworkThumbnail(albumId = item.albumId, size = 50.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.artist.ifBlank { "Unknown" }} • ${item.formattedDuration}",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (item.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (item.isFavorite) tokens.primaryAccent else tokens.textSecondary
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Track options", tint = tokens.textSecondary)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text("Play Next") }, onClick = { menuOpen = false; onPlayNext() })
                    DropdownMenuItem(text = { Text("Add to Queue") }, onClick = { menuOpen = false; onAddToQueue() })
                    DropdownMenuItem(text = { Text("Add to Playlist") }, onClick = { menuOpen = false; onAddToPlaylist() })
                    DropdownMenuItem(text = { Text("Share") }, onClick = { menuOpen = false; onShare() })
                    DropdownMenuItem(text = { Text("File Info") }, onClick = { menuOpen = false; onShowInfo() })
                    DropdownMenuItem(text = { Text("Hide from Library") }, onClick = { menuOpen = false; onHide() })
                }
            }
        }
    }
}
