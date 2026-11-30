package com.example.musicplayer.data.repository

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.MediaStore
import com.example.musicplayer.domain.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class MediaScanner(private val context: Context) {

    private val scannedPaths = ConcurrentHashMap<String, Boolean>()

    suspend fun scanLocalMedia(): List<Track> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<Track>()
        val contentResolver = context.contentResolver
        
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.GENRE,
            MediaStore.Audio.Media.COMPOSER,
            MediaStore.Audio.Media.ALBUM_ARTIST
        )

        val selection = MediaStore.Audio.Media.IS_MUSIC + " != 0"
        val sortOrder = MediaStore.Audio.Media.TITLE + " ASC"

        contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            sortOrder
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val trackColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val yearColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val genreColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.GENRE)
            val composerColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.COMPOSER)
            val albumArtistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ARTIST)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn).toString()
                val title = cursor.getString(titleColumn) ?: "Unknown"
                val artist = cursor.getString(artistColumn) ?: "Unknown Artist"
                val album = cursor.getString(albumColumn)
                val duration = cursor.getLong(durationColumn)
                val path = cursor.getString(dataColumn)
                val trackNumber = cursor.getInt(trackColumn)
                val year = cursor.getInt(yearColumn)
                val genre = cursor.getString(genreColumn)
                val composer = cursor.getString(composerColumn)
                val albumArtist = cursor.getString(albumArtistColumn)
                val albumId = cursor.getLong(albumIdColumn)

                if (path != null && !scannedPaths.containsKey(path)) {
                    scannedPaths[path] = true
                    
                    val artworkUri = if (albumId > 0) {
                        Uri.withAppendedPath(
                            Uri.parse("content://media/external/audio/albumart"),
                            albumId.toString()
                        ).toString()
                    } else null

                    tracks.add(Track(
                        id = "local_$id",
                        title = title,
                        artist = artist,
                        album = album,
                        duration = duration,
                        artworkUrl = artworkUri,
                        sourceUrl = null,
                        localPath = path,
                        isDownloaded = true,
                        downloadProgress = 1f,
                        genre = genre,
                        year = if (year > 0) year else null,
                        trackNumber = if (trackNumber > 0) trackNumber else null,
                        albumArtist = albumArtist,
                        composer = composer,
                        lyrics = null
                    ))
                }
            }
        }
        tracks
    }

    suspend fun getArtworkUri(albumId: Long): String? = withContext(Dispatchers.IO) {
        if (albumId <= 0) return@withContext null
        Uri.withAppendedPath(
            Uri.parse("content://media/external/audio/albumart"),
            albumId.toString()
        ).toString()
    }
}
