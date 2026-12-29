package com.example.player

import android.content.Context
import android.content.Intent
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.AspectMode
import com.example.data.EqPreset
import com.example.data.LrcLine
import com.example.data.LrcLyricsParser
import com.example.data.MediaItemEntity
import com.example.data.MusicVibe
import com.example.data.RepeatModeOption
import com.example.data.SubtitleCue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AudioTrackOption(
    val id: String,
    val label: String,
    val language: String,
    val channels: Int,
    val groupIndex: Int,
    val trackIndex: Int,
    val isSelected: Boolean
)

data class PlaybackUiState(
    val currentItem: MediaItemEntity? = null,
    val queue: List<MediaItemEntity> = emptyList(),
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val playbackPitch: Float = 1.0f,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val shuffleEnabled: Boolean = false,
    val aspectMode: AspectMode = AspectMode.FIT,
    val errorMessage: String? = null,
    val sleepTimerRemainingSec: Int = 0,
    val loopPointAMs: Long? = null,
    val loopPointBMs: Long? = null,
    val subtitleCues: List<SubtitleCue> = emptyList(),
    val subtitleEnabled: Boolean = true,
    val subtitleFontSizeSp: Float = 18f,
    val subtitleOffsetMs: Long = 0L,
    val activeSubtitleText: String? = null,
    val availableAudioTracks: List<AudioTrackOption> = emptyList(),
    val eqEnabled: Boolean = false,
    val eqPresetId: String = EqPreset.FLAT.id,
    val eqBands: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val bassBoost: Float = 0f,
    // PlayX Music Vibe Engine (distinct from video Equalizer)
    val musicVibe: MusicVibe = MusicVibe.STUDIO,
    val crossfadeSeconds: Int = 0,
    // Synced .LRC Lyrics
    val lrcLines: List<LrcLine> = emptyList(),
    val activeLyricIndex: Int = -1,
    val lyricsOffsetMs: Long = 0L,
    val rawLyricsText: String = "",
    // Player Surfaces
    val isFullVideoOpen: Boolean = false,
    val isSonicPlayerOpen: Boolean = false,
    val backgroundAudioOnly: Boolean = false,
    val isMuted: Boolean = false,
    val isMirrored: Boolean = false,
    val nightModeEnabled: Boolean = false,
    val nightModeIntensity: Float = 0.45f
)

