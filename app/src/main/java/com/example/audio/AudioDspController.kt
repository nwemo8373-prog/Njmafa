package com.example.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.media.audiofx.Visualizer
import androidx.core.content.ContextCompat
import com.example.domain.model.EqualizerPreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.hypot
import kotlin.math.roundToInt

data class AudioDspState(
    val audioSessionId: Int = 0,
    val hardwareBandCount: Int = 5,
    val bandCenterFreqHz: List<Int> = listOf(60, 230, 910, 3600, 14000),
    val minBandMb: Int = -1500,
    val maxBandMb: Int = 1500,
    val normalizedBands: List<Float> = EqualizerPreset.POP.normalizedCurve,
    val bassBoostStrength: Int = 350,
    val virtualizerStrength: Int = 250,
    val trebleBoost: Float = 0.25f,
    val balance: Float = 0f,
    val normalizationEnabled: Boolean = false,
    val safeVolumeLimit: Boolean = true,
    val enabled: Boolean = true,
    val activePreset: EqualizerPreset = EqualizerPreset.POP,
    val spectrumBars: List<Float> = List(24) { 0.08f },
    val isHardwareVisualizerActive: Boolean = false,
)

class AudioDspController(private val context: Context) {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var visualizer: Visualizer? = null

    private val _state = MutableStateFlow(AudioDspState())
    val state: StateFlow<AudioDspState> = _state.asStateFlow()

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId == 0 || audioSessionId == _state.value.audioSessionId) return
        releaseEffects()

        runCatching {
            val eq = Equalizer(0, audioSessionId).apply { enabled = _state.value.enabled }
            val numBands = eq.numberOfBands.toInt().coerceAtLeast(1)
            val range = eq.bandLevelRange
            val minMb = range.getOrNull(0)?.toInt() ?: -1500
            val maxMb = range.getOrNull(1)?.toInt() ?: 1500
            val freqs = (0 until numBands).map { idx -> eq.getCenterFreq(idx.toShort()) / 1000 }
            equalizer = eq

            val bass = runCatching {
                BassBoost(0, audioSessionId).apply {
                    enabled = _state.value.enabled
                    if (strengthSupported) {
                        setStrength(_state.value.bassBoostStrength.toShort())
                    }
                }
            }.getOrNull()
            bassBoost = bass

            val virt = runCatching {
                Virtualizer(0, audioSessionId).apply {
                    enabled = _state.value.enabled
                    if (strengthSupported) {
                        setStrength(_state.value.virtualizerStrength.toShort())
                    }
                }
            }.getOrNull()
            virtualizer = virt

            val loudness = runCatching {
                LoudnessEnhancer(audioSessionId).apply {
                    enabled = _state.value.enabled && _state.value.normalizationEnabled
                    setTargetGain(if (_state.value.normalizationEnabled) 350 else 0)
                }
            }.getOrNull()
            loudnessEnhancer = loudness

            _state.value = _state.value.copy(
                audioSessionId = audioSessionId,
                hardwareBandCount = numBands,
                bandCenterFreqHz = freqs,
                minBandMb = minMb,
                maxBandMb = maxMb,
            )

            applyBandsToHardware(_state.value.normalizedBands)
            attachVisualizerIfPermitted(audioSessionId)
        }
    }

    fun attachVisualizerIfPermitted(audioSessionId: Int) {
        if (audioSessionId == 0) return
        val hasAudioPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasAudioPerm) {
            _state.value = _state.value.copy(isHardwareVisualizerActive = false)
            return
        }

        runCatching {
            visualizer?.release()
            val captureSize = Visualizer.getCaptureSizeRange()[1].coerceAtMost(256)
            val viz = Visualizer(audioSessionId).apply {
                this.captureSize = captureSize
                setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            v: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int,
                        ) {
                        }

                        override fun onFftDataCapture(
                            v: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int,
                        ) {
                            if (fft == null || fft.size < 4) return
                            val bars = MutableList(24) { 0.08f }
                            val usableBins = (fft.size / 2 - 1).coerceAtLeast(1)
                            for (i in 0 until 24) {
                                val binIdx = ((i + 1) * usableBins / 24).coerceIn(1, usableBins)
                                val real = fft[2 * binIdx].toFloat()
                                val imag = fft.getOrElse(2 * binIdx + 1) { 0 }.toFloat()
                                val mag = hypot(real, imag) / 128f
                                bars[i] = mag.coerceIn(0.06f, 1.0f)
                            }
                            _state.value = _state.value.copy(
                                spectrumBars = bars,
                                isHardwareVisualizerActive = true,
                            )
                        }
                    },
                    Visualizer.getMaxCaptureRate() / 2,
                    false,
                    true,
                )
                enabled = true
            }
            visualizer = viz
        }
    }

    fun updateSettings(
        enabled: Boolean,
        preset: EqualizerPreset,
        normalizedBands: List<Float>,
        bassStrength: Int,
        virtualizerStrength: Int,
        trebleBoost: Float,
        balance: Float,
        normalizationEnabled: Boolean,
        safeVolumeLimit: Boolean,
    ) {
        val clampedBands = normalizedBands.map { it.coerceIn(0f, 1f) }
        _state.value = _state.value.copy(
            enabled = enabled,
            activePreset = preset,
            normalizedBands = clampedBands,
            bassBoostStrength = bassStrength.coerceIn(0, 1000),
            virtualizerStrength = virtualizerStrength.coerceIn(0, 1000),
            trebleBoost = trebleBoost.coerceIn(0f, 1f),
            balance = balance.coerceIn(-1f, 1f),
            normalizationEnabled = normalizationEnabled,
            safeVolumeLimit = safeVolumeLimit,
        )

        runCatching {
            equalizer?.enabled = enabled
            applyBandsToHardware(clampedBands)
            bassBoost?.apply {
                this.enabled = enabled
                if (strengthSupported) setStrength(bassStrength.coerceIn(0, 1000).toShort())
            }
            virtualizer?.apply {
                this.enabled = enabled
                if (strengthSupported) setStrength(virtualizerStrength.coerceIn(0, 1000).toShort())
            }
            loudnessEnhancer?.apply {
                this.enabled = enabled && normalizationEnabled
                val gainMb = if (normalizationEnabled) {
                    if (safeVolumeLimit) 300 else 550
                } else 0
                setTargetGain(gainMb)
            }
        }
    }

    private fun applyBandsToHardware(normalizedBands: List<Float>) {
        val eq = equalizer ?: return
        val hwBands = eq.numberOfBands.toInt()
        val minMb = _state.value.minBandMb
        val maxMb = _state.value.maxBandMb
        val trebleOffset = (_state.value.trebleBoost - 0.25f) * 0.25f

        for (i in 0 until hwBands) {
            val mappedIdx = ((i.toFloat() / hwBands.coerceAtLeast(1)) * normalizedBands.size)
                .toInt()
                .coerceIn(0, normalizedBands.lastIndex)
            val norm = (normalizedBands[mappedIdx] + if (i >= hwBands - 2) trebleOffset else 0f)
                .coerceIn(0f, 1f)
            val levelMb = (minMb + norm * (maxMb - minMb)).roundToInt().coerceIn(minMb, maxMb)
            runCatching { eq.setBandLevel(i.toShort(), levelMb.toShort()) }
        }
    }

    fun releaseEffects() {
        runCatching { visualizer?.release() }
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        visualizer = null
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
    }
}
