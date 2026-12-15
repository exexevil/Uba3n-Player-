package com.example.ui.videos

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.LuminaViewModel
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassIconButton
import com.example.ui.components.MediaPermissionEmptyCard
import com.example.ui.components.VideoMediaCard
import com.example.ui.sortMedia
import com.example.ui.theme.LocalGlassTokens

@Composable
fun VideosScreen(
    viewModel: LuminaViewModel,
    onOpenSearch: () -> Unit,
    onOpenSafMedia: () -> Unit,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val allVideos by viewModel.allVideos.collectAsStateWithLifecycle()
    val folders by viewModel.videoFolders.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val permissions by viewModel.permissionsState.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()

    var selectedFolder by remember { mutableStateOf<String?>(null) }

    val displayed = remember(allVideos, selectedFolder, filters.sortOption) {
        val subset = allVideos.filter { !it.isHidden && (selectedFolder == null || it.folderName == selectedFolder) }
        sortMedia(subset, filters.sortOption)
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
                    text = "Videos",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )
                Text(
                    text = "${displayed.size} clips across ${folders.size} folders",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (displayed.isNotEmpty()) {
                    GlassIconButton(
                        icon = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle play videos",
                        onClick = {
                            val first = displayed.random()
                            viewModel.playback.playFromLibrary(first, displayed, smartShuffle = true, openAsAudioMode = false)
                        },
                        testTag = "videos_shuffle_all"
                    )
                }
                GlassIconButton(
                    icon = Icons.Rounded.FolderOpen,
                    contentDescription = "Pick video file",
                    onClick = onOpenSafMedia
                )
                GlassIconButton(
                    icon = Icons.Rounded.Search,
                    contentDescription = "Search videos",
                    onClick = onOpenSearch
                )
            }
        }

        if (syncStatus.isSyncing) {
            LinearProgressIndicator(
                color = tokens.primaryAccent,
                trackColor = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
            )
        }

        if (folders.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    GlassChip(
                        label = "All Folders",
                        selected = selectedFolder == null,
                        onClick = { selectedFolder = null }
                    )
                }
                items(folders) { f ->
                    GlassChip(
                        label = "${f.name} (${f.itemCount})",
                        selected = selectedFolder == f.name,
                        onClick = { selectedFolder = f.name }
                    )
                }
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!permissions.hasVideoPermission && displayed.isEmpty()) {
                item {
                    MediaPermissionEmptyCard(
                        onPermissionsUpdated = { viewModel.onPermissionsResult() },
                        onOpenSafMedia = onOpenSafMedia
                    )
                }
            } else {
                items(displayed, key = { it.mediaKey }) { item ->
                    VideoMediaCard(
                        item = item,
                        ambientEngine = viewModel.ambientEngine,
                        ambientConfig = settings.ambient,
                        libraryPrefs = settings.libraryPrefs,
                        onPlay = { viewModel.playVideo(item, displayed) },
                        onToggleFavorite = { viewModel.toggleFavorite(item.mediaKey) },
                        onPlayNext = { viewModel.playback.playNextInQueue(item) },
                        onAddToQueue = { viewModel.playback.addToQueue(item) },
                        onAddToPlaylist = { viewModel.openAddToPlaylistDialog(item) },
                        onShare = {
                            context.startActivity(
                                Intent.createChooser(viewModel.buildShareMediaIntent(item), "Share Video")
                            )
                        },
                        onShowInfo = { viewModel.openInfoDialog(item) },
                        onHide = { viewModel.hideMedia(item) },
                        onDelete = { viewModel.requestDeleteMedia(item) },
                        gesturesConfig = settings.gestures,
                        onGestureFeedback = { msg -> viewModel.showMessage(msg) }
                    )
                }
            }
        }
    }
}
