package com.example.musicplayer.download

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import com.example.musicplayer.data.repository.MusicRepository
import com.example.musicplayer.domain.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicBoolean

class DownloadManager(
    private val context: Context,
    private val repository: MusicRepository
) {
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .writeTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    private val _downloads = MutableStateFlow<Map<String, DownloadProgress>>(emptyMap())
    val downloads: StateFlow<Map<String, DownloadProgress>> = _downloads
    
    private val downloadScope = CoroutineScope(Dispatchers.IO)
    private val downloadQueue = Channel<DownloadTask>(100)
    private val isProcessing = AtomicBoolean(false)

    data class DownloadTask(
        val track: Track,
        val destination: File
    )

    data class DownloadProgress(
        val trackId: String,
        val progress: Float, // 0.0 to 1.0
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val status: Status,
        val error: String? = null
    ) {
        enum class Status {
            QUEUED, DOWNLOADING, PAUSED, COMPLETED, FAILED
        }
    }

    init {
        startProcessor()
    }

    fun downloadTrack(track: Track) {
        if (track.sourceUrl == null || track.sourceUrl!!.isBlank()) return
        
        val fileName = sanitizeFileName("${track.artist} - ${track.title}.mp3")
        val destination = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), fileName)
        
        val task = DownloadTask(track, destination)
        _downloads.value = _downloads.value + (track.id to DownloadProgress(
            trackId = track.id,
            progress = 0f,
            bytesDownloaded = 0,
            totalBytes = 0,
            status = DownloadProgress.Status.QUEUED
        ))
        
        downloadQueue.trySend(task)
    }

    fun pauseDownload(trackId: String) {
        _downloads.value = _downloads.value.mapValues { (_, progress) ->
            if (progress.trackId == trackId && progress.status == DownloadProgress.Status.DOWNLOADING) {
                progress.copy(status = DownloadProgress.Status.PAUSED)
            } else progress
        }
    }

    fun cancelDownload(trackId: String) {
        _downloads.value = _downloads.value.filterKeys { it != trackId }
    }

    fun getProgress(trackId: String): DownloadProgress? = _downloads.value[trackId]

    private fun startProcessor() {
        downloadScope.launch {
            while (true) {
                val task = downloadQueue.receive()
                if (!isProcessing.getAndSet(true)) {
                    processDownload(task)
                    isProcessing.set(false)
                }
            }
        }
    }

    private suspend fun processDownload(task: DownloadTask) {
        val track = task.track
        val destination = task.destination
        
        updateProgress(track.id, DownloadProgress.Status.DOWNLOADING, 0f, 0, 0)
        
        try {
            val request = Request.Builder()
                .url(track.sourceUrl!!)
                .build()
            
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw Exception("HTTP ${response.code}")
                }
                
                val body = response.body ?: throw Exception("Empty response body")
                val totalBytes = body.contentLength()
                var downloadedBytes = 0L
                
                destination.parentFile?.mkdirs()
                
                FileOutputStream(destination).use { output ->
                    body.byteStream().use { input ->
                        val buffer = ByteArray(8192)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            if (Thread.currentThread().isInterrupted) {
                                throw InterruptedException()
                            }
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            
                            val progress = if (totalBytes > 0) downloadedBytes.toFloat() / totalBytes else 0f
                            updateProgress(track.id, DownloadProgress.Status.DOWNLOADING, progress, downloadedBytes, totalBytes)
                            
                            // Update repository periodically
                            if (downloadedBytes % 102400L == 0L) { // every 100KB
                                repository.updateDownloadProgress(track.id, progress)
                            }
                        }
                    }
                }
                
                // Mark as completed
                updateProgress(track.id, DownloadProgress.Status.COMPLETED, 1f, totalBytes, totalBytes)
                repository.markAsDownloaded(track.id, destination.absolutePath)
                
            }
        } catch (e: Exception) {
            updateProgress(track.id, DownloadProgress.Status.FAILED, 0f, 0, 0, e.message)
        }
    }

    private fun updateProgress(
        trackId: String,
        status: DownloadProgress.Status,
        progress: Float,
        bytesDownloaded: Long,
        totalBytes: Long,
        error: String? = null
    ) {
        _downloads.value = _downloads.value + (trackId to DownloadProgress(
            trackId = trackId,
            progress = progress,
            bytesDownloaded = bytesDownloaded,
            totalBytes = totalBytes,
            status = status,
            error = error
        ))
    }

    private fun sanitizeFileName(name: String): String {
        return name.replace("[^a-zA-Z0-9\\-_. ]".toRegex(), "_").trim()
    }

    fun shutdown() {
        downloadScope.cancel()
    }
}
