package com.example.data.local.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "track_stats")
data class TrackStatsEntity(
    @PrimaryKey val trackId: String,
    val playCount: Int = 0,
    val isFavorite: Boolean = false,
    val lastPositionMs: Long = 0L,
    val lastPlayedAt: Long = 0L,
    val customLyricsPath: String? = null,
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"],
)
data class PlaylistTrackCrossRef(
    val playlistId: Long,
    val trackId: String,
    val addedAt: Long = System.currentTimeMillis(),
)

data class PlaylistWithTrackRefs(
    @Embedded val playlist: PlaylistEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "playlistId",
        entity = PlaylistTrackCrossRef::class,
    )
    val trackRefs: List<PlaylistTrackCrossRef>,
)

@Entity(tableName = "radio_stations")
data class RadioStationEntity(
    @PrimaryKey val id: String,
    val name: String,
    val genre: String,
    val streamUrl: String,
    val country: String,
    val bitrateKbps: Int,
    val isFavorite: Boolean = false,
    val isCustom: Boolean = false,
)

@Entity(tableName = "stem_jobs")
data class StemJobEntity(
    @PrimaryKey val id: String,
    val sourceTitle: String,
    val sourceUri: String,
    val modeName: String,
    val qualityName: String,
    val statusName: String,
    val progress: Float,
    val statusMessage: String,
    val vocalsPath: String? = null,
    val instrumentalPath: String? = null,
    val drumsPath: String? = null,
    val bassPath: String? = null,
    val otherPath: String? = null,
    val fullMixPath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "drum_patterns")
data class DrumPatternEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val bpm: Int,
    val kitName: String,
    val stepsJson: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "karaoke_recordings")
data class KaraokeRecordingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val songTitle: String,
    val filePath: String,
    val durationMs: Long,
    val musicVolume: Float,
    val micVolume: Float,
    val createdAt: Long = System.currentTimeMillis(),
)
