package com.example.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.domain.model.EqualizerPreset
import com.example.domain.model.RepeatMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.najmDataStore: DataStore<Preferences> by preferencesDataStore(name = "najm_music_prefs")

data class UserSettings(
    val lastTrackId: String = "",
    val lastTrackUri: String = "",
    val lastPositionMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val shuffleEnabled: Boolean = false,
    val eqEnabled: Boolean = true,
    val eqPreset: EqualizerPreset = EqualizerPreset.POP,
    val eqBandLevels: List<Float> = EqualizerPreset.POP.normalizedCurve,
    val bassBoostStrength: Int = 350,
    val virtualizerStrength: Int = 250,
    val trebleBoostLevel: Float = 0.25f,
    val stereoBalance: Float = 0f,
    val normalizationEnabled: Boolean = false,
    val safeVolumeLimit: Boolean = true,
    val autoPauseOnBtDisconnect: Boolean = true,
    val autoResumeOnBtConnect: Boolean = false,
    val bluetoothHighResPreferred: Boolean = true,
    val lyricsFontSizeSp: Float = 20f,
    val appLockEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val hideNotificationMetadata: Boolean = false,
    val cloudUploadConsent: Boolean = false,
    val cloudBackendUrl: String = BuildConfig.NAJM_CLOUD_API_URL,
    val streamBitrateKbps: Int = 192,
)

class UserPreferencesRepository(private val dataStore: DataStore<Preferences>) {

    private object Keys {
        val LAST_TRACK_ID = stringPreferencesKey("last_track_id")
        val LAST_TRACK_URI = stringPreferencesKey("last_track_uri")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val REPEAT_MODE = stringPreferencesKey("repeat_mode")
        val SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS = stringPreferencesKey("eq_bands")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val VIRTUALIZER = intPreferencesKey("virtualizer")
        val TREBLE_BOOST = floatPreferencesKey("treble_boost")
        val STEREO_BALANCE = floatPreferencesKey("stereo_balance")
        val NORMALIZATION = booleanPreferencesKey("normalization")
        val SAFE_VOLUME_LIMIT = booleanPreferencesKey("safe_volume_limit")
        val BT_AUTO_PAUSE = booleanPreferencesKey("bt_auto_pause")
        val BT_AUTO_RESUME = booleanPreferencesKey("bt_auto_resume")
        val BT_HIGH_RES = booleanPreferencesKey("bt_high_res")
        val LYRICS_FONT_SIZE = floatPreferencesKey("lyrics_font_size")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val HIDE_NOTIF_METADATA = booleanPreferencesKey("hide_notif_metadata")
        val CLOUD_UPLOAD_CONSENT = booleanPreferencesKey("cloud_upload_consent")
        val CLOUD_BACKEND_URL = stringPreferencesKey("cloud_backend_url")
        val STREAM_BITRATE = intPreferencesKey("stream_bitrate")
    }

    val settingsFlow: Flow<UserSettings> = dataStore.data.map { prefs ->
        val preset = runCatching {
            EqualizerPreset.valueOf(prefs[Keys.EQ_PRESET] ?: EqualizerPreset.POP.name)
        }.getOrDefault(EqualizerPreset.POP)
        val bandList = prefs[Keys.EQ_BANDS]
            ?.split(",")
            ?.mapNotNull { it.toFloatOrNull() }
            ?.takeIf { it.size == 10 }
            ?: preset.normalizedCurve

        val repeat = runCatching {
            RepeatMode.valueOf(prefs[Keys.REPEAT_MODE] ?: RepeatMode.OFF.name)
        }.getOrDefault(RepeatMode.OFF)

        UserSettings(
            lastTrackId = prefs[Keys.LAST_TRACK_ID] ?: "",
            lastTrackUri = prefs[Keys.LAST_TRACK_URI] ?: "",
            lastPositionMs = prefs[Keys.LAST_POSITION_MS] ?: 0L,
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
            repeatMode = repeat,
            shuffleEnabled = prefs[Keys.SHUFFLE_ENABLED] ?: false,
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: true,
            eqPreset = preset,
            eqBandLevels = bandList,
            bassBoostStrength = prefs[Keys.BASS_BOOST] ?: 350,
            virtualizerStrength = prefs[Keys.VIRTUALIZER] ?: 250,
            trebleBoostLevel = prefs[Keys.TREBLE_BOOST] ?: 0.25f,
            stereoBalance = prefs[Keys.STEREO_BALANCE] ?: 0f,
            normalizationEnabled = prefs[Keys.NORMALIZATION] ?: false,
            safeVolumeLimit = prefs[Keys.SAFE_VOLUME_LIMIT] ?: true,
            autoPauseOnBtDisconnect = prefs[Keys.BT_AUTO_PAUSE] ?: true,
            autoResumeOnBtConnect = prefs[Keys.BT_AUTO_RESUME] ?: false,
            bluetoothHighResPreferred = prefs[Keys.BT_HIGH_RES] ?: true,
            lyricsFontSizeSp = prefs[Keys.LYRICS_FONT_SIZE] ?: 20f,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            hideNotificationMetadata = prefs[Keys.HIDE_NOTIF_METADATA] ?: false,
            cloudUploadConsent = prefs[Keys.CLOUD_UPLOAD_CONSENT] ?: false,
            cloudBackendUrl = prefs[Keys.CLOUD_BACKEND_URL] ?: BuildConfig.NAJM_CLOUD_API_URL,
            streamBitrateKbps = prefs[Keys.STREAM_BITRATE] ?: 192,
        )
    }

