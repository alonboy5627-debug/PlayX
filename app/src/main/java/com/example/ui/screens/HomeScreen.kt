package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Formatters
import com.example.data.MediaItemEntity
import com.example.data.PlaylistEntity
import com.example.data.PlaylistItemCrossRef
import com.example.data.SortOption
import com.example.ui.PlayXoTab
import com.example.ui.components.CreatePlaylistDialog
import com.example.ui.components.PlayXoWordmark
import com.example.ui.components.VideoThumbnailBox
import com.example.ui.i18n.PlayXoStrings
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LuminousMint
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Primary PLAYit-style Video Dashboard (Tab 1: Video).
 * Houses Videos, Folders, Playlists, Favorites, Private Folder shortcut,
 * Recently Played, and instant Auto-Scan + Import Sheet.
 */
@Composable
fun HomeScreen(
    strings: PlayXoStrings,
    videos: List<MediaItemEntity>,
    audioTracks: List<MediaItemEntity>,
    playlists: List<PlaylistEntity>,
    playlistRefs: List<PlaylistItemCrossRef>,
    privateCount: Int,
    recentlyPlayed: List<MediaItemEntity>,
    hasMediaPermission: Boolean,
    isScanning: Boolean,
    isGridView: Boolean,
    sortOption: SortOption,
    onRequestAutoScan: () -> Unit,
    onRescanMedia: () -> Unit,
    onToggleGrid: () -> Unit,
    onSortChange: (SortOption) -> Unit,
    onOpenImportSheet: () -> Unit,
    onBrowseFiles: () -> Unit,
    onOpenStreamDialog: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenVault: () -> Unit,
    onNavigateTab: (PlayXoTab) -> Unit,
    onPlayMedia: (MediaItemEntity, List<MediaItemEntity>) -> Unit,
    onMoreMedia: (MediaItemEntity) -> Unit,
    onCreatePlaylist: (String, Boolean) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    bottomContentPadding: Dp
) {
    // Match PLAYit: All Videos / Folders / Playlists / Favorites right inside Video tab
    var dashFilter by remember { mutableIntStateOf(0) } // 0=All Videos, 1=Folders, 2=Playlists, 3=Favorites
    var activeFolder by remember { mutableStateOf<String?>(null) }
    var activePlaylist by remember { mutableStateOf<PlaylistEntity?>(null) }
    var showCreatePlaylist by remember { mutableStateOf(false) }

    if (activeFolder != null || activePlaylist != null) {
        BackHandler {
            activeFolder = null
            activePlaylist = null
        }
    }

    val sortedVideos = remember(videos, sortOption) {
        when (sortOption) {
            SortOption.RECENT -> videos.sortedByDescending { it.dateAdded }
            SortOption.NAME -> videos.sortedBy { it.title.lowercase() }
            SortOption.DURATION -> videos.sortedByDescending { it.durationMs }
            SortOption.SIZE -> videos.sortedByDescending { it.sizeBytes }
        }
    }
    val foldersMap = remember(sortedVideos) { sortedVideos.groupBy { it.folderName } }
    val videoPlaylists = remember(playlists) { playlists.filter { it.isVideo } }
    val favVideos = remember(sortedVideos) { sortedVideos.filter { it.isFavorite } }

    val displayVideos = when {
        activeFolder != null -> foldersMap[activeFolder].orEmpty()
        activePlaylist != null -> {
            val ids = playlistRefs.filter { it.playlistId == activePlaylist!!.id }.map { it.mediaId }.toSet()
            sortedVideos.filter { it.id in ids }
        }
        dashFilter == 3 -> favVideos
        else -> sortedVideos
    }

    val spinTransition = rememberInfiniteTransition(label = "scan_spin")
    val spinAngle by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "scan_angle"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // PLAYit-style Video Top Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PlayXoWordmark()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { if (hasMediaPermission) onRescanMedia() else onRequestAutoScan() },
                        modifier = Modifier.testTag("video_rescan_button")
                    ) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = strings.rescanNow,
                            tint = ElectricCyan,
                            modifier = Modifier.rotate(if (isScanning) spinAngle else 0f)
                        )
                    }
                    IconButton(onClick = onOpenSearch, modifier = Modifier.testTag("video_search_button")) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search", tint = TextPrimary)
                    }
                    IconButton(onClick = onOpenImportSheet, modifier = Modifier.testTag("video_add_button")) {
                        Icon(Icons.Rounded.Add, contentDescription = strings.importVideo, tint = TextPrimary)
                    }
                    IconButton(onClick = onToggleGrid, modifier = Modifier.testTag("video_grid_toggle")) {
                        Icon(
                            imageVector = if (isGridView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                            contentDescription = "Toggle grid",
                            tint = TextSecondary
                        )
                    }
                }
            }
        }

        // Auto-Scan Permission Banner (only when needed)
        if (!hasMediaPermission) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.42f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(ElectricCyan.copy(alpha = 0.14f), PulseCoral.copy(alpha = 0.08f), ObsidianCard)
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ElectricCyan.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = ElectricCyan)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(strings.autoScanTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(strings.autoScanDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onRequestAutoScan,
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
                                    modifier = Modifier.weight(1f).testTag("allow_auto_scan_button")
                                ) {
                                    Text(strings.allowAutoScan, fontWeight = FontWeight.Bold)
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = ObsidianElevated,
                                    border = BorderStroke(1.dp, ObsidianOutline),
                                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onBrowseFiles)
                                ) {
                                    Text(
                                        strings.browseFiles,
                                        color = TextPrimary,
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recently Played Horizontal Strip
        if (recentlyPlayed.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.continueWatching,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(recentlyPlayed, key = { "dash_cw_${it.id}" }) { item ->
                            Column(
                                modifier = Modifier
                                    .width(150.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onPlayMedia(item, sortedVideos) },
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                VideoThumbnailBox(
                                    item = item,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(86.dp),
                                    cornerRadius = 14.dp
                                )
                                Text(item.title, style = MaterialTheme.typography.labelLarge, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        // PLAYit-style Video Sub-tabs (All Videos / Folders / Playlists / Favorites) + Count
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isScanning) strings.scanning else "${strings.allVideos} (${sortedVideos.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "${foldersMap.size} ${strings.folders} • ${audioTracks.size} ${strings.music}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = ElectricCyan
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val tabs = listOf(strings.allVideos, strings.folders, strings.playlists, strings.favorites)
                    items(tabs.size) { idx ->
                        val active = dashFilter == idx
                        FilterChip(
                            selected = active,
                            onClick = {
                                dashFilter = idx
                                activeFolder = null
                                activePlaylist = null
                            },
                            label = { Text(tabs[idx], style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan,
                                selectedLabelColor = ObsidianBg,
                                containerColor = ObsidianCard,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = active,
                                borderColor = ObsidianOutline,
                                selectedBorderColor = ElectricCyan
                            )
                        )
                    }
                }

                if (dashFilter == 0 || dashFilter == 3 || activeFolder != null) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val sorts = listOf(
                            SortOption.RECENT to strings.sortRecent,
                            SortOption.NAME to strings.sortName,
                            SortOption.DURATION to strings.sortDuration,
                            SortOption.SIZE to strings.sortSize
                        )
                        items(sorts) { (opt, label) ->
                            val sel = sortOption == opt
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .background(if (sel) ElectricCyan.copy(alpha = 0.14f) else ObsidianCard)
                                    .clickable { onSortChange(opt) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (sel) ElectricCyan else TextMuted,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }
        }

        // Back Header for Folder / Playlist Drill-Down
        if (activeFolder != null || activePlaylist != null) {
            item {
                val label = activeFolder ?: activePlaylist?.name.orEmpty()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { activeFolder = null; activePlaylist = null }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Text("$label (${displayVideos.size})", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                }
            }
        }

        // Main Content Area
        when {
            dashFilter == 1 && activeFolder == null -> {
                if (foldersMap.isEmpty()) {
                    item {
                        DashboardEmptyCard(strings, hasMediaPermission, onRequestAutoScan, onRescanMedia, onBrowseFiles, onOpenStreamDialog)
                    }
                } else {
                    items(foldersMap.entries.toList(), key = { "df_${it.key}" }) { (folder, list) ->
                        val totalBytes = list.sumOf { it.sizeBytes }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, ObsidianOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { activeFolder = folder }
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(ElectricCyan.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(26.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(folder, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1)
                                    Text("${list.size} video(s) • ${Formatters.formatSize(totalBytes)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
            dashFilter == 2 && activePlaylist == null -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ElectricCyan.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showCreatePlaylist = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = ElectricCyan)
                            Text(strings.createPlaylist, style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                        }
                    }
                }
                items(videoPlaylists, key = { "vpl_${it.id}" }) { pl ->
                    val count = playlistRefs.count { it.playlistId == pl.id }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, ObsidianOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { activePlaylist = pl }
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.PlaylistPlay, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(32.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("$count item(s)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete playlist", tint = TextMuted)
                            }
                        }
                    }
                }
            }
            displayVideos.isEmpty() -> {
                item {
                    DashboardEmptyCard(strings, hasMediaPermission, onRequestAutoScan, onRescanMedia, onBrowseFiles, onOpenStreamDialog)
                }
            }
            isGridView -> {
                val rows = displayVideos.chunked(2)
                items(rows.size) { rowIdx ->
                    val pair = rows[rowIdx]
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { item ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(ObsidianCard)
                                    .clickable { onPlayMedia(item, displayVideos) }
                            ) {
                                VideoThumbnailBox(
                                    item = item,
                                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f),
                                    cornerRadius = 16.dp
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 0.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, color = TextPrimary, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${item.folderName} • ${Formatters.formatSize(item.sizeBytes)}", color = TextMuted, fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, maxLines = 1)
                                    }
                                    IconButton(onClick = { onMoreMedia(item) }) {
                                        Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            else -> {
                items(displayVideos, key = { "dv_${it.id}" }) { item ->
                    MediaListRow(
                        item = item,
                        onClick = { onPlayMedia(item, displayVideos) },
                        onMore = { onMoreMedia(item) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }

    if (showCreatePlaylist) {
        CreatePlaylistDialog(
            isVideo = true,
            onDismiss = { showCreatePlaylist = false },
            onCreate = onCreatePlaylist
        )
    }
}

@Composable
private fun DashboardEmptyCard(
    strings: PlayXoStrings,
    hasMediaPermission: Boolean,
    onRequestAutoScan: () -> Unit,
    onRescanMedia: () -> Unit,
    onBrowseFiles: () -> Unit,
    onOpenStream: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(22.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, ObsidianOutline)
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.size(56.dp).clip(CircleShape).background(ElectricCyan.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(28.dp))
            }
            Text(strings.emptyLibraryTitle, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Text(strings.emptyLibrarySubtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ElectricCyan,
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable { if (hasMediaPermission) onRescanMedia() else onRequestAutoScan() }
                ) {
                    Text(
                        if (hasMediaPermission) strings.rescanNow else strings.allowAutoScan,
                        color = ObsidianBg,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ObsidianElevated,
                    border = BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onBrowseFiles)
                ) {
                    Text(strings.browseFiles, color = TextPrimary, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = PulseCoral.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, PulseCoral.copy(alpha = 0.45f)),
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onOpenStream)
                ) {
                    Text(strings.streamUrl, color = PulseCoral, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
                }
            }
        }
    }
}

@Composable
fun MediaListRow(
    item: MediaItemEntity,
    onClick: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VideoThumbnailBox(item = item, modifier = Modifier.size(width = 106.dp, height = 66.dp), cornerRadius = 12.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = item.folderName,
                        style = MaterialTheme.typography.bodySmall,
                        color = ElectricCyan.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = "• ${Formatters.formatSize(item.sizeBytes)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
            }
            IconButton(onClick = onMore) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "More options", tint = TextSecondary)
            }
        }
    }
}
