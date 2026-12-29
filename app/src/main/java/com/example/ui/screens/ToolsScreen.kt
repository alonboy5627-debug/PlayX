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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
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
import com.example.data.MediaType
import com.example.player.PlaybackUiState
import com.example.ui.ConversionStatus
import com.example.ui.PlayXoTab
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
fun ToolsScreen(
    strings: PlayXoStrings,
    videos: List<MediaItemEntity>,
    audioCount: Int,
    privateCount: Int,
    cacheSizeBytes: Long,
    streams: List<MediaItemEntity>,
    playbackState: PlaybackUiState,
    conversionStatus: ConversionStatus,
    trimStatus: ConversionStatus,
    isScanning: Boolean,
    hasMediaPermission: Boolean,
    onRequestAutoScan: () -> Unit,
    onRescanMedia: () -> Unit,
    onConvertVideo: (MediaItemEntity) -> Unit,
    onTrimVideo: (MediaItemEntity, Long, Long) -> Unit,
    onOpenStreamDialog: () -> Unit,
    onPlayStream: (MediaItemEntity) -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onClearCache: () -> Unit,
    onClearHistory: () -> Unit,
    onOpenVault: () -> Unit,
    onNavigateTab: (PlayXoTab) -> Unit,
    bottomContentPadding: Dp
) {
    var showConverterList by remember { mutableStateOf(false) }
    var showTrimmerPicker by remember { mutableStateOf(false) }
    var trimTarget by remember { mutableStateOf<MediaItemEntity?>(null) }
    var trimRange by remember { mutableStateOf(0f..1000f) }
    var activeToolTab by remember { mutableIntStateOf(0) } // 0=All/Grid, 2=Converter, 3=Trimmer, 4=Cleaner

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.tools, style = MaterialTheme.typography.displaySmall, color = TextPrimary)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, ObsidianOutline)
                ) {
                    Text(
                        "${videos.size}V • ${audioCount}A",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // PLAYit-style 2x4 Toolkit Icon Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PlayitToolTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.AudioFile,
                        label = "MP3 Conv.",
                        badge = "M4A",
                        accent = LuminousMint,
                        onClick = { activeToolTab = 2; showConverterList = true }
                    )
                    PlayitToolTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Link,
                        label = strings.streamUrl,
                        badge = "${streams.size}",
                        accent = PulseCoral,
                        onClick = onOpenStreamDialog
                    )
                    PlayitToolTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Swipe,
                        label = strings.gestures,
                        badge = "PRO",
                        accent = ElectricCyan,
                        onClick = { activeToolTab = 0 }
                    )
                    PlayitToolTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Lock,
                        label = strings.vault,
                        badge = "$privateCount",
                        accent = SolarAmber,
                        onClick = onOpenVault
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PlayitToolTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Refresh,
                        label = if (isScanning) strings.scanning else strings.rescanNow,
                        badge = "AUTO",
                        accent = ElectricCyan,
                        onClick = { if (hasMediaPermission) onRescanMedia() else onRequestAutoScan() }
                    )
                    PlayitToolTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Bedtime,
                        label = strings.sleepTimer,
                        badge = if (playbackState.sleepTimerRemainingSec > 0) "${playbackState.sleepTimerRemainingSec / 60}m" else "OFF",
                        accent = SolarAmber,
                        onClick = { activeToolTab = 0 }
                    )
                    PlayitToolTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.CleaningServices,
                        label = strings.cleaner,
                        badge = Formatters.formatSize(cacheSizeBytes).replace("Stream", "0 KB"),
                        accent = LuminousMint,
                        onClick = { activeToolTab = 4 }
                    )
                    PlayitToolTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.ContentCut,
                        label = strings.trimVideo,
                        badge = "MP4",
                        accent = PulseCoral,
                        onClick = { activeToolTab = 3; showTrimmerPicker = true }
                    )
                }
            }
        }

        // Video -> Audio Converter Card
        item {
            val localVideos = videos.filter { it.mediaType != MediaType.STREAM }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, LuminousMint.copy(alpha = if (activeToolTab == 2) 0.55f else 0.22f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolHeader(Icons.Rounded.AudioFile, strings.videoToAudio, strings.converterDesc, LuminousMint)
                    if (conversionStatus.isRunning) {
                        Text(
                            "Extracting \"${conversionStatus.sourceTitle}\" (${(conversionStatus.progress * 100).toInt()}%)",
                            style = MaterialTheme.typography.bodySmall,
                            color = LuminousMint
                        )
                        LinearProgressIndicator(
                            progress = { conversionStatus.progress },
                            color = LuminousMint,
                            trackColor = ObsidianOutline,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50))
                        )
                    } else {
                        Button(
                            onClick = { showConverterList = !showConverterList },
                            colors = ButtonDefaults.buttonColors(containerColor = LuminousMint, contentColor = ObsidianBg),
                            modifier = Modifier.fillMaxWidth().testTag("converter_toggle_button")
                        ) {
                            Text(
                                if (localVideos.isEmpty()) "Scan or import a video first" else if (showConverterList) "Hide videos" else "Select video to convert → M4A",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (showConverterList && localVideos.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            localVideos.take(10).forEach { vid ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ObsidianElevated)
                                        .clickable {
                                            showConverterList = false
                                            onConvertVideo(vid)
                                        }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(vid.title, color = TextPrimary, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(Formatters.formatDuration(vid.durationMs), color = TextSecondary, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp)
                                    }
                                    Text("Convert", color = LuminousMint, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Lossless Video Cutter / Trimmer Card
        item {
            val trimmableVideos = videos.filter { it.mediaType != MediaType.STREAM && it.durationMs > 2000L }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = if (activeToolTab == 3) 0.55f else 0.25f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolHeader(Icons.Rounded.ContentCut, strings.trimVideo, strings.trimDesc, ElectricCyan)
                    if (trimStatus.isRunning) {
                        Text(
                            "Trimming \"${trimStatus.sourceTitle}\" (${(trimStatus.progress * 100).toInt()}%)",
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricCyan
                        )
                        LinearProgressIndicator(
                            progress = { trimStatus.progress.coerceIn(0f, 1f) },
                            color = ElectricCyan,
                            trackColor = ObsidianOutline,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50))
                        )
                    } else if (trimTarget != null) {
                        val target = trimTarget!!
                        val maxDur = target.durationMs.coerceAtLeast(2000L).toFloat()
                        val startMs = trimRange.start.toLong().coerceIn(0L, target.durationMs - 500L)
                        val endMs = trimRange.endInclusive.toLong().coerceIn(startMs + 500L, target.durationMs)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(target.title, color = TextPrimary, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "Clip: ${Formatters.formatDuration(startMs)} → ${Formatters.formatDuration(endMs)} (${Formatters.formatDuration(endMs - startMs)})",
                                    color = ElectricCyan,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp
                                )
                            }
                            TextButton(onClick = { trimTarget = null; showTrimmerPicker = true }) {
                                Text("Change", color = TextSecondary)
                            }
                        }
                        RangeSlider(
                            value = trimRange,
                            onValueChange = { next ->
                                if (next.endInclusive - next.start >= 1000f) {
                                    trimRange = next
                                }
                            },
                            valueRange = 0f..maxDur,
                            colors = SliderDefaults.colors(
                                thumbColor = ElectricCyan,
                                activeTrackColor = ElectricCyan,
                                inactiveTrackColor = ObsidianOutline
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = { trimTarget = null }, modifier = Modifier.weight(1f)) {
                                Text("Cancel", color = TextSecondary)
                            }
                            Button(
                                onClick = {
                                    onTrimVideo(target, startMs, endMs)
                                    trimTarget = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
                                modifier = Modifier.weight(2f).testTag("tools_trim_save_button")
                            ) {
                                Text("Trim & Save MP4", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Button(
                            onClick = { showTrimmerPicker = !showTrimmerPicker },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
                            modifier = Modifier.fillMaxWidth().testTag("tools_trim_toggle_button")
                        ) {
                            Text(
                                if (trimmableVideos.isEmpty()) "Add a video (>2s) first" else if (showTrimmerPicker) "Hide videos" else "Select video to trim MP4",
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (showTrimmerPicker && trimmableVideos.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                trimmableVideos.take(10).forEach { vid ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(ObsidianElevated)
                                            .clickable {
                                                showTrimmerPicker = false
                                                trimTarget = vid
                                                trimRange = 0f..vid.durationMs.toFloat()
                                            }
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(vid.title, color = TextPrimary, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(Formatters.formatDuration(vid.durationMs), color = TextSecondary, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp)
                                        }
                                        Text("Select", color = ElectricCyan, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Network Stream Hub Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, PulseCoral.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolHeader(Icons.Rounded.Link, strings.streamUrl, strings.streamDesc, PulseCoral)
                    Button(
                        onClick = onOpenStreamDialog,
                        colors = ButtonDefaults.buttonColors(containerColor = PulseCoral, contentColor = TextPrimary),
                        modifier = Modifier.fillMaxWidth().testTag("tools_stream_button")
                    ) {
                        Text("Paste & Stream URL", fontWeight = FontWeight.Bold)
                    }
                    streams.take(4).forEach { st ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianElevated)
                                .clickable { onPlayStream(st) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(st.title, color = TextPrimary, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(st.uriString, color = TextMuted, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Stream", tint = PulseCoral)
                        }
                    }
                }
            }
        }

        // (Equalizer, Night Mode, Zoom, etc. are inside the Video Player's 3-dot Video Options menu)

        // Sleep Timer Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        ToolHeader(Icons.Rounded.Bedtime, strings.sleepTimer, strings.sleepTimerDesc, SolarAmber, modifier = Modifier.weight(1f))
                        if (playbackState.sleepTimerRemainingSec > 0) {
                            Text(
                                "${playbackState.sleepTimerRemainingSec / 60}:${String.format("%02d", playbackState.sleepTimerRemainingSec % 60)}",
                                fontFamily = JetBrainsMonoFontFamily,
                                color = SolarAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val opts = listOf(0 to "Off", 15 to "15m", 30 to "30m", 45 to "45m", 60 to "60m")
                        items(opts) { (min, label) ->
                            val isOn = (min == 0 && playbackState.sleepTimerRemainingSec == 0)
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isOn) SolarAmber else ObsidianElevated,
                                modifier = Modifier.clip(RoundedCornerShape(50)).clickable { onSetSleepTimer(min) }
                            ) {
                                Text(
                                    label,
                                    color = if (isOn) ObsidianBg else TextPrimary,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Storage & Cache Cleaner Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, ObsidianOutline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolHeader(
                        Icons.Rounded.CleaningServices,
                        strings.cleaner,
                        "Cached thumbnails: ${if (cacheSizeBytes == 0L) "0 KB" else Formatters.formatSize(cacheSizeBytes)}",
                        LuminousMint
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianElevated,
                            border = BorderStroke(1.dp, LuminousMint.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onClearCache)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = LuminousMint, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Clear Cache", color = LuminousMint, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianElevated,
                            border = BorderStroke(1.dp, PulseCoral.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onClearHistory)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = PulseCoral, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Clear History", color = PulseCoral, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // PLAYit Gesture Controls & Subtitle Quick Guide
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, ObsidianOutline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolHeader(Icons.Rounded.Swipe, strings.gestures, "Smart player controls & subtitles", ElectricCyan)
                    GestureGuideRow(Icons.Rounded.BrightnessHigh, "Left Vertical Swipe", "Adjust brightness", SolarAmber)
                    GestureGuideRow(Icons.Rounded.VolumeUp, "Right Vertical Swipe", "Adjust volume", ElectricCyan)
                    GestureGuideRow(Icons.Rounded.Swipe, "Horizontal Swipe / Double Tap", "Seek timeline / ±10s", PulseCoral)
                    GestureGuideRow(Icons.Rounded.FastForward, "Long-Press", "2x Speed while holding", ElectricCyan)
                    GestureGuideRow(Icons.Rounded.ZoomIn, "Pinch Gesture", "Zoom video (1x–3x)", LuminousMint)
                    GestureGuideRow(Icons.Rounded.Subtitles, "SRT Subtitles", "Tap CC inside any video", LuminousMint)
                }
            }
        }
    }
}

@Composable
private fun PlayitToolTile(
    icon: ImageVector,
    label: String,
    badge: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(21.dp))
            }
            Text(
                label,
                color = TextPrimary,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                badge,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.sp,
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ToolHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}

@Composable
private fun GestureGuideRow(
    icon: ImageVector,
    title: String,
    desc: String,
    tint: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianElevated)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Text(title, style = MaterialTheme.typography.labelLarge, color = TextPrimary, modifier = Modifier.weight(1f))
        Text(desc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}
