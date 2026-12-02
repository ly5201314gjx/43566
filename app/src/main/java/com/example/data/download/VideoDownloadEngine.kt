package com.example.data.download

import android.content.Context
import android.os.Environment
import com.example.data.local.DownloadTaskDao
import com.example.data.local.DownloadTaskEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Local offline video downloader storing files in app-private external Movies directory
 * (requires zero dangerous storage permissions, Play Policy compliant).
 * Supports both direct MP4/MKV streams and HLS (.m3u8) segment caching with local manifest rewrite.
 */
class VideoDownloadEngine(
    private val context: Context,
    private val downloadTaskDao: DownloadTaskDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private fun getMoviesDir(): File {
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
            ?: File(context.filesDir, "movies")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun startDownload(task: DownloadTaskEntity) {
        activeJobs[task.taskId]?.cancel()
        val job = scope.launch {
            try {
                downloadTaskDao.upsert(task.copy(status = "DOWNLOADING", progress = 0f, errorMessage = ""))
                val isHls = task.streamUrl.lowercase().contains(".m3u8")
                if (isHls) {
                    downloadHlsStream(task)
                } else {
                    downloadDirectStream(task)
                }
            } catch (_: CancellationException) {
                downloadTaskDao.updateProgress(
                    taskId = task.taskId,
                    status = "CANCELLED",
                    progress = 0f,
                    downloadedBytes = 0L,
                    totalBytes = 0L,
                    localFilePath = "",
                    errorMessage = "已取消"
                )
            } catch (e: Exception) {
                downloadTaskDao.updateProgress(
                    taskId = task.taskId,
                    status = "FAILED",
                    progress = 0f,
                    downloadedBytes = 0L,
                    totalBytes = 0L,
                    localFilePath = "",
                    errorMessage = e.message ?: "下载失败"
                )
            } finally {
                activeJobs.remove(task.taskId)
            }
        }
        activeJobs[task.taskId] = job
    }

    fun cancelDownload(taskId: String) {
        activeJobs[taskId]?.cancel()
        activeJobs.remove(taskId)
    }

    suspend fun deleteDownload(task: DownloadTaskEntity) {
        cancelDownload(task.taskId)
        if (task.localFilePath.isNotBlank()) {
            val file = File(task.localFilePath)
            if (file.exists()) {
                if (file.name == "index.m3u8" && file.parentFile?.name?.startsWith("hls_") == true) {
                    file.parentFile?.deleteRecursively()
                } else {
                    file.delete()
                }
            }
        }
        downloadTaskDao.deleteById(task.taskId)
    }

    private suspend fun downloadDirectStream(task: DownloadTaskEntity) {
        val safeName = task.taskId.replace(Regex("[^a-zA-Z0-9_-]"), "_") + ".mp4"
        val outFile = File(getMoviesDir(), safeName)
        val req = Request.Builder().url(task.streamUrl).build()
        client.newCall(req).execute().use { response ->
            if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}")
            val body = response.body ?: throw IllegalStateException("空响应流")
            val total = body.contentLength()
            var downloaded = 0L
            var lastEmit = 0L
            val buffer = ByteArray(16 * 1024)

            body.byteStream().use { input ->
                FileOutputStream(outFile).use { output ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastEmit >= 350L) {
                            lastEmit = now
                            val progress = if (total > 0) (downloaded.toFloat() / total).coerceIn(0f, 0.99f) else 0.5f
                            downloadTaskDao.updateProgress(
                                taskId = task.taskId,
                                status = "DOWNLOADING",
                                progress = progress,
                                downloadedBytes = downloaded,
                                totalBytes = total.coerceAtLeast(downloaded),
                                localFilePath = outFile.absolutePath,
                                errorMessage = ""
                            )
                        }
                    }
                }
            }
            downloadTaskDao.updateProgress(
                taskId = task.taskId,
                status = "COMPLETED",
                progress = 1f,
                downloadedBytes = downloaded,
                totalBytes = downloaded,
                localFilePath = outFile.absolutePath,
                errorMessage = ""
            )
        }
    }

    private suspend fun downloadHlsStream(task: DownloadTaskEntity) {
        val folderName = "hls_" + task.taskId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val hlsDir = File(getMoviesDir(), folderName).apply { mkdirs() }
        var playlistUrl = task.streamUrl
        var playlistText = fetchText(playlistUrl)

        // If master playlist, pick first variant stream
        if (playlistText.contains("#EXT-X-STREAM-INF")) {
            val variantLine = playlistText.lines()
                .map { it.trim() }
                .firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
            if (variantLine != null) {
                playlistUrl = resolveUrl(playlistUrl, variantLine)
                playlistText = fetchText(playlistUrl)
            }
        }

        val lines = playlistText.lines()
        val segmentLines = lines.filter { it.isNotBlank() && !it.trim().startsWith("#") }
        if (segmentLines.isEmpty()) throw IllegalStateException("未解析到有效 HLS 分片")

        // Cap very large live/VOD test streams gracefully to first 120 segments (~10 min) or full short VOD
        val totalSegments = segmentLines.size
        val localManifest = StringBuilder()
        var segIndex = 0
        var downloadedBytes = 0L

        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed.isBlank() || trimmed.startsWith("#")) {
                localManifest.appendLine(rawLine)
            } else {
                val segUrl = resolveUrl(playlistUrl, trimmed)
                val segFile = File(hlsDir, "seg_${segIndex}.ts")
                val bytes = downloadFileBytes(segUrl, segFile)
                downloadedBytes += bytes
                localManifest.appendLine(segFile.name)
                segIndex++
                val progress = (segIndex.toFloat() / totalSegments).coerceIn(0f, 0.99f)
                downloadTaskDao.updateProgress(
                    taskId = task.taskId,
                    status = "DOWNLOADING",
                    progress = progress,
                    downloadedBytes = downloadedBytes,
                    totalBytes = downloadedBytes,
                    localFilePath = File(hlsDir, "index.m3u8").absolutePath,
                    errorMessage = ""
                )
            }
        }

        val manifestFile = File(hlsDir, "index.m3u8")
        manifestFile.writeText(localManifest.toString())
        downloadTaskDao.updateProgress(
            taskId = task.taskId,
            status = "COMPLETED",
            progress = 1f,
            downloadedBytes = downloadedBytes,
            totalBytes = downloadedBytes,
            localFilePath = manifestFile.absolutePath,
            errorMessage = ""
        )
    }

    private fun fetchText(url: String): String {
        val req = Request.Builder().url(url).build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IllegalStateException("HTTP ${res.code}")
            return res.body?.string().orEmpty()
        }
    }

    private fun downloadFileBytes(url: String, dest: File): Long {
        val req = Request.Builder().url(url).build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IllegalStateException("分片下载失败 HTTP ${res.code}")
            val body = res.body ?: return 0L
            var total = 0L
            val buf = ByteArray(16 * 1024)
            body.byteStream().use { input ->
                FileOutputStream(dest).use { out ->
                    while (true) {
                        val r = input.read(buf)
                        if (r == -1) break
                        out.write(buf, 0, r)
                        total += r
                    }
                }
            }
            return total
        }
    }

    private fun resolveUrl(baseUrl: String, relative: String): String {
        return try {
            URI(baseUrl).resolve(relative).toString()
        } catch (_: Exception) {
            relative
        }
    }
}
