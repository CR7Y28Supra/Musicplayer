package com.example.musicplayer.domain.model

import com.example.musicplayer.data.database.TrackEntity
import com.example.musicplayer.data.database.PlaylistEntity
import com.example.musicplayer.data.database.EqualizerPresetEntity
import com.example.musicplayer.data.database.SleepTimerEntity

data class Track(
    val id: String,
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
) {
    fun toEntity(): TrackEntity = TrackEntity(
        id, title, artist, album, duration, artworkUrl, sourceUrl, localPath,
        isDownloaded, downloadProgress, dateAdded, lastPlayed, playCount,
        genre, year, trackNumber, albumArtist, composer, lyrics
    )

    companion object {
        fun fromEntity(e: TrackEntity): Track = Track(
            e.id, e.title, e.artist, e.album, e.duration, e.artworkUrl, e.sourceUrl, e.localPath,
            e.isDownloaded, e.downloadProgress, e.dateAdded, e.lastPlayed, e.playCount,
            e.genre, e.year, e.trackNumber, e.albumArtist, e.composer, e.lyrics
        )
    }
}

data class Playlist(
    val id: String,
    val name: String,
    val description: String?,
    val artworkUrl: String?,
    val trackIds: List<String>,
    val dateCreated: Long = System.currentTimeMillis(),
    val dateModified: Long = System.currentTimeMillis(),
    val isSmart: Boolean = false,
    val smartCriteria: String?
) {
    fun toEntity(): PlaylistEntity = PlaylistEntity(
        id, name, description, artworkUrl, trackIds.joinToString(","),
        dateCreated, dateModified, isSmart, smartCriteria
    )

    companion object {
        fun fromEntity(e: PlaylistEntity, trackIds: List<String> = emptyList()): Playlist = Playlist(
            e.id, e.name, e.description, e.artworkUrl, trackIds,
            e.dateCreated, e.dateModified, e.isSmart, e.smartCriteria
        )
    }
}

data class EqualizerPreset(
    val id: String,
    val name: String,
    val bands: FloatArray,
    val isSystem: Boolean = false
) {
    fun toEntity(): EqualizerPresetEntity = EqualizerPresetEntity(
        id, name, bands.joinToString(",") { it.toString() }, isSystem
    )

    companion object {
        fun fromEntity(e: EqualizerPresetEntity): EqualizerPreset {
            val b = if (e.bands.isEmpty()) emptyList() else e.bands.split(",").map { it.toFloatOrNull() ?: 0f }
            return EqualizerPreset(e.id, e.name, b.toFloatArray(), e.isSystem)
        }
    }
}

data class SleepTimer(
    val id: String = "default",
    val durationMs: Long,
    val endTimeMs: Long,
    val isActive: Boolean = false
) {
    fun toEntity() = SleepTimerEntity(id, durationMs, endTimeMs, isActive)
    companion object {
        fun fromEntity(e: SleepTimerEntity) = SleepTimer(e.id, e.durationMs, e.endTimeMs, e.isActive)
    }
}
