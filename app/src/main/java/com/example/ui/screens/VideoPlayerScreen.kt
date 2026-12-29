package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.AspectMode
import com.example.data.EqPreset
import com.example.data.Formatters
import com.example.data.MediaItemEntity
import com.example.data.MediaType
import com.example.data.RepeatModeOption
import com.example.player.AudioTrackOption
import com.example.player.PlaybackUiState
import com.example.ui.ConversionStatus
import com.example.ui.i18n.PlayXoStrings
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LuminousMint
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.math.abs

private enum class GestureOverlayType { NONE, BRIGHTNESS, VOLUME, SEEK, ZOOM }

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    exoPlayer: ExoPlayer,
    strings: PlayXoStrings,
    state: PlaybackUiState,
    conversionStatus: ConversionStatus,
    isInPipMode: Boolean,
    onClose: () -> Unit,
    onBackgroundAudio: () -> Unit,
    onEnterPip: () -> Unit,
    onTogglePlay: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onCycleAspect: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleMirror: () -> Unit,
    onNightModeChange: (Boolean, Float) -> Unit,
    onSelectEqPreset: (EqPreset) -> Unit,
    onUpdateEq: (Boolean, String, List<Float>, Float) -> Unit,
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
    onSleepTimer: (Int) -> Unit,
    onExtractAudio: (MediaItemEntity) -> Unit,
    onClearError: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }

    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var isLandscape by remember { mutableStateOf(false) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var activeToolPanel by remember { mutableStateOf(PlayerToolPanel.NONE) }

    // Gesture feedback states
    var overlayType by remember { mutableStateOf(GestureOverlayType.NONE) }
    var brightnessFrac by remember { mutableFloatStateOf(0.55f) }
    var volumeFrac by remember { mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume) }
    var seekPreviewMs by remember { mutableLongStateOf(0L) }
    var doubleTapSide by remember { mutableIntStateOf(0) } // -1 left, +1 right, 0 none
    var lastInteraction by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var isLongPressSpeed2x by remember { mutableStateOf(false) }
    var speedBeforeLongPress by remember { mutableFloatStateOf(1f) }
    val currentSpeed by rememberUpdatedState(state.playbackSpeed)
    val currentOnSpeedChange by rememberUpdatedState(onSpeedChange)

    LaunchedEffect(activeToolPanel, isInPipMode, isLocked) {
        if (isLongPressSpeed2x && (activeToolPanel != PlayerToolPanel.NONE || isInPipMode || isLocked)) {
            isLongPressSpeed2x = false
            currentOnSpeedChange(speedBeforeLongPress)
        }
    }

    fun applyBrightness(level: Float) {
        val clamped = level.coerceIn(0.02f, 1f)
        brightnessFrac = clamped
        activity?.window?.let { win ->
            val lp = win.attributes
            lp.screenBrightness = clamped
            win.attributes = lp
        }
    }

    fun toggleOrientation() {
        isLandscape = !isLandscape
        activity?.requestedOrientation = if (isLandscape) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        lastInteraction = System.currentTimeMillis()
    }

    BackHandler {
        when {
            activeToolPanel != PlayerToolPanel.NONE -> activeToolPanel = PlayerToolPanel.NONE
            isLocked -> controlsVisible = true
            else -> {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                onClose()
            }
        }
    }

    // Immersive fullscreen bars while in video player
    DisposableEffect(Unit) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            window?.attributes = window?.attributes?.apply { screenBrightness = -1f }
        }
    }

    // Auto-hide controls only when no tool sheet is open
    LaunchedEffect(controlsVisible, state.isPlaying, lastInteraction, isLocked, activeToolPanel) {
        if (controlsVisible && state.isPlaying && !isLocked && activeToolPanel == PlayerToolPanel.NONE) {
            delay(4000L)
            controlsVisible = false
        }
    }

    // Clear double-tap ripple
    LaunchedEffect(doubleTapSide) {
        if (doubleTapSide != 0) {
            delay(550L)
            doubleTapSide = 0
        }
    }

    val item = state.currentItem ?: return
    val hasQueueControls = state.queue.size > 1

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val viewWidth = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val viewHeight = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        // ExoPlayer Video Surface with live Zoom & Mirror Flip
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    player = exoPlayer
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    keepScreenOn = true
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) view.player = exoPlayer
                view.resizeMode = when (state.aspectMode) {
                    AspectMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    AspectMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                    AspectMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    AspectMode.RATIO_16_9 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = if (state.isMirrored) -zoomScale else zoomScale,
                    scaleY = zoomScale
                )
        )

        // Warm Eye-Comfort Night Mode Dim Overlay
        if (state.nightModeEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF1A0D00).copy(alpha = (state.nightModeIntensity * 0.78f).coerceIn(0.08f, 0.72f)))
            )
        }

        // Gesture Detector Layer (disabled in PiP or while a tool panel is open)
        if (!isInPipMode && activeToolPanel == PlayerToolPanel.NONE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Final)
                                if (isLongPressSpeed2x && event.changes.none { it.pressed }) {
                                    isLongPressSpeed2x = false
                                    currentOnSpeedChange(speedBeforeLongPress)
                                }
                            }
                        }
                    }
                    .pointerInput(isLocked) {
                        detectTapGestures(
                            onTap = {
                                controlsVisible = !controlsVisible
                                lastInteraction = System.currentTimeMillis()
                            },
                            onDoubleTap = { offset ->
                                if (isLocked) return@detectTapGestures
                                if (offset.x < viewWidth * 0.42f) {
                                    onSeekBy(-10_000L)
                                    doubleTapSide = -1
                                } else if (offset.x > viewWidth * 0.58f) {
                                    onSeekBy(10_000L)
                                    doubleTapSide = 1
                                } else {
                                    onTogglePlay()
                                }
                                lastInteraction = System.currentTimeMillis()
                            },
                            onLongPress = {
                                if (!isLocked && !isLongPressSpeed2x) {
                                    speedBeforeLongPress = currentSpeed
                                    isLongPressSpeed2x = true
                                    currentOnSpeedChange(2.0f)
                                }
                            }
                        )
                    }
                    .pointerInput(isLocked, state.durationMs) {
                        if (isLocked) return@pointerInput
                        detectTransformGestures { centroid, pan, zoom, _ ->
                            if (abs(zoom - 1f) > 0.03f) {
                                zoomScale = (zoomScale * zoom).coerceIn(1f, 3f)
                                overlayType = GestureOverlayType.ZOOM
                            } else if (abs(pan.x) > abs(pan.y) && abs(pan.x) > 4f) {
                                val total = state.durationMs.coerceAtLeast(10_000L)
                                val deltaMs = ((pan.x / viewWidth) * total.coerceAtMost(180_000L)).toLong()
                                val base = if (overlayType == GestureOverlayType.SEEK) seekPreviewMs else exoPlayer.currentPosition
                                seekPreviewMs = (base + deltaMs).coerceIn(0L, state.durationMs.coerceAtLeast(1L))
                                onSeekTo(seekPreviewMs)
                                overlayType = GestureOverlayType.SEEK
                            } else if (abs(pan.y) > 4f) {
                                val deltaFrac = -pan.y / (viewHeight * 0.65f)
                                if (centroid.x < viewWidth / 2f) {
                                    applyBrightness(brightnessFrac + deltaFrac)
                                    overlayType = GestureOverlayType.BRIGHTNESS
                                } else {
                                    volumeFrac = (volumeFrac + deltaFrac).coerceIn(0f, 1f)
                                    val vol = (volumeFrac * maxVolume).toInt().coerceIn(0, maxVolume)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, vol, 0)
                                    overlayType = GestureOverlayType.VOLUME
                                }
                            }
                        }
                    }
            )
        }

        // Auto-clear gesture pill
        LaunchedEffect(overlayType, brightnessFrac, volumeFrac, seekPreviewMs, zoomScale) {
            if (overlayType != GestureOverlayType.NONE) {
                delay(900L)
                overlayType = GestureOverlayType.NONE
            }
        }

        // Live Synced SRT Subtitles
        if (state.subtitleEnabled && !state.activeSubtitleText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (controlsVisible && !isInPipMode) 128.dp else 28.dp, start = 24.dp, end = 24.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = state.activeSubtitleText,
                    color = Color.White,
                    fontSize = state.subtitleFontSizeSp.sp,
                    lineHeight = (state.subtitleFontSizeSp + 6f).sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Long-Press 2x Speed Pill
        AnimatedVisibility(
            visible = isLongPressSpeed2x && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 60.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = ObsidianBg.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, ElectricCyan)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.FastForward, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                    Text(
                        "2.0x",
                        color = ElectricCyan,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Live In-Player Video→Audio Conversion Progress Pill
        if (conversionStatus.isRunning && !isInPipMode) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianBg.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, PulseCoral.copy(alpha = 0.7f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 64.dp, start = 20.dp, end = 20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "${strings.converting} ${(conversionStatus.progress * 100).toInt()}%",
                        color = PulseCoral,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    LinearProgressIndicator(
                        progress = { conversionStatus.progress.coerceIn(0f, 1f) },
                        color = PulseCoral,
                        trackColor = ObsidianOutline,
                        modifier = Modifier.fillMaxWidth(0.55f)
                    )
                }
            }
        }

        // Double Tap Ripple Feedback
        if (doubleTapSide != 0) {
            Box(
                modifier = Modifier
                    .align(if (doubleTapSide < 0) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 42.dp)
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(ElectricCyan.copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = if (doubleTapSide < 0) Icons.Rounded.FastRewind else Icons.Rounded.FastForward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                    Text(if (doubleTapSide < 0) "-10s" else "+10s", color = Color.White, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp)
                }
            }
        }

        // Gesture Feedback Pill (Brightness / Volume / Seek / Zoom)
        AnimatedVisibility(
            visible = overlayType != GestureOverlayType.NONE && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianBg.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (overlayType) {
                        GestureOverlayType.BRIGHTNESS -> {
                            Icon(Icons.Rounded.BrightnessHigh, contentDescription = null, tint = SolarAmber)
                            Text("${(brightnessFrac * 100).toInt()}%", color = TextPrimary, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                        }
                        GestureOverlayType.VOLUME -> {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = ElectricCyan)
                            Text("${(volumeFrac * 100).toInt()}%", color = TextPrimary, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                        }
                        GestureOverlayType.ZOOM -> {
                            Icon(Icons.Rounded.ZoomIn, contentDescription = null, tint = LuminousMint)
                            Text("${String.format("%.2f", zoomScale)}x", color = LuminousMint, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                        }
                        GestureOverlayType.SEEK -> {
                            Text(
                                "${Formatters.formatDuration(seekPreviewMs)} / ${Formatters.formatDuration(state.durationMs)}",
                                color = ElectricCyan,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        else -> Unit
                    }
                }
            }
        }

        // Buffering Indicator
        if (state.isBuffering) {
            CircularProgressIndicator(
                color = ElectricCyan,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Error Banner
        state.errorMessage?.let { msg ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianElevated,
                border = BorderStroke(1.dp, PulseCoral),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 28.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Playback Error", style = MaterialTheme.typography.titleMedium, color = PulseCoral)
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = TextSecondary, textAlign = TextAlign.Center)
                    TextButton(onClick = onClearError) { Text("Dismiss", color = ElectricCyan) }
                }
            }
        }

        // Main Player Controls Overlay
        AnimatedVisibility(
            visible = controlsVisible && !isInPipMode && activeToolPanel == PlayerToolPanel.NONE,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            if (isLocked) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(20.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = ObsidianBg.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, SolarAmber),
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .clip(CircleShape)
                            .clickable {
                                isLocked = false
                                lastInteraction = System.currentTimeMillis()
                            }
                            .padding(12.dp)
                            .testTag("player_unlock_button")
                    ) {
                        Icon(Icons.Rounded.LockOpen, contentDescription = "Unlock controls", tint = SolarAmber, modifier = Modifier.size(28.dp))
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.78f),
                                0.25f to Color.Transparent,
                                0.70f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.88f)
                            )
                        )
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    // Top Bar with live status badges + CC + Audio Mode + PiP + All Tools
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                            onClose()
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                item.title,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                buildString {
                                    append(item.resolutionTag)
                                    if (state.eqEnabled) append(" • EQ")
                                    if (state.nightModeEnabled) append(" • NIGHT")
                                    if (zoomScale > 1.05f) append(" • ${String.format("%.1f", zoomScale)}x")
                                    if (abs(state.playbackSpeed - 1f) > 0.05f) append(" • ${Formatters.formatSpeed(state.playbackSpeed)}")
                                    if (state.isMuted) append(" • MUTE")
                                    if (state.isMirrored) append(" • MIRROR")
                                    if (state.loopPointAMs != null) append(" • A-B")
                                    if (state.sleepTimerRemainingSec > 0) append(" • ${Formatters.formatDuration(state.sleepTimerRemainingSec * 1000L)}")
                                },
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = ElectricCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onPickSubtitle, modifier = Modifier.testTag("player_subtitle_button")) {
                            Icon(
                                Icons.Rounded.Subtitles,
                                contentDescription = strings.subtitles,
                                tint = if (state.subtitleCues.isNotEmpty() && state.subtitleEnabled) LuminousMint else Color.White
                            )
                        }
                        IconButton(onClick = onBackgroundAudio, modifier = Modifier.testTag("player_audio_mode_button")) {
                            Icon(Icons.Rounded.Headphones, contentDescription = strings.audioMode, tint = Color.White)
                        }
                        IconButton(onClick = onEnterPip, modifier = Modifier.testTag("player_pip_button")) {
                            Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = strings.pipWindow, tint = ElectricCyan)
                        }
                        IconButton(
                            onClick = { activeToolPanel = PlayerToolPanel.ALL_TOOLS },
                            modifier = Modifier.testTag("player_more_options_button")
                        ) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = strings.allPlayerTools, tint = Color.White)
                        }
                    }

                    // Center Transport (Prev / -10s / Play / +10s / Next)
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (hasQueueControls) 16.dp else 28.dp)
                    ) {
                        if (hasQueueControls) {
                            IconButton(onClick = { onSkipPrevious(); lastInteraction = System.currentTimeMillis() }) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous video", tint = Color.White, modifier = Modifier.size(32.dp))
                            }
                        }
                        IconButton(onClick = { onSeekBy(-10_000L); lastInteraction = System.currentTimeMillis() }) {
                            Icon(Icons.Rounded.Replay10, contentDescription = "Rewind 10s", tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                        Surface(
                            shape = CircleShape,
                            color = ElectricCyan.copy(alpha = 0.94f),
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .clickable { onTogglePlay(); lastInteraction = System.currentTimeMillis() }
                                .testTag("player_play_pause")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play or pause",
                                    tint = ObsidianBg,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                        IconButton(onClick = { onSeekBy(10_000L); lastInteraction = System.currentTimeMillis() }) {
                            Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10s", tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                        if (hasQueueControls) {
                            IconButton(onClick = { onSkipNext(); lastInteraction = System.currentTimeMillis() }) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Next video", tint = Color.White, modifier = Modifier.size(32.dp))
                            }
                        }
                    }

                    // Bottom Scrubber & Full PLAYit Quick-Tools Dock
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                Formatters.formatDuration(state.currentPositionMs),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = Color.White
                            )
                            val maxDur = state.durationMs.coerceAtLeast(1L)
                            Slider(
                                value = state.currentPositionMs.coerceIn(0L, maxDur).toFloat(),
                                onValueChange = {
                                    onSeekTo(it.toLong())
                                    lastInteraction = System.currentTimeMillis()
                                },
                                valueRange = 0f..maxDur.toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = ElectricCyan,
                                    activeTrackColor = ElectricCyan,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                Formatters.formatDuration(state.durationMs),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }

                        // Scrollable quick-tool bar with EVERY feature inside the video player
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            item {
                                PlayerChipButton(
                                    icon = Icons.Rounded.MoreVert,
                                    label = strings.tools,
                                    highlight = state.eqEnabled || state.nightModeEnabled,
                                    accent = SolarAmber,
                                    testTag = "player_chip_options"
                                ) { activeToolPanel = PlayerToolPanel.ALL_TOOLS }
                            }
                            item {
                                PlayerChipButton(
                                    icon = Icons.Rounded.NightlightRound,
                                    label = strings.nightMode,
                                    highlight = state.nightModeEnabled,
                                    accent = SolarAmber,
                                    testTag = "player_chip_night"
                                ) { activeToolPanel = PlayerToolPanel.NIGHT_MODE }
                            }
                            item {
                                PlayerChipButton(
                                    icon = Icons.Rounded.ZoomIn,
                                    label = if (zoomScale > 1.05f) "${String.format("%.1f", zoomScale)}x" else strings.zoom,
                                    highlight = zoomScale > 1.05f,
                                    accent = LuminousMint,
                                    testTag = "player_chip_zoom"
                                ) { activeToolPanel = PlayerToolPanel.ZOOM }
                            }
                            item {
                                PlayerChipButton(
                                    icon = Icons.Rounded.Speed,
                                    label = Formatters.formatSpeed(state.playbackSpeed),
                                    highlight = abs(state.playbackSpeed - 1f) > 0.05f,
                                    testTag = "player_chip_speed"
                                ) { activeToolPanel = PlayerToolPanel.SPEED }
                            }
                            if (item.mediaType != MediaType.STREAM && !item.isPrivate) {
                                item {
                                    PlayerChipButton(
                                        icon = Icons.Rounded.AudioFile,
                                        label = strings.toAudio,
                                        highlight = conversionStatus.isRunning,
                                        accent = PulseCoral,
                                        testTag = "player_chip_to_audio"
                                    ) { onExtractAudio(item) }
                                }
                            }
                            if (item.mediaType != MediaType.STREAM) {
                                item {
                                    PlayerChipButton(
                                        icon = Icons.Rounded.CameraAlt,
                                        label = strings.screenshot,
                                        accent = LuminousMint,
                                        testTag = "player_chip_screenshot"
                                    ) { onScreenshot(); lastInteraction = System.currentTimeMillis() }
                                }
                            }
                            item {
                                val timerLabel = if (state.sleepTimerRemainingSec > 0) {
                                    "${(state.sleepTimerRemainingSec + 59) / 60}m"
                                } else strings.timer
                                PlayerChipButton(
                                    icon = Icons.Rounded.Bedtime,
                                    label = timerLabel,
                                    highlight = state.sleepTimerRemainingSec > 0,
                                    accent = SolarAmber,
                                    testTag = "player_chip_timer"
                                ) { activeToolPanel = PlayerToolPanel.TIMER }
                            }
                            item {
                                PlayerChipButton(
                                    icon = if (state.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    label = if (state.isMuted) strings.unmute else strings.mute,
                                    highlight = state.isMuted,
                                    accent = PulseCoral,
                                    testTag = "player_chip_mute"
                                ) { onToggleMute(); lastInteraction = System.currentTimeMillis() }
                            }
                            item {
                                PlayerChipButton(
                                    icon = Icons.Rounded.AspectRatio,
                                    label = state.aspectMode.label,
                                    highlight = state.aspectMode != AspectMode.FIT,
                                    testTag = "player_chip_aspect"
                                ) { onCycleAspect(); lastInteraction = System.currentTimeMillis() }
                            }
                            item {
                                PlayerChipButton(
                                    icon = Icons.Rounded.Flip,
                                    label = strings.mirror,
                                    highlight = state.isMirrored,
                                    accent = LuminousMint,
                                    testTag = "player_chip_mirror"
                                ) { onToggleMirror(); lastInteraction = System.currentTimeMillis() }
                            }
                            item {
                                val loopLabel = when {
                                    state.loopPointAMs == null -> strings.abLoop
                                    state.loopPointBMs == null -> "Set B"
                                    else -> "A-B ON"
                                }
                                PlayerChipButton(
                                    icon = Icons.Rounded.Repeat,
                                    label = loopLabel,
                                    highlight = state.loopPointAMs != null,
                                    testTag = "player_chip_ab_loop"
                                ) { onToggleLoopAB(); lastInteraction = System.currentTimeMillis() }
                            }
                            item {
                                val repeatIcon = if (state.repeatMode == RepeatModeOption.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat
                                val repeatLabel = when (state.repeatMode) {
                                    RepeatModeOption.OFF -> strings.repeat
                                    RepeatModeOption.ALL -> "All"
                                    RepeatModeOption.ONE -> "One"
                                }
                                PlayerChipButton(
                                    icon = repeatIcon,
                                    label = repeatLabel,
                                    highlight = state.repeatMode != RepeatModeOption.OFF,
                                    accent = LuminousMint,
                                    testTag = "player_chip_repeat"
                                ) { onCycleRepeat(); lastInteraction = System.currentTimeMillis() }
                            }
                            if (state.subtitleCues.isNotEmpty()) {
                                item {
                                    PlayerChipButton(
                                        icon = Icons.Rounded.Subtitles,
                                        label = if (state.subtitleEnabled) "CC On" else "CC Off",
                                        highlight = state.subtitleEnabled,
                                        accent = LuminousMint
                                    ) { onToggleSubtitle(); lastInteraction = System.currentTimeMillis() }
                                }
                            }
                            item {
                                PlayerChipButton(
                                    icon = Icons.Rounded.ScreenRotation,
                                    label = if (isLandscape) "Portrait" else strings.rotate,
                                    highlight = isLandscape
                                ) { toggleOrientation() }
                            }
                            item {
                                PlayerChipButton(
                                    icon = Icons.Rounded.Lock,
                                    label = strings.lock,
                                    testTag = "player_chip_lock"
                                ) { isLocked = true }
                            }
                        }
                    }
                }
            }
        }

        // Sleek Obsidian Glass In-Player Tool Panel Overlay
        AnimatedVisibility(
            visible = activeToolPanel != PlayerToolPanel.NONE && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            VideoPlayerToolOverlay(
                panel = activeToolPanel,
                strings = strings,
                item = item,
                state = state,
                zoomScale = zoomScale,
                brightnessFrac = brightnessFrac,
                isLandscape = isLandscape,
                onDismiss = {
                    activeToolPanel = PlayerToolPanel.NONE
                    lastInteraction = System.currentTimeMillis()
                },
                onOpenPanel = { activeToolPanel = it },
                onZoomChange = { zoomScale = it.coerceIn(1f, 3f) },
                onCycleAspect = onCycleAspect,
                onToggleMirror = onToggleMirror,
                onBrightnessChange = { applyBrightness(it) },
                onNightModeChange = onNightModeChange,
                onSelectEqPreset = onSelectEqPreset,
                onUpdateEq = onUpdateEq,
                onSpeedChange = onSpeedChange,
                onSleepTimer = onSleepTimer,
                onToggleMute = onToggleMute,
                onToggleLoopAB = onToggleLoopAB,
                onCycleRepeat = onCycleRepeat,
                onPickSubtitle = onPickSubtitle,
                onToggleSubtitle = onToggleSubtitle,
                onSubtitleSizeChange = onSubtitleSizeChange,
                onSubtitleOffsetDelta = onSubtitleOffsetDelta,
                onSubtitleOffsetReset = onSubtitleOffsetReset,
                onSelectAudioTrack = onSelectAudioTrack,
                onScreenshot = onScreenshot,
                onShare = onShare,
                onBackgroundAudio = onBackgroundAudio,
                onEnterPip = onEnterPip,
                onExtractAudio = onExtractAudio,
                onRotate = { toggleOrientation() },
                onLock = { isLocked = true }
            )
        }
    }
}

@Composable
private fun PlayerChipButton(
    icon: ImageVector,
    label: String,
    highlight: Boolean = false,
    accent: Color = ElectricCyan,
    testTag: String = "",
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (highlight) accent.copy(alpha = 0.24f) else ObsidianBg.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, if (highlight) accent else ObsidianOutline.copy(alpha = 0.7f)),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = if (highlight) accent else Color.White, modifier = Modifier.size(16.dp))
            Text(label, color = if (highlight) accent else Color.White, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp)
        }
    }
}
