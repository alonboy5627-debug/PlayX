package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Formatters
import com.example.data.LrcLyricsParser
import com.example.data.MediaItemEntity
import com.example.data.MusicVibe
import com.example.data.RepeatModeOption
import com.example.player.PlaybackUiState
import com.example.ui.components.AlbumArtBox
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SonicMusicPlayerScreen(
    strings: PlayXoStrings,
    state: PlaybackUiState,
    currentTrackLive: MediaItemEntity?,
    onClose: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onToggleLoopAB: () -> Unit,
    onSelectVibe: (MusicVibe) -> Unit,
    onCrossfadeChange: (Int) -> Unit,
    onSleepTimer: (Int) -> Unit,
    onPickLyricsFile: () -> Unit,
    onSaveLyricsText: (String) -> Unit,
    onLyricsOffsetDelta: (Long) -> Unit,
    onLyricsOffsetReset: () -> Unit,
    onJumpQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onClearUpNext: () -> Unit,
    onShare: (MediaItemEntity) -> Unit,
    onCutAudio: (MediaItemEntity, Long, Long) -> Unit
) {
    BackHandler(onBack = onClose)

    val item = currentTrackLive ?: state.currentItem ?: return
    val haptic = LocalHapticFeedback.current

    // 0 = Cover & Visualizer, 1 = Synced Lyrics, 2 = Up Next Queue
    var deckMode by remember { mutableIntStateOf(0) }
    var showVibeSheet by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showLyricsEditor by remember { mutableStateOf(false) }
    var showCutDialog by remember { mutableStateOf(false) }
    var lyricsDraft by remember(item.id, state.rawLyricsText) { mutableStateOf(state.rawLyricsText) }

    val auraColors = when (state.musicVibe) {
        MusicVibe.SLOWED_REVERB -> listOf(PulseCoral.copy(alpha = 0.24f), ElectricCyan.copy(alpha = 0.14f), ObsidianBg)
        MusicVibe.NIGHTCORE -> listOf(SolarAmber.copy(alpha = 0.22f), PulseCoral.copy(alpha = 0.16f), ObsidianBg)
        MusicVibe.SURROUND_3D -> listOf(ElectricCyan.copy(alpha = 0.26f), LuminousMint.copy(alpha = 0.16f), ObsidianBg)
        MusicVibe.LOFI_CHILL -> listOf(LuminousMint.copy(alpha = 0.18f), PulseCoral.copy(alpha = 0.12f), ObsidianBg)
        MusicVibe.CLEAR_VOICE -> listOf(ElectricCyan.copy(alpha = 0.18f), ObsidianCard, ObsidianBg)
        MusicVibe.STUDIO -> listOf(ElectricCyan.copy(alpha = 0.18f), PulseCoral.copy(alpha = 0.12f), ObsidianBg)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(auraColors))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onClose, modifier = Modifier.testTag("sonic_close_button")) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Close", tint = TextPrimary, modifier = Modifier.size(30.dp))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = strings.sonicPlayer.uppercase(),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        letterSpacing = 1.6.sp,
                        color = ElectricCyan
                    )
                    Text(
                        text = state.musicVibe.label(strings.isBn),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
                IconButton(onClick = { onShare(item) }) {
                    Icon(Icons.Rounded.Share, contentDescription = strings.share, tint = TextPrimary)
                }
            }

            // 3-Mode Switcher (Cover / Lyrics / Up Next)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ObsidianCard.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, ObsidianOutline)
                ) {
                    Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(
                            0 to strings.cover,
                            1 to strings.lyrics,
                            2 to "${strings.upNext} (${state.queue.size})"
                        ).forEach { (idx, label) ->
                            val active = deckMode == idx
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .background(if (active) ElectricCyan else Color.Transparent)
                                    .clickable { deckMode = idx }
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (active) ObsidianBg else TextSecondary,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Main Stage Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = deckMode,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                    label = "sonic_deck_mode"
                ) { mode ->
                    when (mode) {
                        0 -> CoverVisualizerStage(
                            item = item,
                            isPlaying = state.isPlaying,
                            vibe = state.musicVibe,
                            swipeHint = strings.swipeHint,
                            onSwipeNext = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNext()
                            },
                            onSwipePrev = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPrev()
                            }
                        )
                        1 -> SyncedLyricsStage(
                            strings = strings,
                            state = state,
                            onSeekTo = onSeekTo,
                            onPickLyricsFile = onPickLyricsFile,
                            onOpenEditor = {
                                lyricsDraft = state.rawLyricsText
                                showLyricsEditor = true
                            },
                            onOffsetDelta = onLyricsOffsetDelta,
                            onOffsetReset = onLyricsOffsetReset
                        )
                        else -> UpNextQueueStage(
                            strings = strings,
                            queue = state.queue,
                            currentId = item.id,
                            isPlaying = state.isPlaying,
                            onJump = onJumpQueueIndex,
                            onMove = onMoveQueueItem,
                            onRemove = onRemoveQueueItem,
                            onClear = onClearUpNext
                        )
                    }
                }
            }

            // Track Info + Heart + Quick Vibe Pill
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = listOfNotNull(
                                item.artist.takeIf { it.isNotBlank() },
                                item.album.takeIf { it.isNotBlank() && it != "Singles" }
                            ).joinToString(" • ").ifBlank { item.folderName },
                            style = MaterialTheme.typography.bodyMedium,
                            color = ElectricCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleFavorite(item)
                    }) {
                        Icon(
                            imageVector = if (item.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = strings.favorites,
                            tint = if (item.isFavorite) PulseCoral else TextSecondary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Seek Slider + Monospace Times + A-B loop badge
                val maxDur = state.durationMs.coerceAtLeast(1L)
                Slider(
                    value = state.currentPositionMs.coerceIn(0L, maxDur).toFloat(),
                    onValueChange = { onSeekTo(it.toLong()) },
                    valueRange = 0f..maxDur.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = ElectricCyan,
                        activeTrackColor = ElectricCyan,
                        inactiveTrackColor = ObsidianOutline
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(Formatters.formatDuration(state.currentPositionMs), fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = TextSecondary)
                    if (state.loopPointAMs != null) {
                        val bLabel = state.loopPointBMs?.let { Formatters.formatDuration(it) } ?: "..."
                        Text(
                            text = "A-B: ${Formatters.formatDuration(state.loopPointAMs)} → $bLabel",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = SolarAmber
                        )
                    } else if (state.sleepTimerRemainingSec > 0) {
                        val m = state.sleepTimerRemainingSec / 60
                        val s = state.sleepTimerRemainingSec % 60
                        Text(
                            text = "Fade in ${m}:${s.toString().padStart(2, '0')}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = LuminousMint
                        )
                    }
                    Text(Formatters.formatDuration(state.durationMs), fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = TextSecondary)
                }

                // Transport Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onToggleShuffle) {
                        Icon(
                            Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (state.shuffleEnabled) ElectricCyan else TextMuted,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    IconButton(onClick = onPrev) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = TextPrimary, modifier = Modifier.size(34.dp))
                    }
                    Surface(
                        shape = CircleShape,
                        color = ElectricCyan,
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onTogglePlay)
                            .testTag("sonic_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Play or pause",
                                tint = ObsidianBg,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    IconButton(onClick = onNext) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = TextPrimary, modifier = Modifier.size(34.dp))
                    }
                    IconButton(onClick = onCycleRepeat) {
                        Icon(
                            imageVector = if (state.repeatMode == RepeatModeOption.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = "Repeat",
                            tint = if (state.repeatMode != RepeatModeOption.OFF) PulseCoral else TextMuted,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Bottom Utility Strip (Vibe / Lyrics / Timer / A-B Loop / Cut Clip)
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        SonicActionChip(
                            icon = Icons.Rounded.AutoAwesome,
                            label = if (state.musicVibe == MusicVibe.STUDIO) strings.vibeModes else state.musicVibe.label(strings.isBn),
                            active = state.musicVibe != MusicVibe.STUDIO,
                            activeColor = PulseCoral,
                            onClick = { showVibeSheet = true }
                        )
                    }
                    item {
                        SonicActionChip(
                            icon = Icons.Rounded.Lyrics,
                            label = strings.lyrics,
                            active = deckMode == 1,
                            activeColor = ElectricCyan,
                            onClick = { deckMode = if (deckMode == 1) 0 else 1 }
                        )
                    }
                    item {
                        SonicActionChip(
                            icon = Icons.Rounded.Bedtime,
                            label = if (state.sleepTimerRemainingSec > 0) "${(state.sleepTimerRemainingSec + 59) / 60}m" else strings.timer,
                            active = state.sleepTimerRemainingSec > 0,
                            activeColor = LuminousMint,
                            onClick = { showSleepDialog = true }
                        )
                    }
                    item {
                        SonicActionChip(
                            icon = Icons.Rounded.Loop,
                            label = when {
                                state.loopPointAMs == null -> strings.abLoop
                                state.loopPointBMs == null -> "Set B"
                                else -> "Clear A-B"
                            },
                            active = state.loopPointAMs != null,
                            activeColor = SolarAmber,
                            onClick = onToggleLoopAB
                        )
                    }
                    item {
                        SonicActionChip(
                            icon = Icons.Rounded.ContentCut,
                            label = strings.cutAudio,
                            active = false,
                            activeColor = LuminousMint,
                            onClick = { showCutDialog = true }
                        )
                    }
                }
            }
        }
    }

    // PlayX Vibe Engine + Crossfade Dialog
    if (showVibeSheet) {
        AlertDialog(
            onDismissRequest = { showVibeSheet = false },
            containerColor = ObsidianCard,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = PulseCoral)
                    Text(strings.vibeModes, color = TextPrimary)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        if (strings.isBn) "রিয়েল-টাইম স্পিড, পিচ, রিভার্ব ও ৩ডি সাউন্ড মোড বেছে নিন।" else "One-tap acoustic moods powered by real pitch, speed, reverb & 3D spatializer.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MusicVibe.entries.chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { vibe ->
                                    val sel = state.musicVibe == vibe
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (sel) PulseCoral.copy(alpha = 0.2f) else ObsidianElevated,
                                        border = BorderStroke(1.dp, if (sel) PulseCoral else ObsidianOutline),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onSelectVibe(vibe) }
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                                            Text(
                                                vibe.label(strings.isBn),
                                                color = if (sel) PulseCoral else TextPrimary,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                            Text(
                                                "${Formatters.formatSpeed(vibe.speed)} • pitch ${vibe.pitch}x",
                                                color = TextMuted,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 9.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        "${strings.crossfade}: ${if (state.crossfadeSeconds == 0) "Off" else "${state.crossfadeSeconds}s"}",
                        style = MaterialTheme.typography.titleSmall,
                        color = ElectricCyan
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 2, 4, 6).forEach { sec ->
                            val sel = state.crossfadeSeconds == sec
                            FilterChip(
                                selected = sel,
                                onClick = { onCrossfadeChange(sec) },
                                label = { Text(if (sec == 0) "Off" else "${sec}s") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan,
                                    selectedLabelColor = ObsidianBg,
                                    containerColor = ObsidianElevated,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showVibeSheet = false }) { Text("Done", color = ElectricCyan, fontWeight = FontWeight.Bold) }
            }
        )
    }

    // Gentle Fade-Out Sleep Timer
    if (showSleepDialog) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            containerColor = ObsidianCard,
            title = { Text(strings.sleepTimer, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (strings.isBn) "শেষ ১০ সেকেন্ডে ভলিউম ধীরে ধীরে কমে পজ হবে।" else "Gently fades volume down over the final 10 seconds before pausing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    listOf(0 to "Off", 10 to "10 min", 20 to "20 min", 30 to "30 min", 45 to "45 min", 60 to "60 min").forEach { (mins, label) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSleepTimer(mins); showSleepDialog = false }
                        ) {
                            Text(label, color = if (mins == 0) PulseCoral else TextPrimary, modifier = Modifier.padding(14.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSleepDialog = false }) { Text("Close", color = TextSecondary) } }
        )
    }

    // Paste / Edit Lyrics Dialog
    if (showLyricsEditor) {
        AlertDialog(
            onDismissRequest = { showLyricsEditor = false },
            containerColor = ObsidianCard,
            title = { Text(strings.editLyrics, color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = lyricsDraft,
                    onValueChange = { lyricsDraft = it },
                    placeholder = { Text("[00:12.00] First line...\n[00:16.50] Second line...") },
                    minLines = 6,
                    maxLines = 12,
                    colors = playXoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveLyricsText(lyricsDraft)
                        showLyricsEditor = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg)
                ) { Text("Save", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showLyricsEditor = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    // Lossless Audio / Ringtone Cutter Dialog
    if (showCutDialog) {
        val totalMs = (state.durationMs.takeIf { it > 2000L } ?: item.durationMs.takeIf { it > 2000L } ?: 30_000L)
        var range by remember(item.id, totalMs) {
            mutableStateOf(0f..minOf(totalMs.toFloat(), 30_000f))
        }
        AlertDialog(
            onDismissRequest = { showCutDialog = false },
            containerColor = ObsidianCard,
            title = { Text(strings.cutAudio, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        item.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = ElectricCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (strings.isBn) "M4A/AAC/FLAC গান থেকে পছন্দের অংশ কাটুন (লসলেস)।" else "Select start & end points to save a lossless clip into Music Clips.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    RangeSlider(
                        value = range,
                        onValueChange = { range = it },
                        valueRange = 0f..totalMs.toFloat(),
                        colors = SliderDefaults.colors(thumbColor = LuminousMint, activeTrackColor = LuminousMint)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(Formatters.formatDuration(range.start.toLong()), fontFamily = JetBrainsMonoFontFamily, color = TextPrimary, fontSize = 12.sp)
                        Text("${Formatters.formatDuration((range.endInclusive - range.start).toLong())} clip", fontFamily = JetBrainsMonoFontFamily, color = LuminousMint, fontSize = 11.sp)
                        Text(Formatters.formatDuration(range.endInclusive.toLong()), fontFamily = JetBrainsMonoFontFamily, color = TextPrimary, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCutAudio(item, range.start.toLong(), range.endInclusive.toLong())
                        showCutDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LuminousMint, contentColor = ObsidianBg)
                ) { Text("Save Clip", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showCutDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun CoverVisualizerStage(
    item: MediaItemEntity,
    isPlaying: Boolean,
    vibe: MusicVibe,
    swipeHint: String,
    onSwipeNext: () -> Unit,
    onSwipePrev: () -> Unit
) {
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    val animatedOffset by animateFloatAsState(
        targetValue = dragOffsetX,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "artwork_drag"
    )

    val waveTransition = rememberInfiniteTransition(label = "sonic_wave")
    val phase by waveTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "sonic_phase"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(item.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        when {
                            dragOffsetX < -120f -> onSwipeNext()
                            dragOffsetX > 120f -> onSwipePrev()
                        }
                        dragOffsetX = 0f
                    },
                    onDragCancel = { dragOffsetX = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragOffsetX = (dragOffsetX + dragAmount).coerceIn(-240f, 240f)
                    }
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Box(
            modifier = Modifier
                .size(276.dp)
                .graphicsLayer {
                    translationX = animatedOffset
                    rotationZ = animatedOffset * 0.025f
                },
            contentAlignment = Alignment.Center
        ) {
            // Reactive Radial Spectrum Visualizer Halo
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val baseRadius = size.minDimension * 0.40f
                val bars = 48
                for (i in 0 until bars) {
                    val angle = (i.toFloat() / bars) * (2.0 * PI).toFloat()
                    val energy = if (isPlaying) {
                        val w1 = sin(phase * 1.5f + i * 0.45f)
                        val w2 = cos(phase - i * 0.25f)
                        0.28f + 0.72f * ((w1 * 0.6f + w2 * 0.4f + 1f) / 2f)
                    } else 0.14f
                    val len = size.minDimension * 0.09f * energy * (if (vibe == MusicVibe.NIGHTCORE) 1.2f else 1f)
                    val sx = cx + cos(angle) * baseRadius
                    val sy = cy + sin(angle) * baseRadius
                    val ex = cx + cos(angle) * (baseRadius + len)
                    val ey = cy + sin(angle) * (baseRadius + len)
                    val barColor = if (i % 2 == 0) ElectricCyan else PulseCoral
                    drawLine(
                        color = barColor.copy(alpha = if (isPlaying) 0.78f else 0.28f),
                        start = Offset(sx, sy),
                        end = Offset(ex, ey),
                        strokeWidth = 6f,
                        cap = StrokeCap.Round
                    )
                }
            }
            PlayXoRotatingVinyl(
                isPlaying = isPlaying,
                currentItem = item,
                modifier = Modifier.size(204.dp)
            )
        }

        // Play count + Format badge + swipe tip
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(50), color = ObsidianCard, border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f))) {
                Text(
                    item.resolutionTag,
                    color = ElectricCyan,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            if (item.playCount > 0) {
                Surface(shape = RoundedCornerShape(50), color = ObsidianCard, border = BorderStroke(1.dp, PulseCoral.copy(alpha = 0.35f))) {
                    Text(
                        "${item.playCount} plays",
                        color = PulseCoral,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
        Text(swipeHint, style = MaterialTheme.typography.bodySmall, color = TextMuted)
    }
}

@Composable
private fun SyncedLyricsStage(
    strings: PlayXoStrings,
    state: PlaybackUiState,
    onSeekTo: (Long) -> Unit,
    onPickLyricsFile: () -> Unit,
    onOpenEditor: () -> Unit,
    onOffsetDelta: (Long) -> Unit,
    onOffsetReset: () -> Unit
) {
    val lines = state.lrcLines
    val isSynced = remember(lines) { LrcLyricsParser.isSynced(lines) }
    val listState = rememberLazyListState()

    LaunchedEffect(state.activeLyricIndex) {
        if (state.activeLyricIndex >= 0 && state.activeLyricIndex < lines.size) {
            listState.animateScrollToItem((state.activeLyricIndex - 2).coerceAtLeast(0))
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Lyrics Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(50)).clickable(onClick = onPickLyricsFile)
                ) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                        Text(".LRC", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(50)).clickable(onClick = onOpenEditor)
                ) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = PulseCoral, modifier = Modifier.size(16.dp))
                        Text("Edit", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    }
                }
            }
            if (isSynced) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onOffsetDelta(-500L) }) { Text("-0.5s", fontSize = 11.sp, color = TextSecondary) }
                    Text(
                        "${if (state.lyricsOffsetMs >= 0) "+" else ""}${state.lyricsOffsetMs / 1000f}s",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = ElectricCyan,
                        modifier = Modifier.minimumInteractiveComponentSize().clickable(onClick = onOffsetReset).padding(horizontal = 4.dp)
                    )
                    TextButton(onClick = { onOffsetDelta(500L) }) { Text("+0.5s", fontSize = 11.sp, color = TextSecondary) }
                }
            }
        }

        if (lines.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianCard.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, ObsidianOutline),
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Lyrics, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(40.dp))
                    Text(strings.noLyricsTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(strings.noLyricsDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary, textAlign = TextAlign.Center)
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                itemsIndexed(lines, key = { idx, line -> "${idx}_${line.timeMs}" }) { idx, line ->
                    val active = idx == state.activeLyricIndex
                    Text(
                        text = line.text,
                        style = if (active) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        color = if (active) ElectricCyan else TextSecondary.copy(alpha = if (isSynced) 0.65f else 0.92f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = line.timeMs >= 0L) {
                                onSeekTo((line.timeMs + state.lyricsOffsetMs).coerceAtLeast(0L))
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun UpNextQueueStage(
    strings: PlayXoStrings,
    queue: List<MediaItemEntity>,
    currentId: Long,
    isPlaying: Boolean,
    onJump: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit,
    onClear: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = ElectricCyan)
                Text("${strings.upNext} (${queue.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            if (queue.size > 1) {
                TextButton(onClick = onClear) {
                    Text(strings.clearQueue, color = PulseCoral, fontSize = 12.sp)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(queue, key = { idx, it -> "q_${idx}_${it.id}" }) { idx, track ->
                val isCurrent = track.id == currentId
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isCurrent) ObsidianElevated else ObsidianCard,
                    border = BorderStroke(1.dp, if (isCurrent) ElectricCyan.copy(alpha = 0.55f) else ObsidianOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onJump(idx) }
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AlbumArtBox(
                            item = track,
                            isPlaying = isCurrent && isPlaying,
                            modifier = Modifier.size(40.dp),
                            cornerRadius = 10.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, color = if (isCurrent) ElectricCyan else TextPrimary, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(track.artist.ifBlank { track.folderName }, color = TextSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                        }
                        if (!isCurrent) {
                            if (idx > 0) {
                                IconButton(onClick = { onMove(idx, idx - 1) }) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = TextMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (idx < queue.lastIndex) {
                                IconButton(onClick = { onMove(idx, idx + 1) }) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = TextMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(onClick = { onRemove(idx) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = PulseCoral, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SonicActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (active) activeColor.copy(alpha = 0.2f) else ObsidianCard,
        border = BorderStroke(1.dp, if (active) activeColor else ObsidianOutline),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = if (active) activeColor else TextSecondary, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) activeColor else TextPrimary, maxLines = 1)
        }
    }
}
