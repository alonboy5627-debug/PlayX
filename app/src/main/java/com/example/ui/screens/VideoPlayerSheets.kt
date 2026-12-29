package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AspectMode
import com.example.data.EqPreset
import com.example.data.Formatters
import com.example.data.MediaItemEntity
import com.example.data.MediaType
import com.example.data.RepeatModeOption
import com.example.player.AudioTrackOption
import com.example.player.PlaybackUiState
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
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs

enum class PlayerToolPanel {
    NONE,
    ALL_TOOLS,
    EQUALIZER,
    NIGHT_MODE,
    ZOOM,
    SPEED,
    TIMER,
    SUBTITLES,
    AUDIO_TRACK,
    INFO
}

@Composable
fun VideoPlayerToolOverlay(
    panel: PlayerToolPanel,
    strings: PlayXoStrings,
    item: MediaItemEntity,
    state: PlaybackUiState,
    zoomScale: Float,
    brightnessFrac: Float,
    isLandscape: Boolean,
    onDismiss: () -> Unit,
    onOpenPanel: (PlayerToolPanel) -> Unit,
    onZoomChange: (Float) -> Unit,
    onCycleAspect: () -> Unit,
    onToggleMirror: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onNightModeChange: (Boolean, Float) -> Unit,
    onSelectEqPreset: (EqPreset) -> Unit,
    onUpdateEq: (Boolean, String, List<Float>, Float) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onSleepTimer: (Int) -> Unit,
    onToggleMute: () -> Unit,
    onToggleLoopAB: () -> Unit,
    onCycleRepeat: () -> Unit,
    onPickSubtitle: () -> Unit,
    onToggleSubtitle: () -> Unit,
    onSubtitleSizeChange: (Float) -> Unit,
    onSubtitleOffsetDelta: (Long) -> Unit,
    onSubtitleOffsetReset: () -> Unit,
    onSelectAudioTrack: (AudioTrackOption) -> Unit,
    onScreenshot: () -> Unit,
    onShare: () -> Unit,
    onBackgroundAudio: () -> Unit,
    onEnterPip: () -> Unit,
    onExtractAudio: (MediaItemEntity) -> Unit,
    onRotate: () -> Unit,
    onLock: () -> Unit
) {
    val title = when (panel) {
        PlayerToolPanel.ALL_TOOLS -> strings.allPlayerTools
        PlayerToolPanel.EQUALIZER -> strings.equalizer
        PlayerToolPanel.NIGHT_MODE -> strings.nightMode
        PlayerToolPanel.ZOOM -> "${strings.zoom} & ${strings.aspect}"
        PlayerToolPanel.SPEED -> strings.speed
        PlayerToolPanel.TIMER -> strings.sleepTimer
        PlayerToolPanel.SUBTITLES -> strings.subtitleSettings
        PlayerToolPanel.AUDIO_TRACK -> strings.audioTrack
        PlayerToolPanel.INFO -> strings.videoInfo
        PlayerToolPanel.NONE -> ""
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onDismiss)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ObsidianBg.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.85f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
                .clickable(enabled = false, onClick = {})
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header with optional back to ALL_TOOLS + close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (panel != PlayerToolPanel.ALL_TOOLS) {
                        IconButton(
                            onClick = { onOpenPanel(PlayerToolPanel.ALL_TOOLS) },
                            modifier = Modifier.testTag("player_panel_back")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "All tools",
                                tint = TextSecondary
                            )
                        }
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("player_panel_close")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close panel", tint = TextPrimary)
                    }
                }

                AnimatedContent(
                    targetState = panel,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "player_tool_panel"
                ) { activePanel ->
                    when (activePanel) {
                        PlayerToolPanel.ALL_TOOLS -> AllToolsGridContent(
                            strings = strings,
                            item = item,
                            state = state,
                            zoomScale = zoomScale,
                            isLandscape = isLandscape,
                            onOpenPanel = onOpenPanel,
                            onToggleMute = onToggleMute,
                            onCycleAspect = onCycleAspect,
                            onToggleMirror = onToggleMirror,
                            onToggleLoopAB = onToggleLoopAB,
                            onCycleRepeat = onCycleRepeat,
                            onScreenshot = onScreenshot,
                            onShare = onShare,
                            onBackgroundAudio = onBackgroundAudio,
                            onEnterPip = onEnterPip,
                            onExtractAudio = onExtractAudio,
                            onRotate = onRotate,
                            onLock = onLock,
                            onDismiss = onDismiss
                        )
                        PlayerToolPanel.EQUALIZER -> EqualizerPanelContent(
                            strings = strings,
                            state = state,
                            onSelectEqPreset = onSelectEqPreset,
                            onUpdateEq = onUpdateEq
                        )
                        PlayerToolPanel.NIGHT_MODE -> NightModePanelContent(
                            strings = strings,
                            enabled = state.nightModeEnabled,
                            intensity = state.nightModeIntensity,
                            brightnessFrac = brightnessFrac,
                            onNightModeChange = onNightModeChange,
                            onBrightnessChange = onBrightnessChange
                        )
                        PlayerToolPanel.ZOOM -> ZoomPanelContent(
                            strings = strings,
                            zoomScale = zoomScale,
                            aspectMode = state.aspectMode,
                            isMirrored = state.isMirrored,
                            onZoomChange = onZoomChange,
                            onCycleAspect = onCycleAspect,
                            onToggleMirror = onToggleMirror
                        )
                        PlayerToolPanel.SPEED -> SpeedPanelContent(
                            strings = strings,
                            currentSpeed = state.playbackSpeed,
                            onSpeedChange = onSpeedChange
                        )
                        PlayerToolPanel.TIMER -> TimerPanelContent(
                            strings = strings,
                            remainingSec = state.sleepTimerRemainingSec,
                            onSleepTimer = {
                                onSleepTimer(it)
                                onDismiss()
                            }
                        )
                        PlayerToolPanel.SUBTITLES -> SubtitlePanelContent(
                            strings = strings,
                            state = state,
                            onPickSubtitle = onPickSubtitle,
                            onToggleSubtitle = onToggleSubtitle,
                            onSubtitleSizeChange = onSubtitleSizeChange,
                            onSubtitleOffsetDelta = onSubtitleOffsetDelta,
                            onSubtitleOffsetReset = onSubtitleOffsetReset
                        )
                        PlayerToolPanel.AUDIO_TRACK -> AudioTrackPanelContent(
                            tracks = state.availableAudioTracks,
                            onSelectAudioTrack = {
                                onSelectAudioTrack(it)
                                onDismiss()
                            }
                        )
                        PlayerToolPanel.INFO -> VideoInfoPanelContent(item = item)
                        PlayerToolPanel.NONE -> Unit
                    }
                }
            }
        }
    }
}