@OptIn(UnstableApi::class)
class PlayerController(
    context: Context,
    private val onPersistProgress: suspend (Long, Long) -> Unit,
    private val onTrackStarted: suspend (Long) -> Unit = {},
    private val onLoadLyrics: suspend (MediaItemEntity) -> String = { "" },
    private val onShuffleChanged: suspend (Boolean) -> Unit = {},
    private val onRepeatChanged: suspend (RepeatModeOption) -> Unit = {},
    private val onVibeChanged: suspend (MusicVibe) -> Unit = {}
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(appContext)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build(),
            true
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var equalizer: Equalizer? = null
    private var bassBoostFx: BassBoost? = null
    private var reverbFx: PresetReverb? = null
    @Suppress("DEPRECATION")
    private var virtualizerFx: Virtualizer? = null

    private var tickerJob: Job? = null
    private var sleepJob: Job? = null
    private var fadeJob: Job? = null
    private var lastSavedTick = 0L
    private var crossfadeTriggeredForId: Long = -1L
    private var serviceStarted = false

    // Proper shuffle history stack so Next never immediately repeats and Previous goes back cleanly
    private val shuffleHistory = ArrayDeque<Long>()

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) {
                ensureMediaServiceRunning()
                startTicker()
            } else {
                saveProgressNow()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            _state.update {
                it.copy(
                    isBuffering = buffering,
                    durationMs = exoPlayer.duration.takeIf { d -> d > 0L } ?: it.durationMs
                )
            }
            if (playbackState == Player.STATE_READY) {
                attachAudioEffects()
            }
            if (playbackState == Player.STATE_ENDED) {
                when (_state.value.repeatMode) {
                    RepeatModeOption.ONE -> {
                        exoPlayer.seekTo(0L)
                        exoPlayer.play()
                    }
                    RepeatModeOption.ALL -> skipNext(autoWrap = true)
                    RepeatModeOption.OFF -> {
                        if (!skipNext(autoWrap = false)) {
                            _state.update { it.copy(isPlaying = false, currentPositionMs = it.durationMs) }
                        }
                    }
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val friendlyMessage = when (error.errorCode) {
                PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
                PlaybackException.ERROR_CODE_IO_NO_PERMISSION ->
                    "File not found or permission lost. Try Rescan in Library."
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                    "Network stream unavailable. Check your internet connection or URL."
                PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED ->
                    "This audio/video codec is not supported by your phone hardware."
                else -> error.localizedMessage ?: "Unable to play this media file."
            }
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = friendlyMessage
                )
            }
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            attachAudioEffects()
        }

        override fun onTracksChanged(tracks: Tracks) {
            val options = mutableListOf<AudioTrackOption>()
            tracks.groups.forEachIndexed { gIdx, group ->
                if (group.type == C.TRACK_TYPE_AUDIO) {
                    for (tIdx in 0 until group.length) {
                        val fmt = group.getTrackFormat(tIdx)
                        val lang = fmt.language?.uppercase().orEmpty()
                        val rawLabel = fmt.label.orEmpty()
                        val display = buildString {
                            if (rawLabel.isNotBlank()) append(rawLabel)
                            else if (lang.isNotBlank()) append(lang)
                            else append("Audio ${options.size + 1}")
                            if (fmt.channelCount > 0) append(" (${fmt.channelCount}ch)")
                        }
                        options.add(
                            AudioTrackOption(
                                id = "${gIdx}_${tIdx}",
                                label = display,
                                language = lang.ifBlank { "UND" },
                                channels = fmt.channelCount.coerceAtLeast(0),
                                groupIndex = gIdx,
                                trackIndex = tIdx,
                                isSelected = group.isTrackSelected(tIdx)
                            )
                        )
                    }
                }
            }
            _state.update { it.copy(availableAudioTracks = options) }
        }
    }

    init {
        PlayXoSessionBridge.activePlayer = exoPlayer
        exoPlayer.addListener(listener)
    }

    private fun ensureMediaServiceRunning() {
        if (serviceStarted) return
        runCatching {
            val intent = Intent(appContext, PlayXoPlaybackService::class.java)
            appContext.startService(intent)
            serviceStarted = true
        }
    }

    @Suppress("DEPRECATION")
    private fun attachAudioEffects() {
        val sessionId = exoPlayer.audioSessionId
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId <= 0) return
        runCatching {
            equalizer?.release()
            equalizer = Equalizer(0, sessionId)
            bassBoostFx?.release()
            bassBoostFx = BassBoost(0, sessionId)
            reverbFx?.release()
            reverbFx = PresetReverb(0, sessionId)
            virtualizerFx?.release()
            virtualizerFx = Virtualizer(0, sessionId)
            applyAudioEffects()
        }
    }

    @Suppress("DEPRECATION")
    private fun applyAudioEffects() {
        val st = _state.value
        val isAudioMode = st.currentItem?.isAudioLike == true || st.backgroundAudioOnly
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = st.eqEnabled && !isAudioMode
                val range = eq.bandLevelRange
                val minLevel = range[0].toInt()
                val maxLevel = range[1].toInt()
                val bands = eq.numberOfBands.toInt()
                for (b in 0 until bands) {
                    val norm = st.eqBands.getOrElse(b.coerceAtMost(st.eqBands.lastIndex)) { 0f }
                    val level = if (norm >= 0f) (norm * maxLevel).toInt() else (norm * (-minLevel)).toInt()
                    eq.setBandLevel(b.toShort(), level.coerceIn(minLevel, maxLevel).toShort())
                }
            }
            bassBoostFx?.let { bb ->
                bb.enabled = st.eqEnabled && !isAudioMode && st.bassBoost > 0.02f
                bb.setStrength((st.bassBoost.coerceIn(0f, 1f) * 1000f).toInt().toShort())
            }
            val vibe = st.musicVibe
            reverbFx?.let { rv ->
                if (isAudioMode && vibe.reverbPreset > 0) {
                    rv.preset = vibe.reverbPreset
                    rv.enabled = true
                } else {
                    rv.enabled = false
                }
            }
            virtualizerFx?.let { vt ->
                if (isAudioMode && vibe.virtualizerStrength > 0) {
                    vt.setStrength(vibe.virtualizerStrength)
                    vt.enabled = true
                } else {
                    vt.enabled = false
                }
            }
        }
    }

    fun hydratePreferences(
        shuffleEnabled: Boolean,
        repeatMode: RepeatModeOption,
        crossfadeSeconds: Int,
        musicVibe: MusicVibe
    ) {
        _state.update {
            it.copy(
                shuffleEnabled = shuffleEnabled,
                repeatMode = repeatMode,
                crossfadeSeconds = crossfadeSeconds.coerceIn(0, 8),
                musicVibe = musicVibe
            )
        }
    }

    fun playMedia(
        item: MediaItemEntity,
        queue: List<MediaItemEntity> = listOf(item),
        openFullVideo: Boolean = item.isVideoLike,
        openSonicPlayer: Boolean = false,
        autoResume: Boolean = true,
        defaultSpeed: Float = _state.value.playbackSpeed,
        fromSkip: Boolean = false
    ) {
        // Record previous track in shuffle history so Back returns reliably
        val prevId = _state.value.currentItem?.id
        if (prevId != null && prevId != item.id && fromSkip) {
            if (shuffleHistory.lastOrNull() != prevId) {
                shuffleHistory.addLast(prevId)
                if (shuffleHistory.size > 40) shuffleHistory.removeFirst()
            }
        }

        // Smart Auto-Resume: resume videos & long audio (>15 min); start normal songs at 0:00
        val isLongAudio = item.isAudioLike && item.durationMs > 15 * 60_000L
        val shouldResume = autoResume && (item.isVideoLike || isLongAudio) &&
            item.lastPositionMs > 3_000L &&
            (item.durationMs <= 0L || item.lastPositionMs < item.durationMs - 5_000L)
        val startPos = if (shouldResume) item.lastPositionMs else 0L

        // For audio, apply the active MusicVibe speed & pitch (never accidentally play songs at video's 2x speed!)
        val activeVibe = _state.value.musicVibe
        val effectiveSpeed = if (item.isAudioLike) activeVibe.speed else defaultSpeed
        val effectivePitch = if (item.isAudioLike) activeVibe.pitch else 1.0f

        crossfadeTriggeredForId = -1L

        _state.update {
            it.copy(
                currentItem = item,
                queue = queue.ifEmpty { listOf(item) },
                durationMs = item.durationMs,
                currentPositionMs = startPos,
                errorMessage = null,
                playbackSpeed = effectiveSpeed,
                playbackPitch = effectivePitch,
                loopPointAMs = null,
                loopPointBMs = null,
                subtitleCues = emptyList(),
                activeSubtitleText = null,
                lrcLines = emptyList(),
                activeLyricIndex = -1,
                lyricsOffsetMs = 0L,
                rawLyricsText = "",
                isFullVideoOpen = openFullVideo,
                isSonicPlayerOpen = if (openFullVideo) false else openSonicPlayer,
                backgroundAudioOnly = !openFullVideo && item.isVideoLike
            )
        }

        val mediaItem = MediaItem.Builder()
            .setUri(Uri.parse(item.uriString))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(item.title)
                    .setArtist(item.artist.ifBlank { item.folderName })
                    .setAlbumTitle(item.album.ifBlank { item.folderName })
                    .build()
            )
            .build()

        exoPlayer.setMediaItem(mediaItem, startPos)
        exoPlayer.playbackParameters = PlaybackParameters(effectiveSpeed, effectivePitch)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
        applyAudioEffects()

        // Smooth fade-in when crossfade is active for music
        fadeJob?.cancel()
        if (!_state.value.isMuted) {
            if (item.isAudioLike && _state.value.crossfadeSeconds > 0 && fromSkip) {
                startVolumeFade(from = 0.08f, to = 1f, durationMs = (_state.value.crossfadeSeconds * 450L).coerceIn(400L, 2500L))
            } else {
                exoPlayer.volume = 1f
            }
        }

        startTicker()

        // Increment play count + load synced lyrics asynchronously
        if (item.id > 0L) {
            scope.launch(Dispatchers.IO) { onTrackStarted(item.id) }
            scope.launch {
                val raw = runCatching { onLoadLyrics(item) }.getOrDefault("")
                if (_state.value.currentItem?.id == item.id && raw.isNotBlank()) {
                    applyRawLyrics(raw)
                }
            }
        }
    }

    private fun startVolumeFade(from: Float, to: Float, durationMs: Long) {
        fadeJob?.cancel()
        fadeJob = scope.launch {
            val steps = 16
            val stepDelay = (durationMs / steps).coerceAtLeast(30L)
            for (i in 0..steps) {
                if (_state.value.isMuted) break
                val t = i.toFloat() / steps
                exoPlayer.volume = (from + (to - from) * t).coerceIn(0f, 1f)
                delay(stepDelay)
            }
        }
    }

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            if (!_state.value.isMuted) exoPlayer.volume = 1f
            if (exoPlayer.playbackState == Player.STATE_ENDED) {
                exoPlayer.seekTo(0L)
            }
            exoPlayer.play()
        }
    }

    fun pause() {
        exoPlayer.pause()
        saveProgressNow()
    }

    fun seekTo(positionMs: Long) {
        val max = exoPlayer.duration.takeIf { it > 0L } ?: _state.value.durationMs
        val target = if (max > 0L) positionMs.coerceIn(0L, max) else positionMs.coerceAtLeast(0L)
        exoPlayer.seekTo(target)
        _state.update {
            it.copy(
                currentPositionMs = target,
                activeSubtitleText = findSubtitleAt(target),
                activeLyricIndex = LrcLyricsParser.activeLineIndex(it.lrcLines, target, it.lyricsOffsetMs)
            )
        }
    }

    fun seekBy(deltaMs: Long) {
        seekTo(exoPlayer.currentPosition + deltaMs)
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 3.0f)
        val pitch = _state.value.playbackPitch
        exoPlayer.playbackParameters = PlaybackParameters(clamped, pitch)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun setMusicVibe(vibe: MusicVibe) {
        _state.update {
            it.copy(
                musicVibe = vibe,
                playbackSpeed = vibe.speed,
                playbackPitch = vibe.pitch
            )
        }
        if (_state.value.currentItem?.isAudioLike == true) {
            exoPlayer.playbackParameters = PlaybackParameters(vibe.speed, vibe.pitch)
        }
        applyAudioEffects()
        scope.launch { onVibeChanged(vibe) }
    }

    fun setCrossfadeSeconds(seconds: Int) {
        _state.update { it.copy(crossfadeSeconds = seconds.coerceIn(0, 8)) }
    }

    fun cycleRepeatMode() {
        val next = when (_state.value.repeatMode) {
            RepeatModeOption.OFF -> RepeatModeOption.ALL
            RepeatModeOption.ALL -> RepeatModeOption.ONE
            RepeatModeOption.ONE -> RepeatModeOption.OFF
        }
        _state.update { it.copy(repeatMode = next) }
        scope.launch { onRepeatChanged(next) }
    }

    fun toggleShuffle() {
        val next = !_state.value.shuffleEnabled
        _state.update { it.copy(shuffleEnabled = next) }
        scope.launch { onShuffleChanged(next) }
    }

    fun cycleAspectMode() {
        val values = AspectMode.entries
        val next = values[(values.indexOf(_state.value.aspectMode) + 1) % values.size]
        _state.update { it.copy(aspectMode = next) }
    }

    fun setFullVideoOpen(open: Boolean, backgroundAudio: Boolean = false) {
        _state.update {
            it.copy(
                isFullVideoOpen = open,
                isSonicPlayerOpen = if (open) false else it.isSonicPlayerOpen,
                backgroundAudioOnly = backgroundAudio
            )
        }
        applyAudioEffects()
    }

    fun setSonicPlayerOpen(open: Boolean) {
        _state.update {
            it.copy(
                isSonicPlayerOpen = open,
                isFullVideoOpen = if (open) false else it.isFullVideoOpen
            )
        }
    }

    fun toggleMute() {
        val nextMuted = !_state.value.isMuted
        exoPlayer.volume = if (nextMuted) 0f else 1f
        _state.update { it.copy(isMuted = nextMuted) }
    }

    fun toggleMirror() {
        _state.update { it.copy(isMirrored = !it.isMirrored) }
    }

    fun setNightMode(enabled: Boolean, intensity: Float = _state.value.nightModeIntensity) {
        _state.update {
            it.copy(
                nightModeEnabled = enabled,
                nightModeIntensity = intensity.coerceIn(0.1f, 0.9f)
            )
        }
    }

    // --- Queue Management ---
    fun playNextInQueue(item: MediaItemEntity) {
        val st = _state.value
        if (st.currentItem == null) {
            playMedia(item, listOf(item), openFullVideo = item.isVideoLike, openSonicPlayer = false)
            return
        }
        val list = st.queue.toMutableList()
        list.removeAll { it.id == item.id && it.id != st.currentItem.id }
        val curIdx = list.indexOfFirst { it.id == st.currentItem.id }
        val insertIdx = if (curIdx >= 0) (curIdx + 1).coerceAtMost(list.size) else list.size
        list.add(insertIdx, item)
        _state.update { it.copy(queue = list) }
    }

    fun addToQueue(item: MediaItemEntity) {
        val st = _state.value
        if (st.currentItem == null) {
            playMedia(item, listOf(item), openFullVideo = item.isVideoLike, openSonicPlayer = false)
            return
        }
        if (st.queue.any { it.id == item.id }) return
        _state.update { it.copy(queue = it.queue + item) }
    }

    fun removeFromQueue(index: Int) {
        val st = _state.value
        if (index !in st.queue.indices) return
        val target = st.queue[index]
        if (target.id == st.currentItem?.id) return // keep currently playing item intact
        val updated = st.queue.toMutableList().also { it.removeAt(index) }
        _state.update { it.copy(queue = updated) }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val st = _state.value
        if (fromIndex !in st.queue.indices || toIndex !in st.queue.indices || fromIndex == toIndex) return
        val updated = st.queue.toMutableList()
        val item = updated.removeAt(fromIndex)
        updated.add(toIndex, item)
        _state.update { it.copy(queue = updated) }
    }

    fun clearUpNext() {
        val current = _state.value.currentItem ?: return
        _state.update { it.copy(queue = listOf(current)) }
    }

    fun jumpToQueueIndex(index: Int) {
        val st = _state.value
        val item = st.queue.getOrNull(index) ?: return
        playMedia(
            item = item,
            queue = st.queue,
            openFullVideo = st.isFullVideoOpen,
            openSonicPlayer = st.isSonicPlayerOpen,
            autoResume = false,
            fromSkip = true
        )
    }

    // --- Lyrics Controls ---
    fun applyRawLyrics(rawText: String) {
        val parsed = LrcLyricsParser.parse(rawText)
        _state.update {
            it.copy(
                rawLyricsText = rawText,
                lrcLines = parsed,
                lyricsOffsetMs = 0L,
                activeLyricIndex = LrcLyricsParser.activeLineIndex(parsed, it.currentPositionMs, 0L)
            )
        }
    }

    fun adjustLyricsOffset(deltaMs: Long) {
        _state.update {
            val next = (it.lyricsOffsetMs + deltaMs).coerceIn(-15_000L, 15_000L)
            it.copy(
                lyricsOffsetMs = next,
                activeLyricIndex = LrcLyricsParser.activeLineIndex(it.lrcLines, it.currentPositionMs, next)
            )
        }
    }

    fun resetLyricsOffset() {
        _state.update {
            it.copy(
                lyricsOffsetMs = 0L,
                activeLyricIndex = LrcLyricsParser.activeLineIndex(it.lrcLines, it.currentPositionMs, 0L)
            )
        }
    }

    fun stopAndClose() {
        saveProgressNow()
        fadeJob?.cancel()
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        sleepJob?.cancel()
        shuffleHistory.clear()
        _state.update {
            it.copy(
                currentItem = null,
                isPlaying = false,
                currentPositionMs = 0L,
                durationMs = 0L,
                isFullVideoOpen = false,
                isSonicPlayerOpen = false,
                backgroundAudioOnly = false,
                sleepTimerRemainingSec = 0,
                errorMessage = null
            )
        }
    }

    fun skipNext(autoWrap: Boolean = true): Boolean {
        val st = _state.value
        val current = st.currentItem ?: return false
        if (st.queue.size <= 1) return false
        val nextItem = if (st.shuffleEnabled) {
            val recentSet = shuffleHistory.takeLast(minOf(6, st.queue.size / 2)).toSet()
            val candidates = st.queue.filter { it.id != current.id && it.id !in recentSet }
                .ifEmpty { st.queue.filter { it.id != current.id } }
            candidates.randomOrNull() ?: current
        } else {
            val idx = st.queue.indexOfFirst { it.id == current.id }
            if (idx < 0) st.queue.first()
            else if (idx + 1 < st.queue.size) st.queue[idx + 1]
            else if (autoWrap) st.queue.first() else return false
        }
        playMedia(
            item = nextItem,
            queue = st.queue,
            openFullVideo = st.isFullVideoOpen,
            openSonicPlayer = st.isSonicPlayerOpen,
            autoResume = false,
            fromSkip = true
        )
        return true
    }

    fun skipPrevious() {
        if (exoPlayer.currentPosition > 4_000L) {
            seekTo(0L)
            return
        }
        val st = _state.value
        val current = st.currentItem ?: return
        if (st.queue.size <= 1) return

        val prevFromHistory = if (st.shuffleEnabled && shuffleHistory.isNotEmpty()) {
            val lastId = shuffleHistory.removeLast()
            st.queue.firstOrNull { it.id == lastId }
        } else null

        val prevItem = prevFromHistory ?: run {
            val idx = st.queue.indexOfFirst { it.id == current.id }
            if (idx <= 0) st.queue.last() else st.queue[idx - 1]
        }
        playMedia(
            item = prevItem,
            queue = st.queue,
            openFullVideo = st.isFullVideoOpen,
            openSonicPlayer = st.isSonicPlayerOpen,
            autoResume = false,
            fromSkip = false
        )
    }

    fun toggleLoopAB() {
        val pos = exoPlayer.currentPosition
        val st = _state.value
        when {
            st.loopPointAMs == null -> _state.update { it.copy(loopPointAMs = pos, loopPointBMs = null) }
            st.loopPointBMs == null && pos > st.loopPointAMs + 500L -> _state.update { it.copy(loopPointBMs = pos) }
            else -> _state.update { it.copy(loopPointAMs = null, loopPointBMs = null) }
        }
    }

    fun setSubtitles(cues: List<SubtitleCue>) {
        _state.update {
            it.copy(
                subtitleCues = cues,
                subtitleEnabled = true,
                subtitleOffsetMs = 0L,
                activeSubtitleText = findSubtitleAt(exoPlayer.currentPosition, cues, 0L)
            )
        }
    }

    fun toggleSubtitles() {
        _state.update {
            val enabled = !it.subtitleEnabled
            it.copy(
                subtitleEnabled = enabled,
                activeSubtitleText = if (enabled) findSubtitleAt(it.currentPositionMs, it.subtitleCues, it.subtitleOffsetMs) else null
            )
        }
    }

    fun setSubtitleFontSize(sizeSp: Float) {
        _state.update { it.copy(subtitleFontSizeSp = sizeSp.coerceIn(13f, 28f)) }
    }

    fun adjustSubtitleOffset(deltaMs: Long) {
        _state.update {
            val next = (it.subtitleOffsetMs + deltaMs).coerceIn(-10_000L, 10_000L)
            it.copy(
                subtitleOffsetMs = next,
                activeSubtitleText = findSubtitleAt(it.currentPositionMs, it.subtitleCues, next)
            )
        }
    }

    fun resetSubtitleOffset() {
        _state.update {
            it.copy(
                subtitleOffsetMs = 0L,
                activeSubtitleText = findSubtitleAt(it.currentPositionMs, it.subtitleCues, 0L)
            )
        }
    }

    fun selectAudioTrack(option: AudioTrackOption) {
        val group = exoPlayer.currentTracks.groups.getOrNull(option.groupIndex) ?: return
        val override = TrackSelectionOverride(group.mediaTrackGroup, listOf(option.trackIndex))
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setOverrideForType(override)
            .build()
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    /**
     * Sleep timer with gentle 10-second volume fade-out so playback never cuts abruptly.
     */
    fun setSleepTimerMinutes(minutes: Int) {
        sleepJob?.cancel()
        if (!_state.value.isMuted) exoPlayer.volume = 1f
        if (minutes <= 0) {
            _state.update { it.copy(sleepTimerRemainingSec = 0) }
            return
        }
        val totalSec = minutes * 60
        _state.update { it.copy(sleepTimerRemainingSec = totalSec) }
        sleepJob = scope.launch {
            var remaining = totalSec
            while (remaining > 0) {
                delay(1000L)
                remaining--
                if (!_state.value.isMuted && remaining in 1..10) {
                    exoPlayer.volume = (remaining / 10f).coerceIn(0.05f, 1f)
                }
                _state.update { it.copy(sleepTimerRemainingSec = remaining) }
            }
            pause()
            if (!_state.value.isMuted) exoPlayer.volume = 1f
        }
    }

    fun updateEq(enabled: Boolean, presetId: String, bands: List<Float>, bassBoost: Float) {
        _state.update {
            it.copy(
                eqEnabled = enabled,
                eqPresetId = presetId,
                eqBands = bands,
                bassBoost = bassBoost.coerceIn(0f, 1f)
            )
        }
        applyAudioEffects()
    }

    private fun findSubtitleAt(
        posMs: Long,
        cues: List<SubtitleCue> = _state.value.subtitleCues,
        offsetMs: Long = _state.value.subtitleOffsetMs
    ): String? {
        if (!_state.value.subtitleEnabled || cues.isEmpty()) return null
        val adjusted = (posMs - offsetMs).coerceAtLeast(0L)
        return cues.firstOrNull { adjusted in it.startMs..it.endMs }?.text
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (true) {
                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration.takeIf { it > 0L } ?: _state.value.durationMs
                val st = _state.value

                // A-B Loop enforcement
                if (st.loopPointAMs != null && st.loopPointBMs != null && pos >= st.loopPointBMs) {
                    exoPlayer.seekTo(st.loopPointAMs)
                }

                // Gentle Crossfade fade-out before natural track end for music
                val cur = st.currentItem
                val fadeMs = st.crossfadeSeconds * 1000L
                if (cur != null && cur.isAudioLike && fadeMs > 0L && st.queue.size > 1 &&
                    st.repeatMode != RepeatModeOption.ONE && dur > fadeMs + 4_000L &&
                    exoPlayer.isPlaying && crossfadeTriggeredForId != cur.id &&
                    pos >= dur - fadeMs
                ) {
                    crossfadeTriggeredForId = cur.id
                    skipNext(autoWrap = st.repeatMode == RepeatModeOption.ALL)
                }

                _state.update {
                    it.copy(
                        currentPositionMs = pos,
                        durationMs = dur,
                        activeSubtitleText = findSubtitleAt(pos, it.subtitleCues),
                        activeLyricIndex = LrcLyricsParser.activeLineIndex(it.lrcLines, pos, it.lyricsOffsetMs)
                    )
                }

                val now = System.currentTimeMillis()
                if (exoPlayer.isPlaying && now - lastSavedTick > 4_000L) {
                    lastSavedTick = now
                    saveProgressNow()
                }
                delay(220L)
            }
        }
    }

    private fun saveProgressNow() {
        val current = _state.value.currentItem ?: return
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        if (current.id > 0L) {
            scope.launch(Dispatchers.IO) {
                onPersistProgress(current.id, pos)
            }
        }
    }

    fun release() {
        saveProgressNow()
        tickerJob?.cancel()
        sleepJob?.cancel()
        fadeJob?.cancel()
        runCatching { equalizer?.release() }
        runCatching { bassBoostFx?.release() }
        runCatching { reverbFx?.release() }
        runCatching { virtualizerFx?.release() }
        exoPlayer.removeListener(listener)
        if (PlayXoSessionBridge.activePlayer === exoPlayer) {
            PlayXoSessionBridge.activePlayer = null
        }
        exoPlayer.release()
        scope.cancel()
    }
}
