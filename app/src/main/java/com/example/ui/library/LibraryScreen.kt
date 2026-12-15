package com.example.ui.library

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import coil.request.videoFramePercent
import com.example.R
import com.example.ambient.AmbientLightingBackdrop
import com.example.ambient.AmbientPalette
import com.example.ambient.rememberMediaAmbientPalette
import com.example.ambient.rememberResolvedAmbientColors
import com.example.domain.model.AmbientPosition
import com.example.domain.model.FolderGroup
import com.example.domain.model.LibraryFilter
import com.example.domain.model.MediaSortOption
import com.example.domain.model.formatDurationMs
import com.example.ui.ContinueWatchingCandidate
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
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val isScanning = syncStatus.isSyncing
    val continueWatching by viewModel.continueWatchingCandidate.collectAsStateWithLifecycle()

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
                        text = "𝑫𝒊𝒂𝒃𝒍𝒐",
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

            AnimatedVisibility(
                visible = continueWatching != null,
                enter = fadeIn(),
                exit = fadeOut() + shrinkVertically()
            ) {
                continueWatching?.let { candidate ->
                    ContinueWatchingGlassButton(
                        candidate = candidate,
                        accentColor = topPrimary,
                        secondaryColor = topSecondary,
                        onResume = { viewModel.resumeContinueWatching() },
                        onDismiss = { viewModel.dismissContinueWatchingForSession() },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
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
        enableShadow = false,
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

@Composable
private fun ContinueWatchingGlassButton(
    candidate: ContinueWatchingCandidate,
    accentColor: Color,
    secondaryColor: Color,
    onResume: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("continue_watching_button"),
        cornerRadius = 18.dp,
        strong = true,
        accentBorderColor = accentColor,
        onClick = onResume
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                ) {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(Uri.parse(candidate.item.contentUri))
                            .memoryCacheKey("thumb_${candidate.item.mediaKey}")
                            .diskCacheKey("thumb_${candidate.item.mediaKey}")
                            .videoFramePercent(0.18)
                            .size(200, 120)
                            .crossfade(true)
                            .build(),
                        contentDescription = candidate.item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        error = {
                            Image(
                                painter = painterResource(id = R.drawable.img_empty_library_hero_1797258696592),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    )
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Continue Watching • ${formatDurationMs(candidate.positionMs)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        maxLines = 1
                    )
                    Text(
                        text = candidate.item.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("continue_watching_dismiss")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss continue watching for now",
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(Color.White.copy(alpha = 0.08f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(candidate.progressFraction)
                        .background(Brush.horizontalGradient(listOf(accentColor, secondaryColor)))
                )
            }
        }
    }
}
