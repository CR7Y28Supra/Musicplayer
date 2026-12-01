package com.example.musicplayer.data.repository

import android.content.Context
import com.example.musicplayer.data.database.*
import com.example.musicplayer.domain.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MusicRepository @Inject constructor(
    private val trackDao: TrackDao,
    private val playlistDao: PlaylistDao,
    private val recentlyPlayedDao: RecentlyPlayedDao,
    private val favoriteDao: FavoriteDao,
    private val equalizerPresetDao: EqualizerPresetDao,
    private val sleepTimerDao: SleepTimerDao,
    private val appSettingsDao: AppSettingsDao,
    private val mediaScanner: MediaScanner,
    private val context: Context
) {
    // Track operations
    fun getAllTracks(): Flow<List<Track>> = trackDao.getAllTracks().map { entities ->
        entities.map { Track.fromEntity(it) }
    }

    fun getTrackById(id: String): Flow<Track?> = trackDao.getTrackById(id).map { it?.let { Track.fromEntity(it) } }

    fun getDownloadedTracks(): Flow<List<Track>> = trackDao.getDownloadedTracks().map { entities ->
        entities.map { Track.fromEntity(it) }
    }

    fun getRecentlyPlayed(limit: Int = 50): Flow<List<Track>> = trackDao.getRecentlyPlayed(limit).map { entities ->
        entities.map { Track.fromEntity(it) }
    }

    fun getMostPlayed(limit: Int = 50): Flow<List<Track>> = trackDao.getMostPlayed(limit).map { entities ->
        entities.map { Track.fromEntity(it) }
    }

    fun getTracksByArtist(artist: String): Flow<List<Track>> = trackDao.getTracksByArtist(artist).map { entities ->
        entities.map { Track.fromEntity(it) }
    }

    fun getTracksByAlbum(album: String): Flow<List<Track>> = trackDao.getTracksByAlbum(album).map { entities ->
        entities.map { Track.fromEntity(it) }
    }

    fun getTracksByGenre(genre: String): Flow<List<Track>> = trackDao.getTracksByGenre(genre).map { entities ->
        entities.map { Track.fromEntity(it) }
    }

    fun searchTracks(query: String): Flow<List<Track>> = trackDao.searchTracks("%$query%").map { entities ->
        entities.map { Track.fromEntity(it) }
    }

    suspend fun insertTrack(track: Track) = trackDao.insert(track.toEntity())

    suspend fun insertTracks(tracks: List<Track>) = trackDao.insertAll(tracks.map { it.toEntity() })

    suspend fun updateTrack(track: Track) = trackDao.update(track.toEntity())

    suspend fun deleteTrack(id: String) = trackDao.deleteById(id)

    suspend fun incrementPlayCount(id: String) = trackDao.incrementPlayCount(id, System.currentTimeMillis())

    suspend fun updateDownloadProgress(id: String, progress: Float) = trackDao.updateDownloadProgress(id, progress)

    suspend fun markAsDownloaded(id: String, path: String) = trackDao.markAsDownloaded(id, path)

    // Playlist operations
    fun getAllPlaylists(): Flow<List<Playlist>> = playlistDao.getAllPlaylists()
        .flatMapLatest { playlists ->
            combine(
                playlists.map { playlist ->
                    playlistDao.getPlaylistTrackIds(playlist.id).map { refs ->
                        Playlist.fromEntity(playlist, refs.map { it.trackId })
                    }
                }
            ) { flows ->
                flows.map { it }
            }
        }

    fun getPlaylistById(id: String): Flow<Playlist?> = combine(
        playlistDao.getPlaylistById(id),
        playlistDao.getPlaylistTrackIds(id)
    ) { playlist, refs ->
        playlist?.let { Playlist.fromEntity(it, refs.map { it.trackId }) }
    }

    fun getSmartPlaylists(): Flow<List<Playlist>> = playlistDao.getSmartPlaylists().map { entities ->
        entities.map { Playlist.fromEntity(it) }
    }

    suspend fun insertPlaylist(playlist: Playlist) = playlistDao.insert(playlist.toEntity())

    suspend fun updatePlaylist(playlist: Playlist) = playlistDao.update(playlist.toEntity())

    suspend fun deletePlaylist(id: String) = playlistDao.deleteById(id)

    suspend fun addTracksToPlaylist(playlistId: String, trackIds: List<String>) {
        playlistDao.addTracksToPlaylist(playlistId, trackIds)
    }

    suspend fun removeTracksFromPlaylist(playlistId: String, trackIds: List<String>) {
        playlistDao.removeTracksFromPlaylist(playlistId, trackIds)
    }

    // Recently played
    fun getRecentTracks(limit: Int = 50): Flow<List<Track>> = recentlyPlayedDao.getRecent(limit)
        .flatMapLatest { recent ->
            combine(
                recent.map { it.trackId }.map { trackDao.getTrackById(it) }
            ) { flows ->
                flows.mapNotNull { it?.let { Track.fromEntity(it) } }
            }
        }

    suspend fun addToRecentlyPlayed(trackId: String) = recentlyPlayedDao.insert(
        RecentlyPlayedEntity(trackId, System.currentTimeMillis())
    )

    suspend fun clearRecentlyPlayed() = recentlyPlayedDao.clear()

    // Favorites
    fun getFavorites(): Flow<List<Track>> = favoriteDao.getAll()
        .flatMapLatest { favorites ->
            combine(
                favorites.map { it.trackId }.map { trackDao.getTrackById(it) }
            ) { flows ->
                flows.mapNotNull { it?.let { Track.fromEntity(it) } }
            }
        }

    fun isFavorite(trackId: String): Flow<Boolean> = favoriteDao.isFavorite(trackId).map { it != null }

    suspend fun addToFavorites(trackId: String) = favoriteDao.insert(FavoriteEntity(trackId, System.currentTimeMillis()))

    suspend fun removeFromFavorites(trackId: String) = favoriteDao.removeByTrackId(trackId)

    // Equalizer presets
    fun getEqualizerPresets(): Flow<List<EqualizerPreset>> = equalizerPresetDao.getAll().map { entities ->
        entities.map { EqualizerPreset.fromEntity(it) }
    }

    fun getSystemPresets(): Flow<List<EqualizerPreset>> = equalizerPresetDao.getSystemPresets().map { entities ->
        entities.map { EqualizerPreset.fromEntity(it) }
    }

    suspend fun insertEqualizerPreset(preset: EqualizerPreset) = equalizerPresetDao.insert(preset.toEntity())

    suspend fun updateEqualizerPreset(preset: EqualizerPreset) = equalizerPresetDao.update(preset.toEntity())

    suspend fun deleteEqualizerPreset(id: String) {
        equalizerPresetDao.getById(id).take(1).collect { preset ->
            preset?.let { equalizerPresetDao.delete(it.toEntity()) }
        }
    }

    // Sleep timer
    fun getActiveSleepTimer(): Flow<SleepTimer?> = sleepTimerDao.getActive().map { it?.let { SleepTimer.fromEntity(it) } }

    suspend fun setSleepTimer(timer: SleepTimer) = sleepTimerDao.insert(timer.toEntity())

    suspend fun cancelSleepTimer() {
        sleepTimerDao.getActive().take(1).collect { timer ->
            timer?.let { sleepTimerDao.delete(it.toEntity()) }
        }
    }

    // App settings
    fun getSetting(key: String): Flow<String?> = appSettingsDao.get(key).map { it?.value }

    suspend fun setSetting(key: String, value: String) = appSettingsDao.insert(AppSettingsEntity(key, value))

    suspend fun removeSetting(key: String) = appSettingsDao.remove(key)

    // Media scanning
    suspend fun scanLocalMedia(): List<Track> = mediaScanner.scanLocalMedia()

    suspend fun scanAndSaveLocalMedia(): Int = mediaScanner.scanLocalMedia()
        .also { tracks ->
            if (tracks.isNotEmpty()) {
                insertTracks(tracks)
            }
        }
        .size
}
