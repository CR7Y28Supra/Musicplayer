package com.example.musicplayer.domain.model

import kotlinx.serialization.Serializable

@Serializable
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
    fun toEntity() = com.example.musicplayer.data.database.TrackEntity(
        id = id,
        title = title,
        artist = artist,
        album = album,
        duration = duration,
        artworkUrl = artworkUrl,
        sourceUrl = sourceUrl,
        localPath = localPath,
        isDownloaded = isDownloaded,
        downloadProgress = downloadProgress,
        dateAdded = dateAdded,
        lastPlayed = lastPlayed,
        playCount = playCount,
        genre = genre,
        year = year,
        trackNumber = trackNumber,
        albumArtist = albumArtist,
        composer = composer,
        lyrics = lyrics
    )

    companion object {
        fun fromEntity(entity: com.example.musicplayer.data.database.TrackEntity): Track {
            return Track(
                id = entity.id,
                title = entity.title,
                artist = entity.artist,
                album = entity.album,
                duration = entity.duration,
                artworkUrl = entity.artworkUrl,
                sourceUrl = entity.sourceUrl,
                localPath = entity.localPath,
                isDownloaded = entity.isDownloaded,
                downloadProgress = entity.downloadProgress,
                dateAdded = entity.dateAdded,
                lastPlayed = entity.lastPlayed,
                playCount = entity.playCount,
                genre = entity.genre,
                year = entity.year,
                trackNumber = entity.trackNumber,
                albumArtist = entity.albumArtist,
                composer = entity.composer,
                lyrics = entity.lyrics
            )
        }
    }
}

@Serializable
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
    fun toEntity(): com.example.musicplayer.data.database.PlaylistEntity {
        return com.example.musicplayer.data.database.PlaylistEntity(
            id = id,
            name = name,
            description = description,
            artworkUrl = artworkUrl,
            trackIds = kotlinx.serialization.json.Json.encodeToString(kotlinx.serialization.builtins.ListSerializer(kotlinx.serialization.builtins.StringSerializer()), trackIds),
            dateCreated = dateCreated,
            dateModified = dateModified,
            isSmart = isSmart,
            smartCriteria = smartCriteria
        )
    }

    companion object {
        fun fromEntity(
            entity: com.example.musicplayer.data.database.PlaylistEntity,
            trackIds = kotlinx.serialization.json.Json.decodeFromString(kotlinx.serialization.builtins.ListSerializer(kotlinx.serialization.builtins.StringSerializer()), entity.trackIds)
        ): Playlist {
            return Playlist(
                id = entity.id,
                name = entity.name,
                description = entity.description,
                artworkUrl = entity.artworkUrl,
                trackIds = trackIds,
                dateCreated = entity.dateCreated,
                dateModified = entity.dateModified,
                isSmart = entity.isSmart,
                smartCriteria = entity.smartCriteria
            )
        }
    }
}

@Serializable
data class EqualizerPreset(
    val id: String,
    val name: String,
    val bands: FloatArray,
    val isSystem: Boolean = false
) {
    fun toEntity(): com.example.musicplayer.data.database.EqualizerPresetEntity {
        return com.example.musicplayer.data.database.EqualizerPresetEntity(
            id = id,
            name = name,
            bands = kotlinx.serialization.json.Json.encodeToString(kotlinx.serialization.builtins.ListSerializer(kotlinx.serialization.builtins.FloatSerializer()), bands.toList()),
            isSystem = isSystem
        )
    }

    companion object {
        fun fromEntity(entity: com.example.musicplayer.data.database.EqualizerPresetEntity): EqualizerPreset {
            return EqualizerPreset(
                id = entity.id,
                name = entity.name,
                bands = kotlinx.serialization.json.Json.decodeFromString(kotlinx.serialization.builtins.ListSerializer(kotlinx.serialization.builtins.FloatSerializer()), entity.bands).toFloatArray(),
                isSystem = entity.isSystem
            )
        }
    }
}

@Serializable
data class SleepTimer(
    val id: String,
    val durationMs: Long,
    val endTimeMs: Long,
    val isActive: Boolean = false
) {
    fun toEntity(): com.example.musicplayer.data.database.SleepTimerEntity {
        return com.example.musicplayer.data.database.SleepTimerEntity(
            id = id,
            durationMs = durationMs,
            endTimeMs = endTimeMs,
            isActive = isActive
        )
    }

    companion object {
        fun fromEntity(entity: com.example.musicplayer.data.database.SleepTimerEntity): SleepTimer {
            return SleepTimer(
                id = entity.id,
                durationMs = entity.durationMs,
                endTimeMs = entity.endTimeMs,
                isActive = entity.isActive
            )
        }
    }
}

@Serializable
data class AppSettings(
    val key: String,
    val value: String
) {
    fun toEntity(): com.example.musicplayer.data.database.AppSettingsEntity {
        return com.example.musicplayer.data.database.AppSettingsEntity(key = key, value = value)
    }

    companion object {
        fun fromEntity(entity: com.example.musicplayer.data.database.AppSettingsEntity): AppSettings {
            return AppSettings(key = entity.key, value = entity.value)
        }
    }
}
