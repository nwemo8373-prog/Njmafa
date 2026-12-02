package com.example.service

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.audio.AudioDspController
import com.example.data.local.db.TrackStatsDao
import com.example.data.local.db.TrackStatsEntity
import com.example.data.local.prefs.UserPreferencesRepository
import com.example.domain.model.AudioTrack
import com.example.domain.model.RadioStation
import com.example.domain.model.RepeatMode
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

data class PlaybackUiState(
    val currentTrack: AudioTrack? = null,
    val queue: List<AudioTrack> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val sleepTimerRemainingSec: Long? = null,
    val visualizerBars: List<Float> = List(24) { 0.08f },
    val errorMessage: String? = null,
)

class PlaybackController(
    private val context: Context,
    private val prefsRepo: UserPreferencesRepository,
    private val trackStatsDao: TrackStatsDao,
    private val dspController: AudioDspController,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null

    private val _uiState = MutableStateFlow(PlaybackUiState())
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    private var lastSavedPosMs = 0L

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(context, ComponentName(context, NajmPlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching {
                    val controller = future.get()
                    mediaController = controller
                    attachPlayerListener(controller)
                    syncFromPlayer(controller)
                    startProgressPolling()
                }
            },
            MoreExecutors.directExecutor(),
        )
    }

    fun playTrack(track: AudioTrack, queue: List<AudioTrack> = listOf(track), resumePositionMs: Long = 0L) {
        val controller = mediaController
        val normalizedQueue = if (queue.any { it.id == track.id }) queue else listOf(track) + queue
        val startIndex = normalizedQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)

        _uiState.value = _uiState.value.copy(
            currentTrack = track,
            queue = normalizedQueue,
            currentIndex = startIndex,
            errorMessage = null,
        )

        if (controller != null) {
            val mediaItems = normalizedQueue.map { it.toMediaItem() }
            controller.setMediaItems(mediaItems, startIndex, resumePositionMs.coerceAtLeast(0L))
            controller.prepare()
            controller.setPlaybackSpeed(_uiState.value.playbackSpeed)
            controller.play()
        }

        recordTrackPlay(track)
    }

    fun playLocalStemFile(title: String, filePath: String) {
        val file = File(filePath)
        if (!file.exists()) return
        val stemTrack = AudioTrack(
            id = "stem_${file.name.hashCode()}",
            title = title,
            artist = "NAJM AI STUDIO",
            album = "Separated Stem",
            folderName = "Stems",
            durationMs = 0L,
            contentUri = Uri.fromFile(file).toString(),
            mimeType = "audio/wav",
            extension = "wav",
            isLocal = true,
        )
        playTrack(stemTrack, listOf(stemTrack))
    }

    fun playRadioStation(station: RadioStation) {
        val track = AudioTrack(
            id = "radio_${station.id}",
            title = station.name,
            artist = station.genre,
            album = "${station.country} • ${station.bitrateKbps} kbps",
            folderName = "Internet Radio",
            durationMs = 0L,
            contentUri = station.streamUrl,
            mimeType = "audio/mpeg",
            extension = "stream",
            isLocal = false,
            isStream = true,
        )
        playTrack(track, listOf(track))
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) controller.pause() else controller.play()
    }

    fun pause() {
        mediaController?.pause()
    }

    fun seekTo(positionMs: Long) {
        mediaController?.seekTo(positionMs.coerceAtLeast(0L))
        _uiState.value = _uiState.value.copy(positionMs = positionMs.coerceAtLeast(0L))
    }

    fun skipNext() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        }
    }

    fun skipPrevious() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 4000L) {
            controller.seekTo(0L)
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
        }
    }

    fun jumpToQueueIndex(index: Int) {
        val controller = mediaController ?: return
        val q = _uiState.value.queue
        if (index in q.indices) {
            controller.seekToDefaultPosition(index)
            controller.play()
        }
    }

    fun removeFromQueue(index: Int) {
        val q = _uiState.value.queue.toMutableList()
        if (index !in q.indices) return
        q.removeAt(index)
        mediaController?.removeMediaItem(index)
        _uiState.value = _uiState.value.copy(queue = q)
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        mediaController?.setPlaybackSpeed(clamped)
        _uiState.value = _uiState.value.copy(playbackSpeed = clamped)
        scope.launch { prefsRepo.setPlaybackSpeed(clamped) }
    }

    fun toggleShuffle() {
        val next = !_uiState.value.shuffleEnabled
        mediaController?.shuffleModeEnabled = next
        _uiState.value = _uiState.value.copy(shuffleEnabled = next)
        scope.launch { prefsRepo.setShuffle(next) }
    }

    fun cycleRepeatMode() {
        val next = when (_uiState.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        mediaController?.repeatMode = when (next) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
        _uiState.value = _uiState.value.copy(repeatMode = next)
        scope.launch { prefsRepo.setRepeatMode(next) }
    }

    fun startSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _uiState.value = _uiState.value.copy(sleepTimerRemainingSec = null)
            return
        }
        sleepTimerJob = scope.launch {
            var remaining = minutes * 60L
            while (remaining > 0L && isActive) {
                _uiState.value = _uiState.value.copy(sleepTimerRemainingSec = remaining)
                delay(1000L)
                remaining -= 1L
            }
            _uiState.value = _uiState.value.copy(sleepTimerRemainingSec = null)
            mediaController?.pause()
        }
    }

    fun applyInitialPreferences(speed: Float, shuffle: Boolean, repeat: RepeatMode) {
        _uiState.value = _uiState.value.copy(
            playbackSpeed = speed,
            shuffleEnabled = shuffle,
            repeatMode = repeat,
        )
        mediaController?.let { c ->
            c.setPlaybackSpeed(speed)
            c.shuffleModeEnabled = shuffle
            c.repeatMode = when (repeat) {
                RepeatMode.OFF -> Player.REPEAT_MODE_OFF
                RepeatMode.ALL -> Player.REPEAT_MODE_ALL
                RepeatMode.ONE -> Player.REPEAT_MODE_ONE
            }
        }
    }

    private fun attachPlayerListener(controller: MediaController) {
        controller.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _uiState.value = _uiState.value.copy(isPlaying = isPlaying)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                syncFromPlayer(controller)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                syncFromPlayer(controller)
            }

            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                val liveTitle = mediaMetadata.title?.toString()
                val current = _uiState.value.currentTrack
                if (current != null && current.isStream && !liveTitle.isNullOrBlank()) {
                    _uiState.value = _uiState.value.copy(
                        currentTrack = current.copy(
                            title = liveTitle,
                            artist = mediaMetadata.artist?.toString() ?: current.artist,
                        ),
                    )
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                _uiState.value = _uiState.value.copy(
                    isPlaying = false,
                    errorMessage = error.localizedMessage ?: "Playback interrupted",
                )
            }
        })
    }

    private fun syncFromPlayer(controller: MediaController) {
        val idx = controller.currentMediaItemIndex
        val q = _uiState.value.queue
        val track = q.getOrNull(idx) ?: _uiState.value.currentTrack
        _uiState.value = _uiState.value.copy(
            currentTrack = track,
            currentIndex = idx,
            isPlaying = controller.isPlaying,
            durationMs = controller.duration.coerceAtLeast(track?.durationMs ?: 0L),
            positionMs = controller.currentPosition.coerceAtLeast(0L),
        )
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = scope.launch {
            var tick = 0
            while (isActive) {
                val c = mediaController
                if (c != null) {
                    val pos = c.currentPosition.coerceAtLeast(0L)
                    val dur = c.duration.coerceAtLeast(_uiState.value.currentTrack?.durationMs ?: 0L)
                    val dsp = dspController.state.value
                    val bars = if (dsp.isHardwareVisualizerActive) {
                        dsp.spectrumBars
                    } else if (c.isPlaying) {
                        generatePlaybackReactiveBars(pos, tick)
                    } else {
                        List(24) { 0.06f }
                    }
                    _uiState.value = _uiState.value.copy(
                        positionMs = pos,
                        durationMs = dur,
                        isPlaying = c.isPlaying,
                        visualizerBars = bars,
                    )
                    val current = _uiState.value.currentTrack
                    if (current != null && current.isLocal && abs(pos - lastSavedPosMs) >= 3000L) {
                        lastSavedPosMs = pos
                        scope.launch(Dispatchers.IO) {
                            prefsRepo.saveLastPlayback(current.id, current.contentUri, pos)
                            val prev = trackStatsDao.getStats(current.id)
                            trackStatsDao.upsertStats(
                                (prev ?: TrackStatsEntity(trackId = current.id)).copy(
                                    lastPositionMs = pos,
                                    lastPlayedAt = System.currentTimeMillis(),
                                ),
                            )
                        }
                    }
                }
                tick++
                delay(120L)
            }
        }
    }

    private fun generatePlaybackReactiveBars(positionMs: Long, tick: Int): List<Float> {
        val t = positionMs / 1000.0 + tick * 0.03
        return List(24) { idx ->
            val wave1 = abs(sin(t * 2.4 + idx * 0.42))
            val wave2 = abs(sin(t * 4.1 - idx * 0.27)) * 0.6
            ((wave1 * 0.65 + wave2 * 0.35)).toFloat().coerceIn(0.10f, 0.96f)
        }
    }

    private fun recordTrackPlay(track: AudioTrack) {
        if (!track.isLocal) return
        scope.launch(Dispatchers.IO) {
            prefsRepo.saveLastPlayback(track.id, track.contentUri, 0L)
            val prev = trackStatsDao.getStats(track.id)
            trackStatsDao.upsertStats(
                TrackStatsEntity(
                    trackId = track.id,
                    playCount = (prev?.playCount ?: 0) + 1,
                    isFavorite = prev?.isFavorite ?: track.isFavorite,
                    lastPositionMs = prev?.lastPositionMs ?: 0L,
                    lastPlayedAt = System.currentTimeMillis(),
                    customLyricsPath = prev?.customLyricsPath,
                ),
            )
        }
    }

    private fun AudioTrack.toMediaItem(): MediaItem {
        val extras = Bundle().apply {
            putString("track_id", id)
            putBoolean("is_stream", isStream)
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(artworkUri?.let(Uri::parse))
            .setExtras(extras)
            .build()
        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(contentUri)
            .setMediaMetadata(metadata)
            .build()
    }

    fun release() {
        progressJob?.cancel()
        sleepTimerJob?.cancel()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }
}