    suspend fun saveLastPlayback(trackId: String, trackUri: String, positionMs: Long) {
        dataStore.edit { prefs ->
            prefs[Keys.LAST_TRACK_ID] = trackId
            prefs[Keys.LAST_TRACK_URI] = trackUri
            prefs[Keys.LAST_POSITION_MS] = positionMs
        }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        dataStore.edit { it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setRepeatMode(mode: RepeatMode) {
        dataStore.edit { it[Keys.REPEAT_MODE] = mode.name }
    }

    suspend fun setShuffle(enabled: Boolean) {
        dataStore.edit { it[Keys.SHUFFLE_ENABLED] = enabled }
    }

    suspend fun setEqualizerState(
        enabled: Boolean,
        preset: EqualizerPreset,
        bands: List<Float>,
        bassBoost: Int,
        virtualizer: Int,
        treble: Float,
        balance: Float,
        normalization: Boolean,
        safeVolume: Boolean,
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.EQ_ENABLED] = enabled
            prefs[Keys.EQ_PRESET] = preset.name
            prefs[Keys.EQ_BANDS] = bands.joinToString(",")
            prefs[Keys.BASS_BOOST] = bassBoost.coerceIn(0, 1000)
            prefs[Keys.VIRTUALIZER] = virtualizer.coerceIn(0, 1000)
            prefs[Keys.TREBLE_BOOST] = treble.coerceIn(0f, 1f)
            prefs[Keys.STEREO_BALANCE] = balance.coerceIn(-1f, 1f)
            prefs[Keys.NORMALIZATION] = normalization
            prefs[Keys.SAFE_VOLUME_LIMIT] = safeVolume
        }
    }

    suspend fun setBluetoothSettings(
        autoPauseOnDisconnect: Boolean,
        autoResumeOnConnect: Boolean,
        highResPreferred: Boolean,
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.BT_AUTO_PAUSE] = autoPauseOnDisconnect
            prefs[Keys.BT_AUTO_RESUME] = autoResumeOnConnect
            prefs[Keys.BT_HIGH_RES] = highResPreferred
        }
    }

    suspend fun setLyricsFontSize(fontSizeSp: Float) {
        dataStore.edit { it[Keys.LYRICS_FONT_SIZE] = fontSizeSp.coerceIn(14f, 34f) }
    }

    suspend fun setSecuritySettings(
        appLockEnabled: Boolean,
        biometricEnabled: Boolean,
        hideNotificationMetadata: Boolean,
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.APP_LOCK_ENABLED] = appLockEnabled
            prefs[Keys.BIOMETRIC_ENABLED] = biometricEnabled
            prefs[Keys.HIDE_NOTIF_METADATA] = hideNotificationMetadata
        }
    }

    suspend fun setCloudSettings(consent: Boolean, backendUrl: String) {
        dataStore.edit { prefs ->
            prefs[Keys.CLOUD_UPLOAD_CONSENT] = consent
            prefs[Keys.CLOUD_BACKEND_URL] = backendUrl.trim()
        }
    }

    suspend fun setStreamBitrate(kbps: Int) {
        dataStore.edit { it[Keys.STREAM_BITRATE] = kbps }
    }
}
