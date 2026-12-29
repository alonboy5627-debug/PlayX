package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Formatters
import com.example.data.MediaItemEntity
import com.example.data.MediaMetaHelper
import com.example.data.MediaType
import com.example.data.PlaylistEntity
import com.example.player.PlaybackUiState
import com.example.ui.PlayXoTab
import com.example.ui.i18n.PlayXoStrings
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LuminousMint
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File
import kotlin.math.sin

val PlayXoGradient = Brush.linearGradient(listOf(ElectricCyan, PulseCoral))

@Composable
fun PlayXoWordmark(modifier: Modifier = Modifier) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.playx_header_wordmark)
    } else null

    AsyncImage(
        model = R.drawable.playx_header_wordmark,
        contentDescription = "PlayX logo",
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .height(32.dp)
            .width(86.dp)
    )
}

@Composable
fun VideoThumbnailBox(
    item: MediaItemEntity,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    showBadges: Boolean = true
) {
    val context = LocalContext.current
    var thumbFile by remember(item.id, item.uriString) { mutableStateOf<File?>(null) }

    LaunchedEffect(item.id, item.uriString) {
        if (item.isVideoLike && item.mediaType != MediaType.STREAM) {
            thumbFile = MediaMetaHelper.getOrCreateThumbnail(context, item.id, item.uriString)
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = if (item.mediaType == MediaType.STREAM) {
                        listOf(Color(0xFF1A223A), Color(0xFF2B172B))
                    } else {
                        listOf(Color(0xFF111D30), Color(0xFF191F30))
                    }
                )
            )
    ) {
        if (thumbFile != null) {
            AsyncImage(
                model = thumbFile,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Crisp fallback visual
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (item.mediaType) {
                        MediaType.STREAM -> Icons.Rounded.Link
                        MediaType.AUDIO -> Icons.Rounded.MusicNote
                        else -> Icons.Rounded.PlayArrow
                    },
                    contentDescription = null,
                    tint = ElectricCyan.copy(alpha = 0.72f),
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        // Subtle dark scrim for badge legibility
        if (showBadges) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.65f to Color.Transparent,
                            1f to ObsidianBg.copy(alpha = 0.78f)
                        )
                    )
            )

            // Resolution badge top-left
            val tagColor = when (item.resolutionTag) {
                "4K" -> SolarAmber
                "FHD", "HD" -> LuminousMint
                "STREAM" -> PulseCoral
                else -> ElectricCyan
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(ObsidianBg.copy(alpha = 0.72f))
                    .border(0.5.dp, tagColor.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(
                    text = item.resolutionTag,
                    color = tagColor,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Duration pill bottom-right
            if (item.durationMs > 0L) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ObsidianBg.copy(alpha = 0.78f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = Formatters.formatDuration(item.durationMs),
                        color = TextPrimary,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Resume progress hairline
            if (item.progressFraction > 0.01f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(TextMuted.copy(alpha = 0.35f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(item.progressFraction)
                            .height(3.dp)
                            .background(PlayXoGradient)
                    )
                }
            }
        }
    }
}

@Composable
fun AnimatedEqualizerBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    barCount: Int = 5,
    colorStart: Color = ElectricCyan,
    colorEnd: Color = PulseCoral
) {
    val transition = rememberInfiniteTransition(label = "eq_bars")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eq_phase"
    )

    Canvas(modifier = modifier) {
        val gap = size.width * 0.08f
        val barWidth = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(3f)
        for (i in 0 until barCount) {
            val fraction = if (isPlaying) {
                0.28f + 0.72f * ((sin(phase + i * 1.15f) + 1f) / 2f)
            } else {
                0.22f + 0.08f * (i % 2)
            }
            val barHeight = size.height * fraction
            val left = i * (barWidth + gap)
            val top = size.height - barHeight
            val brush = Brush.verticalGradient(listOf(colorStart, colorEnd))
            drawRoundRect(
                brush = brush,
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun PlayXoBottomNavBar(
    currentTab: PlayXoTab,
    strings: PlayXoStrings,
    onSelect: (PlayXoTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        Triple(PlayXoTab.VIDEO, strings.video, Icons.Rounded.VideoLibrary to Icons.Outlined.VideoLibrary),
        Triple(PlayXoTab.MUSIC, strings.music, Icons.Rounded.MusicNote to Icons.Outlined.MusicNote),
        Triple(PlayXoTab.TOOLS, strings.tools, Icons.Rounded.Build to Icons.Outlined.Build),
        Triple(PlayXoTab.ME, strings.me, Icons.Rounded.Person to Icons.Outlined.Person)
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = ObsidianSurface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.85f)),
            shadowElevation = 12.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { (tab, label, icons) ->
                    val selected = tab == currentTab
                    val tint by animateColorAsState(
                        targetValue = if (selected) ElectricCyan else TextMuted,
                        label = "nav_tint"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (selected) ElectricCyan.copy(alpha = 0.14f) else Color.Transparent
                            )
                            .clickable { onSelect(tab) }
                            .padding(vertical = 8.dp)
                            .testTag("nav_${tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = if (selected) icons.first else icons.second,
                            contentDescription = label,
                            tint = tint,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = label,
                            color = if (selected) TextPrimary else TextMuted,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PlayXoMiniPlayerBar(
    state: PlaybackUiState,
    onOpenFull: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val item = state.currentItem ?: return
    val progress = if (state.durationMs > 0L) {
        (state.currentPositionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable { onOpenFull() }
            .testTag("mini_player_bar"),
        shape = RoundedCornerShape(20.dp),
        color = ObsidianElevated.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.28f)),
        shadowElevation = 10.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianCard),
                    contentAlignment = Alignment.Center
                ) {
                    if (item.isVideoLike && !state.backgroundAudioOnly) {
                        VideoThumbnailBox(
                            item = item,
                            modifier = Modifier.fillMaxSize(),
                            cornerRadius = 12.dp,
                            showBadges = false
                        )
                    } else {
                        AlbumArtBox(
                            item = item,
                            isPlaying = state.isPlaying,
                            modifier = Modifier.fillMaxSize(),
                            cornerRadius = 12.dp
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${if (state.backgroundAudioOnly) "Audio Mode • " else ""}${Formatters.formatDuration(state.currentPositionMs)} / ${Formatters.formatDuration(state.durationMs)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = ElectricCyan,
                        maxLines = 1
                    )
                }

                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.testTag("mini_play_pause")
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play or pause",
                        tint = TextPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }

                if (state.queue.size > 1) {
                    IconButton(onClick = onNext) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = TextSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("mini_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close player",
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Hairline gradient progress indicator
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(ObsidianOutline)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(2.5.dp)
                        .background(PlayXoGradient)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaActionBottomSheet(
    item: MediaItemEntity,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onPlayAsAudio: () -> Unit,
    onPlayNext: () -> Unit = {},
    onAddToQueue: () -> Unit = {},
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onConvertToAudio: () -> Unit,
    onCutAudio: () -> Unit = {},
    onToggleVault: () -> Unit,
    onRename: (String) -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showInfo by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var renameText by remember(item.id) { mutableStateOf(item.title) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianCard,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (item.isAudioLike) {
                    AlbumArtBox(
                        item = item,
                        isPlaying = false,
                        modifier = Modifier.size(52.dp),
                        cornerRadius = 12.dp
                    )
                } else {
                    VideoThumbnailBox(
                        item = item,
                        modifier = Modifier.size(width = 68.dp, height = 48.dp),
                        cornerRadius = 10.dp,
                        showBadges = false
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.folderName} • ${Formatters.formatSize(item.sizeBytes)} • ${Formatters.formatDuration(item.durationMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = ObsidianOutline)
            Spacer(Modifier.height(8.dp))

            SheetActionRow(Icons.Rounded.PlayArrow, "Play now", ElectricCyan) { onDismiss(); onPlay() }
            if (item.isAudioLike) {
                SheetActionRow(Icons.Rounded.SkipNext, "Play next in queue", LuminousMint) {
                    onDismiss(); onPlayNext()
                }
                SheetActionRow(Icons.Outlined.PlaylistAdd, "Add to Up Next queue", TextPrimary) {
                    onDismiss(); onAddToQueue()
                }
            }
            if (item.isVideoLike) {
                SheetActionRow(Icons.Rounded.Headphones, "Play as background audio", TextPrimary) {
                    onDismiss(); onPlayAsAudio()
                }
            }
            SheetActionRow(
                if (item.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                if (item.isFavorite) "Remove from favorites" else "Add to favorites",
                if (item.isFavorite) PulseCoral else TextPrimary
            ) { onDismiss(); onToggleFavorite() }

            if (!item.isPrivate) {
                SheetActionRow(Icons.Outlined.PlaylistAdd, "Add to playlist", TextPrimary) {
                    onDismiss(); onAddToPlaylist()
                }
            }
            if (item.isAudioLike && !item.isPrivate) {
                SheetActionRow(Icons.Rounded.GraphicEq, "Cut / Ringtone clip", LuminousMint) {
                    onDismiss(); onCutAudio()
                }
            }
            if (item.isVideoLike && item.mediaType != MediaType.STREAM && !item.isPrivate) {
                SheetActionRow(Icons.Outlined.AudioFile, "Extract audio (M4A)", LuminousMint) {
                    onDismiss(); onConvertToAudio()
                }
            }
            if (item.mediaType != MediaType.STREAM) {
                SheetActionRow(
                    if (item.isPrivate) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                    if (item.isPrivate) "Restore from Private Vault" else "Move to Private Vault",
                    SolarAmber
                ) { onDismiss(); onToggleVault() }
            }
            SheetActionRow(Icons.Outlined.Edit, "Rename", TextPrimary) {
                renameText = item.title
                showRename = true
            }
            if (!item.isPrivate) {
                SheetActionRow(Icons.Outlined.Share, "Share", TextPrimary) {
                    onDismiss(); onShare()
                }
            }
            SheetActionRow(Icons.Outlined.Info, "Properties / Info", TextSecondary) {
                showInfo = true
            }
            SheetActionRow(Icons.Outlined.Delete, "Remove from PlayX", PulseCoral) {
                onDismiss(); onDelete()
            }
        }
    }

    if (showRename) {
        AlertDialog(
            onDismissRequest = { showRename = false },
            containerColor = ObsidianElevated,
            title = { Text("Rename", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("New title") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (renameText.isNotBlank()) {
                        onRename(renameText.trim())
                        showRename = false
                        onDismiss()
                    }
                }) { Text("Save", color = ElectricCyan) }
            },
            dismissButton = {
                TextButton(onClick = { showRename = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    if (showInfo) {
        AlertDialog(
            onDismissRequest = { showInfo = false },
            containerColor = ObsidianElevated,
            title = { Text("Properties / Info", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoLine("Title", item.title)
                    InfoLine("Type", item.mediaType)
                    InfoLine("Folder", item.folderName)
                    InfoLine("Duration", Formatters.formatDuration(item.durationMs))
                    InfoLine("Size", Formatters.formatSize(item.sizeBytes))
                    if (item.width > 0 && item.height > 0) {
                        InfoLine("Resolution", "${item.width} × ${item.height}")
                    }
                    if (item.mimeType.isNotBlank()) InfoLine("Format", item.mimeType)
                    InfoLine("Path", item.uriString.takeLast(44))
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfo = false }) { Text("Close", color = ElectricCyan) }
            }
        )
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = TextMuted, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.width(12.dp))
        Text(value, color = TextPrimary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Text(label, color = TextPrimary, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun StreamUrlDialog(
    onDismiss: () -> Unit,
    onPlayStream: (String, String) -> Unit
) {
    var url by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.Link, contentDescription = null, tint = ElectricCyan)
                Text("Play Network Stream", color = TextPrimary, style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Paste a direct MP4, MKV, HLS (.m3u8), or DASH (.mpd) link to stream instantly in PlayX.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Stream URL") },
                    placeholder = { Text("https://example.com/video.m3u8") },
                    singleLine = true,
                    colors = playXoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("stream_url_input")
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (optional)") },
                    singleLine = true,
                    colors = playXoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onPlayStream(url, title) },
                enabled = url.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
                modifier = Modifier.testTag("stream_play_button")
            ) {
                Text("Stream Now", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
fun CreatePlaylistDialog(
    isVideo: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = { Text(if (isVideo) "New Video Playlist" else "New Music Playlist", color = TextPrimary) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Playlist name") },
                singleLine = true,
                colors = playXoTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, isVideo); onDismiss() },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg)
            ) {
                Text("Create", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(
    item: MediaItemEntity,
    playlists: List<PlaylistEntity>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (Long) -> Unit,
    onCreateNew: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newName by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Add to Playlist", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Text(item.title, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1)

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Create new playlist") },
                    singleLine = true,
                    colors = playXoTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onCreateNew(newName.trim())
                            newName = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg)
                ) {
                    Text("Add")
                }
            }

            playlists.forEach { pl ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianElevated)
                        .clickable { onSelectPlaylist(pl.id); onDismiss() }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (pl.isVideo) Icons.Rounded.VideoLibrary else Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = ElectricCyan
                    )
                    Text(pl.name, color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchOverlaySheet(
    allMedia: List<MediaItemEntity>,
    strings: PlayXoStrings,
    onDismiss: () -> Unit,
    onPlay: (MediaItemEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, allMedia) {
        val q = query.trim()
        if (q.isEmpty()) allMedia.take(15)
        else allMedia.filter {
            it.title.contains(q, true) || it.folderName.contains(q, true) || it.artist.contains(q, true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.searchHint) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ElectricCyan) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = playXoTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("search_input")
            )
            Spacer(Modifier.height(14.dp))
            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No matching media found", color = TextMuted)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(340.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ObsidianCard)
                                .clickable { onDismiss(); onPlay(item) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VideoThumbnailBox(
                                item = item,
                                modifier = Modifier.size(width = 64.dp, height = 44.dp),
                                cornerRadius = 10.dp,
                                showBadges = false
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                                Text("${item.folderName} • ${Formatters.formatDuration(item.durationMs)}", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                            }
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = ElectricCyan)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun playXoTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ElectricCyan,
    unfocusedBorderColor = ObsidianOutline,
    focusedLabelColor = ElectricCyan,
    unfocusedLabelColor = TextMuted,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = ElectricCyan
)

@Composable
fun AlbumArtBox(
    item: MediaItemEntity,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp
) {
    val context = LocalContext.current
    var artFile by remember(item.id, item.uriString) { mutableStateOf<File?>(null) }

    LaunchedEffect(item.id, item.uriString) {
        if (item.isAudioLike) {
            artFile = MediaMetaHelper.getOrCreateAlbumArt(context, item.id, item.uriString)
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                if (item.isConverted) LuminousMint.copy(alpha = 0.16f)
                else PulseCoral.copy(alpha = 0.16f)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (artFile != null) {
            AsyncImage(
                model = artFile,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (isPlaying) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBg.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedEqualizerBars(isPlaying = true, modifier = Modifier.size(20.dp))
                }
            }
        } else if (isPlaying) {
            AnimatedEqualizerBars(isPlaying = true, modifier = Modifier.size(22.dp))
        } else {
            Icon(
                imageVector = if (item.isConverted) Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = if (item.isConverted) LuminousMint else PulseCoral,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun PlayXoRotatingVinyl(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    currentItem: MediaItemEntity? = null
) {
    val context = LocalContext.current
    var artFile by remember(currentItem?.id, currentItem?.uriString) { mutableStateOf<File?>(null) }

    LaunchedEffect(currentItem?.id, currentItem?.uriString) {
        artFile = if (currentItem != null && currentItem.isAudioLike) {
            MediaMetaHelper.getOrCreateAlbumArt(context, currentItem.id, currentItem.uriString)
        } else null
    }

    val transition = rememberInfiniteTransition(label = "vinyl_spin")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vinyl_angle"
    )
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_music_vinyl_1798458409357)
    } else null

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            rotate(if (isPlaying) angle else 0f) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(
                            ElectricCyan.copy(alpha = 0.72f),
                            Color.Transparent,
                            PulseCoral.copy(alpha = 0.72f),
                            Color.Transparent,
                            ElectricCyan.copy(alpha = 0.72f)
                        )
                    ),
                    radius = size.minDimension / 2f
                )
            }
        }
        AsyncImage(
            model = artFile ?: R.drawable.img_music_vinyl_1798458409357,
            contentDescription = currentItem?.title ?: "Music artwork",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp)
                .clip(CircleShape)
                .border(1.dp, ObsidianOutline, CircleShape)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportMediaChooserSheet(
    strings: PlayXoStrings,
    hasMediaPermission: Boolean,
    onDismiss: () -> Unit,
    onAutoScan: () -> Unit,
    onBrowseAnyFiles: () -> Unit,
    onGalleryVideos: () -> Unit,
    onPickFolder: () -> Unit,
    onPlayStream: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianCard,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Add Media to PlayX", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Text(
                "Pick any option below — Browse Files works for MP4, MKV, FLV, MP3, M4A & Downloads.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(Modifier.height(4.dp))
            SheetActionRow(
                Icons.Rounded.Refresh,
                if (hasMediaPermission) "Auto-Scan Phone Videos & Music" else "Allow Auto-Scan (Recommended)",
                ElectricCyan
            ) { onDismiss(); onAutoScan() }
            SheetActionRow(
                Icons.Rounded.FolderOpen,
                "${strings.browseFiles} (Any Video / Audio)",
                LuminousMint
            ) { onDismiss(); onBrowseAnyFiles() }
            SheetActionRow(
                Icons.Rounded.VideoLibrary,
                "Pick from Gallery",
                TextPrimary
            ) { onDismiss(); onGalleryVideos() }
            SheetActionRow(
                Icons.Rounded.CreateNewFolder,
                strings.addFolder,
                SolarAmber
            ) { onDismiss(); onPickFolder() }
            SheetActionRow(
                Icons.Rounded.Link,
                strings.streamUrl,
                PulseCoral
            ) { onDismiss(); onPlayStream() }
        }
    }
}