private data class GridToolSpec(
    val icon: ImageVector,
    val label: String,
    val active: Boolean = false,
    val accent: Color = ElectricCyan,
    val testTag: String = "",
    val onClick: () -> Unit
)

@Composable
private fun AllToolsGridContent(
    strings: PlayXoStrings,
    item: MediaItemEntity,
    state: PlaybackUiState,
    zoomScale: Float,
    isLandscape: Boolean,
    onOpenPanel: (PlayerToolPanel) -> Unit,
    onToggleMute: () -> Unit,
    onCycleAspect: () -> Unit,
    onToggleMirror: () -> Unit,
    onToggleLoopAB: () -> Unit,
    onCycleRepeat: () -> Unit,
    onScreenshot: () -> Unit,
    onShare: () -> Unit,
    onBackgroundAudio: () -> Unit,
    onEnterPip: () -> Unit,
    onExtractAudio: (MediaItemEntity) -> Unit,
    onRotate: () -> Unit,
    onLock: () -> Unit,
    onDismiss: () -> Unit
) {
    val repeatIcon = if (state.repeatMode == RepeatModeOption.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat
    val repeatLabel = when (state.repeatMode) {
        RepeatModeOption.OFF -> strings.repeat
        RepeatModeOption.ALL -> "${strings.repeat}: All"
        RepeatModeOption.ONE -> "${strings.repeat}: 1"
    }
    val loopLabel = when {
        state.loopPointAMs == null -> strings.abLoop
        state.loopPointBMs == null -> "Set B"
        else -> "A-B ON"
    }
    val timerLabel = if (state.sleepTimerRemainingSec > 0) {
        Formatters.formatDuration(state.sleepTimerRemainingSec * 1000L)
    } else strings.timer

    val tools = buildList {
        add(GridToolSpec(Icons.Rounded.Equalizer, strings.equalizer, state.eqEnabled, ElectricCyan, "grid_eq") {
            onOpenPanel(PlayerToolPanel.EQUALIZER)
        })
        add(GridToolSpec(Icons.Rounded.NightlightRound, strings.nightMode, state.nightModeEnabled, SolarAmber, "grid_night") {
            onOpenPanel(PlayerToolPanel.NIGHT_MODE)
        })
        add(GridToolSpec(Icons.Rounded.ZoomIn, if (zoomScale > 1.05f) "${String.format("%.1f", zoomScale)}x" else strings.zoom, zoomScale > 1.05f, LuminousMint, "grid_zoom") {
            onOpenPanel(PlayerToolPanel.ZOOM)
        })
        add(GridToolSpec(Icons.Rounded.Speed, Formatters.formatSpeed(state.playbackSpeed), abs(state.playbackSpeed - 1f) > 0.05f, ElectricCyan, "grid_speed") {
            onOpenPanel(PlayerToolPanel.SPEED)
        })
        add(GridToolSpec(Icons.Rounded.Bedtime, timerLabel, state.sleepTimerRemainingSec > 0, SolarAmber, "grid_timer") {
            onOpenPanel(PlayerToolPanel.TIMER)
        })
        add(GridToolSpec(
            Icons.Rounded.Subtitles,
            if (state.subtitleCues.isNotEmpty()) (if (state.subtitleEnabled) "CC On" else "CC Off") else strings.subtitles,
            state.subtitleCues.isNotEmpty() && state.subtitleEnabled,
            LuminousMint,
            "grid_subtitles"
        ) { onOpenPanel(PlayerToolPanel.SUBTITLES) })
        add(GridToolSpec(Icons.Rounded.Audiotrack, strings.audioTrack, state.availableAudioTracks.size > 1, ElectricCyan, "grid_audio_track") {
            onOpenPanel(PlayerToolPanel.AUDIO_TRACK)
        })
        if (item.mediaType != MediaType.STREAM) {
            add(GridToolSpec(Icons.Rounded.CameraAlt, strings.screenshot, false, SolarAmber, "grid_screenshot") {
                onScreenshot()
                onDismiss()
            })
        }
        if (item.mediaType != MediaType.STREAM && !item.isPrivate) {
            add(GridToolSpec(Icons.Rounded.AudioFile, strings.toAudio, false, PulseCoral, "grid_to_audio") {
                onExtractAudio(item)
                onDismiss()
            })
        }
        add(GridToolSpec(Icons.Rounded.Headphones, strings.audioMode, false, ElectricCyan, "grid_audio_mode") {
            onBackgroundAudio()
            onDismiss()
        })
        add(GridToolSpec(Icons.Rounded.PictureInPictureAlt, strings.pipWindow, false, ElectricCyan, "grid_pip") {
            onEnterPip()
            onDismiss()
        })
        add(GridToolSpec(
            if (state.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
            if (state.isMuted) strings.unmute else strings.mute,
            state.isMuted,
            PulseCoral,
            "grid_mute"
        ) { onToggleMute() })
        add(GridToolSpec(Icons.Rounded.AspectRatio, state.aspectMode.label, state.aspectMode != AspectMode.FIT, ElectricCyan, "grid_aspect") {
            onCycleAspect()
        })
        add(GridToolSpec(Icons.Rounded.Flip, strings.mirror, state.isMirrored, LuminousMint, "grid_mirror") {
            onToggleMirror()
        })
        add(GridToolSpec(Icons.Rounded.Repeat, loopLabel, state.loopPointAMs != null, ElectricCyan, "grid_ab_loop") {
            onToggleLoopAB()
        })
        add(GridToolSpec(repeatIcon, repeatLabel, state.repeatMode != RepeatModeOption.OFF, LuminousMint, "grid_repeat") {
            onCycleRepeat()
        })
        add(GridToolSpec(Icons.Rounded.ScreenRotation, if (isLandscape) "Portrait" else "Landscape", isLandscape, ElectricCyan, "grid_rotate") {
            onRotate()
        })
        add(GridToolSpec(Icons.Rounded.Lock, strings.lock, false, SolarAmber, "grid_lock") {
            onLock()
            onDismiss()
        })
        add(GridToolSpec(Icons.Rounded.Info, strings.videoInfo, false, TextSecondary, "grid_info") {
            onOpenPanel(PlayerToolPanel.INFO)
        })
        if (!item.isPrivate) {
            add(GridToolSpec(Icons.Rounded.Share, strings.share, false, ElectricCyan, "grid_share") {
                onShare()
                onDismiss()
            })
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tools.chunked(4).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { spec ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (spec.active) spec.accent.copy(alpha = 0.2f) else ObsidianCard,
                        border = BorderStroke(
                            1.dp,
                            if (spec.active) spec.accent else ObsidianOutline.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 66.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = spec.onClick)
                            .testTag(spec.testTag)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = spec.icon,
                                contentDescription = spec.label,
                                tint = if (spec.active) spec.accent else TextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = spec.label,
                                color = if (spec.active) spec.accent else TextSecondary,
                                fontSize = 10.sp,
                                fontFamily = JetBrainsMonoFontFamily,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                repeat(4 - rowItems.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun EqualizerPanelContent(
    strings: PlayXoStrings,
    state: PlaybackUiState,
    onSelectEqPreset: (EqPreset) -> Unit,
    onUpdateEq: (Boolean, String, List<Float>, Float) -> Unit
) {
    val freqLabels = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(strings.equalizerDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Switch(
                checked = state.eqEnabled,
                onCheckedChange = { enabled ->
                    onUpdateEq(enabled, state.eqPresetId, state.eqBands, state.bassBoost)
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianBg,
                    checkedTrackColor = ElectricCyan
                ),
                modifier = Modifier.testTag("player_eq_switch")
            )
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(EqPreset.entries) { preset ->
                val active = state.eqEnabled && state.eqPresetId == preset.id
                SelectablePill(
                    label = preset.label,
                    active = active,
                    accent = ElectricCyan,
                    onClick = { onSelectEqPreset(preset) }
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            freqLabels.forEachIndexed { idx, freq ->
                val bandValue = state.eqBands.getOrElse(idx) { 0f }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = freq,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = TextSecondary,
                        modifier = Modifier.width(50.dp)
                    )
                    Slider(
                        value = bandValue,
                        onValueChange = { newVal ->
                            val updated = state.eqBands.toMutableList()
                            while (updated.size < 5) updated.add(0f)
                            updated[idx] = newVal
                            onUpdateEq(true, "custom", updated, state.bassBoost)
                        },
                        valueRange = -1f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricCyan,
                            activeTrackColor = ElectricCyan,
                            inactiveTrackColor = ObsidianOutline
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${if (bandValue >= 0f) "+" else ""}${(bandValue * 12).toInt()}dB",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = if (state.eqEnabled) ElectricCyan else TextSecondary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(42.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = strings.bassBoost,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                color = PulseCoral,
                modifier = Modifier.width(82.dp)
            )
            Slider(
                value = state.bassBoost,
                onValueChange = { newBass ->
                    onUpdateEq(true, state.eqPresetId, state.eqBands, newBass)
                },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = PulseCoral,
                    activeTrackColor = PulseCoral,
                    inactiveTrackColor = ObsidianOutline
                ),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${(state.bassBoost * 100).toInt()}%",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                color = PulseCoral,
                textAlign = TextAlign.End,
                modifier = Modifier.width(40.dp)
            )
        }
    }
}

@Composable
private fun NightModePanelContent(
    strings: PlayXoStrings,
    enabled: Boolean,
    intensity: Float,
    brightnessFrac: Float,
    onNightModeChange: (Boolean, Float) -> Unit,
    onBrightnessChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.NightlightRound, contentDescription = null, tint = SolarAmber)
                Text(
                    if (enabled) "${strings.nightMode} ON" else "${strings.nightMode} OFF",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (enabled) SolarAmber else TextPrimary
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = { onNightModeChange(it, intensity) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianBg,
                    checkedTrackColor = SolarAmber
                ),
                modifier = Modifier.testTag("player_night_switch")
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(strings.intensity, fontSize = 12.sp, color = TextSecondary)
                Text("${(intensity * 100).toInt()}%", fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = SolarAmber)
            }
            Slider(
                value = intensity,
                onValueChange = { onNightModeChange(true, it) },
                valueRange = 0.1f..0.9f,
                colors = SliderDefaults.colors(
                    thumbColor = SolarAmber,
                    activeTrackColor = SolarAmber,
                    inactiveTrackColor = ObsidianOutline
                )
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(0.25f to "Soft", 0.5f to "Comfort", 0.78f to "Deep").forEach { (level, label) ->
                SelectablePill(
                    label = label,
                    active = enabled && abs(intensity - level) < 0.08f,
                    accent = SolarAmber,
                    modifier = Modifier.weight(1f),
                    onClick = { onNightModeChange(true, level) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.BrightnessHigh, contentDescription = strings.brightness, tint = SolarAmber, modifier = Modifier.size(20.dp))
            Slider(
                value = brightnessFrac,
                onValueChange = onBrightnessChange,
                valueRange = 0.02f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = TextPrimary,
                    activeTrackColor = SolarAmber,
                    inactiveTrackColor = ObsidianOutline
                ),
                modifier = Modifier.weight(1f)
            )
            Text(
                "${(brightnessFrac * 100).toInt()}%",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                color = TextPrimary,
                modifier = Modifier.width(38.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ZoomPanelContent(
    strings: PlayXoStrings,
    zoomScale: Float,
    aspectMode: AspectMode,
    isMirrored: Boolean,
    onZoomChange: (Float) -> Unit,
    onCycleAspect: () -> Unit,
    onToggleMirror: () -> Unit
) {
    val zoomPresets = listOf(1.0f, 1.25f, 1.5f, 2.0f, 2.5f, 3.0f)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "${strings.zoom}: ${String.format("%.2f", zoomScale)}x",
                fontFamily = JetBrainsMonoFontFamily,
                color = LuminousMint,
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = { onZoomChange(1.0f) }) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = strings.reset, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.reset, color = ElectricCyan)
            }
        }

        Slider(
            value = zoomScale,
            onValueChange = onZoomChange,
            valueRange = 1f..3f,
            colors = SliderDefaults.colors(
                thumbColor = LuminousMint,
                activeTrackColor = LuminousMint,
                inactiveTrackColor = ObsidianOutline
            ),
            modifier = Modifier.testTag("player_zoom_slider")
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            zoomPresets.forEach { preset ->
                SelectablePill(
                    label = "${if (preset % 1f == 0f) preset.toInt() else preset}x",
                    active = abs(zoomScale - preset) < 0.05f,
                    accent = LuminousMint,
                    onClick = { onZoomChange(preset) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onCycleAspect)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.AspectRatio, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${strings.aspect}: ${aspectMode.label}", color = ElectricCyan, fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isMirrored) LuminousMint.copy(alpha = 0.22f) else ObsidianCard,
                border = BorderStroke(1.dp, if (isMirrored) LuminousMint else ObsidianOutline),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onToggleMirror)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.Flip, contentDescription = null, tint = if (isMirrored) LuminousMint else TextPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (isMirrored) "${strings.mirror}: ON" else strings.mirror,
                        color = if (isMirrored) LuminousMint else TextPrimary,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpeedPanelContent(
    strings: PlayXoStrings,
    currentSpeed: Float,
    onSpeedChange: (Float) -> Unit
) {
    val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                Formatters.formatSpeed(currentSpeed),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = ElectricCyan
            )
            TextButton(onClick = { onSpeedChange(1.0f) }) {
                Text("${strings.reset} 1.0x", color = ElectricCyan)
            }
        }

        Slider(
            value = currentSpeed,
            onValueChange = onSpeedChange,
            valueRange = 0.25f..3.0f,
            colors = SliderDefaults.colors(
                thumbColor = ElectricCyan,
                activeTrackColor = ElectricCyan,
                inactiveTrackColor = ObsidianOutline
            ),
            modifier = Modifier.testTag("player_speed_slider")
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            speeds.forEach { spd ->
                SelectablePill(
                    label = Formatters.formatSpeed(spd),
                    active = abs(currentSpeed - spd) < 0.03f,
                    accent = ElectricCyan,
                    onClick = { onSpeedChange(spd) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimerPanelContent(
    strings: PlayXoStrings,
    remainingSec: Int,
    onSleepTimer: (Int) -> Unit
) {
    val options = listOf(
        0 to "Off",
        10 to "10m",
        15 to "15m",
        30 to "30m",
        45 to "45m",
        60 to "60m",
        90 to "90m"
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (remainingSec > 0) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SolarAmber.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = SolarAmber)
                    Text(
                        "${strings.sleepTimer}: ${Formatters.formatDuration(remainingSec * 1000L)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        color = SolarAmber,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            Text(strings.sleepTimerDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (min, label) ->
                val isOff = min == 0 && remainingSec == 0
                SelectablePill(
                    label = label,
                    active = isOff || (min > 0 && remainingSec in ((min - 1) * 60)..(min * 60)),
                    accent = SolarAmber,
                    onClick = { onSleepTimer(min) }
                )
            }
        }
    }
}

@Composable
private fun SelectablePill(
    label: String,
    active: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (active) accent else ObsidianElevated,
        border = BorderStroke(1.dp, if (active) accent else ObsidianOutline.copy(alpha = 0.7f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                color = if (active) ObsidianBg else TextPrimary,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun SubtitlePanelContent(
    strings: PlayXoStrings,
    state: PlaybackUiState,
    onPickSubtitle: () -> Unit,
    onToggleSubtitle: () -> Unit,
    onSubtitleSizeChange: (Float) -> Unit,
    onSubtitleOffsetDelta: (Long) -> Unit,
    onSubtitleOffsetReset: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                if (state.subtitleCues.isNotEmpty()) "${state.subtitleCues.size} cues loaded" else "No .srt subtitle loaded",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Switch(
                checked = state.subtitleEnabled,
                onCheckedChange = { onToggleSubtitle() },
                colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = LuminousMint)
            )
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = LuminousMint,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onPickSubtitle)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(12.dp)) {
                Text("Load .SRT Subtitle File", color = ObsidianBg, fontWeight = FontWeight.Bold)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(strings.subtitleSize, fontSize = 12.sp, color = TextSecondary)
                Text("${state.subtitleFontSizeSp.toInt()}sp", fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = LuminousMint)
            }
            Slider(
                value = state.subtitleFontSizeSp,
                onValueChange = onSubtitleSizeChange,
                valueRange = 13f..28f,
                colors = SliderDefaults.colors(thumbColor = LuminousMint, activeTrackColor = LuminousMint, inactiveTrackColor = ObsidianOutline)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(strings.subtitleSync, fontSize = 12.sp, color = TextSecondary)
                Text(
                    String.format("%+.1fs", state.subtitleOffsetMs / 1000f),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    color = ElectricCyan,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectablePill("-0.5s", false, ElectricCyan, Modifier.weight(1f)) { onSubtitleOffsetDelta(-500L) }
                SelectablePill(strings.reset, state.subtitleOffsetMs == 0L, ElectricCyan, Modifier.weight(1f)) { onSubtitleOffsetReset() }
                SelectablePill("+0.5s", false, ElectricCyan, Modifier.weight(1f)) { onSubtitleOffsetDelta(500L) }
            }
        }
    }
}

@Composable
private fun AudioTrackPanelContent(
    tracks: List<AudioTrackOption>,
    onSelectAudioTrack: (AudioTrackOption) -> Unit
) {
    if (tracks.isEmpty()) {
        Text(
            "No selectable audio tracks detected for this media yet.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tracks.forEach { track ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (track.isSelected) ElectricCyan.copy(alpha = 0.2f) else ObsidianCard,
                border = BorderStroke(1.dp, if (track.isSelected) ElectricCyan else ObsidianOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectAudioTrack(track) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(track.label, color = if (track.isSelected) ElectricCyan else TextPrimary, fontWeight = FontWeight.Bold)
                        Text(track.language, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = TextSecondary)
                    }
                    if (track.isSelected) {
                        Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = ElectricCyan)
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoInfoPanelContent(item: MediaItemEntity) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PlayerInfoRow("Title", item.title)
        PlayerInfoRow("Folder", item.folderName)
        PlayerInfoRow("Duration", Formatters.formatDuration(item.durationMs))
        PlayerInfoRow("Size", Formatters.formatSize(item.sizeBytes))
        if (item.width > 0 && item.height > 0) {
            PlayerInfoRow("Resolution", "${item.width} × ${item.height}")
        }
        if (item.mimeType.isNotBlank()) PlayerInfoRow("Format", item.mimeType)
        PlayerInfoRow("URI", item.uriString.takeLast(42))
    }
}

@Composable
private fun PlayerInfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Spacer(Modifier.width(12.dp))
        Text(value, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
