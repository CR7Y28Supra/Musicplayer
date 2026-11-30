package com.example.musicplayer.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import kotlinx.serialization.Serializable

@Entity(tableName = "tracks")
@Serializable
data class TrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String?,
    val duration: Long,
    val artworkUrl: String?,
    val sourceUrl: String?,
    val localPath: String?,
    val isDownloaded: Boolean = false,
    val downloadProgress: Float = 0f,
    val dateAdded: Long = System.currentTimeMillis(),
    val lastPlayed: Long = 0,
    val playCount: Int = 0,
    val genre: String?,
    val year: Int?,
    val trackNumber: Int?,
    val albumArtist: String?,
    val composer: String?,
    val lyrics: String?
)

@Entity(tableName = "playlists")
@Serializable
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String?,
    val artworkUrl: String?,
    val trackIds: String, // JSON array of track IDs
    val dateCreated: Long = System.currentTimeMillis(),
    val dateModified: Long = System.currentTimeMillis(),
    val isSmart: Boolean = false,
    val smartCriteria: String? // JSON for smart playlist rules
)

@Entity(tableName = "playlist_tracks", primaryKeys = ["playlistId", "trackId"])
@Serializable
data class PlaylistTrackCrossRef(
    val playlistId: String,
    val trackId: String,
    val position: Int
)

@Entity(tableName = "recently_played")
@Serializable
data class RecentlyPlayedEntity(
    @PrimaryKey val trackId: String,
    val playedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorites")
@Serializable
data class FavoriteEntity(
    @PrimaryKey val trackId: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "equalizer_presets")
@Serializable
data class EqualizerPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val bands: String, // JSON array of band gains
    val isSystem: Boolean = false
)

@Entity(tableName = "sleep_timers")
@Serializable
data class SleepTimerEntity(
    @PrimaryKey val id: String = "default",
    val durationMs: Long,
    val endTimeMs: Long,
    val isActive: Boolean = false
)

@Entity(tableName = "app_settings")
@Serializable
data class AppSettingsEntity(
    @PrimaryKey val key: String,
    val value: String
)
