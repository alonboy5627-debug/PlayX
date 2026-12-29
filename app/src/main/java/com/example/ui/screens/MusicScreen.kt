package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.example.data.RepeatModeOption
import com.example.player.PlaybackUiState
import com.example.ui.components.AnimatedEqualizerBars
import com.example.ui.components.PlayXoRotatingVinyl
import com.example.ui.i18n.PlayXoStrings
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LuminousMint
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MusicScreen(
    strings: PlayXoStrings,
    tracks: List<MediaItemEntity>,
    playlists: List<PlaylistEntity>,
    playlistRefs: List<PlaylistItemCrossRef>,
    playbackState: PlaybackUiState,
    hasMediaPermission: Boolean,
    onRequestAutoScan: () -> Unit,
    onRescanMedia: () -> Unit,
    onOpenSearch: () -> Unit,
    onBrowseAudioFiles: () -> Unit,
    onPlayTrack: (MediaItemEntity, List<MediaItemEntity>) -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onMoreTrack: (MediaItemEntity) -> Unit,
    onCreatePlaylist: (String, Boolean) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    bottomContentPadding: Dp
) {
    // PLAYit Music sub-tabs: Tracks | Artists | Albums | Playlists | Converted | Favorites
    var subTab by remember { mutableIntStateOf(0) }
    var activeGroup by remember { mutableStateOf<String?>(null) }
    var activePlaylist by remember { mutableStateOf<PlaylistEntity?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    val artistGroups = remember(tracks) { tracks.groupBy { it.artist.ifBlank { "Local Audio" } } }
    val albumGroups = remember(tracks) { tracks.groupBy { it.folderName.ifBlank { "Music" } } }

    val musicPlaylists = remember(playlists, playlistRefs, tracks) {
        playlists.filter { pl ->
            !pl.isVideo || playlistRefs.any { ref -> ref.playlistId == pl.id && tracks.any { it.id == ref.mediaId } }
        }
    }

    val filteredTracks = remember(tracks, subTab, activeGroup, activePlaylist, playlistRefs) {
        when {
            activeGroup != null && subTab == 1 -> artistGroups[activeGroup].orEmpty()
            activeGroup != null && subTab == 2 -> albumGroups[activeGroup].orEmpty()
            activePlaylist != null && subTab == 3 -> {
                val ids = playlistRefs.filter { it.playlistId == activePlaylist!!.id }.map { it.mediaId }.toSet()
                tracks.filter { it.id in ids }
            }
            subTab == 4 -> tracks.filter { it.isConverted }
            subTab == 5 -> tracks.filter { it.isFavorite }
            else -> tracks
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ObsidianBg),
        contentPadding = PaddingValues(bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("${strings.music} (${tracks.size})", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Row {
                    IconButton(onClick = onOpenSearch, modifier = Modifier.testTag("music_search_button")) {
                        Icon(Icons.Rounded.Search, contentDescription = strings.searchHint, tint = TextPrimary)
                    }
                    IconButton(onClick = { if (hasMediaPermission) onRescanMedia() else onRequestAutoScan() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = strings.rescanNow, tint = ElectricCyan)
                    }
                    IconButton(onClick = onBrowseAudioFiles, modifier = Modifier.testTag("music_add_button")) {
                        Icon(Icons.Rounded.Add, contentDescription = strings.importAudio, tint = TextPrimary)
                    }
                }
            }
        }

        // Now Playing Vinyl Deck
        item {
            val active = playbackState.currentItem
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(26.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, if (active != null) ElectricCyan.copy(alpha = 0.25f) else ObsidianOutline)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.radialGradient(listOf(ElectricCyan.copy(alpha = 0.08f), PulseCoral.copy(alpha = 0.05f), ObsidianCard)))
                        .padding(16.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            PlayXoRotatingVinyl(isPlaying = playbackState.isPlaying, modifier = Modifier.size(84.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(active?.title ?: "PlayX Audio Deck", style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(active?.artist?.ifBlank { active.folderName } ?: "Tap a track, auto-scan, or browse MP3/M4A", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                                Spacer(Modifier.height(2.dp))
                                AnimatedEqualizerBars(isPlaying = playbackState.isPlaying, barCount = 12, modifier = Modifier.fillMaxWidth(0.75f).height(18.dp))
                            }
                        }
                        val maxDur = playbackState.durationMs.coerceAtLeast(1L)
                        Slider(
                            value = playbackState.currentPositionMs.coerceIn(0L, maxDur).toFloat(),
                            onValueChange = { onSeek(it.toLong()) },
                            valueRange = 0f..maxDur.toFloat(),
                            enabled = active != null,
                            colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan, inactiveTrackColor = ObsidianOutline),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(Formatters.formatDuration(playbackState.currentPositionMs), fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = TextSecondary)
                            Text(Formatters.formatDuration(playbackState.durationMs), fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = TextSecondary)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onToggleShuffle) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = if (playbackState.shuffleEnabled) ElectricCyan else TextMuted)
                            }
                            IconButton(onClick = onPrev) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = TextPrimary, modifier = Modifier.size(28.dp))
                            }
                            Surface(
                                shape = CircleShape,
                                color = ElectricCyan,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        if (active != null) onTogglePlay()
                                        else tracks.firstOrNull()?.let { onPlayTrack(it, tracks) }
                                    }
                                    .testTag("music_play_pause_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = "Play or pause",
                                        tint = ObsidianBg,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            IconButton(onClick = onNext) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = TextPrimary, modifier = Modifier.size(28.dp))
                            }
                            IconButton(onClick = onCycleRepeat) {
                                Icon(
                                    imageVector = if (playbackState.repeatMode == RepeatModeOption.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                    contentDescription = "Repeat",
                                    tint = if (playbackState.repeatMode != RepeatModeOption.OFF) PulseCoral else TextMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        // PLAYit Music Sub-tabs
        item {
            val labels = listOf(
                strings.tracks,
                strings.artists,
                strings.albums,
                strings.playlists,
                strings.converted,
                strings.favorites
            )
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(labels.size) { idx ->
                    val sel = subTab == idx
                    FilterChip(
                        selected = sel,
                        onClick = {
                            subTab = idx
                            activeGroup = null
                            activePlaylist = null
                        },
                        label = { Text(labels[idx], style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PulseCoral,
                            selectedLabelColor = TextPrimary,
                            containerColor = ObsidianCard,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = sel,
                            borderColor = ObsidianOutline,
                            selectedBorderColor = PulseCoral
                        )
                    )
                }
            }
        }

        if (activeGroup != null) {
            item {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { activeGroup = null }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Text("$activeGroup (${filteredTracks.size})", style = MaterialTheme.typography.titleMedium, color = PulseCoral)
                }
            }
        }

        if (activePlaylist != null) {
            item {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { activePlaylist = null }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Text("${activePlaylist!!.name} (${filteredTracks.size})", style = MaterialTheme.typography.titleMedium, color = PulseCoral)
                }
            }
        }

        // Playlists tab
        if (subTab == 3 && activePlaylist == null) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, PulseCoral.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showCreatePlaylistDialog = true }
                        .testTag("music_create_playlist_card")
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(PulseCoral.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = PulseCoral)
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(strings.createPlaylist, style = MaterialTheme.typography.titleMedium, color = PulseCoral)
                    }
                }
            }
            if (musicPlaylists.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, ObsidianOutline),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = PulseCoral, modifier = Modifier.size(34.dp))
                            Text(strings.playlists, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Create a music playlist or add songs from any track's ⋮ menu.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            } else {
                items(musicPlaylists, key = { "mpl_${it.id}" }) { pl ->
                    val count = playlistRefs.count { ref -> ref.playlistId == pl.id && tracks.any { t -> t.id == ref.mediaId } }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, ObsidianOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { activePlaylist = pl }
                    ) {
                        Row(modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(ElectricCyan.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = ElectricCyan)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1)
                                Text("$count track(s)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete playlist", tint = TextMuted)
                            }
                        }
                    }
                }
            }
        } else if ((subTab == 1 || subTab == 2) && activeGroup == null) {
            val groups = if (subTab == 1) artistGroups else albumGroups
            if (groups.isEmpty()) {
                item { EmptyAudioCard(strings, hasMediaPermission, onRequestAutoScan, onRescanMedia, onBrowseAudioFiles, subTab) }
            } else {
                items(groups.entries.toList(), key = { "mg_${it.key}" }) { (name, list) ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, ObsidianOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { activeGroup = name }
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(PulseCoral.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(if (subTab == 1) Icons.Rounded.Person else Icons.Rounded.Album, contentDescription = null, tint = PulseCoral)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1)
                                Text("${list.size} track(s)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }
            }
        } else if (filteredTracks.isEmpty()) {
            item { EmptyAudioCard(strings, hasMediaPermission, onRequestAutoScan, onRescanMedia, onBrowseAudioFiles, subTab) }
        } else {
            items(filteredTracks, key = { it.id }) { track ->
                val isCurrent = playbackState.currentItem?.id == track.id
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onPlayTrack(track, filteredTracks) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isCurrent) ObsidianElevated else ObsidianCard,
                    border = BorderStroke(1.dp, if (isCurrent) ElectricCyan.copy(alpha = 0.45f) else ObsidianOutline.copy(alpha = 0.7f))
                ) {
                    Row(modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (track.isConverted) LuminousMint.copy(alpha = 0.16f) else PulseCoral.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCurrent) {
                                AnimatedEqualizerBars(isPlaying = playbackState.isPlaying, modifier = Modifier.size(22.dp))
                            } else {
                                Icon(
                                    imageVector = if (track.isConverted) Icons.Rounded.AudioFile else Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = if (track.isConverted) LuminousMint else PulseCoral
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, color = if (isCurrent) ElectricCyan else TextPrimary, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${track.artist.ifBlank { track.folderName }} • ${Formatters.formatDuration(track.durationMs)}", color = TextSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                        }
                        IconButton(onClick = { onMoreTrack(track) }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More options", tint = TextSecondary)
                        }
                    }
                }
            }
        }
    }

    if (showCreatePlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            containerColor = ObsidianCard,
            title = { Text(strings.createPlaylist, color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newPlaylistName.isNotBlank()) {
                            onCreatePlaylist(newPlaylistName.trim(), false)
                            newPlaylistName = ""
                            showCreatePlaylistDialog = false
                        }
                    }
                ) { Text("Create", color = PulseCoral, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun EmptyAudioCard(
    strings: PlayXoStrings,
    hasMediaPermission: Boolean,
    onRequestAutoScan: () -> Unit,
    onRescanMedia: () -> Unit,
    onBrowseAudioFiles: () -> Unit,
    subTab: Int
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
            Icon(
                imageVector = when (subTab) {
                    4 -> Icons.Rounded.AudioFile
                    5 -> Icons.Rounded.Favorite
                    else -> Icons.Rounded.MusicNote
                },
                contentDescription = null,
                tint = PulseCoral,
                modifier = Modifier.size(38.dp)
            )
            Text(strings.emptyAudioTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(strings.emptyAudioSubtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = PulseCoral,
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onBrowseAudioFiles)
                ) {
                    Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                        Text(strings.browseFiles, color = TextPrimary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
