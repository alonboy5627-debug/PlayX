package com.example.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.EqPreset
import com.example.data.MediaItemEntity
import com.example.data.MediaMetaHelper
import com.example.data.PlayXoDatabase
import com.example.data.PlayXoPreferences
import com.example.data.PlayXoRepository
import com.example.data.PlaylistEntity
import com.example.data.PlaylistItemCrossRef
import com.example.data.PreferencesRepository
import com.example.data.SortOption
import com.example.player.PlaybackUiState
import com.example.player.PlayerController
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PlayXoTab {
    VIDEO, MUSIC, TOOLS, ME
}

data class ConversionStatus(
    val isRunning: Boolean = false,
    val progress: Float = 0f,
    val sourceTitle: String = ""
)

class PlayXoViewModel(application: Application) : AndroidViewModel(application) {

    private val database = PlayXoDatabase.getInstance(application)
    private val repository = PlayXoRepository(application, database.dao())
    val prefsRepo = PreferencesRepository(application)

    val playerController = PlayerController(
        context = application,
        onPersistProgress = { id, pos -> repository.updateProgress(id, pos) },
        onTrackStarted = { id -> repository.incrementPlayCount(id) },
        onLoadLyrics = { item -> repository.loadLyricsForItem(item) },
        onShuffleChanged = { enabled -> prefsRepo.setShuffleEnabled(enabled) },
        onRepeatChanged = { mode -> prefsRepo.setRepeatMode(mode) },
        onVibeChanged = { vibe -> prefsRepo.setMusicVibe(vibe.id) }
    )

    val playbackState: StateFlow<PlaybackUiState> = playerController.state

