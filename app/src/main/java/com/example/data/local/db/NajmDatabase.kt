package com.example.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        TrackStatsEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        RadioStationEntity::class,
        StemJobEntity::class,
        DrumPatternEntity::class,
        KaraokeRecordingEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class NajmDatabase : RoomDatabase() {
    abstract fun trackStatsDao(): TrackStatsDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun radioStationDao(): RadioStationDao
    abstract fun stemJobDao(): StemJobDao
    abstract fun drumPatternDao(): DrumPatternDao
    abstract fun karaokeRecordingDao(): KaraokeRecordingDao
}
