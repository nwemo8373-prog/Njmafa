package com.example.di

import android.content.Context
import androidx.room.Room
import com.example.audio.AudioDspController
import com.example.audio.BluetoothAudioManager
import com.example.audio.DrumAudioEngine
import com.example.audio.KaraokeAudioEngine
import com.example.audio.OnlineStreamMonitor
import com.example.audio.StemSeparatorEngine
import com.example.data.local.LyricsRepository
import com.example.data.local.MediaStoreMusicScanner
import com.example.data.local.db.DrumPatternDao
import com.example.data.local.db.KaraokeRecordingDao
import com.example.data.local.db.NajmDatabase
import com.example.data.local.db.PlaylistDao
import com.example.data.local.db.RadioStationDao
import com.example.data.local.db.StemJobDao
import com.example.data.local.db.TrackStatsDao
import com.example.data.local.prefs.UserPreferencesRepository
import com.example.data.local.prefs.najmDataStore
import com.example.data.security.SecurityManager
import com.example.service.PlaybackController
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): NajmDatabase {
        return Room.databaseBuilder(
            context,
            NajmDatabase::class.java,
            "najm_music_db",
        ).fallbackToDestructiveMigration(dropAllTables = true).build()
    }

    @Provides fun provideTrackStatsDao(db: NajmDatabase): TrackStatsDao = db.trackStatsDao()
    @Provides fun providePlaylistDao(db: NajmDatabase): PlaylistDao = db.playlistDao()
    @Provides fun provideRadioStationDao(db: NajmDatabase): RadioStationDao = db.radioStationDao()
    @Provides fun provideStemJobDao(db: NajmDatabase): StemJobDao = db.stemJobDao()
    @Provides fun provideDrumPatternDao(db: NajmDatabase): DrumPatternDao = db.drumPatternDao()
    @Provides fun provideKaraokeRecordingDao(db: NajmDatabase): KaraokeRecordingDao = db.karaokeRecordingDao()

    @Provides
    @Singleton
    fun providePreferencesRepository(@ApplicationContext context: Context): UserPreferencesRepository {
        return UserPreferencesRepository(context.najmDataStore)
    }

    @Provides
    @Singleton
    fun provideSecurityManager(@ApplicationContext context: Context): SecurityManager {
        return SecurityManager(context)
    }

    @Provides
    @Singleton
    fun provideMusicScanner(@ApplicationContext context: Context): MediaStoreMusicScanner {
        return MediaStoreMusicScanner(context)
    }

    @Provides
    @Singleton
    fun provideLyricsRepository(@ApplicationContext context: Context): LyricsRepository {
        return LyricsRepository(context)
    }

    @Provides
    @Singleton
    fun provideAudioDspController(@ApplicationContext context: Context): AudioDspController {
        return AudioDspController(context)
    }

    @Provides
    @Singleton
    fun provideBluetoothAudioManager(@ApplicationContext context: Context): BluetoothAudioManager {
        return BluetoothAudioManager(context)
    }

    @Provides
    @Singleton
    fun provideOnlineStreamMonitor(@ApplicationContext context: Context): OnlineStreamMonitor {
        return OnlineStreamMonitor(context)
    }

    @Provides
    @Singleton
    fun provideDrumAudioEngine(@ApplicationContext context: Context): DrumAudioEngine {
        return DrumAudioEngine(context)
    }

    @Provides
    @Singleton
    fun provideStemSeparatorEngine(
        @ApplicationContext context: Context,
        stemJobDao: StemJobDao,
    ): StemSeparatorEngine {
        return StemSeparatorEngine(context, stemJobDao)
    }

    @Provides
    @Singleton
    fun provideKaraokeAudioEngine(
        @ApplicationContext context: Context,
        recordingDao: KaraokeRecordingDao,
    ): KaraokeAudioEngine {
        return KaraokeAudioEngine(context, recordingDao)
    }

    @Provides
    @Singleton
    fun providePlaybackController(
        @ApplicationContext context: Context,
        prefsRepo: UserPreferencesRepository,
        trackStatsDao: TrackStatsDao,
        dspController: AudioDspController,
    ): PlaybackController {
        return PlaybackController(context, prefsRepo, trackStatsDao, dspController)
    }
}
