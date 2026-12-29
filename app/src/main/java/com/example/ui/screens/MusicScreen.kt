package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Schedule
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
import com.example.data.MusicSortOption
import com.example.data.MusicVibe
import com.example.data.PlaylistEntity
import com.example.data.PlaylistItemCrossRef
import com.example.data.RepeatModeOption
import com.example.player.PlaybackUiState
import com.example.ui.components.AlbumArtBox
import com.example.ui.components.AnimatedEqualizerBars
import com.example.ui.components.PlayXoRotatingVinyl
import com.example.ui.components.playXoTextFieldColors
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

@Composable
fun MusicScreen(
    strings: PlayXoStrings,
    tracks: List<MediaItemEntity>,
    playlists: List<PlaylistEntity>,
    playlistRefs: List<PlaylistItemCrossRef>,
    playbackState: PlaybackUiState,
    musicSortOption: MusicSortOption,
    hideShortAudio: Boolean,
    hasMediaPermission: Boolean,
    onRequestAutoScan: () -> Unit,
    onRescanMedia: () -> Unit,
    onBrowseAudioFiles: () -> Unit,
    onSortChange: (MusicSortOption) -> Unit,
    onToggleHideShort: () -> Unit,
    onCleanDuplicates: () -> Unit,
    onPlayTrack: (MediaItemEntity, List<MediaItemEntity>, Boolean) -> Unit,
    onOpenSonicPlayer: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onMoreTrack: (MediaItemEntity) -> Unit,
    onCreatePlaylist: (String, Boolean) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    bottomContentPadding: Dp
) {
    // Tabs: 0=Tracks | 1=Folders | 2=Artists | 3=Albums | 4=Playlists
    var subTab by remember { mutableIntStateOf(0) }
    var activeGroup by remember { mutableStateOf<String?>(null) }
    var activePlaylist by remember { mutableStateOf<PlaylistEntity?>(null) }
    var activeMixId by remember { mutableStateOf<String?>(null) } // "most_played", "recent", "fav", "converted", "deep"
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    // Proper back navigation inside drill-downs before switching tabs
    if (activeGroup != null || activePlaylist != null || activeMixId != null || showSearchBar) {
        BackHandler {
            when {
                activeGroup != null -> activeGroup = null
                activePlaylist != null -> activePlaylist = null
                activeMixId != null -> activeMixId = null
                showSearchBar -> {
                    showSearchBar = false
                    searchQuery = ""
                }
            }
        }
    }

    val baseTracks = remember(tracks, hideShortAudio) {
        if (hideShortAudio) tracks.filter { it.durationMs == 0L || it.durationMs >= 15_000L } else tracks
    }

    val searchedTracks = remember(baseTracks, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) baseTracks
        else baseTracks.filter {
            it.title.contains(q, true) ||
                it.artist.contains(q, true) ||
                it.album.contains(q, true) ||
                it.folderName.contains(q, true)
        }
    }

    val sortedTracks = remember(searchedTracks, musicSortOption) {
        when (musicSortOption) {
            MusicSortOption.RECENT -> searchedTracks.sortedByDescending { it.dateAdded }
            MusicSortOption.MOST_PLAYED -> searchedTracks.sortedWith(
                compareByDescending<MediaItemEntity> { it.playCount }.thenByDescending { it.lastPlayedAt }
            )
            MusicSortOption.NAME -> searchedTracks.sortedBy { it.title.lowercase() }
            MusicSortOption.DURATION -> searchedTracks.sortedByDescending { it.durationMs }
            MusicSortOption.SIZE -> searchedTracks.sortedByDescending { it.sizeBytes }
        }
    }

    val folderGroups = remember(sortedTracks) { sortedTracks.groupBy { it.folderName.ifBlank { "Music" } } }
    val artistGroups = remember(sortedTracks) { sortedTracks.groupBy { it.artist.ifBlank { "Local Audio" } } }
    val albumGroups = remember(sortedTracks) { sortedTracks.groupBy { it.album.ifBlank { "Singles" } } }

    val musicPlaylists = remember(playlists, playlistRefs, tracks) {
        playlists.filter { pl ->
            !pl.isVideo || playlistRefs.any { ref -> ref.playlistId == pl.id && tracks.any { it.id == ref.mediaId } }
        }
    }

    val mostPlayedMix = remember(baseTracks) { baseTracks.filter { it.playCount > 0 }.sortedByDescending { it.playCount }.take(25) }
    val favMix = remember(baseTracks) { baseTracks.filter { it.isFavorite } }
    val convertedMix = remember(baseTracks) { baseTracks.filter { it.isConverted } }
    val deepFocusMix = remember(baseTracks) { baseTracks.filter { it.durationMs >= 4 * 60_000L }.sortedByDescending { it.durationMs } }
    val recentMix = remember(baseTracks) { baseTracks.sortedByDescending { it.dateAdded }.take(20) }

    val activeMixTitle = when (activeMixId) {
        "most_played" -> strings.mostPlayed
        "fav" -> strings.favorites
        "converted" -> strings.converted
        "deep" -> strings.longTracks
        "recent" -> strings.recentlyAdded
        else -> null
    }

    val filteredTracks = remember(sortedTracks, subTab, activeGroup, activePlaylist, activeMixId, playlistRefs, baseTracks) {
        when {
            activeMixId == "most_played" -> mostPlayedMix
            activeMixId == "fav" -> favMix
            activeMixId == "converted" -> convertedMix
            activeMixId == "deep" -> deepFocusMix
            activeMixId == "recent" -> recentMix
            activeGroup != null && subTab == 1 -> folderGroups[activeGroup].orEmpty()
            activeGroup != null && subTab == 2 -> artistGroups[activeGroup].orEmpty()
            activeGroup != null && subTab == 3 -> albumGroups[activeGroup].orEmpty()
            activePlaylist != null && subTab == 4 -> {
                val ids = playlistRefs.filter { it.playlistId == activePlaylist!!.id }.map { it.mediaId }.toSet()
                sortedTracks.filter { it.id in ids }
            }
            else -> sortedTracks
        }
    }

    val hiddenShortCount = tracks.size - baseTracks.size
    val liveCurrentTrack = remember(playbackState.currentItem, tracks) {
        playbackState.currentItem?.let { cur -> tracks.firstOrNull { it.id == cur.id } ?: cur }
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
                Column {
                    Text("${strings.music} (${baseTracks.size})", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    if (hiddenShortCount > 0) {
                        Text("$hiddenShortCount short clip(s) hidden", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    }
                }
                Row {
                    IconButton(onClick = { showSearchBar = !showSearchBar; if (!showSearchBar) searchQuery = "" }, modifier = Modifier.testTag("music_search_button")) {
                        Icon(if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search, contentDescription = strings.searchHint, tint = if (showSearchBar) ElectricCyan else TextPrimary)
                    }
                    IconButton(onClick = onCleanDuplicates) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = strings.cleanDuplicates, tint = TextSecondary)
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

        // Inline Music Search Bar
        item {
            AnimatedVisibility(visible = showSearchBar) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchMusicHint) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ElectricCyan) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = TextMuted)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = playXoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("music_inline_search")
                )
            }
        }

        // Now Playing Vinyl Deck (tap artwork/header to launch Full-Screen Sonic Player!)
        item {
            val active = liveCurrentTrack
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .clickable {
                        if (active != null && active.isAudioLike) onOpenSonicPlayer()
                        else if (active != null) onPlayTrack(active, baseTracks, true)
                    },
                shape = RoundedCornerShape(26.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, if (active != null) ElectricCyan.copy(alpha = 0.28f) else ObsidianOutline)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.radialGradient(listOf(ElectricCyan.copy(alpha = 0.09f), PulseCoral.copy(alpha = 0.06f), ObsidianCard)))
                        .padding(16.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            PlayXoRotatingVinyl(isPlaying = playbackState.isPlaying, currentItem = active, modifier = Modifier.size(80.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = if (playbackState.musicVibe != MusicVibe.STUDIO) playbackState.musicVibe.label(strings.isBn) else strings.sonicPlayer,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 9.sp,
                                        color = if (playbackState.musicVibe != MusicVibe.STUDIO) PulseCoral else ElectricCyan
                                    )
                                    Icon(Icons.Rounded.OpenInFull, contentDescription = "Expand player", tint = TextMuted, modifier = Modifier.size(12.dp))
                                }
                                Text(active?.title ?: "PlayX Sonic Deck", style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(active?.artist?.ifBlank { active.folderName } ?: "Tap a song for visualizer, lyrics & vibes", style = MaterialTheme.typography.bodySmall, color = ElectricCyan, maxLines = 1)
                                AnimatedEqualizerBars(isPlaying = playbackState.isPlaying, barCount = 12, modifier = Modifier.fillMaxWidth(0.75f).height(16.dp))
                            }
                            if (active != null) {
                                IconButton(onClick = { onToggleFavorite(active) }) {
                                    Icon(
                                        imageVector = if (active.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = strings.favorites,
                                        tint = if (active.isFavorite) PulseCoral else TextSecondary
                                    )
                                }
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
                                        else sortedTracks.firstOrNull()?.let { onPlayTrack(it, sortedTracks, true) }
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

        // Smart Auto-Playlists Strip (unique music intelligence!)
        if (baseTracks.isNotEmpty() && activeMixId == null && activeGroup == null && activePlaylist == null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.smartMixes,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            SmartMixCard(strings.mostPlayed, mostPlayedMix.size, Icons.Rounded.LocalFireDepartment, PulseCoral) { activeMixId = "most_played" }
                        }
                        item {
                            SmartMixCard(strings.favorites, favMix.size, Icons.Rounded.Favorite, SolarAmber) { activeMixId = "fav" }
                        }
                        item {
                            SmartMixCard(strings.recentlyAdded, recentMix.size, Icons.Rounded.Schedule, ElectricCyan) { activeMixId = "recent" }
                        }
                        item {
                            SmartMixCard(strings.converted, convertedMix.size, Icons.Rounded.AudioFile, LuminousMint) { activeMixId = "converted" }
                        }
                        if (deepFocusMix.isNotEmpty()) {
                            item {
                                SmartMixCard(strings.longTracks, deepFocusMix.size, Icons.Rounded.AutoAwesome, ElectricCyan) { activeMixId = "deep" }
                            }
                        }
                    }
                }
            }
        }

        // Sub-tabs: Tracks | Folders | Artists | Albums | Playlists
        item {
            val labels = listOf(
                strings.tracks,
                strings.folders,
                strings.artists,
                strings.albums,
                strings.playlists
            )
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(labels.size) { idx ->
                    val sel = subTab == idx && activeMixId == null
                    FilterChip(
                        selected = sel,
                        onClick = {
                            subTab = idx
                            activeGroup = null
                            activePlaylist = null
                            activeMixId = null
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

        // Sort + Short Clip Filter strip
        if ((subTab == 0 || activeGroup != null || activeMixId != null) && tracks.isNotEmpty()) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val sorts = listOf(
                        MusicSortOption.RECENT to strings.sortRecent,
                        MusicSortOption.MOST_PLAYED to strings.sortMostPlayed,
                        MusicSortOption.NAME to strings.sortName,
                        MusicSortOption.DURATION to strings.sortDuration,
                        MusicSortOption.SIZE to strings.sortSize
                    )
                    items(sorts) { (opt, label) ->
                        val sel = musicSortOption == opt
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(if (sel) ElectricCyan.copy(alpha = 0.16f) else ObsidianCard)
                                .clickable { onSortChange(opt) }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, color = if (sel) ElectricCyan else TextMuted, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    item {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(if (hideShortAudio) LuminousMint.copy(alpha = 0.18f) else ObsidianCard)
                                .clickable(onClick = onToggleHideShort)
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(strings.hideShortClips, color = if (hideShortAudio) LuminousMint else TextMuted, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Back headers for drill-downs
        if (activeMixTitle != null) {
            item {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { activeMixId = null }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Text("$activeMixTitle (${filteredTracks.size})", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                }
            }
        } else if (activeGroup != null) {
            item {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { activeGroup = null }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Text("$activeGroup (${filteredTracks.size})", style = MaterialTheme.typography.titleMedium, color = PulseCoral)
                }
            }
        } else if (activePlaylist != null) {
            item {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { activePlaylist = null }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Text("${activePlaylist!!.name} (${filteredTracks.size})", style = MaterialTheme.typography.titleMedium, color = PulseCoral)
                }
            }
        }

        // Content Body
        when {
            subTab == 4 && activePlaylist == null && activeMixId == null -> {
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
            }
            (subTab == 1 || subTab == 2 || subTab == 3) && activeGroup == null && activeMixId == null -> {
                val groups = when (subTab) {
                    1 -> folderGroups
                    2 -> artistGroups
                    else -> albumGroups
                }
                val icon = when (subTab) {
                    1 -> Icons.Rounded.Folder
                    2 -> Icons.Rounded.Person
                    else -> Icons.Rounded.Album
                }
                if (groups.isEmpty()) {
                    item { EmptyAudioCard(strings, hasMediaPermission, onRequestAutoScan, onRescanMedia, onBrowseAudioFiles) }
                } else {
                    items(groups.entries.toList(), key = { "mg_${subTab}_${it.key}" }) { (name, list) ->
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
                                if (subTab == 3 && list.isNotEmpty()) {
                                    AlbumArtBox(
                                        item = list.first(),
                                        isPlaying = false,
                                        modifier = Modifier.size(46.dp),
                                        cornerRadius = 12.dp
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(PulseCoral.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(icon, contentDescription = null, tint = PulseCoral)
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${list.size} track(s)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
            filteredTracks.isEmpty() -> {
                item {
                    if (searchQuery.isNotBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, ObsidianOutline)
                        ) {
                            Box(modifier = Modifier.padding(28.dp), contentAlignment = Alignment.Center) {
                                Text(strings.noTracksMatch, color = TextSecondary, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    } else {
                        EmptyAudioCard(strings, hasMediaPermission, onRequestAutoScan, onRescanMedia, onBrowseAudioFiles)
                    }
                }
            }
            else -> {
                items(filteredTracks, key = { it.id }) { track ->
                    val isCurrent = playbackState.currentItem?.id == track.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onPlayTrack(track, filteredTracks, true) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isCurrent) ObsidianElevated else ObsidianCard,
                        border = BorderStroke(1.dp, if (isCurrent) ElectricCyan.copy(alpha = 0.45f) else ObsidianOutline.copy(alpha = 0.7f))
                    ) {
                        Row(modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            AlbumArtBox(
                                item = track,
                                isPlaying = isCurrent && playbackState.isPlaying,
                                modifier = Modifier.size(48.dp),
                                cornerRadius = 12.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, color = if (isCurrent) ElectricCyan else TextPrimary, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = buildString {
                                        append(track.artist.ifBlank { track.folderName })
                                        append(" • ${Formatters.formatDuration(track.durationMs)}")
                                        if (track.playCount > 0) append(" • ${track.playCount}×")
                                    },
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onToggleFavorite(track) }) {
                                Icon(
                                    imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = strings.favorites,
                                    tint = if (track.isFavorite) PulseCoral else TextMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = { onMoreTrack(track) }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "More options", tint = TextSecondary)
                            }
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
                    colors = playXoTextFieldColors(),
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
private fun SmartMixCard(
    title: String,
    count: Int,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier
            .width(136.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.14f), ObsidianCard)))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("$count tracks", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun EmptyAudioCard(
    strings: PlayXoStrings,
    hasMediaPermission: Boolean,
    onRequestAutoScan: () -> Unit,
    onRescanMedia: () -> Unit,
    onBrowseAudioFiles: () -> Unit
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
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = PulseCoral, modifier = Modifier.size(38.dp))
            Text(strings.emptyAudioTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(strings.emptyAudioSubtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ElectricCyan,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .clickable { if (hasMediaPermission) onRescanMedia() else onRequestAutoScan() }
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
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onBrowseAudioFiles)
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
