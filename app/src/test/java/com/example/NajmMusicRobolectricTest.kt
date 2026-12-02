package com.example

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.audio.BluetoothAudioManager
import com.example.audio.DrumAudioEngine
import com.example.audio.StemSeparatorEngine
import com.example.audio.WavUtils
import com.example.data.local.LyricsRepository
import com.example.data.local.MediaStoreMusicScanner
import com.example.data.local.db.NajmDatabase
import com.example.data.local.db.PlaylistEntity
import com.example.data.local.db.PlaylistTrackCrossRef
import com.example.data.local.prefs.UserPreferencesRepository
import com.example.data.security.FirebaseSafetyHelper
import com.example.data.security.SecurityManager
import com.example.domain.model.AudioTrack
import com.example.domain.model.DrumKitType
import com.example.domain.model.DrumPadType
import com.example.domain.model.StemJobStatus
import com.example.domain.model.StemProcessingMode
import com.example.domain.model.StemQuality
import com.example.service.NajmPlaybackService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NajmMusicRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: NajmDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, NajmDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `supported local audio formats include mp3 wav flac aac m4a ogg opus`() {
        val exts = listOf("mp3", "wav", "flac", "aac", "m4a", "ogg", "opus")
        exts.forEach { ext ->
            assertTrue(
                "Expected $ext to be supported",
                MediaStoreMusicScanner.isSupportedFormat(ext, "audio/$ext"),
            )
        }
    }

    @Test
    fun `denied storage permission returns empty library gracefully without crash`() = runBlocking {
        val scanner = MediaStoreMusicScanner(context)
        assertFalse(scanner.hasAudioPermission())
        val scanned = scanner.scanDeviceAudio()
        assertTrue(scanned.isEmpty())
    }

    @Test
    fun `playback service declared with mediaPlayback foreground service type for lockscreen and notifications`() {
        val pm = context.packageManager
        val info = pm.getServiceInfo(
            ComponentName(context, NajmPlaybackService::class.java),
            PackageManager.GET_META_DATA,
        )
        assertTrue(info.exported)
        assertEquals(
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            info.foregroundServiceType and ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )
    }

    @Test
    fun `missing firebase config does not crash and reports uninitialized safely`() {
        assertFalse(FirebaseSafetyHelper.isFirebaseInitialized(context))
        assertNull(FirebaseSafetyHelper.getOptionalWebClientId(context))
    }

    @Test
    fun `playlist creation and track assignment persist offline in Room`() = runBlocking {
        val dao = db.playlistDao()
        val id = dao.insertPlaylist(PlaylistEntity(name = "Night Vibes"))
        dao.addTrackToPlaylist(PlaylistTrackCrossRef(playlistId = id, trackId = "ms_101"))
        val playlists = dao.observePlaylists().first()
        assertEquals(1, playlists.size)
        assertEquals("Night Vibes", playlists.first().playlist.name)
        assertEquals(listOf("ms_101"), playlists.first().trackRefs.map { it.trackId })
    }

    @Test
    fun `stem separation never fakes results when local ONNX model is missing`() = runBlocking {
        val engine = StemSeparatorEngine(context, db.stemJobDao())
        val track = AudioTrack(
            id = "t1",
            title = "Test Song",
            artist = "Najm",
            album = "Album",
            folderName = "Music",
            durationMs = 120_000L,
            contentUri = "content://media/external/audio/media/1",
        )
        val job = engine.runSeparation(
            track = track,
            mode = StemProcessingMode.LOCAL_ONNX,
            quality = StemQuality.BALANCED,
            cloudBackendUrl = "",
            cloudConsentGranted = false,
            onProgress = { _, _ -> },
        )
        assertTrue(
            job.status == StemJobStatus.MODEL_MISSING ||
                job.status == StemJobStatus.HARDWARE_UNSUPPORTED,
        )
        assertTrue(job.stemPaths.isEmpty())
    }

    @Test
    fun `drum studio initializes kits toggles steps and writes valid wav output`() = runBlocking {
        val drumEngine = DrumAudioEngine(context)
        drumEngine.selectKit(DrumKitType.ARABIC_PERCUSSION)
        drumEngine.setBpm(128)
        drumEngine.toggleStep(DrumPadType.KICK, 2)
        assertEquals(DrumKitType.ARABIC_PERCUSSION, drumEngine.state.value.selectedKit)
        assertEquals(128, drumEngine.state.value.bpm)
        assertTrue(drumEngine.state.value.grid[DrumPadType.KICK]!![2])

        val wav = File(context.cacheDir, "test_drum.wav")
        WavUtils.writeMonoWav(wav, shortArrayOf(0, 1200, -1200, 500), 44100)
        val parsed = WavUtils.readWavAsFloatMono(wav)
        assertEquals(44100, parsed?.first)
        assertEquals(4, parsed?.second?.size)
        drumEngine.release()
    }

    @Test
    fun `lrc parser synchronizes bilingual arabic and english lyrics`() {
        val repo = LyricsRepository(context)
        val lrc = """
            [00:05.00] سطعت نجوم الليل
            [00:12.50] Shining through the dark studio
        """.trimIndent()
        val lines = repo.parseLrc(lrc)
        assertEquals(2, lines.size)
        assertEquals(0, repo.activeLineIndex(lines, 7_000L))
        assertEquals(1, repo.activeLineIndex(lines, 15_000L))
    }

    @Test
    fun `bluetooth audio manager and security pin vault operate offline`() = runBlocking {
        val bt = BluetoothAudioManager(context)
        bt.refreshDevices()
        assertTrue(bt.routeState.value.activeRouteName.isNotBlank())

        val sec = SecurityManager(context)
        sec.savePin("2468")
        assertTrue(sec.isPinConfigured())
        assertTrue(sec.verifyPin("2468"))
        assertFalse(sec.verifyPin("0000"))

        val dsFile = File(context.cacheDir, "test_prefs_${System.nanoTime()}.preferences_pb")
        val ds = PreferenceDataStoreFactory.create { dsFile }
        val prefs = UserPreferencesRepository(ds)
        prefs.setSecuritySettings(appLockEnabled = true, biometricEnabled = false, hideNotificationMetadata = true)
        val loaded = prefs.settingsFlow.first()
        assertTrue(loaded.appLockEnabled)
        assertTrue(loaded.hideNotificationMetadata)
    }
}
