package com.example.data.local.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackStatsDao {
    @Query("SELECT * FROM track_stats")
    fun observeAllStats(): Flow<List<TrackStatsEntity>>

    @Query("SELECT * FROM track_stats WHERE trackId = :trackId LIMIT 1")
    suspend fun getStats(trackId: String): TrackStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStats(entity: TrackStatsEntity)

    @Query("SELECT * FROM track_stats WHERE isFavorite = 1 ORDER BY lastPlayedAt DESC")
    fun observeFavorites(): Flow<List<TrackStatsEntity>>

    @Query("SELECT * FROM track_stats WHERE playCount > 0 ORDER BY playCount DESC LIMIT 50")
    fun observeMostPlayed(): Flow<List<TrackStatsEntity>>
}

@Dao
interface PlaylistDao {
    @Transaction
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistWithTrackRefs>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun clearPlaylistTracks(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addTrackToPlaylist(crossRef: PlaylistTrackCrossRef)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String)
}

@Dao
interface RadioStationDao {
    @Query("SELECT * FROM radio_stations ORDER BY isFavorite DESC, isCustom DESC, name ASC")
    fun observeStations(): Flow<List<RadioStationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(stations: List<RadioStationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStation(station: RadioStationEntity)

    @Query("UPDATE radio_stations SET isFavorite = :favorite WHERE id = :stationId")
    suspend fun setFavorite(stationId: String, favorite: Boolean)

    @Query("DELETE FROM radio_stations WHERE id = :stationId")
    suspend fun deleteStation(stationId: String)
}

@Dao
interface StemJobDao {
    @Query("SELECT * FROM stem_jobs ORDER BY createdAt DESC")
    fun observeJobs(): Flow<List<StemJobEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJob(job: StemJobEntity)

    @Query("DELETE FROM stem_jobs WHERE id = :jobId")
    suspend fun deleteJob(jobId: String)

    @Query("DELETE FROM stem_jobs")
    suspend fun deleteAllJobs()
}

@Dao
interface DrumPatternDao {
    @Query("SELECT * FROM drum_patterns ORDER BY createdAt DESC")
    fun observePatterns(): Flow<List<DrumPatternEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPattern(pattern: DrumPatternEntity): Long

    @Query("DELETE FROM drum_patterns WHERE id = :id")
    suspend fun deletePattern(id: Long)
}

@Dao
interface KaraokeRecordingDao {
    @Query("SELECT * FROM karaoke_recordings ORDER BY createdAt DESC")
    fun observeRecordings(): Flow<List<KaraokeRecordingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecording(recording: KaraokeRecordingEntity): Long

    @Delete
    suspend fun deleteRecording(recording: KaraokeRecordingEntity)
}
