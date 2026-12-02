package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.domain.model.DrumPadType
import com.example.domain.model.StemType
import com.example.ui.components.MiniPlayerBar
import com.example.ui.navigation.NajmRoute
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.AlbumsScreen
import com.example.ui.screens.AppLockGateScreen
import com.example.ui.screens.ArtistsScreen
import com.example.ui.screens.AudioSettingsScreen
import com.example.ui.screens.BeatMakerScreen
import com.example.ui.screens.BluetoothSettingsScreen
import com.example.ui.screens.DrumStudioScreen
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InternetRadioScreen
import com.example.ui.screens.KaraokeScreen
import com.example.ui.screens.LyricsScreen
import com.example.ui.screens.MusicLibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.OnlineMusicScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.PrivacySecurityScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.NajmElectricBlue
import com.example.ui.theme.NajmMutedSilver
import com.example.ui.theme.NajmNeonViolet
import com.example.ui.theme.NajmObsidian
import com.example.ui.theme.NajmSurfaceDark
import com.example.ui.viewmodel.NajmViewModel

@Composable
fun NajmApp(
    openNowPlayingOnLaunch: Boolean = false,
    viewModel: NajmViewModel = hiltViewModel(),
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val appUnlocked by viewModel.appUnlocked.collectAsStateWithLifecycle()
    val userSettings by viewModel.userSettings.collectAsStateWithLifecycle()
    val tracks by viewModel.tracks.collectAsStateWithLifecycle()
    val filteredTracks by viewModel.filteredTracks.collectAsStateWithLifecycle()
    val recentTracks by viewModel.recentTracks.collectAsStateWithLifecycle()
    val mostPlayed by viewModel.mostPlayedTracks.collectAsStateWithLifecycle()
    val favorites by viewModel.favoriteTracks.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val dspState by viewModel.dspState.collectAsStateWithLifecycle()
    val routeState by viewModel.routeState.collectAsStateWithLifecycle()
    val drumState by viewModel.drumState.collectAsStateWithLifecycle()
    val savedPatterns by viewModel.savedDrumPatterns.collectAsStateWithLifecycle()
    val radioStations by viewModel.radioStations.collectAsStateWithLifecycle()
    val stemJobs by viewModel.stemJobs.collectAsStateWithLifecycle()
    val capability by viewModel.deviceAiCapability.collectAsStateWithLifecycle()
    val isSeparating by viewModel.isSeparating.collectAsStateWithLifecycle()
    val separationProgress by viewModel.separationProgress.collectAsStateWithLifecycle()
    val separationStatus by viewModel.separationStatus.collectAsStateWithLifecycle()
    val lyrics by viewModel.currentLyrics.collectAsStateWithLifecycle()
    val karaokeState by viewModel.karaokeState.collectAsStateWithLifecycle()
    val karaokeRecordings by viewModel.karaokeRecordings.collectAsStateWithLifecycle()
    val networkStatus by viewModel.networkStatus.collectAsStateWithLifecycle()
    val hasAudioPerm by viewModel.hasAudioPermission.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    // Runtime Permission Launchers (scoped & compliant)
    val audioPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        viewModel.refreshLibrary()
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) viewModel.attachHardwareVisualizer()
    }

    val btPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshBluetoothDevices()
    }

    // SAF Launchers
    val safAudioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        viewModel.importSafAudio(uris, autoPlayFirst = true)
    }

    val safOnnxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let { viewModel.importOnnxModel(it) }
    }

    val safLrcLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let { viewModel.importLrcForCurrentTrack(it) }
    }

    var pendingDrumPadForSample by remember { mutableStateOf<DrumPadType?>(null) }
    val safDrumSampleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val pad = pendingDrumPadForSample
        if (uri != null && pad != null) {
            viewModel.importDrumSample(pad, uri)
        }
        pendingDrumPadForSample = null
    }

    fun requestAudioAndNotifPermissions() {
        val list = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            list += Manifest.permission.READ_MEDIA_AUDIO
            list += Manifest.permission.POST_NOTIFICATIONS
        } else {
            list += Manifest.permission.READ_EXTERNAL_STORAGE
        }
        audioPermLauncher.launch(list.toTypedArray())
    }

    if (!appUnlocked) {
        AppLockGateScreen(
            biometricEnabled = userSettings.biometricEnabled && viewModel.isBiometricAvailable(),
            onRequestBiometric = {
                val act = context as? FragmentActivity ?: return@AppLockGateScreen
                viewModel.getSecurityManager().authenticateWithBiometric(
                    activity = act,
                    onSuccess = { viewModel.unlockWithBiometricSuccess() },
                    onError = {},
                )
            },
            onVerifyPin = { viewModel.verifyPin(it) },
        )
        return
    }

    val backStack by navController.currentBackStackEntryAsState()
    val dest = backStack?.destination
    val isSplash = dest?.hasRoute<NajmRoute.Splash>() == true
    val isNowPlaying = dest?.hasRoute<NajmRoute.NowPlaying>() == true

    LaunchedEffect(openNowPlayingOnLaunch) {
        if (openNowPlayingOnLaunch) {
            navController.navigate(NajmRoute.NowPlaying) { launchSingleTop = true }
        }
    }

    Scaffold(
        containerColor = NajmObsidian,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (!isSplash) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val activeTrack = playbackState.currentTrack
                    if (activeTrack != null && !isNowPlaying) {
                        val frac = if (playbackState.durationMs > 0L) {
                            playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()
                        } else 0f
                        MiniPlayerBar(
                            track = activeTrack,
                            isPlaying = playbackState.isPlaying,
                            progressFraction = frac,
                            onOpenNowPlaying = { navController.navigate(NajmRoute.NowPlaying) },
                            onTogglePlayPause = { viewModel.playbackController.togglePlayPause() },
                            onSkipNext = { viewModel.playbackController.skipNext() },
                        )
                    }
                    NavigationBar(
                        containerColor = NajmSurfaceDark.copy(alpha = 0.96f),
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        val items = listOf(
                            Triple(NajmRoute.Home, "Home", Icons.Default.Home),
                            Triple(NajmRoute.MusicLibrary, "Library", Icons.Default.LibraryMusic),
                            Triple(NajmRoute.AiStudio, "AI Studio", Icons.Default.AutoAwesome),
                            Triple(NajmRoute.DrumStudio, "Drums", Icons.Default.GraphicEq),
                            Triple(NajmRoute.InternetRadio, "Radio", Icons.Default.Radio),
                        )
                        items.forEach { (route, label, icon) ->
                            val selected = dest?.hasRoute(route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(route) {
                                        popUpTo(NajmRoute.Home) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NajmElectricBlue,
                                    selectedTextColor = NajmElectricBlue,
                                    indicatorColor = NajmNeonViolet.copy(alpha = 0.24f),
                                    unselectedIconColor = NajmMutedSilver,
                                    unselectedTextColor = NajmMutedSilver,
                                ),
                                modifier = Modifier.testTag("bottom_nav_${label.lowercase().replace(" ", "_")}"),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            NavHost(
                navController = navController,
                startDestination = if (openNowPlayingOnLaunch) NajmRoute.NowPlaying else NajmRoute.Splash,
            ) {
                composable<NajmRoute.Splash> {
                    SplashScreen(
                        onFinished = {
                            navController.navigate(NajmRoute.Home) {
                                popUpTo(NajmRoute.Splash) { inclusive = true }
                            }
                        },
                    )
                }

                composable<NajmRoute.Home> {
                    HomeScreen(
                        tracks = tracks,
                        recentTracks = recentTracks,
                        mostPlayed = mostPlayed,
                        currentTrack = playbackState.currentTrack,
                        routeState = routeState,
                        hasLastTrack = userSettings.lastTrackUri.isNotBlank(),
                        onResumeLastTrack = { viewModel.resumeLastTrack() },
                        onPlayTrack = { t, q -> viewModel.playbackController.playTrack(t, q) },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onNavigate = { navController.navigate(it) },
                    )
                }

                composable<NajmRoute.MusicLibrary> {
                    MusicLibraryScreen(
                        tracks = filteredTracks,
                        recentTracks = recentTracks,
                        mostPlayedTracks = mostPlayed,
                        folders = folders,
                        currentTrack = playbackState.currentTrack,
                        searchQuery = searchQuery,
                        hasPermission = hasAudioPerm,
                        playlists = playlists,
                        onSearchChange = { viewModel.updateSearchQuery(it) },
                        onRequestPermission = { requestAudioAndNotifPermissions() },
                        onImportSafAudio = { safAudioLauncher.launch(arrayOf("audio/*")) },
                        onPlayTrack = { t, q -> viewModel.playbackController.playTrack(t, q) },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onAddToPlaylist = { pid, tid -> viewModel.addTrackToPlaylist(pid, tid) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<NajmRoute.Artists> {
                    ArtistsScreen(
                        artists = artists,
                        tracks = tracks,
                        onPlayTracks = { t, q -> viewModel.playbackController.playTrack(t, q) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<NajmRoute.Albums> {
                    AlbumsScreen(
                        albums = albums,
                        tracks = tracks,
                        onPlayTracks = { t, q -> viewModel.playbackController.playTrack(t, q) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<NajmRoute.Playlists> {
                    PlaylistsScreen(
                        playlists = playlists,
                        onCreatePlaylist = { viewModel.createPlaylist(it) },
                        onPlayPlaylist = { viewModel.playPlaylist(it) },
                        onDeletePlaylist = { viewModel.deletePlaylist(it) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<NajmRoute.Favorites> {
                    FavoritesScreen(
                        favorites = favorites,
                        currentTrack = playbackState.currentTrack,
                        onPlayTrack = { t, q -> viewModel.playbackController.playTrack(t, q) },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<NajmRoute.OnlineMusic> {
                    OnlineMusicScreen(
                        stations = radioStations,
                        networkStatus = networkStatus,
                        streamBitrateKbps = userSettings.streamBitrateKbps,
                        onAddCustomStream = { name, url -> viewModel.addCustomStream(name, url) },
                        onPlayStation = { viewModel.playbackController.playRadioStation(it) },
                        onSetBitrate = { viewModel.setStreamQuality(it) },
                        onDeleteStation = { viewModel.deleteRadioStation(it) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<NajmRoute.InternetRadio> {
                    InternetRadioScreen(
                        stations = radioStations,
                        networkStatus = networkStatus,
                        onPlayStation = { viewModel.playbackController.playRadioStation(it) },
                        onToggleFavorite = { viewModel.toggleRadioFavorite(it) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<NajmRoute.NowPlaying> {
                    NowPlayingScreen(
                        playbackState = playbackState,
                        onTogglePlayPause = { viewModel.playbackController.togglePlayPause() },
                        onSeekTo = { viewModel.playbackController.seekTo(it) },
                        onSkipNext = { viewModel.playbackController.skipNext() },
                        onSkipPrevious = { viewModel.playbackController.skipPrevious() },
                        onToggleShuffle = { viewModel.playbackController.toggleShuffle() },
                        onCycleRepeat = { viewModel.playbackController.cycleRepeatMode() },
                        onSetSpeed = { viewModel.playbackController.setPlaybackSpeed(it) },
                        onSetSleepTimer = { viewModel.playbackController.startSleepTimer(it) },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onJumpToQueueIndex = { viewModel.playbackController.jumpToQueueIndex(it) },
                        onRemoveFromQueue = { viewModel.playbackController.removeFromQueue(it) },
                        onOpenLyrics = { navController.navigate(NajmRoute.Lyrics) },
                        onOpenEqualizer = { navController.navigate(NajmRoute.Equalizer) },
                        onBack = { navController.popBackStack() },
                    )
                }

                @Composable
                fun RenderAiStudio(focusStem: StemType?) {
                    AiStudioScreen(
                        tracks = tracks,
                        currentTrack = playbackState.currentTrack,
                        capability = capability,
                        stemJobs = stemJobs,
                        isSeparating = isSeparating,
                        progress = separationProgress,
                        statusMessage = separationStatus,
                        cloudConsent = userSettings.cloudUploadConsent,
                        cloudUrl = userSettings.cloudBackendUrl,
                        focusStem = focusStem,
                        onPickSourceAudio = { safAudioLauncher.launch(arrayOf("audio/*")) },
                        onImportOnnxModel = { safOnnxLauncher.launch(arrayOf("*/*")) },
                        onStartSeparation = { tr, mode, qual -> viewModel.startStemSeparation(tr, mode, qual) },
                        onPlayStem = { job, st -> viewModel.playStem(job, st) },
                        onPlayOriginal = { tr -> viewModel.playbackController.playTrack(tr, listOf(tr)) },
                        onDeleteJob = { viewModel.deleteStemJob(it) },
                        onClearTempFiles = { viewModel.clearAllTempStemFiles() },
                        onUpdateCloudSettings = { c, u -> viewModel.updateCloudSettings(c, u) },
                        onNavigateStemDetail = { navController.navigate(it) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<NajmRoute.AiStudio> { RenderAiStudio(null) }
                composable<NajmRoute.VocalSeparator> { RenderAiStudio(StemType.VOCALS) }
                composable<NajmRoute.InstrumentalSeparator> { RenderAiStudio(StemType.INSTRUMENTAL) }
                composable<NajmRoute.DrumSeparator> { RenderAiStudio(StemType.DRUMS) }
                composable<NajmRoute.BassSeparator> { RenderAiStudio(StemType.BASS) }

                composable<NajmRoute.DrumStudio> {
                    DrumStudioScreen(
                        state = drumState,
                        isMusicPlaying = playbackState.isPlaying,
                        onSelectKit = { viewModel.selectDrumKit(it) },
                        onSetBpm = { viewModel.setDrumBpm(it) },
                        onTriggerPad = { viewModel.triggerDrumPad(it) },
                        onToggleLoop = { viewModel.toggleDrumLoop() },
                        onToggleTapRecord = { viewModel.toggleDrumTapRecording() },
                        onImportCustomSample = { pad ->
                            pendingDrumPadForSample = pad
                            safDrumSampleLauncher.launch(arrayOf("audio/*"))
                        },
                        onToggleMusicPlayback = { viewModel.playbackController.togglePlayPause() },
                        onOpenBeatMaker = { navController.navigate(NajmRoute.BeatMaker) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<NajmRoute.BeatMaker> {
                    BeatMakerScreen(
                        state = drumState,
                        savedPatterns = savedPatterns,
                        onSelectKit = { viewModel.selectDrumKit(it) },
                        onSetBpm = { viewModel.setDrumBpm(it) },
                        onToggleStep = { pad, step -> viewModel.toggleDrumStep(pad, step) },
                        onToggleLoop = { viewModel.toggleDrumLoop() },
                        onClearGrid = { viewModel.clearDrumGrid() },
                        onSavePattern = { viewModel.saveDrumPattern(it) },
                        onLoadPattern = { viewModel.loadDrumPattern(it) },
                        onDeletePattern = { viewModel.deleteDrumPattern(it) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<NajmRoute.Equalizer> {
                    EqualizerScreen(
                        dspState = dspState,
                        routeState = routeState,
                        onApplyPreset = { viewModel.applyEqualizerPreset(it) },
                        onUpdateDsp = { e, p, b, bass, virt, treb, bal, norm, safe ->
                            viewModel.updateDsp(e, p, b, bass, virt, treb, bal, norm, safe)
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<NajmRoute.Lyrics> {
                    LyricsScreen(
                        currentTrack = playbackState.currentTrack,
                        lyrics = lyrics,
                        activeIndex = viewModel.activeLyricIndex(),
                        fontSizeSp = userSettings.lyricsFontSizeSp,
                        onSetFontSize = { viewModel.setLyricsFontSize(it) },
                        onImportLrc = { safLrcLauncher.launch(arrayOf("*/*")) },
                        onSaveCustomLyrics = { viewModel.saveCustomLyricsForCurrentTrack(it) },
                        onSeekTo = { viewModel.playbackController.seekTo(it) },
                        onOpenKaraoke = { navController.navigate(NajmRoute.Karaoke) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<NajmRoute.Karaoke> {
                    val cur = playbackState.currentTrack
                    val hasInstr = cur != null && stemJobs.any {
                        it.sourceUri == cur.contentUri && it.stemPaths.containsKey(StemType.INSTRUMENTAL)
                    }
                    KaraokeScreen(
                        currentTrack = cur,
                        lyrics = lyrics,
                        activeLyricIdx = viewModel.activeLyricIndex(),
                        karaokeState = karaokeState,
                        recordings = karaokeRecordings,
                        hasMicPermission = viewModel.hasMicPermission(),
                        hasInstrumentalStem = hasInstr,
                        onRequestMicPermission = { micPermLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                        onStartRecording = { viewModel.startKaraokeRecording() },
                        onStopRecording = { viewModel.stopKaraokeRecording() },
                        onSetVolumes = { m, v -> viewModel.setKaraokeVolumes(m, v) },
                        onMixAndSave = { viewModel.mixAndSaveKaraoke() },
                        onPlayRecording = { viewModel.playKaraokeRecording(it) },
                        onDeleteRecording = { viewModel.deleteKaraokeRecording(it) },
                        onOpenAiStudio = { navController.navigate(NajmRoute.InstrumentalSeparator) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<NajmRoute.BluetoothSettings> {
                    BluetoothSettingsScreen(
                        routeState = routeState,
                        settings = userSettings,
                        onRefreshDevices = { viewModel.refreshBluetoothDevices() },
                        onRequestBtPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                btPermLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                            }
                        },
                        onUpdateSettings = { ap, ar, hr -> viewModel.updateBluetoothSettings(ap, ar, hr) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<NajmRoute.AudioSettings> {
                    AudioSettingsScreen(
                        settings = userSettings,
                        playbackSpeed = playbackState.playbackSpeed,
                        onSetSpeed = { viewModel.playbackController.setPlaybackSpeed(it) },
                        onSetStreamBitrate = { viewModel.setStreamQuality(it) },
                        onOpenEqualizer = { navController.navigate(NajmRoute.Equalizer) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<NajmRoute.PrivacySecurity> {
                    PrivacySecurityScreen(
                        settings = userSettings,
                        isPinConfigured = viewModel.isPinConfigured(),
                        isBiometricAvailable = viewModel.isBiometricAvailable(),
                        isKeystoreBacked = viewModel.isKeystoreBacked(),
                        hasAudioPerm = hasAudioPerm,
                        hasMicPerm = viewModel.hasMicPermission(),
                        onSavePin = { viewModel.savePin(it) },
                        onUpdateSecurity = { lock, bio, hide -> viewModel.updateSecuritySettings(lock, bio, hide) },
                        onUpdateCloudConsent = { c, u -> viewModel.updateCloudSettings(c, u) },
                        onClearTempFiles = { viewModel.clearAllTempStemFiles() },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<NajmRoute.About> {
                    AboutScreen(
                        isFirebaseInitialized = viewModel.isFirebaseAvailable,
                        onBack = { navController.popBackStack() },
                    )
                }
            }
        }
    }
}
