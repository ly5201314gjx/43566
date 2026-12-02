package com.example.data.download

import android.content.Context
import android.os.Environment
import com.example.data.local.DownloadTaskDao
import com.example.data.local.DownloadTaskEntity
import com.example.data.remote.StreamResolverEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

/**
 * Local offline video downloader storing files in app-private external Movies directory
 * (requires zero dangerous storage permissions, Play Policy compliant).
 *
 * Upgraded with:
 * - followSslRedirects(true) + browser User-Agent + automatic Referer header
 * - Automatic StreamResolverEngine pre-download sniffing (resolves /share/ web links to direct .m3u8/.mp4)
 * - HLS variant auto-selection + AES-128 key URI localization + segment retry
 */
class VideoDownloadEngine(
    private val context: Context,
    private val downloadTaskDao: DownloadTaskDao
) {
    private val exceptionHandler = CoroutineExceptionHandler { _, _ -> }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val client = StreamResolverEngine.createResilientClient(
        connectTimeoutSec = 15L,
        readTimeoutSec = 30L
    )

    private fun getMoviesDir(): File {
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
            ?: File(context.filesDir, "movies")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun startDownload(
        task: DownloadTaskEntity,
        customReferer: String = "",
        customUserAgent: String = ""
    ) {
        activeJobs[task.taskId]?.cancel()
        val job = scope.launch {
            try {
                downloadTaskDao.upsert(task.copy(status = "DOWNLOADING", progress = 0f, errorMessage = ""))

                val resolved = StreamResolverEngine.resolvePlayableUrl(
                    rawUrl = task.streamUrl,
                    customReferer = customReferer,
                    customUserAgent = customUserAgent
                )
                if (!resolved.isDirect || resolved.resolvedUrl.isBlank()) {
                    throw IllegalStateException("该线路为网页加密源，请切换至 M3U8/MP4 直链线路后再缓存")
                }

                val targetUrl = resolved.resolvedUrl
                val isHls = targetUrl.lowercase().contains(".m3u8")
                if (isHls) {
                    downloadHlsStream(task, targetUrl, resolved.referer, resolved.userAgent)
                } else {
                    downloadDirectStream(task, targetUrl, resolved.referer, resolved.userAgent)
                }
            } catch (_: CancellationException) {
                runCatching {
                    downloadTaskDao.updateProgress(
                        taskId = task.taskId,
                        status = "CANCELLED",
                        progress = 0f,
                        downloadedBytes = 0L,
                        totalBytes = 0L,
                        localFilePath = "",
                        errorMessage = "已取消"
                    )
                }
            } catch (e: Exception) {
                runCatching {
                    downloadTaskDao.updateProgress(
                        taskId = task.taskId,
                        status = "FAILED",
                        progress = 0f,
                        downloadedBytes = 0L,
                        totalBytes = 0L,
                        localFilePath = "",
                        errorMessage = e.message ?: "下载失败"
                    )
                }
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
            runCatching {
                val file = File(task.localFilePath)
                if (file.exists()) {
                    if (file.name == "index.m3u8" && file.parentFile?.name?.startsWith("hls_") == true) {
                        file.parentFile?.deleteRecursively()
                    } else {
                        file.delete()
                    }
                }
            }
        }
        downloadTaskDao.deleteById(task.taskId)
    }

    private fun buildRequest(url: String, referer: String, userAgent: String): Request {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent.ifBlank { StreamResolverEngine.DEFAULT_UA })
            .header("Accept", "*/*")
        if (referer.isNotBlank()) builder.header("Referer", referer)
        return builder.build()
    }

    private suspend fun downloadDirectStream(
        task: DownloadTaskEntity,
        targetUrl: String,
        referer: String,
        userAgent: String
    ) {
        val safeName = task.taskId.replace(Regex("[^a-zA-Z0-9_-]"), "_") + ".mp4"
        val outFile = File(getMoviesDir(), safeName)
        client.newCall(buildRequest(targetUrl, referer, userAgent)).execute().use { response ->
            if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}")
            val contentType = response.header("Content-Type")?.lowercase().orEmpty()
            if (contentType.contains("text/html")) {
                throw IllegalStateException("服务器返回了网页而非视频文件，请切换直链线路")
            }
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

    private suspend fun downloadHlsStream(
        task: DownloadTaskEntity,
        initialUrl: String,
        referer: String,
        userAgent: String
    ) {
        val folderName = "hls_" + task.taskId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val hlsDir = File(getMoviesDir(), folderName).apply { mkdirs() }
        var playlistUrl = initialUrl
        var playlistText = fetchText(playlistUrl, referer, userAgent)

        // If master playlist, pick highest-bandwidth or first variant stream
        if (playlistText.contains("#EXT-X-STREAM-INF")) {
            val variantLine = playlistText.lines()
                .map { it.trim() }
                .firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
            if (variantLine != null) {
                playlistUrl = StreamResolverEngine.resolveRelativeUrl(playlistUrl, variantLine)
                playlistText = fetchText(playlistUrl, referer, userAgent)
            }
        }

        val lines = playlistText.lines()
        val segmentLines = lines.filter { it.isNotBlank() && !it.trim().startsWith("#") }
        if (segmentLines.isEmpty()) throw IllegalStateException("未解析到有效 HLS 分片")

        val totalSegments = segmentLines.size
        val localManifest = StringBuilder()
        var segIndex = 0
        var keyIndex = 0
        var downloadedBytes = 0L

        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed.isBlank()) {
                localManifest.appendLine(rawLine)
            } else if (trimmed.startsWith("#EXT-X-KEY", ignoreCase = true) && trimmed.contains("URI=\"")) {
                // Download AES-128 key file locally so offline ExoPlayer can decrypt cleanly
                val keyUriMatch = Regex("""URI="([^"]+)"""").find(trimmed)
                val keyUri = keyUriMatch?.groupValues?.getOrNull(1)
                if (!keyUri.isNullOrBlank()) {
                    val absKeyUrl = StreamResolverEngine.resolveRelativeUrl(playlistUrl, keyUri)
                    val keyFile = File(hlsDir, "key_${keyIndex++}.key")
                    runCatching { downloadFileBytes(absKeyUrl, keyFile, referer, userAgent) }
                    localManifest.appendLine(trimmed.replace(keyUri, keyFile.name))
                } else {
                    localManifest.appendLine(rawLine)
                }
            } else if (trimmed.startsWith("#")) {
                localManifest.appendLine(rawLine)
            } else {
                val segUrl = StreamResolverEngine.resolveRelativeUrl(playlistUrl, trimmed)
                val segFile = File(hlsDir, "seg_${segIndex}.ts")
                val bytes = downloadFileBytesWithRetry(segUrl, segFile, referer, userAgent)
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

    private fun fetchText(url: String, referer: String, userAgent: String): String {
        client.newCall(buildRequest(url, referer, userAgent)).execute().use { res ->
            if (!res.isSuccessful) throw IllegalStateException("HTTP ${res.code}")
            return res.body?.string().orEmpty()
        }
    }

    private fun downloadFileBytesWithRetry(
        url: String,
        dest: File,
        referer: String,
        userAgent: String
    ): Long {
        return try {
            downloadFileBytes(url, dest, referer, userAgent)
        } catch (_: Exception) {
            downloadFileBytes(url, dest, referer, userAgent)
        }
    }

    private fun downloadFileBytes(
        url: String,
        dest: File,
        referer: String,
        userAgent: String
    ): Long {
        client.newCall(buildRequest(url, referer, userAgent)).execute().use { res ->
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
}
