package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioDspController
import com.example.audio.AudioDspState
import com.example.audio.AudioRouteState
import com.example.audio.BluetoothAudioManager
import com.example.audio.DeviceAiCapability
import com.example.audio.DrumAudioEngine
import com.example.audio.DrumStudioState
import com.example.audio.KaraokeAudioEngine
import com.example.audio.KaraokeUiState
import com.example.audio.NetworkStatus
import com.example.audio.OnlineStreamMonitor
import com.example.audio.StemSeparatorEngine
import com.example.data.local.LyricsRepository
import com.example.data.local.MediaStoreMusicScanner
import com.example.data.local.db.DrumPatternDao
import com.example.data.local.db.DrumPatternEntity
import com.example.data.local.db.PlaylistDao
import com.example.data.local.db.PlaylistEntity
import com.example.data.local.db.PlaylistTrackCrossRef
import com.example.data.local.db.RadioStationDao
import com.example.data.local.db.RadioStationEntity
import com.example.data.local.db.TrackStatsDao
import com.example.data.local.db.TrackStatsEntity
import com.example.data.local.prefs.UserPreferencesRepository
import com.example.data.local.prefs.UserSettings
import com.example.data.security.FirebaseSafetyHelper
import com.example.data.security.SecurityManager
import com.example.domain.model.AlbumSummary
import com.example.domain.model.ArtistSummary
import com.example.domain.model.AudioTrack
import com.example.domain.model.DrumKitType
import com.example.domain.model.DrumPadType
import com.example.domain.model.DrumPattern
import com.example.domain.model.EqualizerPreset
import com.example.domain.model.FolderSummary
import com.example.domain.model.KaraokeRecording
import com.example.domain.model.LyricLine
import com.example.domain.model.PlaylistSummary
import com.example.domain.model.RadioStation
import com.example.domain.model.StemJob
import com.example.domain.model.StemProcessingMode
import com.example.domain.model.StemQuality
import com.example.domain.model.StemType
import com.example.service.PlaybackController
import com.example.service.PlaybackUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class NajmViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val scanner: MediaStoreMusicScanner,
    private val trackStatsDao: TrackStatsDao,
    private val playlistDao: PlaylistDao,
    private val radioStationDao: RadioStationDao,
    private val drumPatternDao: DrumPatternDao,
    private val prefsRepo: UserPreferencesRepository,
    private val lyricsRepository: LyricsRepository,
    private val dspController: AudioDspController,
    private val bluetoothAudioManager: BluetoothAudioManager,
    private val drumAudioEngine: DrumAudioEngine,
    private val stemSeparatorEngine: StemSeparatorEngine,
    private val karaokeAudioEngine: KaraokeAudioEngine,
    private val onlineStreamMonitor: OnlineStreamMonitor,
    private val securityManager: SecurityManager,
    val playbackController: PlaybackController,
) : ViewModel() {

    private val _rawScannedTracks = MutableStateFlow<List<AudioTrack>>(emptyList())
    private val _safImportedTracks = MutableStateFlow<List<AudioTrack>>(emptyList())
    private val _hasAudioPermission = MutableStateFlow(scanner.hasAudioPermission())
    val hasAudioPermission: StateFlow<Boolean> = _hasAudioPermission.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _currentLyrics = MutableStateFlow<List<LyricLine>>(emptyList())
    val currentLyrics: StateFlow<List<LyricLine>> = _currentLyrics.asStateFlow()

    private val _deviceAiCapability = MutableStateFlow(stemSeparatorEngine.evaluateDeviceCapability())
    val deviceAiCapability: StateFlow<DeviceAiCapability> = _deviceAiCapability.asStateFlow()

    private val _isSeparating = MutableStateFlow(false)
    val isSeparating: StateFlow<Boolean> = _isSeparating.asStateFlow()

    private val _separationProgress = MutableStateFlow(0f)
    val separationProgress: StateFlow<Float> = _separationProgress.asStateFlow()

    private val _separationStatus = MutableStateFlow("")
    val separationStatus: StateFlow<String> = _separationStatus.asStateFlow()

    private val _appUnlocked = MutableStateFlow(true)
    val appUnlocked: StateFlow<Boolean> = _appUnlocked.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    val playbackState: StateFlow<PlaybackUiState> = playbackController.uiState
    val dspState: StateFlow<AudioDspState> = dspController.state
    val routeState: StateFlow<AudioRouteState> = bluetoothAudioManager.routeState
    val drumState: StateFlow<DrumStudioState> = drumAudioEngine.state
    val karaokeState: StateFlow<KaraokeUiState> = karaokeAudioEngine.state
    val networkStatus: StateFlow<NetworkStatus> = onlineStreamMonitor.status

    val userSettings: StateFlow<UserSettings> = prefsRepo.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserSettings(),
    )

    val tracks: StateFlow<List<AudioTrack>> = combine(
        _rawScannedTracks,
        _safImportedTracks,
        trackStatsDao.observeAllStats(),
    ) { scanned, imported, statsList ->
        val statsMap = statsList.associateBy { it.trackId }
        (imported + scanned).distinctBy { it.contentUri }.map { track ->
            val st = statsMap[track.id]
            if (st != null) {
                track.copy(
                    playCount = st.playCount,
                    isFavorite = st.isFavorite,
                    lastPositionMs = st.lastPositionMs,
                )
            } else track
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val filteredTracks: StateFlow<List<AudioTrack>> = combine(tracks, _searchQuery) { list, query ->
        if (query.isBlank()) list
        else list.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.artist.contains(query, ignoreCase = true) ||
                it.album.contains(query, ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val favoriteTracks: StateFlow<List<AudioTrack>> = tracks.map { list ->
        list.filter { it.isFavorite }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val mostPlayedTracks: StateFlow<List<AudioTrack>> = tracks.map { list ->
        list.filter { it.playCount > 0 }.sortedByDescending { it.playCount }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val recentTracks: StateFlow<List<AudioTrack>> = tracks.map { list ->
        list.sortedByDescending { it.dateAddedSec }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val artists: StateFlow<List<ArtistSummary>> = tracks.map { list ->
        list.groupBy { it.artist }.map { (artist, items) ->
            ArtistSummary(
                name = artist,
                trackCount = items.size,
                albumCount = items.map { it.album }.distinct().size,
                artworkUri = items.firstOrNull { it.artworkUri != null }?.artworkUri,
            )
        }.sortedByDescending { it.trackCount }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val albums: StateFlow<List<AlbumSummary>> = tracks.map { list ->
        list.groupBy { it.album }.map { (album, items) ->
            AlbumSummary(
                name = album,
                artist = items.firstOrNull()?.artist ?: "Unknown Artist",
                trackCount = items.size,
                artworkUri = items.firstOrNull { it.artworkUri != null }?.artworkUri,
            )
        }.sortedByDescending { it.trackCount }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val folders: StateFlow<List<FolderSummary>> = tracks.map { list ->
        list.groupBy { it.folderName }.map { (folder, items) ->
            FolderSummary(name = folder, trackCount = items.size)
        }.sortedByDescending { it.trackCount }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val playlists: StateFlow<List<PlaylistSummary>> = playlistDao.observePlaylists().map { list ->
        list.map { item ->
            PlaylistSummary(
                id = item.playlist.id,
                name = item.playlist.name,
                trackCount = item.trackRefs.size,
                createdAt = item.playlist.createdAt,
                trackIds = item.trackRefs.map { it.trackId },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val radioStations: StateFlow<List<RadioStation>> = radioStationDao.observeStations().map { list ->
        list.map {
            RadioStation(
                id = it.id,
                name = it.name,
                genre = it.genre,
                streamUrl = it.streamUrl,
                country = it.country,
                bitrateKbps = it.bitrateKbps,
                isFavorite = it.isFavorite,
                isCustom = it.isCustom,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val stemJobs: StateFlow<List<StemJob>> = stemSeparatorEngine.observeJobs()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val savedDrumPatterns: StateFlow<List<DrumPattern>> = drumPatternDao.observePatterns().map { list ->
        list.map { entity ->
            val decoded = runCatching {
                Json.decodeFromString<Map<String, List<Boolean>>>(entity.stepsJson)
            }.getOrDefault(emptyMap())
            val grid = DrumPadType.entries.associateWith { pad ->
                decoded[pad.name] ?: List(16) { false }
            }
            DrumPattern(
                id = entity.id,
                name = entity.name,
                bpm = entity.bpm,
                kitType = runCatching { DrumKitType.valueOf(entity.kitName) }
                    .getOrDefault(DrumKitType.ACOUSTIC),
                grid = grid,
                createdAt = entity.createdAt,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val karaokeRecordings: StateFlow<List<KaraokeRecording>> = karaokeAudioEngine.recordings
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val isFirebaseAvailable: Boolean
        get() = FirebaseSafetyHelper.isFirebaseInitialized(context)

    init {
        playbackController.connect()
        viewModelScope.launch {
            val s = prefsRepo.settingsFlow.first()
            if (s.appLockEnabled && securityManager.isPinConfigured()) {
                _appUnlocked.value = false
            }
            playbackController.applyInitialPreferences(s.playbackSpeed, s.shuffleEnabled, s.repeatMode)
            dspController.updateSettings(
                enabled = s.eqEnabled,
                preset = s.eqPreset,
                normalizedBands = s.eqBandLevels,
                bassStrength = s.bassBoostStrength,
                virtualizerStrength = s.virtualizerStrength,
                trebleBoost = s.trebleBoostLevel,
                balance = s.stereoBalance,
                normalizationEnabled = s.normalizationEnabled,
                safeVolumeLimit = s.safeVolumeLimit,
            )
        }
        refreshLibrary()
        viewModelScope.launch {
            playbackState.collect { st ->
                st.currentTrack?.let { tr ->
                    _currentLyrics.value = lyricsRepository.loadLyricsForTrack(tr)
                }
            }
        }
        viewModelScope.launch {
            drumAudioEngine.ensureInitialized()
        }
    }

    fun refreshLibrary() {
        _hasAudioPermission.value = scanner.hasAudioPermission()
        viewModelScope.launch {
            _rawScannedTracks.value = scanner.scanDeviceAudio()
        }
    }

    fun importSafAudio(uris: List<Uri>, autoPlayFirst: Boolean = true) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val imported = uris.mapNotNull { scanner.resolveSafAudioTrack(it) }
            if (imported.isNotEmpty()) {
                _safImportedTracks.value = (imported + _safImportedTracks.value).distinctBy { it.contentUri }
                if (autoPlayFirst) {
                    playbackController.playTrack(imported.first(), imported + tracks.value)
                }
                _statusBanner.value = "Imported ${imported.size} audio file(s) via Storage Access Framework."
            }
        }
    }

    fun resumeLastTrack() {
        viewModelScope.launch {
            val settings = prefsRepo.settingsFlow.first()
            val match = tracks.value.firstOrNull {
                it.id == settings.lastTrackId || it.contentUri == settings.lastTrackUri
            }
            if (match != null) {
                playbackController.playTrack(match, tracks.value, settings.lastPositionMs)
            } else {
                _statusBanner.value = "No previous track found in local library."
            }
        }
    }

    fun updateSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun toggleFavorite(track: AudioTrack) {
        viewModelScope.launch {
            val existing = trackStatsDao.getStats(track.id)
            trackStatsDao.upsertStats(
                (existing ?: TrackStatsEntity(trackId = track.id)).copy(
                    isFavorite = !(existing?.isFavorite ?: track.isFavorite),
                ),
            )
        }
    }

    fun createPlaylist(name: String, initialTrack: AudioTrack? = null) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val id = playlistDao.insertPlaylist(PlaylistEntity(name = clean))
            if (initialTrack != null) {
                playlistDao.addTrackToPlaylist(PlaylistTrackCrossRef(playlistId = id, trackId = initialTrack.id))
            }
            _statusBanner.value = "Created playlist \"$clean\"."
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            playlistDao.clearPlaylistTracks(playlistId)
            playlistDao.deletePlaylist(playlistId)
        }
    }

    fun addTrackToPlaylist(playlistId: Long, trackId: String) {
        viewModelScope.launch {
            playlistDao.addTrackToPlaylist(PlaylistTrackCrossRef(playlistId = playlistId, trackId = trackId))
        }
    }

    fun playPlaylist(playlist: PlaylistSummary) {
        val list = tracks.value.filter { it.id in playlist.trackIds }
        if (list.isNotEmpty()) {
            playbackController.playTrack(list.first(), list)
        }
    }

    fun addCustomStream(name: String, url: String, genre: String = "Custom Stream") {
        val cleanUrl = url.trim()
        if (cleanUrl.isEmpty()) return
        val cleanName = name.trim().ifEmpty { cleanUrl.substringAfterLast('/').ifEmpty { "Live Audio Stream" } }
        viewModelScope.launch {
            val station = RadioStationEntity(
                id = "custom_${UUID.randomUUID().toString().take(8)}",
                name = cleanName,
                genre = genre,
                streamUrl = cleanUrl,
                country = "Custom",
                bitrateKbps = userSettings.value.streamBitrateKbps,
                isFavorite = true,
                isCustom = true,
            )
            radioStationDao.upsertStation(station)
            playbackController.playRadioStation(
                RadioStation(
                    id = station.id,
                    name = station.name,
                    genre = station.genre,
                    streamUrl = station.streamUrl,
                    country = station.country,
                    bitrateKbps = station.bitrateKbps,
                    isFavorite = true,
                    isCustom = true,
                ),
            )
        }
    }

    fun toggleRadioFavorite(station: RadioStation) {
        viewModelScope.launch {
            radioStationDao.setFavorite(station.id, !station.isFavorite)
        }
    }

    fun deleteRadioStation(station: RadioStation) {
        viewModelScope.launch { radioStationDao.deleteStation(station.id) }
    }

    fun setStreamQuality(kbps: Int) {
        viewModelScope.launch { prefsRepo.setStreamBitrate(kbps) }
    }

    // --- AI Stem Studio ---
    fun refreshDeviceAiCapability() {
        _deviceAiCapability.value = stemSeparatorEngine.evaluateDeviceCapability()
    }

    fun importOnnxModel(uri: Uri) {
        viewModelScope.launch {
            val ok = stemSeparatorEngine.importLocalOnnxModel(uri)
            refreshDeviceAiCapability()
            _statusBanner.value = if (ok) {
                "Demucs ONNX model installed for offline AI separation."
            } else {
                "Failed to import ONNX model file."
            }
        }
    }

    fun startStemSeparation(
        track: AudioTrack,
        mode: StemProcessingMode,
        quality: StemQuality,
    ) {
        if (_isSeparating.value) return
        viewModelScope.launch {
            _isSeparating.value = true
            _separationProgress.value = 0.05f
            _separationStatus.value = "Initializing separation pipeline..."
            val settings = userSettings.value
            val result = stemSeparatorEngine.runSeparation(
                track = track,
                mode = mode,
                quality = quality,
                cloudBackendUrl = settings.cloudBackendUrl,
                cloudConsentGranted = settings.cloudUploadConsent,
            ) { pct, msg ->
                _separationProgress.value = pct
                _separationStatus.value = msg
            }
            _isSeparating.value = false
            _separationStatus.value = result.statusMessage
        }
    }

    fun playStem(job: StemJob, stemType: StemType) {
        val path = job.stemPaths[stemType] ?: return
        playbackController.playLocalStemFile("${job.sourceTitle} [${stemType.labelEn}]", path)
    }

    fun deleteStemJob(jobId: String) {
        viewModelScope.launch { stemSeparatorEngine.deleteJobAndFiles(jobId) }
    }

    fun clearAllTempStemFiles() {
        viewModelScope.launch {
            val freed = stemSeparatorEngine.clearAllTemporaryFiles()
            _statusBanner.value = "Cleared ${freed / 1024} KB of temporary stem files."
        }
    }

    // --- Drum Studio ---
    fun selectDrumKit(kit: DrumKitType) = drumAudioEngine.selectKit(kit)
    fun setDrumBpm(bpm: Int) = drumAudioEngine.setBpm(bpm)
    fun triggerDrumPad(pad: DrumPadType) = drumAudioEngine.triggerPad(pad)
    fun toggleDrumStep(pad: DrumPadType, step: Int) = drumAudioEngine.toggleStep(pad, step)
    fun toggleDrumLoop() = drumAudioEngine.toggleLoop()
    fun toggleDrumTapRecording() = drumAudioEngine.toggleRecordingTaps()
    fun clearDrumGrid() = drumAudioEngine.clearGrid()

    fun importDrumSample(pad: DrumPadType, uri: Uri) {
        viewModelScope.launch {
            val ok = drumAudioEngine.importCustomSample(pad, uri)
            _statusBanner.value = if (ok) "Loaded custom ${pad.label} sample." else "Unable to decode sample."
        }
    }

    fun saveDrumPattern(name: String) {
        val clean = name.trim().ifEmpty { "Beat ${System.currentTimeMillis() % 1000}" }
        val st = drumState.value
        val serialized = Json.encodeToString(st.grid.mapKeys { it.key.name })
        viewModelScope.launch {
            drumPatternDao.upsertPattern(
                DrumPatternEntity(
                    name = clean,
                    bpm = st.bpm,
                    kitName = st.selectedKit.name,
                    stepsJson = serialized,
                ),
            )
            _statusBanner.value = "Saved beat pattern \"$clean\"."
        }
    }

    fun loadDrumPattern(pattern: DrumPattern) {
        drumAudioEngine.loadPattern(pattern.bpm, pattern.kitType, pattern.grid)
    }

    fun deleteDrumPattern(id: Long) {
        viewModelScope.launch { drumPatternDao.deletePattern(id) }
    }

    // --- Equalizer & DSP ---
    fun applyEqualizerPreset(preset: EqualizerPreset) {
        val s = dspState.value
        updateDsp(
            enabled = true,
            preset = preset,
            bands = preset.normalizedCurve,
            bass = s.bassBoostStrength,
            virtualizer = s.virtualizerStrength,
            treble = s.trebleBoost,
            balance = s.balance,
            normalization = s.normalizationEnabled,
            safeVolume = s.safeVolumeLimit,
        )
    }

    fun updateDsp(
        enabled: Boolean = dspState.value.enabled,
        preset: EqualizerPreset = dspState.value.activePreset,
        bands: List<Float> = dspState.value.normalizedBands,
        bass: Int = dspState.value.bassBoostStrength,
        virtualizer: Int = dspState.value.virtualizerStrength,
        treble: Float = dspState.value.trebleBoost,
        balance: Float = dspState.value.balance,
        normalization: Boolean = dspState.value.normalizationEnabled,
        safeVolume: Boolean = dspState.value.safeVolumeLimit,
    ) {
        dspController.updateSettings(
            enabled = enabled,
            preset = preset,
            normalizedBands = bands,
            bassStrength = bass,
            virtualizerStrength = virtualizer,
            trebleBoost = treble,
            balance = balance,
            normalizationEnabled = normalization,
            safeVolumeLimit = safeVolume,
        )
        viewModelScope.launch {
            prefsRepo.setEqualizerState(
                enabled = enabled,
                preset = preset,
                bands = bands,
                bassBoost = bass,
                virtualizer = virtualizer,
                treble = treble,
                balance = balance,
                normalization = normalization,
                safeVolume = safeVolume,
            )
        }
    }

    // --- Lyrics & Karaoke ---
    fun importLrcForCurrentTrack(uri: Uri) {
        val current = playbackState.value.currentTrack ?: return
        viewModelScope.launch {
            val loaded = lyricsRepository.importLrcFromUri(current.id, uri)
            _currentLyrics.value = loaded
            _statusBanner.value = if (loaded.isNotEmpty()) "Loaded synchronized LRC lyrics." else "No valid LRC lines found."
        }
    }

    fun saveCustomLyricsForCurrentTrack(text: String) {
        val current = playbackState.value.currentTrack ?: return
        viewModelScope.launch {
            _currentLyrics.value = lyricsRepository.saveCustomLyrics(current.id, text)
        }
    }

    fun setLyricsFontSize(sizeSp: Float) {
        viewModelScope.launch { prefsRepo.setLyricsFontSize(sizeSp) }
    }

    fun activeLyricIndex(): Int {
        return lyricsRepository.activeLineIndex(_currentLyrics.value, playbackState.value.positionMs)
    }

    fun hasMicPermission(): Boolean = karaokeAudioEngine.hasMicPermission()
    fun startKaraokeRecording(): Boolean = karaokeAudioEngine.startRecording()
    fun stopKaraokeRecording() = karaokeAudioEngine.stopRecording()
    fun setKaraokeVolumes(music: Float, mic: Float) = karaokeAudioEngine.setVolumes(music, mic)

    fun mixAndSaveKaraoke() {
        val current = playbackState.value.currentTrack
        val matchingInstr = stemJobs.value.firstOrNull {
            current != null && it.sourceUri == current.contentUri
        }?.stemPaths?.get(StemType.INSTRUMENTAL)
        viewModelScope.launch {
            karaokeAudioEngine.mixAndSaveRecording(current, matchingInstr)
        }
    }

    fun playKaraokeRecording(recording: KaraokeRecording) {
        playbackController.playLocalStemFile(recording.songTitle, recording.filePath)
    }

    fun deleteKaraokeRecording(recording: KaraokeRecording) {
        viewModelScope.launch { karaokeAudioEngine.deleteRecording(recording) }
    }

    // --- Bluetooth & Security ---
    fun refreshBluetoothDevices() = bluetoothAudioManager.refreshDevices()

    fun updateBluetoothSettings(autoPause: Boolean, autoResume: Boolean, highRes: Boolean) {
        viewModelScope.launch {
            prefsRepo.setBluetoothSettings(autoPause, autoResume, highRes)
        }
    }

    fun updateSecuritySettings(appLock: Boolean, biometric: Boolean, hideMetadata: Boolean) {
        viewModelScope.launch {
            prefsRepo.setSecuritySettings(appLock, biometric, hideMetadata)
        }
    }

    fun updateCloudSettings(consent: Boolean, backendUrl: String) {
        viewModelScope.launch { prefsRepo.setCloudSettings(consent, backendUrl) }
    }

    fun isPinConfigured(): Boolean = securityManager.isPinConfigured()
    fun savePin(pin: String) = securityManager.savePin(pin)
    fun verifyPin(pin: String): Boolean {
        val ok = securityManager.verifyPin(pin)
        if (ok) _appUnlocked.value = true
        return ok
    }
    fun unlockWithBiometricSuccess() { _appUnlocked.value = true }
    fun isBiometricAvailable(): Boolean = securityManager.isBiometricAvailable()
    fun isKeystoreBacked(): Boolean = securityManager.isKeystoreBacked()
    fun getSecurityManager(): SecurityManager = securityManager

    fun clearStatusBanner() { _statusBanner.value = null }

    fun attachHardwareVisualizer() {
        dspController.attachVisualizerIfPermitted(dspState.value.audioSessionId)
    }

    override fun onCleared() {
        playbackController.release()
        drumAudioEngine.release()
        super.onCleared()
    }
}
