package com.example.musicplayer.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Delete
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(playlists: List<PlaylistEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(playlist: PlaylistEntity)

    @Update
    suspend fun update(playlist: PlaylistEntity)

    @Delete
    suspend fun delete(playlist: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM playlists ORDER BY dateModified DESC")
    fun getAllPlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE id = :id")
    fun getPlaylistById(id: String): Flow<PlaylistEntity?>

    @Query("SELECT * FROM playlists WHERE isSmart = 1")
    fun getSmartPlaylists(): Flow<List<PlaylistEntity>>

    // Playlist-Track cross reference
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrackRefs(refs: List<PlaylistTrackCrossRef>)

    @Delete
    suspend fun deleteTrackRefs(refs: List<PlaylistTrackCrossRef>)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun clearPlaylistTracks(playlistId: String)

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC")
    fun getPlaylistTrackIds(playlistId: String): Flow<List<PlaylistTrackCrossRef>>

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String)

    @Transaction
    suspend fun addTracksToPlaylist(playlistId: String, trackIds: List<String>) {
        val existingRefs = getPlaylistTrackIdsBlocking(playlistId)
        val existingTrackIds = existingRefs.map { it.trackId }.toMutableSet()
        val currentMaxPos = existingRefs.maxByOrNull { it.position }?.position ?: -1

        val newTrackIds = trackIds.filter { !existingTrackIds.contains(it) }
        val refs = newTrackIds.mapIndexed { index, trackId ->
            PlaylistTrackCrossRef(playlistId, trackId, currentMaxPos + 1 + index)
        }
        if (refs.isNotEmpty()) {
            insertTrackRefs(refs)
        }

        // Update playlist dateModified
        getPlaylistByIdBlocking(playlistId)?.let { playlist ->
            val allTrackIds = existingTrackIds + newTrackIds.toSet()
            update(playlist.copy(dateModified = System.currentTimeMillis()))
        }
    }

    @Transaction
    suspend fun removeTracksFromPlaylist(playlistId: String, trackIds: List<String>) {
        trackIds.forEach { trackId ->
            removeTrackFromPlaylist(playlistId, trackId)
        }
        // Re-order remaining tracks
        val remaining = getPlaylistTrackIdsBlocking(playlistId)
        remaining.forEachIndexed { index, ref ->
            if (ref.position != index) {
                // Update the cross-ref table directly, not PlaylistEntity
                insertTrackRefs(listOf(PlaylistTrackCrossRef(ref.playlistId, ref.trackId, index)))
            }
        }
        // Update playlist dateModified
        getPlaylistByIdBlocking(playlistId)?.let { playlist ->
            update(playlist.copy(dateModified = System.currentTimeMillis()))
        }
    }

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC")
    suspend fun getPlaylistTrackIdsBlocking(playlistId: String): List<PlaylistTrackCrossRef>

    @Query("SELECT * FROM playlists WHERE id = :id")
    suspend fun getPlaylistByIdBlocking(id: String): PlaylistEntity?
}
