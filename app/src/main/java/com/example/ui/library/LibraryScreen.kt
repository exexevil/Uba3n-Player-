package com.example.ui.library

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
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
import com.example.domain.model.formatDurationMs
import com.example.ui.ContinueWatchingCandidate
import com.example.ui.LuminaViewModel
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassSurface
import com.example.ui.components.MediaPermissionEmptyCard
import com.example.ui.components.VideoMediaCard
import com.example.ui.theme.DiabloCrimson
import com.example.ui.theme.LocalGlassTokens

@Composable
fun LibraryScreen(
    viewModel: LuminaViewModel,
    onOpenSearch: () -> Unit,
    onOpenSafMedia: () -> Unit,
    onHeaderAmbientChanged: (AmbientPalette) -> Unit,
    bottomContentPadding: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    filterRowState: LazyListState = rememberLazyListState()
) {
    val tokens = LocalGlassTokens.current
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val allVideos by viewModel.allVideos.collectAsStateWithLifecycle()
    val videos by viewModel.filteredVideos.collectAsStateWithLifecycle()
    val folders by viewModel.videoFolders.collectAsStateWithLifecycle()
    val permissions by viewModel.permissionsState.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val isScanning = syncStatus.isSyncing
    val continueWatching by viewModel.continueWatchingCandidate.collectAsStateWithLifecycle()

    val totalIndexedVideoCount = remember(allVideos) { allVideos.count { !it.isHidden } }

    // Track first visible video thumbnail dynamically for top Library Ambient Lighting
    val firstVisibleVideo by remember(videos, allVideos) {
        derivedStateOf {
            if (videos.isEmpty()) {
                allVideos.firstOrNull { !it.isHidden }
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
    val headerAmbientEnabled = settings.ambient.enabled && settings.libraryPrefs.ambientHeaderLighting
    val headerAmbientConfig = remember(settings.ambient, headerAmbientEnabled) {
        settings.ambient.copy(
            enabled = headerAmbientEnabled,
            intensity = (settings.ambient.intensity * 0.72f).coerceIn(0.12f, 0.74f),
            glowSpread = settings.ambient.glowSpread.coerceIn(0.7f, 1.35f)
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.background)
    ) {
        // Confined YouTube-Inspired Header & Filter Zone with Smooth Ambient Glow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clipToBounds()
        ) {
            AmbientLightingBackdrop(
                primaryColor = topPrimary,
                secondaryColor = topSecondary,
                config = headerAmbientConfig,
                overridePosition = AmbientPosition.TOP,
                modifier = Modifier.matchParentSize()
            ) {}

            // Subtle dark glass scrim + soft bottom feathering so ambient glow never bleeds harshly into feed
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to tokens.background.copy(alpha = if (tokens.isLight) 0.16f else 0.24f),
                            0.65f to tokens.background.copy(alpha = if (tokens.isLight) 0.42f else 0.56f),
                            1.0f to tokens.background
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.statusBars
                            .union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Top)
                    )
            ) {
                // Top Header: App Name, Total Indexed Video Count, Search Icon ONLY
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
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (totalIndexedVideoCount > 0) {
                                "$totalIndexedVideoCount local videos"
                            } else {
                                "Local Media Studio"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    GlassIconButton(
                        icon = Icons.Rounded.Search,
                        contentDescription = "Search library",
                        onClick = onOpenSearch,
                        size = 42.dp,
                        testTag = "library_search_button"
                    )
                }

                if (isScanning) {
                    LinearProgressIndicator(
                        color = if (headerAmbientEnabled) topPrimary else DiabloCrimson,
                        trackColor = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                    )
                }

                // Horizontally Scrollable YouTube-Style Filter Chips Row (Exact Order)
                LazyRow(
                    state = filterRowState,
                    contentPadding = PaddingValues(start = 16.dp, end = 24.dp, top = 6.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = LibraryFilter.entries,
                        key = { it.name }
                    ) { filter ->
                        LibraryFilterChip(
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
                            accentColor = if (headerAmbientEnabled) topPrimary else DiabloCrimson,
                            secondaryColor = topSecondary,
                            onResume = { viewModel.resumeContinueWatching() },
                            onDismiss = { viewModel.dismissContinueWatchingForSession() },
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 8.dp)
                        )
                    }
                }

                if (filters.filter == LibraryFilter.FOLDERS && filters.selectedFolder != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassChip(
                            label = "All Folders",
                            selected = false,
                            leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                            onClick = { viewModel.setSelectedFolder(null) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = filters.selectedFolder.orEmpty(),
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    tokens.borderGlass.copy(alpha = 0.35f),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 10.dp,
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

@Composable
private fun LibraryFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val tokens = LocalGlassTokens.current
    val shape = RoundedCornerShape(100.dp)
    val targetBg = when {
        selected -> DiabloCrimson.copy(alpha = if (tokens.isLight) 0.16f else 0.24f)
        tokens.isLight -> Color.Black.copy(alpha = 0.05f)
        else -> Color(0xFF13131E).copy(alpha = 0.72f)
    }
    val targetBorder = when {
        selected -> DiabloCrimson.copy(alpha = 0.78f)
        tokens.isLight -> Color.Black.copy(alpha = 0.12f)
        else -> Color.White.copy(alpha = 0.12f)
    }
    val targetText = when {
        selected && tokens.isLight -> DiabloCrimson
        selected -> Color.White
        else -> tokens.textSecondary
    }
    val bg by animateColorAsState(targetValue = targetBg, label = "libChipBg")
    val border by animateColorAsState(targetValue = targetBorder, label = "libChipBorder")
    val textColor by animateColorAsState(targetValue = targetText, label = "libChipText")

    Surface(
        onClick = onClick,
        modifier = Modifier
            .testTag(testTag)
            .defaultMinSize(minHeight = 36.dp),
        shape = shape,
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = textColor,
                maxLines = 1,
                softWrap = false
            )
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
