package com.example.service

import android.content.Context
import android.util.Log
import androidx.work.*
import com.example.SktFlowApplication
import com.example.data.local.DownloadedSong
import com.example.data.local.GUEST_USER_ID
import com.example.data.local.MusicDatabase
import com.example.data.remote.NewPipeExtractorRepository
import com.example.data.remote.Resource
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

class DownloadWorker(context: Context, workerParams: WorkerParameters) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val videoId = inputData.getString("videoId") ?: return Result.failure()
        val title = inputData.getString("title") ?: "Unknown"
        val artist = inputData.getString("artist") ?: "Unknown"
        val thumbnailUrl = inputData.getString("thumbnailUrl") ?: ""
        val durationSeconds = inputData.getLong("durationSeconds", 0L)
        val isPlaylistDownload = inputData.getBoolean("isPlaylistDownload", false)
        val playlistNameRef = inputData.getString("playlistNameRef")

        val app = applicationContext as? SktFlowApplication
        val activeUserId = app?.repository?.currentUserId?.value ?: GUEST_USER_ID

        Log.d("DownloadWorker", "========================================")
        Log.d("DownloadWorker", "Download started for songId: $videoId, title: '$title', user: $activeUserId")
        Log.d("DownloadWorker", "========================================")

        // 1. Check existing download state or initialize DOWNLOADING status
        val database = MusicDatabase.getDatabase(applicationContext)
        val existingSong = database.musicDao().getDownloadedSong(activeUserId, videoId)
        
        if (existingSong?.status == "COMPLETED" && existingSong.localFilePath.isNotBlank()) {
            val completedFile = File(existingSong.localFilePath)
            if (completedFile.exists() && completedFile.length() > 0) {
                Log.d("DownloadWorker", "Song '$title' ($videoId) is already completed on disk. Finishing immediately.")
                setProgress(workDataOf("progress" to 100, "status" to "completed"))
                return Result.success()
            }
        }

        val initialSong = DownloadedSong(
            userId = activeUserId,
            songId = videoId,
            title = title,
            artist = artist,
            localFilePath = "",
            fileSizeBytes = 0L,
            thumbnailUrl = thumbnailUrl,
            durationSeconds = durationSeconds,
            status = "DOWNLOADING",
            progressPercent = existingSong?.progressPercent ?: 0,
            isPlaylistDownload = isPlaylistDownload,
            playlistNameRef = playlistNameRef
        )
        database.musicDao().insertDownloadedSong(initialSong)

        // Optimized OkHttpClient with extended timeouts (60-120s) and high-throughput connection pooling
        val client = OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .connectionPool(ConnectionPool(10, 5, TimeUnit.MINUTES))
            .build()

        val downloadsDir = applicationContext.getExternalFilesDir("downloads") ?: applicationContext.filesDir
        if (!downloadsDir.exists()) {
            downloadsDir.mkdirs()
        }

        val destinationFile = File(downloadsDir, "$videoId.m4a")

        val extractor = NewPipeExtractorRepository()
        val candidateVideoIds = mutableListOf(videoId)
        var lastException: Exception? = null
        var lastErrorMessage = "Unknown failure reason"
        var lastProgressUpdate = existingSong?.progressPercent ?: 0

        var attemptCount = 0
        val maxTotalAttempts = 4

        while (attemptCount < maxTotalAttempts) {
            attemptCount++
            val currentTargetVideoId = candidateVideoIds.firstOrNull() ?: videoId

            Log.d("DownloadWorker", "--- Download attempt $attemptCount of $maxTotalAttempts for '$title' ($videoId) using targetId=$currentTargetVideoId ---")
            try {
                if (attemptCount > 1) {
                    kotlinx.coroutines.delay(1500L)
                }

                setProgress(workDataOf("progress" to lastProgressUpdate, "status" to "extracting"))

                // Extract audio-only high-quality stream
                val streamResource = extractor.extractStreamUrl(currentTargetVideoId, forDownload = true)

                if (streamResource !is Resource.Success) {
                    val errorMsg = (streamResource as? Resource.Error)?.message ?: "Stream extraction failed"
                    val errorCause = (streamResource as? Resource.Error)?.exception
                    Log.e("DownloadWorker", "Attempt $attemptCount FAILED EXTRACTION for videoId=$currentTargetVideoId: $errorMsg", errorCause)

                    if (candidateVideoIds.size == 1) {
                        Log.w("DownloadWorker", "Primary videoId $videoId failed extraction. Searching fallback alternatives for '$title $artist'...")
                        try {
                            val searchResult = extractor.searchSongs("$title $artist audio", filterIndividual = false, desiredCount = 4)
                            if (searchResult is Resource.Success) {
                                val altIds = searchResult.data
                                    .map { it.videoId }
                                    .filter { it.isNotBlank() && it != videoId }
                                if (altIds.isNotEmpty()) {
                                    candidateVideoIds.addAll(altIds)
                                    Log.d("DownloadWorker", "Added ${altIds.size} fallback candidate video IDs: $altIds")
                                }
                            }
                        } catch (se: Exception) {
                            Log.e("DownloadWorker", "Fallback search failed for '$title $artist'", se)
                        }
                    }

                    if (candidateVideoIds.size > 1) {
                        candidateVideoIds.removeAt(0)
                    }

                    throw IOException("Extraction failed for videoId $currentTargetVideoId: $errorMsg", errorCause)
                }

                val streamUrl = streamResource.data.url
                Log.d("DownloadWorker", "Attempt $attemptCount EXTRACTION SUCCESSFUL: URL=$streamUrl, mime=${streamResource.data.mimeType}")

                // Check for partial download on disk to resume using Range request
                val existingFileLength = if (destinationFile.exists()) destinationFile.length() else 0L

                val requestBuilder = Request.Builder()
                    .url(streamUrl)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                    .header("Accept", "*/*")
                    .header("Connection", "keep-alive")

                if (existingFileLength > 0) {
                    requestBuilder.header("Range", "bytes=$existingFileLength-")
                    Log.d("DownloadWorker", "Requesting download resume from byte $existingFileLength for '$title'")
                }

                val request = requestBuilder.build()
                val startTimeMs = System.currentTimeMillis()

                client.newCall(request).execute().use { response ->
                    val isPartial = response.code == 206
                    val isOK = response.code == 200

                    if (!isPartial && !isOK) {
                        val httpCode = response.code
                        val httpMsg = response.message
                        Log.e("DownloadWorker", "Attempt $attemptCount HTTP ERROR $httpCode ($httpMsg) for stream URL")

                        if (httpCode == 416 && destinationFile.exists()) {
                            // Requested Range Not Satisfiable — reset local file and retry from byte 0
                            destinationFile.delete()
                        } else if (httpCode == 403 && candidateVideoIds.size > 1) {
                            candidateVideoIds.removeAt(0)
                        }

                        throw IOException("HTTP $httpCode $httpMsg")
                    }

                    val body = response.body ?: throw IOException("Empty response body from server")

                    val appendMode: Boolean
                    val totalBytes: Long
                    var totalBytesRead: Long

                    if (isPartial) {
                        appendMode = true
                        val remainingBytes = body.contentLength()
                        totalBytes = if (remainingBytes > 0) existingFileLength + remainingBytes else 0L
                        totalBytesRead = existingFileLength
                        Log.d("DownloadWorker", "HTTP 206 Partial Content: Resuming download for '$title' from $existingFileLength bytes (Total: $totalBytes)")
                    } else {
                        appendMode = false
                        if (existingFileLength > 0 && destinationFile.exists()) {
                            destinationFile.delete()
                        }
                        totalBytes = body.contentLength()
                        totalBytesRead = 0L
                        Log.d("DownloadWorker", "HTTP 200 OK: Full download starting for '$title' (Total: $totalBytes bytes)")
                    }

                    val byteStream = body.byteStream()
                    val outputStream = FileOutputStream(destinationFile, appendMode)

                    // 16KB buffer for smooth granular 1% by 1% progress reporting
                    val buffer = ByteArray(16384)
                    var bytesRead: Int

                    byteStream.use { input ->
                        outputStream.use { output ->
                            while (input.read(buffer).also { bytesRead = it } != -1) {
                                output.write(buffer, 0, bytesRead)
                                totalBytesRead += bytesRead

                                if (totalBytes > 0) {
                                    val progress = ((totalBytesRead * 100) / totalBytes).toInt().coerceIn(0, 100)
                                    // Smooth 1% by 1% progress updates
                                    if (progress > lastProgressUpdate || progress == 100) {
                                        lastProgressUpdate = progress
                                        setProgress(workDataOf("progress" to progress, "status" to "downloading"))

                                        database.musicDao().insertDownloadedSong(
                                            initialSong.copy(progressPercent = progress, status = "DOWNLOADING")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val durationMs = System.currentTimeMillis() - startTimeMs
                    val finalFileSizeBytes = destinationFile.length()
                    val speedKBps = if (durationMs > 0) (finalFileSizeBytes / 1024) * 1000 / durationMs else 0

                    Log.d("DownloadWorker", "========================================")
                    Log.d("DownloadWorker", "DOWNLOAD COMPLETE! '$title': ${finalFileSizeBytes / 1024} KB in ${durationMs}ms (~$speedKBps KB/s)")
                    Log.d("DownloadWorker", "========================================")

                    val downloadedSong = DownloadedSong(
                        userId = activeUserId,
                        songId = videoId,
                        title = title,
                        artist = artist,
                        localFilePath = destinationFile.absolutePath,
                        fileSizeBytes = finalFileSizeBytes,
                        downloadDate = System.currentTimeMillis(),
                        thumbnailUrl = thumbnailUrl,
                        durationSeconds = durationSeconds,
                        status = "COMPLETED",
                        progressPercent = 100,
                        isPlaylistDownload = isPlaylistDownload,
                        playlistNameRef = playlistNameRef
                    )

                    database.musicDao().insertDownloadedSong(downloadedSong)

                    setProgress(workDataOf("progress" to 100, "status" to "completed"))
                    return Result.success()
                }
            } catch (e: Exception) {
                lastException = e
                lastErrorMessage = e.message ?: "Unexpected error during download"
                Log.e("DownloadWorker", "Attempt $attemptCount FAILED for '$title' ($videoId): ${e.javaClass.simpleName} - $lastErrorMessage", e)
            }
        }

        // All download attempts failed
        Log.e("DownloadWorker", "========================================")
        Log.e("DownloadWorker", "ALL $maxTotalAttempts DOWNLOAD ATTEMPTS FAILED for '$title' ($videoId). Final error: $lastErrorMessage", lastException)
        Log.e("DownloadWorker", "========================================")

        database.musicDao().insertDownloadedSong(
            initialSong.copy(status = "FAILED", progressPercent = lastProgressUpdate)
        )
        return Result.failure()
    }
}
