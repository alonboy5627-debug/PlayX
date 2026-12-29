package com.example.player

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.AspectMode
import com.example.data.EqPreset
import com.example.data.MediaItemEntity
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
    val isFullVideoOpen: Boolean = false,
    val backgroundAudioOnly: Boolean = false,
    val isMuted: Boolean = false,
    val isMirrored: Boolean = false,
    val nightModeEnabled: Boolean = false,
    val nightModeIntensity: Float = 0.45f
)

@OptIn(UnstableApi::class)
class PlayerController(
    context: Context,
    private val onPersistProgress: suspend (Long, Long) -> Unit
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(appContext)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            true
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var equalizer: Equalizer? = null
    private var bassBoostFx: BassBoost? = null
    private var tickerJob: Job? = null
    private var sleepJob: Job? = null
    private var lastSavedTick = 0L

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) startTicker() else saveProgressNow()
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
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = error.localizedMessage ?: "Unable to play this media format."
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
        exoPlayer.addListener(listener)
    }

    private fun attachAudioEffects() {
        val sessionId = exoPlayer.audioSessionId
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId <= 0) return
        runCatching {
            equalizer?.release()
            equalizer = Equalizer(0, sessionId)
            bassBoostFx?.release()
            bassBoostFx = BassBoost(0, sessionId)
            applyEqToHardware()
        }
    }

    private fun applyEqToHardware() {
        val st = _state.value
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = st.eqEnabled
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
                bb.enabled = st.eqEnabled && st.bassBoost > 0.02f
                bb.setStrength((st.bassBoost.coerceIn(0f, 1f) * 1000f).toInt().toShort())
            }
        }
    }

    fun playMedia(
        item: MediaItemEntity,
        queue: List<MediaItemEntity> = listOf(item),
        openFullVideo: Boolean = item.isVideoLike,
        autoResume: Boolean = true,
        defaultSpeed: Float = _state.value.playbackSpeed
    ) {
        val startPos = if (autoResume && item.lastPositionMs > 3_000L &&
            (item.durationMs <= 0L || item.lastPositionMs < item.durationMs - 5_000L)
        ) item.lastPositionMs else 0L

        _state.update {
            it.copy(
                currentItem = item,
                queue = queue.ifEmpty { listOf(item) },
                durationMs = item.durationMs,
                currentPositionMs = startPos,
                errorMessage = null,
                playbackSpeed = defaultSpeed,
                loopPointAMs = null,
                loopPointBMs = null,
                subtitleCues = emptyList(),
                activeSubtitleText = null,
                isFullVideoOpen = openFullVideo,
                backgroundAudioOnly = false
            )
        }

        val mediaItem = MediaItem.Builder()
            .setUri(Uri.parse(item.uriString))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(item.title)
                    .setArtist(item.artist.ifBlank { item.folderName })
                    .build()
            )
            .build()

        exoPlayer.setMediaItem(mediaItem, startPos)
        exoPlayer.setPlaybackSpeed(defaultSpeed)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
        startTicker()
    }

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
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
        _state.update { it.copy(currentPositionMs = target, activeSubtitleText = findSubtitleAt(target)) }
    }

    fun seekBy(deltaMs: Long) {
        seekTo(exoPlayer.currentPosition + deltaMs)
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 3.0f)
        exoPlayer.setPlaybackSpeed(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun cycleRepeatMode() {
        val next = when (_state.value.repeatMode) {
            RepeatModeOption.OFF -> RepeatModeOption.ALL
            RepeatModeOption.ALL -> RepeatModeOption.ONE
            RepeatModeOption.ONE -> RepeatModeOption.OFF
        }
        _state.update { it.copy(repeatMode = next) }
    }

    fun toggleShuffle() {
        _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun cycleAspectMode() {
        val values = AspectMode.entries
        val next = values[(values.indexOf(_state.value.aspectMode) + 1) % values.size]
        _state.update { it.copy(aspectMode = next) }
    }

    fun setFullVideoOpen(open: Boolean, backgroundAudio: Boolean = false) {
        _state.update { it.copy(isFullVideoOpen = open, backgroundAudioOnly = backgroundAudio) }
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

    fun stopAndClose() {
        saveProgressNow()
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        sleepJob?.cancel()
        _state.update {
            it.copy(
                currentItem = null,
                isPlaying = false,
                currentPositionMs = 0L,
                durationMs = 0L,
                isFullVideoOpen = false,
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
            st.queue.filter { it.id != current.id }.randomOrNull() ?: current
        } else {
            val idx = st.queue.indexOfFirst { it.id == current.id }
            if (idx < 0) st.queue.first()
            else if (idx + 1 < st.queue.size) st.queue[idx + 1]
            else if (autoWrap) st.queue.first() else return false
        }
        playMedia(nextItem, st.queue, openFullVideo = st.isFullVideoOpen, autoResume = false)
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
        val idx = st.queue.indexOfFirst { it.id == current.id }
        val prevItem = if (idx <= 0) st.queue.last() else st.queue[idx - 1]
        playMedia(prevItem, st.queue, openFullVideo = st.isFullVideoOpen, autoResume = false)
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

    fun setSleepTimerMinutes(minutes: Int) {
        sleepJob?.cancel()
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
                _state.update { it.copy(sleepTimerRemainingSec = remaining) }
            }
            pause()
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
        applyEqToHardware()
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

                _state.update {
                    it.copy(
                        currentPositionMs = pos,
                        durationMs = dur,
                        activeSubtitleText = findSubtitleAt(pos, it.subtitleCues)
                    )
                }

                val now = System.currentTimeMillis()
                if (exoPlayer.isPlaying && now - lastSavedTick > 4_000L) {
                    lastSavedTick = now
                    saveProgressNow()
                }
                delay(250L)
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
        runCatching { equalizer?.release() }
        runCatching { bassBoostFx?.release() }
        exoPlayer.removeListener(listener)
        exoPlayer.release()
        scope.cancel()
    }
}
