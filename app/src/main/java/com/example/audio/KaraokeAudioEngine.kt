package com.example.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.net.Uri
import androidx.core.content.ContextCompat
import com.example.data.local.db.KaraokeRecordingDao
import com.example.data.local.db.KaraokeRecordingEntity
import com.example.domain.model.AudioTrack
import com.example.domain.model.KaraokeRecording
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class KaraokeUiState(
    val isRecording: Boolean = false,
    val micLevel: Float = 0f,
    val recordedMicPath: String? = null,
    val recordedDurationMs: Long = 0L,
    val musicVolume: Float = 0.85f,
    val micVolume: Float = 1.0f,
    val isMixing: Boolean = false,
    val statusMessage: String = "",
)

class KaraokeAudioEngine(
    private val context: Context,
    private val recordingDao: KaraokeRecordingDao,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var recordJob: Job? = null

    private val _state = MutableStateFlow(KaraokeUiState())
    val state: StateFlow<KaraokeUiState> = _state.asStateFlow()

    val recordings: Flow<List<KaraokeRecording>> = recordingDao.observeRecordings().map { list ->
        list.map {
            KaraokeRecording(
                id = it.id,
                songTitle = it.songTitle,
                filePath = it.filePath,
                durationMs = it.durationMs,
                musicVolume = it.musicVolume,
                micVolume = it.micVolume,
                createdAt = it.createdAt,
            )
        }
    }

    fun hasMicPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun setVolumes(musicVolume: Float, micVolume: Float) {
        _state.value = _state.value.copy(
            musicVolume = musicVolume.coerceIn(0f, 1.5f),
            micVolume = micVolume.coerceIn(0f, 1.5f),
        )
    }

    fun startRecording(): Boolean {
        if (!hasMicPermission() || _state.value.isRecording) return false
        val sampleRate = 44100
        val minBuffer = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(4096)

        val recorder = runCatching {
            @Suppress("MissingPermission")
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuffer * 2,
            )
        }.getOrNull() ?: return false

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            runCatching { recorder.release() }
            return false
        }

        val micFile = File(karaokeDir(), "mic_raw_${System.currentTimeMillis()}.wav")
        _state.value = _state.value.copy(
            isRecording = true,
            statusMessage = "Recording microphone (explicitly active)...",
        )

        recordJob = scope.launch {
            val pcmOut = ByteArrayOutputStream()
            val buf = ShortArray(minBuffer / 2)
            val startMs = System.currentTimeMillis()
            try {
                recorder.startRecording()
                while (isActive && _state.value.isRecording) {
                    val read = recorder.read(buf, 0, buf.size)
                    if (read > 0) {
                        var peak = 0
                        val bb = ByteBuffer.allocate(read * 2).order(ByteOrder.LITTLE_ENDIAN)
                        for (i in 0 until read) {
                            val s = buf[i]
                            val abs = kotlin.math.abs(s.toInt())
                            if (abs > peak) peak = abs
                            bb.putShort(s)
                        }
                        pcmOut.write(bb.array())
                        _state.value = _state.value.copy(
                            micLevel = (peak / 32768f).coerceIn(0f, 1f),
                            recordedDurationMs = System.currentTimeMillis() - startMs,
                        )
                    }
                }
            } finally {
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
                val rawBytes = pcmOut.toByteArray()
                val shorts = ShortArray(rawBytes.size / 2)
                ByteBuffer.wrap(rawBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts)
                WavUtils.writeMonoWav(micFile, shorts, sampleRate)
                _state.value = _state.value.copy(
                    isRecording = false,
                    micLevel = 0f,
                    recordedMicPath = micFile.absolutePath,
                    statusMessage = "Vocal take captured (${_state.value.recordedDurationMs / 1000}s). Ready to mix & save.",
                )
            }
        }
        return true
    }

    fun stopRecording() {
        _state.value = _state.value.copy(isRecording = false)
    }

    suspend fun mixAndSaveRecording(
        backingTrack: AudioTrack?,
        instrumentalStemPath: String?,
    ): KaraokeRecording? = withContext(Dispatchers.IO) {
        val micPath = _state.value.recordedMicPath ?: return@withContext null
        val micFile = File(micPath)
        if (!micFile.exists()) return@withContext null

        _state.value = _state.value.copy(isMixing = true, statusMessage = "Mixing vocals and music...")
        val micData = WavUtils.readWavAsFloatMono(micFile)
        if (micData == null) {
            _state.value = _state.value.copy(isMixing = false, statusMessage = "Unable to read mic recording.")
            return@withContext null
        }

        val (sampleRate, micFloat) = micData
        val backingFloat: FloatArray? = when {
            instrumentalStemPath != null && File(instrumentalStemPath).exists() ->
                WavUtils.readWavAsFloatMono(File(instrumentalStemPath))?.second
            backingTrack != null ->
                WavUtils.decodeAudioUriToStereoPcm(context, Uri.parse(backingTrack.contentUri), maxDurationSec = 180)
                    ?.let { (_, l, r) -> FloatArray(l.size) { i -> (l[i] + r[i]) * 0.5f } }
            else -> null
        }

        val musicVol = _state.value.musicVolume
        val micVol = _state.value.micVolume
        val outLen = micFloat.size
        val mixed = ShortArray(outLen) { i ->
            val v = micFloat[i] * micVol
            val m = if (backingFloat != null && i < backingFloat.size) backingFloat[i] * musicVol else 0f
            val sum = (v + m).coerceIn(-1f, 1f)
            (sum * 32767f).toInt().toShort()
        }

        val outFile = File(karaokeDir(), "karaoke_mix_${System.currentTimeMillis()}.wav")
        WavUtils.writeMonoWav(outFile, mixed, sampleRate)

        val durationMs = (outLen * 1000L) / sampleRate.coerceAtLeast(1)
        val title = backingTrack?.title ?: "Acapella Karaoke Take"
        val entity = KaraokeRecordingEntity(
            songTitle = "$title (Karaoke Mix)",
            filePath = outFile.absolutePath,
            durationMs = durationMs,
            musicVolume = musicVol,
            micVolume = micVol,
        )
        val newId = recordingDao.insertRecording(entity)
        _state.value = _state.value.copy(
            isMixing = false,
            statusMessage = "Saved mixed karaoke track: ${outFile.name}",
        )
        KaraokeRecording(
            id = newId,
            songTitle = entity.songTitle,
            filePath = entity.filePath,
            durationMs = durationMs,
            musicVolume = musicVol,
            micVolume = micVol,
            createdAt = entity.createdAt,
        )
    }

    suspend fun deleteRecording(recording: KaraokeRecording) = withContext(Dispatchers.IO) {
        runCatching { File(recording.filePath).delete() }
        recordingDao.deleteRecording(
            KaraokeRecordingEntity(
                id = recording.id,
                songTitle = recording.songTitle,
                filePath = recording.filePath,
                durationMs = recording.durationMs,
                musicVolume = recording.musicVolume,
                micVolume = recording.micVolume,
                createdAt = recording.createdAt,
            ),
        )
    }

    private fun karaokeDir(): File = File(context.filesDir, "karaoke").apply { mkdirs() }
}
