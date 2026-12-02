package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.net.Uri
import com.example.domain.model.DrumKitType
import com.example.domain.model.DrumPadType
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
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

data class DrumStudioState(
    val selectedKit: DrumKitType = DrumKitType.ACOUSTIC,
    val bpm: Int = 110,
    val isPlayingLoop: Boolean = false,
    val isRecordingTaps: Boolean = false,
    val currentStep: Int = -1,
    val grid: Map<DrumPadType, List<Boolean>> = defaultGrid(),
    val customSamples: Map<DrumPadType, String> = emptyMap(),
    val lastTriggeredPad: DrumPadType? = null,
) {
    companion object {
        fun defaultGrid(): Map<DrumPadType, List<Boolean>> = DrumPadType.entries.associateWith { pad ->
            when (pad) {
                DrumPadType.KICK -> List(16) { it == 0 || it == 4 || it == 8 || it == 12 }
                DrumPadType.SNARE -> List(16) { it == 4 || it == 12 }
                DrumPadType.HI_HAT -> List(16) { it % 2 == 0 }
                DrumPadType.CLAP -> List(16) { it == 12 }
                else -> List(16) { false }
            }
        }
    }
}

class DrumAudioEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var sequencerJob: Job? = null

    private val _state = MutableStateFlow(DrumStudioState())
    val state: StateFlow<DrumStudioState> = _state.asStateFlow()

    private val soundPool: SoundPool by lazy {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        SoundPool.Builder()
            .setMaxStreams(12)
            .setAudioAttributes(attrs)
            .build()
    }

    private val loadedKitSounds = mutableMapOf<Pair<DrumKitType, DrumPadType>, Int>()
    private val customSoundIds = mutableMapOf<DrumPadType, Int>()
    private var initialized = false

    suspend fun ensureInitialized() = withContext(Dispatchers.IO) {
        if (initialized) return@withContext
        val kitRoot = File(context.filesDir, "drum_kits").apply { mkdirs() }
        DrumKitType.entries.forEach { kit ->
            val kitDir = File(kitRoot, kit.name.lowercase()).apply { mkdirs() }
            DrumPadType.entries.forEach { pad ->
                val wavFile = File(kitDir, "${pad.name.lowercase()}.wav")
                if (!wavFile.exists()) {
                    val samples = synthesizeDrumSample(kit, pad)
                    WavUtils.writeMonoWav(wavFile, samples, SAMPLE_RATE)
                }
                runCatching {
                    val id = soundPool.load(wavFile.absolutePath, 1)
                    loadedKitSounds[kit to pad] = id
                }
            }
        }
        initialized = true
    }

    fun selectKit(kit: DrumKitType) {
        _state.value = _state.value.copy(selectedKit = kit)
    }

    fun setBpm(bpm: Int) {
        _state.value = _state.value.copy(bpm = bpm.coerceIn(50, 220))
    }

    fun toggleStep(pad: DrumPadType, stepIndex: Int) {
        if (stepIndex !in 0..15) return
        val updated = _state.value.grid.toMutableMap()
        val row = (updated[pad] ?: List(16) { false }).toMutableList()
        row[stepIndex] = !row[stepIndex]
        updated[pad] = row
        _state.value = _state.value.copy(grid = updated)
    }

    fun loadPattern(bpm: Int, kit: DrumKitType, grid: Map<DrumPadType, List<Boolean>>) {
        _state.value = _state.value.copy(
            bpm = bpm.coerceIn(50, 220),
            selectedKit = kit,
            grid = DrumPadType.entries.associateWith { pad ->
                grid[pad]?.take(16)?.let { if (it.size == 16) it else List(16) { idx -> it.getOrElse(idx) { false } } }
                    ?: List(16) { false }
            },
        )
    }

    fun clearGrid() {
        _state.value = _state.value.copy(
            grid = DrumPadType.entries.associateWith { List(16) { false } },
        )
    }

    fun toggleRecordingTaps() {
        _state.value = _state.value.copy(isRecordingTaps = !_state.value.isRecordingTaps)
    }

    fun triggerPad(pad: DrumPadType) {
        val current = _state.value
        val soundId = customSoundIds[pad] ?: loadedKitSounds[current.selectedKit to pad]
        if (soundId != null && soundId != 0) {
            runCatching { soundPool.play(soundId, 1f, 1f, 1, 0, 1f) }
        } else {
            scope.launch {
                ensureInitialized()
                val loaded = customSoundIds[pad] ?: loadedKitSounds[_state.value.selectedKit to pad]
                if (loaded != null && loaded != 0) {
                    runCatching { soundPool.play(loaded, 1f, 1f, 1, 0, 1f) }
                }
            }
        }

        if (current.isRecordingTaps && current.isPlayingLoop && current.currentStep in 0..15) {
            val updated = current.grid.toMutableMap()
            val row = (updated[pad] ?: List(16) { false }).toMutableList()
            row[current.currentStep] = true
            updated[pad] = row
            _state.value = current.copy(grid = updated, lastTriggeredPad = pad)
        } else {
            _state.value = current.copy(lastTriggeredPad = pad)
        }
    }

    suspend fun importCustomSample(pad: DrumPadType, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val customDir = File(context.filesDir, "custom_drums").apply { mkdirs() }
        val target = File(customDir, "${pad.name.lowercase()}_${System.currentTimeMillis()}.wav")

        // If WAV copy directly; otherwise decode to stereo/mono WAV via MediaCodec
        val mime = context.contentResolver.getType(uri) ?: ""
        val saved = if (mime.contains("wav")) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                target.exists() && target.length() > 44
            }.getOrDefault(false)
        } else {
            val decoded = WavUtils.decodeAudioUriToStereoPcm(context, uri, maxDurationSec = 8)
            if (decoded != null) {
                val mono = ShortArray(decoded.second.size) { i ->
                    ((decoded.second[i] + decoded.third[i]) * 0.5f * 32767f).toInt().coerceIn(-32768, 32767).toShort()
                }
                WavUtils.writeMonoWav(target, mono, decoded.first)
                true
            } else false
        }

        if (saved) {
            val sid = runCatching { soundPool.load(target.absolutePath, 1) }.getOrNull()
            if (sid != null && sid != 0) {
                customSoundIds[pad] = sid
                val map = _state.value.customSamples.toMutableMap()
                map[pad] = target.name
                _state.value = _state.value.copy(customSamples = map)
                return@withContext true
            }
        }
        false
    }

    fun toggleLoop() {
        if (_state.value.isPlayingLoop) {
            stopLoop()
        } else {
            startLoop()
        }
    }

    fun startLoop() {
        sequencerJob?.cancel()
        _state.value = _state.value.copy(isPlayingLoop = true)
        sequencerJob = scope.launch {
            ensureInitialized()
            var step = 0
            while (isActive && _state.value.isPlayingLoop) {
                val snapshot = _state.value
                _state.value = snapshot.copy(currentStep = step)
                DrumPadType.entries.forEach { pad ->
                    if (snapshot.grid[pad]?.getOrNull(step) == true) {
                        val id = customSoundIds[pad] ?: loadedKitSounds[snapshot.selectedKit to pad]
                        if (id != null && id != 0) {
                            runCatching { soundPool.play(id, 0.95f, 0.95f, 1, 0, 1f) }
                        }
                    }
                }
                val sixteenthNoteMs = (60_000.0 / snapshot.bpm.coerceIn(50, 220) / 4.0).toLong()
                delay(sixteenthNoteMs)
                step = (step + 1) % 16
            }
        }
    }

    fun stopLoop() {
        sequencerJob?.cancel()
        sequencerJob = null
        _state.value = _state.value.copy(isPlayingLoop = false, currentStep = -1)
    }

    fun release() {
        stopLoop()
        runCatching { soundPool.release() }
    }

    private fun synthesizeDrumSample(kit: DrumKitType, pad: DrumPadType): ShortArray {
        val durationSec = when (pad) {
            DrumPadType.CRASH, DrumPadType.RIDE, DrumPadType.OPEN_HI_HAT -> 0.65f
            DrumPadType.KICK, DrumPadType.TOM -> 0.35f
            else -> 0.22f
        }
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(count)
        val rng = Random(kit.ordinal * 31 + pad.ordinal)

        val basePitch = when (kit) {
            DrumKitType.ACOUSTIC -> 1.0f
            DrumKitType.ELECTRONIC -> 1.15f
            DrumKitType.HIP_HOP -> 0.85f
            DrumKitType.TRAP -> 0.78f
            DrumKitType.ARABIC_PERCUSSION -> 1.32f
            DrumKitType.ORIENTAL_DRUMS -> 1.22f
        }

        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val sample: Float = when (pad) {
                DrumPadType.KICK -> {
                    // Arabic Doum / 808 / Acoustic Kick pitch sweep
                    val startFreq = if (kit == DrumKitType.ARABIC_PERCUSSION) 190f else 155f * basePitch
                    val endFreq = if (kit == DrumKitType.TRAP) 38f else 48f * basePitch
                    val freq = endFreq + (startFreq - endFreq) * exp(-t * 24f)
                    val decay = if (kit == DrumKitType.TRAP) 5.5f else 9.5f
                    sin(2.0 * PI * freq * t).toFloat() * exp(-t * decay)
                }
                DrumPadType.SNARE -> {
                    val bodyFreq = (if (kit == DrumKitType.ARABIC_PERCUSSION) 310f else 185f) * basePitch
                    val tone = sin(2.0 * PI * bodyFreq * t).toFloat() * exp(-t * 18f)
                    val noise = (rng.nextFloat() * 2f - 1f) * exp(-t * 14f)
                    (tone * 0.55f + noise * 0.55f)
                }
                DrumPadType.HI_HAT -> {
                    val noise = (rng.nextFloat() * 2f - 1f)
                    val metallic = sin(2.0 * PI * 4800f * t).toFloat() * 0.35f
                    (noise * 0.65f + metallic) * exp(-t * 48f)
                }
                DrumPadType.OPEN_HI_HAT -> {
                    val noise = (rng.nextFloat() * 2f - 1f)
                    val metallic = sin(2.0 * PI * 5200f * t).toFloat() * 0.4f
                    (noise * 0.6f + metallic) * exp(-t * 6.5f)
                }
                DrumPadType.CRASH -> {
                    val n = (rng.nextFloat() * 2f - 1f)
                    val shimmer = sin(2.0 * PI * 3600f * t).toFloat() * 0.3f +
                        sin(2.0 * PI * 6100f * t).toFloat() * 0.25f
                    (n * 0.55f + shimmer) * exp(-t * 3.8f)
                }
                DrumPadType.RIDE -> {
                    val bell = sin(2.0 * PI * 2900f * basePitch * t).toFloat() * 0.45f +
                        sin(2.0 * PI * 4350f * t).toFloat() * 0.35f
                    val n = (rng.nextFloat() * 2f - 1f) * 0.25f
                    (bell + n) * exp(-t * 5.2f)
                }
                DrumPadType.TOM -> {
                    val f = (120f * basePitch) * (1f + 0.5f * exp(-t * 18f))
                    sin(2.0 * PI * f * t).toFloat() * exp(-t * 8.5f)
                }
                DrumPadType.CLAP -> {
                    val burst = if (t < 0.03f && ((t * 1000).toInt() % 11 < 4)) 1f else exp(-t * 16f)
                    (rng.nextFloat() * 2f - 1f) * burst * 0.85f
                }
                DrumPadType.PERCUSSION -> {
                    // Darbuka Tek / Sagat / Woodblock resonance
                    val f1 = if (kit == DrumKitType.ARABIC_PERCUSSION || kit == DrumKitType.ORIENTAL_DRUMS) 680f else 520f
                    val f2 = f1 * 1.62f
                    (sin(2.0 * PI * f1 * t).toFloat() * 0.6f + sin(2.0 * PI * f2 * t).toFloat() * 0.4f) * exp(-t * 22f)
                }
            }
            out[i] = (sample.coerceIn(-1f, 1f) * 30000f).toInt().toShort()
        }
        return out
    }

    companion object {
        private const val SAMPLE_RATE = 44100
    }
}
