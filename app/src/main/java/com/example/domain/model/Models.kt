package com.example.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class AudioTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val folderName: String,
    val durationMs: Long,
    val contentUri: String,
    val artworkUri: String? = null,
    val mimeType: String = "audio/mpeg",
    val extension: String = "mp3",
    val sizeBytes: Long = 0L,
    val dateAddedSec: Long = 0L,
    val playCount: Int = 0,
    val isFavorite: Boolean = false,
    val lastPositionMs: Long = 0L,
    val isLocal: Boolean = true,
    val isStream: Boolean = false,
)

data class ArtistSummary(
    val name: String,
    val trackCount: Int,
    val albumCount: Int,
    val artworkUri: String?,
)

data class AlbumSummary(
    val name: String,
    val artist: String,
    val trackCount: Int,
    val artworkUri: String?,
)

data class FolderSummary(
    val name: String,
    val trackCount: Int,
)

data class PlaylistSummary(
    val id: Long,
    val name: String,
    val trackCount: Int,
    val createdAt: Long,
    val trackIds: List<String> = emptyList(),
)

enum class RepeatMode {
    OFF,
    ALL,
    ONE,
}

enum class StemType(val labelEn: String, val labelAr: String, val fileName: String) {
    VOCALS("Vocals", "صوت المطرب", "vocals.wav"),
    INSTRUMENTAL("Instrumental", "الموسيقى فقط", "instrumental.wav"),
    DRUMS("Drums", "الدرامز والإيقاع", "drums.wav"),
    BASS("Bass", "البيس", "bass.wav"),
    OTHER("Other Instruments", "الآلات الأخرى", "other.wav"),
    FULL_MIX("Full Mix", "الملف الأصلي", "full_mix.wav"),
}

enum class StemQuality(val label: String, val sampleRateHz: Int, val overlap: Float) {
    FAST("Fast (Draft)", 22050, 0.1f),
    BALANCED("Balanced (Standard)", 44100, 0.25f),
    STUDIO("Studio (High Precision)", 44100, 0.5f),
}

enum class StemProcessingMode(val labelEn: String, val labelAr: String) {
    LOCAL_ONNX("On-Device Offline (ONNX)", "معالجة محلية على الجهاز"),
    CLOUD_BACKEND("Cloud Processing Server", "معالجة سحابية عبر الخادم"),
}

enum class StemJobStatus {
    PENDING,
    RUNNING,
    COMPLETED,
    FAILED,
    MODEL_MISSING,
    HARDWARE_UNSUPPORTED,
}

data class StemJob(
    val id: String,
    val sourceTitle: String,
    val sourceUri: String,
    val mode: StemProcessingMode,
    val quality: StemQuality,
    val status: StemJobStatus,
    val progress: Float,
    val statusMessage: String = "",
    val stemPaths: Map<StemType, String> = emptyMap(),
    val createdAt: Long = System.currentTimeMillis(),
)

enum class DrumPadType(val label: String, val shortLabel: String) {
    KICK("Kick", "KCK"),
    SNARE("Snare", "SNR"),
    HI_HAT("Hi-Hat", "HH"),
    OPEN_HI_HAT("Open Hi-Hat", "OHH"),
    CRASH("Crash", "CRS"),
    RIDE("Ride", "RDE"),
    TOM("Tom", "TOM"),
    CLAP("Clap", "CLP"),
    PERCUSSION("Percussion", "PRC"),
}

enum class DrumKitType(val labelEn: String, val labelAr: String) {
    ACOUSTIC("Acoustic Drums", "درامز أكوستيك"),
    ELECTRONIC("Electronic Drums", "درامز إلكتروني"),
    HIP_HOP("Hip-Hop", "هيب هوب"),
    TRAP("Trap", "تراب"),
    ARABIC_PERCUSSION("Arabic Percussion", "إيقاع عربي"),
    ORIENTAL_DRUMS("Oriental Drums", "طبول شرقية"),
}

data class DrumPattern(
    val id: Long = 0L,
    val name: String,
    val bpm: Int,
    val kitType: DrumKitType,
    val grid: Map<DrumPadType, List<Boolean>>,
    val createdAt: Long = System.currentTimeMillis(),
)

enum class EqualizerPreset(val labelEn: String, val labelAr: String, val normalizedCurve: List<Float>) {
    POP("Pop", "بوب", listOf(0.45f, 0.55f, 0.68f, 0.65f, 0.50f, 0.48f, 0.58f, 0.65f, 0.62f, 0.55f)),
    ROCK("Rock", "روك", listOf(0.75f, 0.68f, 0.55f, 0.42f, 0.40f, 0.52f, 0.65f, 0.72f, 0.78f, 0.76f)),
    JAZZ("Jazz", "جاز", listOf(0.58f, 0.55f, 0.48f, 0.52f, 0.65f, 0.68f, 0.60f, 0.55f, 0.60f, 0.62f)),
    CLASSICAL("Classical", "كلاسيكي", listOf(0.62f, 0.58f, 0.52f, 0.50f, 0.48f, 0.50f, 0.58f, 0.66f, 0.72f, 0.70f)),
    HIP_HOP("Hip-Hop", "هيب هوب", listOf(0.84f, 0.78f, 0.64f, 0.48f, 0.44f, 0.48f, 0.56f, 0.62f, 0.65f, 0.60f)),
    ELECTRONIC("Electronic", "إلكتروني", listOf(0.80f, 0.74f, 0.58f, 0.45f, 0.46f, 0.55f, 0.66f, 0.74f, 0.78f, 0.76f)),
    VOCAL("Vocal", "صوت واضح", listOf(0.35f, 0.38f, 0.45f, 0.64f, 0.76f, 0.78f, 0.72f, 0.62f, 0.52f, 0.46f)),
    ARABIC("Arabic Music", "موسيقى عربية", listOf(0.72f, 0.66f, 0.58f, 0.62f, 0.74f, 0.76f, 0.68f, 0.62f, 0.66f, 0.60f)),
    BASS_HEAVY("Bass Heavy", "بيس عميق", listOf(0.92f, 0.88f, 0.76f, 0.55f, 0.45f, 0.45f, 0.50f, 0.54f, 0.56f, 0.55f)),
    CUSTOM("Custom", "مخصص", List(10) { 0.5f }),
}

data class LyricLine(
    val timestampMs: Long,
    val text: String,
)

data class RadioStation(
    val id: String,
    val name: String,
    val genre: String,
    val streamUrl: String,
    val country: String = "Global",
    val bitrateKbps: Int = 128,
    val isFavorite: Boolean = false,
    val isCustom: Boolean = false,
)

data class KaraokeRecording(
    val id: Long = 0L,
    val songTitle: String,
    val filePath: String,
    val durationMs: Long,
    val musicVolume: Float,
    val micVolume: Float,
    val createdAt: Long = System.currentTimeMillis(),
)

data class BluetoothAudioDevice(
    val id: String,
    val name: String,
    val deviceType: String,
    val isConnected: Boolean,
    val supportsHighRes: Boolean = false,
)
