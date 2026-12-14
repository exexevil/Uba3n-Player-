package com.example.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ambient.AmbientColorEngine
import com.example.ambient.AmbientLightingBackdrop
import com.example.ambient.AmbientPalette
import com.example.ambient.rememberMediaAmbientPalette
import com.example.ambient.rememberResolvedAmbientColors
import com.example.domain.model.AmbientPosition
import com.example.domain.model.FolderGroup
import com.example.domain.model.LibraryFilter
import com.example.domain.model.MediaItemModel
import com.example.domain.model.MediaSortOption
import com.example.ui.LuminaViewModel
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassSurface
import com.example.ui.components.MediaPermissionEmptyCard
import com.example.ui.components.VideoMediaCard
import com.example.ui.theme.LocalGlassTokens

@Composable
fun LibraryScreen(
    viewModel: LuminaViewModel,
    onOpenSearch: () -> Unit,
    onOpenSafMedia: () -> Unit,
    onHeaderAmbientChanged: (AmbientPalette) -> Unit,
    bottomContentPadding: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val videos by viewModel.filteredVideos.collectAsStateWithLifecycle()
    val folders by viewModel.videoFolders.collectAsStateWithLifecycle()
    val permissions by viewModel.permissionsState.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()

    val listState = rememberLazyListState()
    var sortMenuOpen by remember { mutableStateOf(false) }

    // Track first visible video thumbnail dynamically for top Library Ambient Lighting
    val firstVisibleVideo by remember(videos) {
        derivedStateOf {
            if (videos.isEmpty()) {
                null
            } else {
                val visibleKey = listState.layoutInfo.visibleItemsInfo
                    .firstOrNull { it.key is String && (it.key as String).startsWith("vid_") }
                    ?.key as? String
                val keyId = visibleKey?.removePrefix("vid_")
                videos.firstOrNull { it.mediaKey == keyId } ?: videos.firstOrNull()
            }
        }
    }

    val extractedTopPalette = rememberMediaAmbientPalette(
        item = firstVisibleVideo,
        engine = viewModel.ambientEngine,
        fallbackTheme = tokens.config
    )
    LaunchedEffect(extractedTopPalette) {
        onHeaderAmbientChanged(extractedTopPalette)
    }

    val (topPrimary, topSecondary) = rememberResolvedAmbientColors(
        extracted = extractedTopPalette,
        ambientConfig = settings.ambient,
        themeConfig = tokens.config
    )

    AmbientLightingBackdrop(
        primaryColor = topPrimary,
        secondaryColor = topSecondary,
        config = settings.ambient,
        overridePosition = AmbientPosition.TOP,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            // Top Glass Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Lumina",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = if (videos.isNotEmpty()) "${videos.size} local videos" else "Local Media Studio",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassIconButton(
                        icon = Icons.Rounded.Search,
                        contentDescription = "Search library",
                        onClick = onOpenSearch,
                        testTag = "library_search_button"
                    )
                    GlassIconButton(
                        icon = if (settings.libraryPrefs.compactCards) Icons.Rounded.ViewAgenda else Icons.Rounded.ViewList,
                        contentDescription = "Toggle card layout",
                        onClick = {
                            viewModel.updateLibraryPrefs(
                                settings.libraryPrefs.copy(compactCards = !settings.libraryPrefs.compactCards)
                            )
                        },
                        testTag = "library_layout_toggle"
                    )
                    Box {
                        GlassIconButton(
                            icon = Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = "Sort videos",
                            onClick = { sortMenuOpen = true },
                            testTag = "library_sort_button"
                        )
                        DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                            MediaSortOption.entries.forEach { opt ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = opt.label,
                                            fontWeight = if (filters.sortOption == opt) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        viewModel.setSortOption(opt)
                                        sortMenuOpen = false
                                    }
                                )
                            }
                        }
                    }
                    GlassIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Refresh media index",
                        onClick = { viewModel.refreshLibrary() },
                        testTag = "library_refresh_button"
                    )
                }
            }

            if (isScanning) {
                LinearProgressIndicator(
                    color = topPrimary,
                    trackColor = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                )
            }

            // Filter Chips Row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(LibraryFilter.entries) { filter ->
                    GlassChip(
                        label = filter.label,
                        selected = filters.filter == filter,
                        onClick = { viewModel.setLibraryFilter(filter) },
                        testTag = "filter_chip_${filter.name.lowercase()}"
                    )
                }
            }

            if (filters.filter == LibraryFilter.FOLDERS && filters.selectedFolder != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassChip(
                        label = "All Folders",
                        selected = false,
                        leadingIcon = Icons.Rounded.ArrowBack,
                        onClick = { viewModel.setSelectedFolder(null) }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = filters.selectedFolder.orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = bottomContentPadding + 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (!permissions.hasVideoPermission && videos.isEmpty()) {
                    item(key = "perm_gate") {
                        MediaPermissionEmptyCard(
                            onPermissionsUpdated = { viewModel.onPermissionsResult() },
                            onOpenSafMedia = onOpenSafMedia
                        )
                    }
                } else if (filters.filter == LibraryFilter.FOLDERS && filters.selectedFolder == null) {
                    if (folders.isEmpty()) {
                        item(key = "empty_folders") {
                            EmptyLibraryCard(onOpenSafMedia = onOpenSafMedia, onRefresh = { viewModel.refreshLibrary() })
                        }
                    } else {
                        items(folders, key = { "folder_${it.name}" }) { folder ->
                            FolderGlassRow(
                                folder = folder,
                                onClick = { viewModel.setSelectedFolder(folder.name) }
                            )
                        }
                    }
                } else if (videos.isEmpty()) {
                    item(key = "empty_videos") {
                        EmptyLibraryCard(onOpenSafMedia = onOpenSafMedia, onRefresh = { viewModel.refreshLibrary() })
                    }
                } else {
                    items(videos, key = { "vid_${it.mediaKey}" }) { item ->
                        VideoMediaCard(
                            item = item,
                            ambientEngine = viewModel.ambientEngine,
                            ambientConfig = settings.ambient,
                            libraryPrefs = settings.libraryPrefs,
                            onPlay = { viewModel.playVideo(item, videos) },
                            onToggleFavorite = { viewModel.toggleFavorite(item.mediaKey) },
                            onPlayNext = { viewModel.playback.playNextInQueue(item) },
                            onAddToQueue = { viewModel.playback.addToQueue(item) },
                            onAddToPlaylist = { viewModel.openAddToPlaylistDialog(item) },
                            onShare = {
                                context.startActivity(
                                    android.content.Intent.createChooser(
                                        viewModel.buildShareMediaIntent(item),
                                        "Share Video"
                                    )
                                )
                            },
                            onShowInfo = { viewModel.openInfoDialog(item) },
                            onHide = { viewModel.hideMedia(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FolderGlassRow(
    folder: FolderGroup,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Folder,
                contentDescription = null,
                tint = tokens.primaryAccent,
                modifier = Modifier.size(34.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${folder.itemCount} items • ${folder.path}",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EmptyLibraryCard(
    onOpenSafMedia: () -> Unit,
    onRefresh: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        strong = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.FolderOpen,
                contentDescription = null,
                tint = tokens.primaryAccent,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "No Videos Found",
                style = MaterialTheme.typography.titleLarge,
                color = tokens.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Add videos to your device or pick any video file directly via Storage Access Framework.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassChip(label = "Pick File", selected = true, onClick = onOpenSafMedia)
                GlassChip(label = "Rescan", selected = false, onClick = onRefresh)
            }
        }
    }
}
