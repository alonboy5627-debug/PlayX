package com.example

import android.Manifest
import android.app.PictureInPictureParams
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MediaItemEntity
import com.example.ui.PlayXoTab
import com.example.ui.PlayXoViewModel
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.ImportMediaChooserSheet
import com.example.ui.components.MediaActionBottomSheet
import com.example.ui.components.PlayXoBottomNavBar
import com.example.ui.components.PlayXoMiniPlayerBar
import com.example.ui.components.SearchOverlaySheet
import com.example.ui.components.StreamUrlDialog
import com.example.ui.i18n.PlayXoStrings
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MeScreen
import com.example.ui.screens.MusicScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.PlayXoTheme
import com.example.ui.theme.TextPrimary

class MainActivity : ComponentActivity() {

    private val viewModel: PlayXoViewModel by viewModels()
    private var isInPipModeState by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            PlayXoTheme {
                PlayXoAppRoot(
                    viewModel = viewModel,
                    isInPipMode = isInPipModeState,
                    onEnterPip = { enterPlayXoPip() }
                )
            }
        }
    }

    private fun enterPlayXoPip() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            runCatching { enterPictureInPictureMode(params) }
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipModeState = isInPictureInPictureMode
    }
}

@Composable
private fun PlayXoAppRoot(
    viewModel: PlayXoViewModel,
    isInPipMode: Boolean,
    onEnterPip: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val videos by viewModel.videos.collectAsStateWithLifecycle()
    val audioTracks by viewModel.audioTracks.collectAsStateWithLifecycle()
    val privateItems by viewModel.privateItems.collectAsStateWithLifecycle()
    val streams by viewModel.streams.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val allPublicMedia by viewModel.allPublicMedia.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val playlistRefs by viewModel.playlistRefs.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val isVaultUnlocked by viewModel.isVaultUnlocked.collectAsStateWithLifecycle()
    val showVault by viewModel.showVault.collectAsStateWithLifecycle()
    val showSettings by viewModel.showSettings.collectAsStateWithLifecycle()
    val showStreamDialog by viewModel.showStreamDialog.collectAsStateWithLifecycle()
    val showSearchSheet by viewModel.showSearchSheet.collectAsStateWithLifecycle()
    val showImportSheet by viewModel.showImportSheet.collectAsStateWithLifecycle()
    val isImporting by viewModel.isImporting.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val hasMediaPermission by viewModel.hasMediaPermission.collectAsStateWithLifecycle()
    val cacheSizeBytes by viewModel.cacheSizeBytes.collectAsStateWithLifecycle()
    val conversionStatus by viewModel.conversionStatus.collectAsStateWithLifecycle()
    val trimStatus by viewModel.trimStatus.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val strings = remember(prefs.languageCode) { PlayXoStrings(isBn = prefs.languageCode == "bn") }
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    var actionItem by remember { mutableStateOf<MediaItemEntity?>(null) }
    var playlistTargetItem by remember { mutableStateOf<MediaItemEntity?>(null) }

    val mediaPermissions = remember {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO
            )
            else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    val requestMediaPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val anyGranted = results.values.any { it }
        viewModel.onMediaPermissionResult(anyGranted)
    }

    // Universal */* file picker so MP4/MKV/FLV/MP3/M4A/Downloads NEVER show empty!
    val browseAnyMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        viewModel.importVideos(uris, filterByMediaExt = true)
    }

    val browseAudioFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        viewModel.importAudio(uris, filterByMediaExt = true)
    }

    val pickGalleryVideosLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 30)
    ) { uris ->
        viewModel.importVideos(uris, filterByMediaExt = false)
    }

    val pickPrivateVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.importVideoToVault(it) }
    }

    val pickFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        treeUri?.let { viewModel.importFolder(it) }
    }

    val pickSubtitleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.loadSubtitleFile(it) }
    }

    // Auto-prompt media permission once on first launch so device videos & music populate automatically
    LaunchedEffect(hasMediaPermission, prefs.hasPromptedPermission) {
        if (!hasMediaPermission && !prefs.hasPromptedPermission) {
            viewModel.markPermissionPrompted()
            requestMediaPermissionsLauncher.launch(mediaPermissions)
        }
    }

    // Auto-rescan whenever user returns to PlayXo
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionAndAutoScan(showToast = false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (currentTab != PlayXoTab.VIDEO && !playbackState.isFullVideoOpen && !showSettings && !showVault) {
        BackHandler { viewModel.selectTab(PlayXoTab.VIDEO) }
    }

    val hasMiniBar = playbackState.currentItem != null && !playbackState.isFullVideoOpen
    val bottomContentPad = if (hasMiniBar) 174.dp else 106.dp
    val totalMediaBytes = remember(videos, audioTracks) {
        videos.sumOf { it.sizeBytes } + audioTracks.sumOf { it.sizeBytes }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (hasMiniBar) 156.dp else 86.dp)
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = ObsidianElevated,
                        contentColor = TextPrimary
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
            ) {
                when (currentTab) {
                    PlayXoTab.VIDEO -> HomeScreen(
                        strings = strings,
                        videos = videos,
                        audioTracks = audioTracks,
                        playlists = playlists,
                        playlistRefs = playlistRefs,
                        privateCount = privateItems.size,
                        recentlyPlayed = recentlyPlayed,
                        hasMediaPermission = hasMediaPermission,
                        isScanning = isScanning,
                        isGridView = prefs.isGridView,
                        sortOption = prefs.sortOption,
                        onRequestAutoScan = { requestMediaPermissionsLauncher.launch(mediaPermissions) },
                        onRescanMedia = { viewModel.autoScanDeviceMedia(showToastIfEmpty = true) },
                        onToggleGrid = { viewModel.setGridView(!prefs.isGridView) },
                        onSortChange = { viewModel.setSortOption(it) },
                        onOpenImportSheet = { viewModel.setShowImportSheet(true) },
                        onBrowseFiles = { browseAnyMediaLauncher.launch(arrayOf("*/*")) },
                        onOpenStreamDialog = { viewModel.setShowStreamDialog(true) },
                        onOpenSearch = { viewModel.setShowSearchSheet(true) },
                        onOpenVault = { viewModel.setShowVault(true) },
                        onNavigateTab = { viewModel.selectTab(it) },
                        onPlayMedia = { item, queue -> viewModel.playMedia(item, queue, openFullVideo = true) },
                        onMoreMedia = { actionItem = it },
                        onCreatePlaylist = { name, isVid -> viewModel.createPlaylist(name, isVid) },
                        onDeletePlaylist = { viewModel.deletePlaylist(it) },
                        bottomContentPadding = bottomContentPad
                    )
                    PlayXoTab.MUSIC -> MusicScreen(
                        strings = strings,
                        tracks = audioTracks,
                        playlists = playlists,
                        playlistRefs = playlistRefs,
                        playbackState = playbackState,
                        hasMediaPermission = hasMediaPermission,
                        onRequestAutoScan = { requestMediaPermissionsLauncher.launch(mediaPermissions) },
                        onRescanMedia = { viewModel.autoScanDeviceMedia(showToastIfEmpty = true) },
                        onOpenSearch = { viewModel.setShowSearchSheet(true) },
                        onBrowseAudioFiles = { browseAudioFilesLauncher.launch(arrayOf("*/*")) },
                        onPlayTrack = { track, queue -> viewModel.playMedia(track, queue, openFullVideo = false) },
                        onTogglePlay = { viewModel.playerController.togglePlayPause() },
                        onSeek = { viewModel.playerController.seekTo(it) },
                        onNext = { viewModel.playerController.skipNext() },
                        onPrev = { viewModel.playerController.skipPrevious() },
                        onToggleShuffle = { viewModel.playerController.toggleShuffle() },
                        onCycleRepeat = { viewModel.playerController.cycleRepeatMode() },
                        onMoreTrack = { actionItem = it },
                        onCreatePlaylist = { name, isVid -> viewModel.createPlaylist(name, isVid) },
                        onDeletePlaylist = { viewModel.deletePlaylist(it) },
                        bottomContentPadding = bottomContentPad
                    )
                    PlayXoTab.TOOLS -> ToolsScreen(
                        strings = strings,
                        videos = videos,
                        audioCount = audioTracks.size,
                        privateCount = privateItems.size,
                        cacheSizeBytes = cacheSizeBytes,
                        streams = streams,
                        playbackState = playbackState,
                        conversionStatus = conversionStatus,
                        trimStatus = trimStatus,
                        isScanning = isScanning,
                        hasMediaPermission = hasMediaPermission,
                        onRequestAutoScan = { requestMediaPermissionsLauncher.launch(mediaPermissions) },
                        onRescanMedia = { viewModel.autoScanDeviceMedia(showToastIfEmpty = true) },
                        onConvertVideo = { viewModel.convertVideoToAudio(it) },
                        onTrimVideo = { vid, start, end -> viewModel.trimVideo(vid, start, end) },
                        onOpenStreamDialog = { viewModel.setShowStreamDialog(true) },
                        onPlayStream = { viewModel.playMedia(it, queue = listOf(it), openFullVideo = true) },
                        onSetSleepTimer = { viewModel.playerController.setSleepTimerMinutes(it) },
                        onClearCache = { viewModel.clearCache() },
                        onClearHistory = { viewModel.clearHistory() },
                        onOpenVault = { viewModel.setShowVault(true) },
                        onNavigateTab = { viewModel.selectTab(it) },
                        bottomContentPadding = bottomContentPad
                    )
                    PlayXoTab.ME -> MeScreen(
                        strings = strings,
                        prefs = prefs,
                        videoCount = videos.size,
                        audioCount = audioTracks.size,
                        playlistCount = playlists.size,
                        privateCount = privateItems.size,
                        recentCount = recentlyPlayed.size,
                        totalMediaBytes = totalMediaBytes,
                        cacheSizeBytes = cacheSizeBytes,
                        hasMediaPermission = hasMediaPermission,
                        onRequestAutoScan = { requestMediaPermissionsLauncher.launch(mediaPermissions) },
                        onRescanMedia = { viewModel.autoScanDeviceMedia(showToastIfEmpty = true) },
                        onOpenVault = { viewModel.setShowVault(true) },
                        onOpenSettings = { viewModel.setShowSettings(true) },
                        onOpenStream = { viewModel.setShowStreamDialog(true) },
                        onOpenBrowseFiles = { browseAnyMediaLauncher.launch(arrayOf("*/*")) },
                        onNavigateTab = { viewModel.selectTab(it) },
                        onLanguageToggle = { viewModel.setLanguage(it) },
                        onClearCache = { viewModel.clearCache() },
                        onClearHistory = { viewModel.clearHistory() },
                        bottomContentPadding = bottomContentPad
                    )
                }

                if (isImporting || isScanning) {
                    LinearProgressIndicator(
                        color = ElectricCyan,
                        trackColor = Color.Transparent,
                        modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter)
                    )
                }
            }
        }

        // Persistent Mini Player + 4-Tab PLAYit Glass Pill Navigation
        if (!playbackState.isFullVideoOpen && !showSettings && !showVault) {
            Column(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            ) {
                AnimatedVisibility(
                    visible = hasMiniBar,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut()
                ) {
                    Column {
                        PlayXoMiniPlayerBar(
                            state = playbackState,
                            onOpenFull = {
                                val current = playbackState.currentItem
                                if (current != null && current.isVideoLike) {
                                    viewModel.playerController.setFullVideoOpen(true, backgroundAudio = false)
                                } else {
                                    viewModel.selectTab(PlayXoTab.MUSIC)
                                }
                            },
                            onTogglePlay = { viewModel.playerController.togglePlayPause() },
                            onNext = { viewModel.playerController.skipNext() },
                            onClose = { viewModel.playerController.stopAndClose() }
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                }
                PlayXoBottomNavBar(
                    currentTab = currentTab,
                    strings = strings,
                    onSelect = { viewModel.selectTab(it) }
                )
            }
        }

        // Private Folder (Vault) Full Overlay
        AnimatedVisibility(visible = showVault, enter = fadeIn(), exit = fadeOut()) {
            VaultScreen(
                strings = strings,
                hasPin = prefs.hasVaultPin,
                isUnlocked = isVaultUnlocked,
                privateItems = privateItems,
                onBack = { viewModel.setShowVault(false) },
                onSetupPin = { viewModel.setupVaultPin(it) },
                onUnlockPin = { viewModel.unlockVault(it) },
                onLockVault = { viewModel.lockVault() },
                onAddPrivateVideo = {
                    pickPrivateVideoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                },
                onPlayPrivate = { viewModel.playMedia(it, queue = privateItems, openFullVideo = true) },
                onMorePrivate = { actionItem = it },
                bottomContentPadding = 28.dp
            )
        }

        // Settings Full Overlay
        AnimatedVisibility(visible = showSettings, enter = fadeIn(), exit = fadeOut()) {
            SettingsScreen(
                strings = strings,
                prefs = prefs,
                onBack = { viewModel.setShowSettings(false) },
                onLanguageChange = { viewModel.setLanguage(it) },
                onSpeedChange = { viewModel.setDefaultSpeed(it) },
                onAutoResumeChange = { viewModel.setAutoResume(it) },
                onClearHistory = { viewModel.clearHistory() },
                onClearCache = { viewModel.clearCache() },
                onResetPin = { viewModel.setupVaultPin(it) }
            )
        }

        // Full-Screen Gesture Video Player Overlay
        AnimatedVisibility(
            visible = playbackState.isFullVideoOpen && playbackState.currentItem != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            VideoPlayerScreen(
                exoPlayer = viewModel.playerController.exoPlayer,
                strings = strings,
                state = playbackState,
                conversionStatus = conversionStatus,
                isInPipMode = isInPipMode,
                onClose = { viewModel.playerController.stopAndClose() },
                onBackgroundAudio = { viewModel.playerController.setFullVideoOpen(false, backgroundAudio = true) },
                onEnterPip = onEnterPip,
                onTogglePlay = { viewModel.playerController.togglePlayPause() },
                onSkipPrevious = { viewModel.playerController.skipPrevious() },
                onSkipNext = { viewModel.playerController.skipNext() },
                onSeekTo = { viewModel.playerController.seekTo(it) },
                onSeekBy = { viewModel.playerController.seekBy(it) },
                onSpeedChange = { viewModel.playerController.setPlaybackSpeed(it) },
                onCycleAspect = { viewModel.playerController.cycleAspectMode() },
                onToggleMute = { viewModel.playerController.toggleMute() },
                onToggleMirror = { viewModel.playerController.toggleMirror() },
                onNightModeChange = { enabled, intensity -> viewModel.playerController.setNightMode(enabled, intensity) },
                onSelectEqPreset = { viewModel.selectEqPreset(it) },
                onUpdateEq = { en, id, bands, bass -> viewModel.applyEq(en, id, bands, bass) },
                onToggleLoopAB = { viewModel.playerController.toggleLoopAB() },
                onCycleRepeat = { viewModel.playerController.cycleRepeatMode() },
                onPickSubtitle = { pickSubtitleLauncher.launch(arrayOf("*/*")) },
                onToggleSubtitle = { viewModel.playerController.toggleSubtitles() },
                onSubtitleSizeChange = { viewModel.playerController.setSubtitleFontSize(it) },
                onSubtitleOffsetDelta = { viewModel.playerController.adjustSubtitleOffset(it) },
                onSubtitleOffsetReset = { viewModel.playerController.resetSubtitleOffset() },
                onSelectAudioTrack = { viewModel.playerController.selectAudioTrack(it) },
                onScreenshot = {
                    playbackState.currentItem?.let { current ->
                        viewModel.captureScreenshot(current, playbackState.currentPositionMs)
                    }
                },
                onShare = {
                    playbackState.currentItem?.let { current ->
                        viewModel.shareMedia(context, current)
                    }
                },
                onSleepTimer = { viewModel.playerController.setSleepTimerMinutes(it) },
                onExtractAudio = { viewModel.convertVideoToAudio(it) },
                onClearError = { viewModel.playerController.clearError() }
            )
        }
    }

    // Sheets & Dialogs
    if (showImportSheet) {
        ImportMediaChooserSheet(
            strings = strings,
            hasMediaPermission = hasMediaPermission,
            onDismiss = { viewModel.setShowImportSheet(false) },
            onAutoScan = {
                if (hasMediaPermission) viewModel.autoScanDeviceMedia(showToastIfEmpty = true)
                else requestMediaPermissionsLauncher.launch(mediaPermissions)
            },
            onBrowseAnyFiles = { browseAnyMediaLauncher.launch(arrayOf("*/*")) },
            onGalleryVideos = {
                pickGalleryVideosLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            },
            onPickFolder = { pickFolderLauncher.launch(null) },
            onPlayStream = { viewModel.setShowStreamDialog(true) }
        )
    }

    actionItem?.let { item ->
        MediaActionBottomSheet(
            item = item,
            onDismiss = { actionItem = null },
            onPlay = { viewModel.playMedia(item) },
            onPlayAsAudio = { viewModel.playMedia(item, listOf(item), openFullVideo = false) },
            onToggleFavorite = { viewModel.toggleFavorite(item) },
            onAddToPlaylist = { playlistTargetItem = item },
            onConvertToAudio = { viewModel.convertVideoToAudio(item) },
            onToggleVault = {
                if (item.isPrivate) viewModel.restoreFromVault(item)
                else viewModel.moveToVault(item)
            },
            onRename = { newTitle -> viewModel.renameMedia(item, newTitle) },
            onShare = { viewModel.shareMedia(context, item) },
            onDelete = { viewModel.deleteMedia(item) }
        )
    }

    playlistTargetItem?.let { target ->
        AddToPlaylistSheet(
            item = target,
            playlists = playlists,
            onDismiss = { playlistTargetItem = null },
            onSelectPlaylist = { plId -> viewModel.addItemToPlaylist(plId, target.id) },
            onCreateNew = { name -> viewModel.createPlaylist(name, target.isVideoLike) }
        )
    }

    if (showStreamDialog) {
        StreamUrlDialog(
            onDismiss = { viewModel.setShowStreamDialog(false) },
            onPlayStream = { url, title -> viewModel.playStreamUrl(url, title) }
        )
    }

    if (showSearchSheet) {
        SearchOverlaySheet(
            allMedia = allPublicMedia,
            strings = strings,
            onDismiss = { viewModel.setShowSearchSheet(false) },
            onPlay = { viewModel.playMedia(it) }
        )
    }
}