    val preferences: StateFlow<PlayXoPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayXoPreferences())

    val videos: StateFlow<List<MediaItemEntity>> = repository.publicVideos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val audioTracks: StateFlow<List<MediaItemEntity>> = repository.audioTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val privateItems: StateFlow<List<MediaItemEntity>> = repository.privateItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val streams: StateFlow<List<MediaItemEntity>> = repository.streams
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyPlayed: StateFlow<List<MediaItemEntity>> = repository.recentlyPlayed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPublicMedia: StateFlow<List<MediaItemEntity>> = repository.allPublicMedia
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<PlaylistEntity>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlistRefs: StateFlow<List<PlaylistItemCrossRef>> = repository.playlistRefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentTab = MutableStateFlow(PlayXoTab.VIDEO)
    val currentTab: StateFlow<PlayXoTab> = _currentTab.asStateFlow()

    private val _isVaultUnlocked = MutableStateFlow(false)
    val isVaultUnlocked: StateFlow<Boolean> = _isVaultUnlocked.asStateFlow()

    private val _showVault = MutableStateFlow(false)
    val showVault: StateFlow<Boolean> = _showVault.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    private val _showStreamDialog = MutableStateFlow(false)
    val showStreamDialog: StateFlow<Boolean> = _showStreamDialog.asStateFlow()

    private val _showSearchSheet = MutableStateFlow(false)
    val showSearchSheet: StateFlow<Boolean> = _showSearchSheet.asStateFlow()

    private val _showImportSheet = MutableStateFlow(false)
    val showImportSheet: StateFlow<Boolean> = _showImportSheet.asStateFlow()

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _hasMediaPermission = MutableStateFlow(checkMediaPermissionGranted(application))
    val hasMediaPermission: StateFlow<Boolean> = _hasMediaPermission.asStateFlow()

    private val _cacheSizeBytes = MutableStateFlow(MediaMetaHelper.getThumbnailCacheSizeBytes(application))
    val cacheSizeBytes: StateFlow<Long> = _cacheSizeBytes.asStateFlow()

    private val _conversionStatus = MutableStateFlow(ConversionStatus())
    val conversionStatus: StateFlow<ConversionStatus> = _conversionStatus.asStateFlow()

    private val _trimStatus = MutableStateFlow(ConversionStatus())
    val trimStatus: StateFlow<ConversionStatus> = _trimStatus.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>()
    val toastMessage = _toastMessage.asSharedFlow()

    init {
        viewModelScope.launch {
            val saved = prefsRepo.preferencesFlow.first()
            playerController.updateEq(saved.eqEnabled, saved.eqPresetId, saved.eqBands, saved.bassBoost)
            playerController.hydratePreferences(
                shuffleEnabled = saved.shuffleEnabled,
                repeatMode = saved.repeatMode,
                crossfadeSeconds = saved.crossfadeSeconds,
                musicVibe = com.example.data.MusicVibe.fromId(saved.musicVibeId)
            )
            playerController.setPlaybackSpeed(saved.defaultSpeed)
            if (_hasMediaPermission.value) {
                autoScanDeviceMedia(showToastIfEmpty = false)
            }
        }
    }

    fun checkMediaPermissionGranted(app: Application = getApplication()): Boolean {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
                ContextCompat.checkSelfPermission(app, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(app, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(app, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                ContextCompat.checkSelfPermission(app, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(app, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
            }
            else -> {
                ContextCompat.checkSelfPermission(app, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
            }
        }
    }

    fun refreshPermissionAndAutoScan(showToast: Boolean = false) {
        val granted = checkMediaPermissionGranted()
        _hasMediaPermission.value = granted
        _cacheSizeBytes.value = MediaMetaHelper.getThumbnailCacheSizeBytes(getApplication())
        if (granted) {
            autoScanDeviceMedia(showToastIfEmpty = showToast)
        }
    }

    fun onMediaPermissionResult(granted: Boolean) {
        _hasMediaPermission.value = granted || checkMediaPermissionGranted()
        if (_hasMediaPermission.value) {
            autoScanDeviceMedia(showToastIfEmpty = true)
        } else {
            viewModelScope.launch {
                _toastMessage.emit("Permission denied — tap Browse Files or Add Folder to import media")
            }
        }
    }

    fun autoScanDeviceMedia(showToastIfEmpty: Boolean = true) {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            val result = repository.scanDeviceMediaStore()
            _isScanning.value = false
            _cacheSizeBytes.value = MediaMetaHelper.getThumbnailCacheSizeBytes(getApplication())
            val totalInDbV = videos.value.size
            val totalInDbA = audioTracks.value.size
            when {
                result.addedVideos > 0 || result.addedAudio > 0 -> {
                    _toastMessage.emit("Auto-added ${result.addedVideos} video(s) & ${result.addedAudio} track(s)")
                }
                showToastIfEmpty && result.errorNote != null -> {
                    _toastMessage.emit("Scan issue: ${result.errorNote}. Try Browse Files / Add Folder.")
                }
                showToastIfEmpty && totalInDbV == 0 && totalInDbA == 0 -> {
                    _toastMessage.emit("No video/audio found in device storage — use + Add / Browse Files / Folder Scan")
                }
                showToastIfEmpty -> {
                    _toastMessage.emit("Library synced ($totalInDbV videos, $totalInDbA audio)")
                }
            }
        }
    }

    fun selectTab(tab: PlayXoTab) {
        _currentTab.value = tab
    }

    fun setShowVault(show: Boolean) {
        _showVault.value = show
    }

    fun setShowImportSheet(show: Boolean) {
        _showImportSheet.value = show
    }

    fun markPermissionPrompted() {
        viewModelScope.launch { prefsRepo.setPromptedPermission(true) }
    }

    fun setShowSettings(show: Boolean) {
        _showSettings.value = show
    }

    fun setShowStreamDialog(show: Boolean) {
        _showStreamDialog.value = show
    }

    fun setShowSearchSheet(show: Boolean) {
        _showSearchSheet.value = show
    }

    fun playMedia(
        item: MediaItemEntity,
        queue: List<MediaItemEntity> = emptyList(),
        openFullVideo: Boolean = item.isVideoLike,
        openSonicPlayer: Boolean = false
    ) {
        val prefs = preferences.value
        val activeQueue = if (queue.isNotEmpty()) queue else {
            if (item.isAudioLike) audioTracks.value else videos.value
        }
        playerController.playMedia(
            item = item,
            queue = activeQueue.ifEmpty { listOf(item) },
            openFullVideo = openFullVideo,
            openSonicPlayer = openSonicPlayer,
            autoResume = prefs.autoResume,
            defaultSpeed = prefs.defaultSpeed
        )
    }

    fun importVideos(uris: List<Uri>, filterByMediaExt: Boolean = false) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isImporting.value = true
            val (v, a) = repository.importMediaUris(uris, isAudioDefault = false, filterByMediaExt = filterByMediaExt)
            _isImporting.value = false
            val msg = when {
                v > 0 && a > 0 -> "Added $v video(s) & $a audio track(s)"
                v > 0 -> "Added $v video(s) to PlayX"
                a > 0 -> "Added $a audio track(s) to Music"
                else -> "Already added or unsupported file format"
            }
            _toastMessage.emit(msg)
        }
    }

    fun importAudio(uris: List<Uri>, filterByMediaExt: Boolean = false) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isImporting.value = true
            val (v, a) = repository.importMediaUris(uris, isAudioDefault = true, filterByMediaExt = filterByMediaExt)
            _isImporting.value = false
            val msg = when {
                a > 0 && v > 0 -> "Added $a audio track(s) & $v video(s)"
                a > 0 -> "Added $a audio track(s) to Music"
                v > 0 -> "Added $v video(s) to Video"
                else -> "Already added or unsupported file format"
            }
            _toastMessage.emit(msg)
        }
    }

    fun importFolder(treeUri: Uri) {
        viewModelScope.launch {
            _isImporting.value = true
            val count = repository.importFolderTree(treeUri)
            _isImporting.value = false
            _toastMessage.emit(if (count > 0) "Scanned & added $count media file(s)" else "No new video/audio files found in folder")
        }
    }

    fun playStreamUrl(url: String, title: String) {
        val trimmed = url.trim()
        if (!trimmed.startsWith("http://", true) && !trimmed.startsWith("https://", true) && !trimmed.startsWith("rtsp://", true)) {
            viewModelScope.launch { _toastMessage.emit("Please enter a valid http:// or https:// stream URL") }
            return
        }
        viewModelScope.launch {
            val streamItem = repository.addOrGetStream(trimmed, title)
            _showStreamDialog.value = false
            playMedia(streamItem, queue = listOf(streamItem), openFullVideo = true)
        }
    }

    fun loadSubtitleFile(uri: Uri) {
        viewModelScope.launch {
            val cues = repository.readSubtitleText(uri)
            if (cues.isEmpty()) {
                _toastMessage.emit("Could not read valid .srt subtitle cues")
            } else {
                playerController.setSubtitles(cues)
                _toastMessage.emit("Loaded ${cues.size} subtitle line(s)")
            }
        }
    }

    fun toggleFavorite(item: MediaItemEntity) {
        viewModelScope.launch { repository.toggleFavorite(item) }
    }

    fun deleteMedia(item: MediaItemEntity) {
        viewModelScope.launch {
            if (playbackState.value.currentItem?.id == item.id) {
                playerController.stopAndClose()
            }
            repository.deleteMedia(item)
            _toastMessage.emit("Removed \"${item.title}\"")
        }
    }

    fun moveToVault(item: MediaItemEntity) {
        viewModelScope.launch {
            if (!preferences.value.hasVaultPin) {
                _showVault.value = true
                _toastMessage.emit("Set up your 4-digit Private Folder PIN first")
                return@launch
            }
            val result = repository.moveToPrivateVault(item)
            result.onSuccess {
                _toastMessage.emit("Locked inside Private Vault")
            }.onFailure { err ->
                _toastMessage.emit(err.message ?: "Unable to hide this video")
            }
        }
    }

    fun importVideoToVault(uri: Uri) {
        viewModelScope.launch {
            _isImporting.value = true
            val result = repository.importUriDirectlyToVault(uri)
            _isImporting.value = false
            result.onSuccess {
                _toastMessage.emit("Hidden securely in Private Vault")
            }.onFailure { err ->
                _toastMessage.emit(err.message ?: "Failed to import into vault")
            }
        }
    }

    fun restoreFromVault(item: MediaItemEntity) {
        viewModelScope.launch {
            repository.restoreFromVault(item)
            _toastMessage.emit("Restored to public library")
        }
    }

    fun convertVideoToAudio(item: MediaItemEntity) {
        if (_conversionStatus.value.isRunning) {
            viewModelScope.launch { _toastMessage.emit("Another conversion is already running") }
            return
        }
        viewModelScope.launch {
            _conversionStatus.value = ConversionStatus(isRunning = true, progress = 0f, sourceTitle = item.title)
            val result = repository.convertVideoToAudio(item) { p ->
                _conversionStatus.value = _conversionStatus.value.copy(progress = p)
            }
            _conversionStatus.value = ConversionStatus(isRunning = false, progress = 0f, sourceTitle = "")
            result.onSuccess { audio ->
                _toastMessage.emit("Saved \"${audio.title}\" to Music → Converted")
            }.onFailure { err ->
                _toastMessage.emit(err.message ?: "Could not extract audio from this video")
            }
        }
    }

    fun trimVideo(item: MediaItemEntity, startMs: Long, endMs: Long) {
        if (_trimStatus.value.isRunning) {
            viewModelScope.launch { _toastMessage.emit("Another trim job is already running") }
            return
        }
        viewModelScope.launch {
            _trimStatus.value = ConversionStatus(isRunning = true, progress = 0f, sourceTitle = item.title)
            val result = repository.trimVideo(item, startMs, endMs) { p ->
                _trimStatus.value = _trimStatus.value.copy(progress = p)
            }
            _trimStatus.value = ConversionStatus(isRunning = false, progress = 0f, sourceTitle = "")
            result.onSuccess { clip ->
                _toastMessage.emit("Saved \"${clip.title}\" to Video → Trimmed Clips")
            }.onFailure { err ->
                _toastMessage.emit(err.message ?: "Unable to trim this video format")
            }
        }
    }

    fun renameMedia(item: MediaItemEntity, newTitle: String) {
        viewModelScope.launch {
            val updated = repository.renameMedia(item, newTitle)
            _toastMessage.emit("Renamed to \"${updated.title}\"")
        }
    }

    fun captureScreenshot(item: MediaItemEntity, positionMs: Long) {
        viewModelScope.launch {
            val result = repository.captureScreenshot(item, positionMs)
            result.onSuccess { loc ->
                _toastMessage.emit("Screenshot saved: $loc")
            }.onFailure { err ->
                _toastMessage.emit(err.message ?: "Could not capture screenshot")
            }
        }
    }

    fun shareMedia(context: android.content.Context, item: MediaItemEntity) {
        try {
            val intent = if (item.uriString.startsWith("http://", true) || item.uriString.startsWith("https://", true)) {
                android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(android.content.Intent.EXTRA_SUBJECT, item.title)
                    putExtra(android.content.Intent.EXTRA_TEXT, "${item.title}\n${item.uriString}")
                }
            } else {
                android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = item.mimeType.ifBlank { if (item.isAudioLike) "audio/*" else "video/*" }
                    putExtra(android.content.Intent.EXTRA_STREAM, Uri.parse(item.uriString))
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            val chooser = android.content.Intent.createChooser(intent, "Share ${item.title}")
            chooser.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            viewModelScope.launch {
                _toastMessage.emit("Unable to share this item directly")
            }
        }
    }

    fun createPlaylist(name: String, isVideo: Boolean) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createPlaylist(name, isVideo)
            _toastMessage.emit("Playlist \"$name\" created")
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch { repository.deletePlaylist(playlistId) }
    }

    fun addItemToPlaylist(playlistId: Long, mediaId: Long) {
        viewModelScope.launch {
            repository.addToPlaylist(playlistId, mediaId)
            _toastMessage.emit("Added to playlist")
        }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch { prefsRepo.setLanguage(code) }
    }

    fun setDefaultSpeed(speed: Float) {
        viewModelScope.launch {
            prefsRepo.setDefaultSpeed(speed)
            playerController.setPlaybackSpeed(speed)
        }
    }

    fun setAutoResume(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoResume(enabled) }
    }

    fun setGridView(isGrid: Boolean) {
        viewModelScope.launch { prefsRepo.setGridView(isGrid) }
    }

    fun setSortOption(option: SortOption) {
        viewModelScope.launch { prefsRepo.setSortOption(option) }
    }

    fun setMusicSortOption(option: com.example.data.MusicSortOption) {
        viewModelScope.launch { prefsRepo.setMusicSortOption(option) }
    }

    fun setHideShortAudio(hide: Boolean) {
        viewModelScope.launch { prefsRepo.setHideShortAudio(hide) }
    }

    fun setCrossfadeSeconds(seconds: Int) {
        playerController.setCrossfadeSeconds(seconds)
        viewModelScope.launch { prefsRepo.setCrossfadeSeconds(seconds) }
    }

    fun setMusicVibe(vibe: com.example.data.MusicVibe) {
        playerController.setMusicVibe(vibe)
    }

    fun playNextInQueue(item: MediaItemEntity) {
        playerController.playNextInQueue(item)
        viewModelScope.launch { _toastMessage.emit("Playing next: \"${item.title}\"") }
    }

    fun addToQueue(item: MediaItemEntity) {
        playerController.addToQueue(item)
        viewModelScope.launch { _toastMessage.emit("Added to Up Next: \"${item.title}\"") }
    }

    fun cleanupDuplicates() {
        viewModelScope.launch {
            val removed = repository.cleanupMissingAndDuplicates()
            val msg = if (removed > 0) "Cleaned $removed duplicate / missing item(s)" else "Library is already clean — no duplicates!"
            _toastMessage.emit(msg)
        }
    }

    fun loadLyricsFromFile(uri: Uri) {
        val current = playbackState.value.currentItem ?: return
        viewModelScope.launch {
            val raw = repository.readLyricsFile(uri)
            if (raw.isBlank()) {
                _toastMessage.emit("Selected lyrics file is empty")
            } else {
                repository.saveLyricsForItem(current.id, raw)
                playerController.applyRawLyrics(raw)
                _toastMessage.emit("Synced lyrics loaded!")
            }
        }
    }

    fun saveLyricsForCurrent(rawText: String) {
        val current = playbackState.value.currentItem ?: return
        viewModelScope.launch {
            repository.saveLyricsForItem(current.id, rawText)
            playerController.applyRawLyrics(rawText)
            _toastMessage.emit(if (rawText.isBlank()) "Lyrics cleared" else "Lyrics saved locally")
        }
    }

    fun trimAudioTrack(item: MediaItemEntity, startMs: Long, endMs: Long) {
        if (_trimStatus.value.isRunning) {
            viewModelScope.launch { _toastMessage.emit("Another trim job is already running") }
            return
        }
        viewModelScope.launch {
            _trimStatus.value = ConversionStatus(isRunning = true, progress = 0f, sourceTitle = item.title)
            val result = repository.trimAudioTrack(item, startMs, endMs) { p ->
                _trimStatus.value = _trimStatus.value.copy(progress = p)
            }
            _trimStatus.value = ConversionStatus(isRunning = false, progress = 0f, sourceTitle = "")
            result.onSuccess { clip ->
                _toastMessage.emit("Saved clip \"${clip.title}\" to Music → Music Clips")
            }.onFailure { err ->
                _toastMessage.emit(err.message ?: "Unable to trim this audio file")
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            _toastMessage.emit("Playback history cleared")
        }
    }

    fun clearCache() {
        MediaMetaHelper.clearThumbnailCache(getApplication())
        _cacheSizeBytes.value = 0L
        viewModelScope.launch { _toastMessage.emit("Thumbnail cache cleared") }
    }

    fun applyEq(enabled: Boolean, presetId: String, bands: List<Float>, bassBoost: Float) {
        playerController.updateEq(enabled, presetId, bands, bassBoost)
        viewModelScope.launch {
            prefsRepo.saveEqState(enabled, presetId, bands, bassBoost)
        }
    }

    fun selectEqPreset(preset: EqPreset) {
        applyEq(enabled = true, presetId = preset.id, bands = preset.levels, bassBoost = preset.bassBoost)
    }

    // Vault PIN handling
    suspend fun setupVaultPin(pin: String) {
        prefsRepo.saveVaultPin(pin)
        _isVaultUnlocked.value = true
        _toastMessage.emit("Vault PIN saved")
    }

    suspend fun unlockVault(pin: String): Boolean {
        val ok = prefsRepo.verifyVaultPin(pin)
        if (ok) _isVaultUnlocked.value = true
        return ok
    }

    fun lockVault() {
        _isVaultUnlocked.value = false
    }

    override fun onCleared() {
        playerController.release()
        super.onCleared()
    }
}
