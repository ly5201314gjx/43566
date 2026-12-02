package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import java.net.URLDecoder
import java.util.concurrent.TimeUnit

data class ResolvedStream(
    val resolvedUrl: String,
    val isDirect: Boolean,
    val requiresWebViewSniff: Boolean,
    val referer: String = "",
    val userAgent: String = StreamResolverEngine.DEFAULT_UA,
    val sniffNote: String = ""
)

/**
 * Core media-resolution, payload-cleaning, and cross-source title-matching algorithms.
 *
 * Designed to make flaky third-party MacCMS sources dramatically more reliable:
 * 1. Tolerates BOM / PHP warnings prepended before JSON or XML API payloads.
 * 2. Classifies direct HLS/MP4/DASH streams vs HTML web-share pages accurately.
 * 3. Sniffs real .m3u8 / .mp4 streams out of web-share pages in <500ms via HTTP+regex/JS extraction
 *    before falling back to WebView sniffing.
 * 4. Scores cross-source title similarity via normalized bigram Dice + token overlap.
 */
object StreamResolverEngine {

    const val DEFAULT_UA =
        "Mozilla/5.0 (Linux; Android 15; Pixel 9 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    private val DIRECT_MEDIA_EXTENSIONS = listOf(
        ".m3u8", ".mp4", ".mpd", ".mkv", ".flv", ".ts", ".webm", ".mov", ".m4s", ".m4v", ".avi"
    )

    private val DIRECT_MEDIA_HINTS = listOf(
        "/hls/", "/m3u8", "mime=video", "type=m3u8", "format=m3u8", "playlist.m3u8", "index.m3u8"
    )

    private val WEB_SHARE_HINTS = listOf(
        "/share/", ".html", ".htm", ".shtml", "/player/", "/play/", "/embed/"
    )

    fun createResilientClient(
        connectTimeoutSec: Long = 10L,
        readTimeoutSec: Long = 15L
    ): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(connectTimeoutSec, TimeUnit.SECONDS)
        .readTimeout(readTimeoutSec, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    private val snifferClient: OkHttpClient by lazy {
        createResilientClient(connectTimeoutSec = 6L, readTimeoutSec = 8L)
    }

    /**
     * Strips UTF-8 BOM, HTML notices, or PHP warning prefixes/suffixes to recover valid JSON object.
     */
    fun extractJsonObject(raw: String): String? {
        if (raw.isBlank()) return null
        val cleaned = raw.removePrefix("\uFEFF").trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start == -1 || end <= start) return null
        return cleaned.substring(start, end + 1)
    }

    /**
     * Strips UTF-8 BOM and noise before an XML document (<rss, <?xml, <list).
     */
    fun extractXmlPayload(raw: String): String? {
        if (raw.isBlank()) return null
        val cleaned = raw.removePrefix("\uFEFF").trim()
        val xmlIdx = cleaned.indexOf("<?xml", ignoreCase = true)
        val rssIdx = cleaned.indexOf("<rss", ignoreCase = true)
        val listIdx = cleaned.indexOf("<list", ignoreCase = true)
        val start = listOf(xmlIdx, rssIdx, listIdx).filter { it >= 0 }.minOrNull() ?: return null
        return cleaned.substring(start)
    }

    /**
     * Normalizes escaped slashes, whitespace, and protocol-relative URLs (//cdn.../index.m3u8).
     */
    fun normalizeMediaUrl(rawUrl: String): String {
        var url = rawUrl.trim()
            .replace("\\/", "/")
            .replace("&amp;", "&")
            .trim('"', '\'', ' ')
        if (url.startsWith("//")) {
            url = "https:$url"
        }
        return url
    }

    fun isLocalFileUrl(url: String): Boolean {
        val trimmed = url.trim()
        return trimmed.startsWith("/") || trimmed.startsWith("file://") || trimmed.startsWith("content://")
    }

    /**
     * Returns true when the URL points directly to a playable media file/manifest.
     */
    fun isDirectMediaUrl(rawUrl: String): Boolean {
        val url = normalizeMediaUrl(rawUrl)
        if (url.isBlank()) return false
        if (isLocalFileUrl(url)) return true
        val lower = url.lowercase()
        val pathOnly = lower.substringBefore("?").substringBefore("#")
        if (DIRECT_MEDIA_EXTENSIONS.any { pathOnly.endsWith(it) }) return true
        if (DIRECT_MEDIA_HINTS.any { lower.contains(it) }) return true
        return false
    }

    fun isLikelyWebShareUrl(rawUrl: String): Boolean {
        val url = normalizeMediaUrl(rawUrl)
        if (url.isBlank() || isDirectMediaUrl(url)) return false
        val lower = url.lowercase()
        return WEB_SHARE_HINTS.any { lower.contains(it) } || (!lower.contains(".m3u8") && !lower.contains(".mp4"))
    }

    /**
     * Derives a clean origin Referer (e.g. https://cdn.example.com/) when none is explicitly set.
     */
    fun deriveReferer(url: String, customReferer: String = ""): String {
        if (customReferer.isNotBlank()) return customReferer.trim()
        return try {
            val uri = URI(url)
            if (!uri.scheme.isNullOrBlank() && !uri.host.isNullOrBlank()) {
                "${uri.scheme}://${uri.host}/"
            } else ""
        } catch (_: Exception) {
            ""
        }
    }

    /**
     * Fast HTTP-level resolver & HTML/JS stream sniffer.
     * Turns MacCMS /share/xxxx pages into direct .m3u8/.mp4 links whenever possible,
     * otherwise flags requiresWebViewSniff = true for live WebView JS interception.
     */
    suspend fun resolvePlayableUrl(
        rawUrl: String,
        customReferer: String = "",
        customUserAgent: String = ""
    ): ResolvedStream = withContext(Dispatchers.IO) {
        val cleanUrl = normalizeMediaUrl(rawUrl)
        val ua = customUserAgent.ifBlank { DEFAULT_UA }
        val ref = deriveReferer(cleanUrl, customReferer)

        if (cleanUrl.isBlank()) {
            return@withContext ResolvedStream("", false, false, ref, ua, "播放地址为空")
        }
        if (isLocalFileUrl(cleanUrl) || isDirectMediaUrl(cleanUrl)) {
            return@withContext ResolvedStream(cleanUrl, true, false, ref, ua, "直链播放")
        }

        // Attempt fast HTTP fetch + redirect check + HTML/JS stream extraction
        try {
            val reqBuilder = Request.Builder()
                .url(cleanUrl)
                .header("User-Agent", ua)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            if (ref.isNotBlank()) reqBuilder.header("Referer", ref)

            snifferClient.newCall(reqBuilder.build()).execute().use { response ->
                val finalUrl = response.request.url.toString()
                val contentType = response.header("Content-Type")?.lowercase().orEmpty()

                if (isDirectMediaUrl(finalUrl) ||
                    contentType.contains("mpegurl") ||
                    contentType.contains("video/") ||
                    contentType.contains("application/vnd.apple")
                ) {
                    return@withContext ResolvedStream(
                        resolvedUrl = finalUrl,
                        isDirect = true,
                        requiresWebViewSniff = false,
                        referer = deriveReferer(finalUrl, customReferer),
                        userAgent = ua,
                        sniffNote = "重定向直链解析成功"
                    )
                }

                // Read up to 256KB of HTML/JS to sniff embedded .m3u8 / .mp4
                val body = response.body?.string()?.take(262_144).orEmpty()
                if (body.trimStart().startsWith("#EXTM3U")) {
                    return@withContext ResolvedStream(
                        resolvedUrl = finalUrl,
                        isDirect = true,
                        requiresWebViewSniff = false,
                        referer = deriveReferer(finalUrl, customReferer),
                        userAgent = ua,
                        sniffNote = "检测到 HLS 清单"
                    )
                }

                val extracted = extractStreamUrlFromHtml(body, finalUrl)
                if (!extracted.isNullOrBlank()) {
                    return@withContext ResolvedStream(
                        resolvedUrl = extracted,
                        isDirect = true,
                        requiresWebViewSniff = false,
                        referer = deriveReferer(finalUrl, customReferer),
                        userAgent = ua,
                        sniffNote = "已自动提取高清直链"
                    )
                }
            }
        } catch (_: Exception) {
            // Fall through to WebView sniffer
        }

        ResolvedStream(
            resolvedUrl = cleanUrl,
            isDirect = false,
            requiresWebViewSniff = true,
            referer = ref,
            userAgent = ua,
            sniffNote = "网页解析线路 · 启动内置嗅探"
        )
    }

    /**
     * Multi-pattern HTML/JS/JSON extractor for embedded M3U8/MP4 media URLs.
     */
    fun extractStreamUrlFromHtml(html: String, baseUrl: String): String? {
        if (html.isBlank()) return null
        val unescaped = html
            .replace("\\/", "/")
            .replace("\\u002F", "/")
            .replace("\\u0026", "&")
            .replace("&amp;", "&")

        // 1. Direct absolute .m3u8 URLs (highest priority)
        val m3u8Abs = Regex("""https?://[^\s"'<>\\`]+\.m3u8(?:\?[^\s"'<>\\`]*)?""", RegexOption.IGNORE_CASE)
            .find(unescaped)?.value
        if (!m3u8Abs.isNullOrBlank()) return cleanExtractedUrl(m3u8Abs)

        // 2. URL-encoded .m3u8 (e.g. https%3A%2F%2F...index.m3u8)
        val encodedM3u8 = Regex("""https?%3A%2F%2F[^\s"'<>\\`]+?\.m3u8(?:%3F[^\s"'<>\\`]*)?""", RegexOption.IGNORE_CASE)
            .find(unescaped)?.value
        if (!encodedM3u8.isNullOrBlank()) {
            val decoded = runCatching { URLDecoder.decode(encodedM3u8, "UTF-8") }.getOrNull()
            if (!decoded.isNullOrBlank() && decoded.startsWith("http")) return cleanExtractedUrl(decoded)
        }

        // 3. Relative .m3u8 inside JS variables: var main = "/20250101/xxx/index.m3u8"
        val relM3u8 = Regex("""["'](/[^"'\s<>]+\.m3u8(?:\?[^"'\s<>]*)?)["']""", RegexOption.IGNORE_CASE)
            .find(unescaped)?.groupValues?.getOrNull(1)
        if (!relM3u8.isNullOrBlank()) {
            val resolved = resolveRelativeUrl(baseUrl, relM3u8)
            if (resolved.startsWith("http")) return cleanExtractedUrl(resolved)
        }

        // 4. Direct absolute .mp4 URLs (avoiding ad/preview thumbnails if possible)
        val mp4Matches = Regex("""https?://[^\s"'<>\\`]+\.mp4(?:\?[^\s"'<>\\`]*)?""", RegexOption.IGNORE_CASE)
            .findAll(unescaped)
            .map { cleanExtractedUrl(it.value) }
            .filterNot { it.contains("thumb", true) || it.contains("poster", true) }
            .toList()
        if (mp4Matches.isNotEmpty()) return mp4Matches.first()

        // 5. JS config url/src assignment pointing to media stream
        val jsVarMatch = Regex(
            """(?:url|main|source|playUrl|videoUrl)\s*[:=]\s*["'](https?://[^"'\s<>]+)["']""",
            RegexOption.IGNORE_CASE
        ).find(unescaped)?.groupValues?.getOrNull(1)
        if (!jsVarMatch.isNullOrBlank() && isDirectMediaUrl(jsVarMatch)) {
            return cleanExtractedUrl(jsVarMatch)
        }

        return null
    }

    private fun cleanExtractedUrl(url: String): String {
        return url.trim().trimEnd(',', ';', ')', ']', '}', '"', '\'')
    }

    fun resolveRelativeUrl(baseUrl: String, relative: String): String {
        return try {
            URI(baseUrl).resolve(relative).toString()
        } catch (_: Exception) {
            relative
        }
    }

    /**
     * Normalizes movie/anime titles for cross-source matching (removes season tags noise, punctuation, spaces).
     */
    fun normalizeTitle(title: String): String {
        return title.lowercase()
            .replace(Regex("""\[[^\]]*]|【[^】]*】|\([^)]*\)|（[^）]*）"""), "")
            .replace(Regex("""(高清|超清|蓝光|4k|1080p|720p|中字|国语|粤语|日语|双语|未删减|完整版|tc|hd|bd)"""), "")
            .replace(Regex("""[\s\-_:：·.,!！?？/\\'"《》<>]+"""), "")
            .trim()
    }

    /**
     * Computes 0.0..1.0 similarity score between two video titles using Dice bigram coefficient
     * plus exact/containment boosts.
     */
    fun computeTitleSimilarity(queryTitle: String, candidateTitle: String): Float {
        val a = normalizeTitle(queryTitle)
        val b = normalizeTitle(candidateTitle)
        if (a.isEmpty() || b.isEmpty()) return 0f
        if (a == b) return 1.0f

        // Containment boost (e.g. "沙丘2" vs "沙丘2正片")
        val minLen = minOf(a.length, b.length)
        val maxLen = maxOf(a.length, b.length)
        if (a.contains(b) || b.contains(a)) {
            return (0.72f + 0.25f * (minLen.toFloat() / maxLen.toFloat())).coerceAtMost(0.97f)
        }

        if (a.length < 2 || b.length < 2) {
            val overlap = a.toSet().intersect(b.toSet()).size
            return overlap.toFloat() / maxLen.toFloat()
        }

        val bigramsA = buildBigrams(a)
        val bigramsB = buildBigrams(b)
        val countsB = bigramsB.groupingBy { it }.eachCount().toMutableMap()
        var intersection = 0
        for (bg in bigramsA) {
            val left = countsB[bg] ?: 0
            if (left > 0) {
                intersection++
                countsB[bg] = left - 1
            }
        }
        return (2.0f * intersection / (bigramsA.size + bigramsB.size)).coerceIn(0f, 1f)
    }

    private fun buildBigrams(s: String): List<String> {
        val list = ArrayList<String>(s.length - 1)
        for (i in 0 until s.length - 1) {
            list.add(s.substring(i, i + 2))
        }
        return list
    }

    /**
     * Extracts leading/embedded episode integer for natural ordering ("第2集" < "第10集").
     */
    fun extractEpisodeNumber(name: String): Int? {
        val match = Regex("""\d+""").find(name) ?: return null
        return match.value.toIntOrNull()
    }
}
