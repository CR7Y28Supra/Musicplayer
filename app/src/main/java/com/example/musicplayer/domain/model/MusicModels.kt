package com.example.musicplayer.domain.model

import com.example.musicplayer.data.database.TrackEntity
import com.example.musicplayer.data.database.PlaylistEntity
import com.example.musicplayer.data.database.EqualizerPresetEntity

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long,
    val data: String,
    val albumArtUri: String?,
    val isFavorite: Boolean = false,
    val isDownloaded: Boolean = false,
    val downloadPath: String? = null,
    val playCount: Int = 0,
    val lastPlayed: Long = 0
) {
    fun toEntity(): TrackEntity {
        return TrackEntity(
            id = id,
            title = title,
            artist = artist,
            album = album,
            duration = duration,
            data = data,
            albumArtUri = albumArtUri,
            isFavorite = isFavorite,
            isDownloaded = isDownloaded,
            downloadPath = downloadPath,
            playCount = playCount,
            lastPlayed = lastPlayed
        )
    }

    companion object {
        fun fromEntity(entity: TrackEntity): Track {
            return Track(
                id = entity.id,
                title = entity.title,
                artist = entity.artist,
                album = entity.album,
                duration = entity.duration,
                data = entity.data,
                albumArtUri = entity.albumArtUri,
                isFavorite = entity.isFavorite,
                isDownloaded = entity.isDownloaded,
                downloadPath = entity.downloadPath,
                playCount = entity.playCount,
                lastPlayed = entity.lastPlayed
            )
        }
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
    fun toEntity(): PlaylistEntity {
        return PlaylistEntity(
            id = id,
            name = name,
            description = description,
            artworkUrl = artworkUrl,
            trackIds = trackIds.joinToString(","),
            dateCreated = dateCreated,
            dateModified = dateModified,
            isSmart = isSmart,
            smartCriteria = smartCriteria
        )
    }

    companion object {
        fun fromEntity(entity: PlaylistEntity): Playlist {
            return Playlist(
                id = entity.id,
                name = entity.name,
                description = entity.description,
                artworkUrl = entity.artworkUrl,
                trackIds = if (entity.trackIds.isEmpty()) emptyList() else entity.trackIds.split(","),
                dateCreated = entity.dateCreated,
                dateModified = entity.dateModified,
                isSmart = entity.isSmart,
                smartCriteria = entity.smartCriteria
            )
        }
    }
}

data class EqualizerPreset(
    val id: String,
    val name: String,
    val bands: FloatArray,
    val isSystem: Boolean = false
) {
    fun toEntity(): EqualizerPresetEntity {
        return EqualizerPresetEntity(
            id = id,
            name = name,
            bands = bands.joinToString(",") { it.toString() },
            isSystem = isSystem
        )
    }

    companion object {
        fun fromEntity(entity: EqualizerPresetEntity): EqualizerPreset {
            val bandList = if (entity.bands.isEmpty()) emptyList() else entity.bands.split(",").map { it.toFloatOrNull() ?: 0f }
            return EqualizerPreset(
                id = entity.id,
                name = entity.name,
                bands = bandList.toFloatArray(),
                isSystem = entity.isSystem
            )
        }
    }
}

data class SleepTimer(
    val id: String = "1",
    val triggerTime: Long,
    val pauseAtSongEnd: Boolean
) {
    fun toEntity() = com.example.musicplayer.data.database.SleepTimerEntity(id, triggerTime, pauseAtSongEnd)
    companion object {
        fun fromEntity(entity: com.example.musicplayer.data.database.SleepTimerEntity) = SleepTimer(entity.id, entity.triggerTime, entity.pauseAtSongEnd)
    }
}
