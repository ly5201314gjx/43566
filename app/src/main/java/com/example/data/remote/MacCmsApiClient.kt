package com.example.data.remote

import android.net.Uri
import android.util.Xml
import com.example.data.local.VideoSourceEntity
import com.example.data.model.CategoryItem
import com.example.data.model.PlayEpisode
import com.example.data.model.PlayLine
import com.example.data.model.SourceFeedResult
import com.example.data.model.VodDetail
import com.example.data.model.VodItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Universal multi-protocol movie API adapter supporting:
 * 1. MacCMS v10 JSON VOD API (?ac=list / ?ac=detail / ?wd=... / ?t=... / ?ids=...)
 * 2. MacCMS XML VOD API (<rss><list><video>...</video></list></rss>)
 * 3. M3U / M3U8 Live & VOD Playlists (#EXTM3U / #EXTINF)
 * 4. Built-in Open Cinema HD streams
 */
class MacCmsApiClient(
    private val okHttpClient: OkHttpClient = defaultClient()
) {

    companion object {
        private const val DEFAULT_UA =
            "Mozilla/5.0 (Linux; Android 15; Pixel 9 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36"

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        fun isValidSourceUrl(url: String): Boolean {
            val trimmed = url.trim()
            if (trimmed == OpenCinemaCatalog.BUILTIN_URL) return true
            val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return false
            val scheme = uri.scheme?.lowercase() ?: return false
            return (scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()
        }
    }

    suspend fun pingSource(source: VideoSourceEntity): Long = withContext(Dispatchers.IO) {
        if (source.sourceType == "OPEN_CURATED" || source.apiUrl == OpenCinemaCatalog.BUILTIN_URL) {
            return@withContext 12L
        }
        if (!isValidSourceUrl(source.apiUrl)) return@withContext -2L
        val start = System.currentTimeMillis()
        try {
            val testUrl = if (source.sourceType == "M3U_PLAYLIST") {
                source.apiUrl
            } else {
                appendParams(source.apiUrl, mapOf("ac" to "list", "pg" to "1"))
            }
            val body = executeGet(testUrl, source)
            if (body.isNotBlank()) {
                (System.currentTimeMillis() - start).coerceAtLeast(1L)
            } else {
                -2L
            }
        } catch (_: Exception) {
            -2L
        }
    }

    suspend fun fetchFeed(
        source: VideoSourceEntity,
        categoryId: String? = null,
        page: Int = 1
    ): SourceFeedResult = withContext(Dispatchers.IO) {
        if (source.sourceType == "OPEN_CURATED" || source.apiUrl == OpenCinemaCatalog.BUILTIN_URL) {
            return@withContext OpenCinemaCatalog.fetchFeed(source.id, categoryId)
        }
        if (!isValidSourceUrl(source.apiUrl)) {
            throw IllegalArgumentException("无效的影视源地址，请使用 http:// 或 https://")
        }

        if (source.sourceType == "M3U_PLAYLIST") {
            val raw = executeGet(source.apiUrl, source)
            return@withContext parseM3uPlaylist(raw, source, categoryId)
        }

        // 1. Fetch categories from ac=list when on first page
        val categories = mutableListOf(CategoryItem("all", "全部"))
        try {
            val listUrl = appendParams(source.apiUrl, mapOf("ac" to "list", "pg" to "1"))
            val listBody = executeGet(listUrl, source)
            if (listBody.trimStart().startsWith("{")) {
                val root = JSONObject(listBody)
                val classArr = root.optJSONArray("class")
                if (classArr != null) {
                    for (i in 0 until classArr.length()) {
                        val obj = classArr.optJSONObject(i) ?: continue
                        val cid = obj.opt("type_id")?.toString()?.trim().orEmpty()
                        val cname = obj.optString("type_name").trim()
                        if (cid.isNotBlank() && cname.isNotBlank()) {
                            categories.add(CategoryItem(cid, cname))
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Continue even if class list fails; detail feed can still succeed
        }

        // 2. Fetch detailed items (includes posters, remarks, play urls)
        val params = mutableMapOf(
            "ac" to "detail",
            "pg" to page.coerceAtLeast(1).toString()
        )
        if (!categoryId.isNullOrBlank() && categoryId != "all") {
            params["t"] = categoryId
        }
        val detailUrl = appendParams(source.apiUrl, params)
        val body = executeGet(detailUrl, source)
        val trimmed = body.trimStart()

        if (trimmed.startsWith("{")) {
            parseMacCmsJsonFeed(trimmed, source, categories)
        } else if (trimmed.startsWith("<")) {
            parseMacCmsXmlFeed(trimmed, source, categories)
        } else {
            throw IllegalStateException("源返回了无法识别的数据格式")
        }
    }

    suspend fun searchSource(
        source: VideoSourceEntity,
        keyword: String,
        page: Int = 1
    ): List<VodItem> = withContext(Dispatchers.IO) {
        val cleanKeyword = keyword.trim()
        if (cleanKeyword.isEmpty()) return@withContext emptyList()
        if (source.sourceType == "OPEN_CURATED" || source.apiUrl == OpenCinemaCatalog.BUILTIN_URL) {
            return@withContext OpenCinemaCatalog.fetchFeed(source.id, null, cleanKeyword).items
        }
        if (!isValidSourceUrl(source.apiUrl)) return@withContext emptyList()

        if (source.sourceType == "M3U_PLAYLIST") {
            val raw = executeGet(source.apiUrl, source)
            return@withContext parseM3uPlaylist(raw, source, null).items.filter {
                it.title.contains(cleanKeyword, ignoreCase = true)
            }
        }

        val encoded = URLEncoder.encode(cleanKeyword, "UTF-8")
        val url = appendParams(
            source.apiUrl,
            mapOf("ac" to "detail", "wd" to encoded, "pg" to page.toString())
        )
        val body = executeGet(url, source)
        val trimmed = body.trimStart()
        when {
            trimmed.startsWith("{") -> parseMacCmsJsonFeed(trimmed, source, emptyList()).items
            trimmed.startsWith("<") -> parseMacCmsXmlFeed(trimmed, source, emptyList()).items
            else -> emptyList()
        }
    }

    suspend fun fetchDetail(
        source: VideoSourceEntity,
        vodId: String
    ): VodDetail = withContext(Dispatchers.IO) {
        if (source.sourceType == "OPEN_CURATED" || source.apiUrl == OpenCinemaCatalog.BUILTIN_URL) {
            return@withContext OpenCinemaCatalog.getDetail(source.id, vodId)
                ?: throw IllegalStateException("未找到该影片详情")
        }
        if (!isValidSourceUrl(source.apiUrl)) {
            throw IllegalArgumentException("无效的影视源地址")
        }

        if (source.sourceType == "M3U_PLAYLIST") {
            val raw = executeGet(source.apiUrl, source)
            val m3uDetail = parseM3uDetail(raw, source, vodId)
            return@withContext m3uDetail ?: throw IllegalStateException("未找到该频道")
        }

        val url = appendParams(source.apiUrl, mapOf("ac" to "detail", "ids" to vodId))
        val body = executeGet(url, source)
        val trimmed = body.trimStart()
        when {
            trimmed.startsWith("{") -> parseMacCmsJsonDetail(trimmed, source)
            trimmed.startsWith("<") -> parseMacCmsXmlDetail(trimmed, source)
            else -> throw IllegalStateException("详情数据解析失败")
        }
    }

    private fun executeGet(url: String, source: VideoSourceEntity): String {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", source.customUserAgent.ifBlank { DEFAULT_UA })
            .header("Accept", "application/json, text/xml, */*")
        if (source.customReferer.isNotBlank()) {
            builder.header("Referer", source.customReferer)
        }
        okHttpClient.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code}")
            }
            return response.body?.string().orEmpty()
        }
    }

    private fun appendParams(baseUrl: String, params: Map<String, String>): String {
        val separator = if (baseUrl.contains("?")) "&" else "?"
        val query = params.entries.joinToString("&") { "${it.key}=${it.value}" }
        return "$baseUrl$separator$query"
    }

    private fun parseMacCmsJsonFeed(
        jsonText: String,
        source: VideoSourceEntity,
        categories: List<CategoryItem>
    ): SourceFeedResult {
        val root = JSONObject(jsonText)
        val list = root.optJSONArray("list") ?: JSONArray()
        val items = mutableListOf<VodItem>()
        for (i in 0 until list.length()) {
            val obj = list.optJSONObject(i) ?: continue
            val vodId = obj.opt("vod_id")?.toString()?.trim().orEmpty()
            val title = obj.optString("vod_name").trim()
            if (vodId.isBlank() || title.isBlank()) continue
            items.add(
                VodItem(
                    vodId = vodId,
                    sourceId = source.id,
                    sourceName = source.name,
                    title = title,
                    posterUrl = sanitizeImageUrl(obj.optString("vod_pic")),
                    typeName = obj.optString("type_name"),
                    remarks = obj.optString("vod_remarks"),
                    year = obj.opt("vod_year")?.toString().orEmpty(),
                    area = obj.optString("vod_area"),
                    score = obj.opt("vod_douban_score")?.toString()
                        ?.takeIf { it.isNotBlank() && it != "0.0" && it != "0" }
                        ?: obj.opt("vod_score")?.toString()
                            ?.takeIf { it.isNotBlank() && it != "0.0" && it != "0" }
                        ?: "",
                    blurb = stripHtml(obj.optString("vod_blurb").ifBlank { obj.optString("vod_content") }),
                    updateTime = obj.optString("vod_time")
                )
            )
        }
        val page = root.optInt("page", 1)
        val pageCount = root.optInt("pagecount", 1)
        return SourceFeedResult(
            categories = categories.distinctBy { it.id },
            items = items,
            page = page,
            pageCount = pageCount
        )
    }

    private fun parseMacCmsJsonDetail(jsonText: String, source: VideoSourceEntity): VodDetail {
        val root = JSONObject(jsonText)
        val list = root.optJSONArray("list") ?: throw IllegalStateException("影片详情为空")
        val obj = list.optJSONObject(0) ?: throw IllegalStateException("影片详情为空")
        val playFrom = obj.optString("vod_play_from")
        val playUrl = obj.optString("vod_play_url")
        val lines = parsePlayLines(playFrom, playUrl)
        return VodDetail(
            vodId = obj.opt("vod_id")?.toString().orEmpty(),
            sourceId = source.id,
            sourceName = source.name,
            title = obj.optString("vod_name"),
            subTitle = obj.optString("vod_sub"),
            posterUrl = sanitizeImageUrl(obj.optString("vod_pic")),
            typeName = obj.optString("type_name"),
            remarks = obj.optString("vod_remarks"),
            year = obj.opt("vod_year")?.toString().orEmpty(),
            area = obj.optString("vod_area"),
            language = obj.optString("vod_lang"),
            director = obj.optString("vod_director"),
            actor = obj.optString("vod_actor"),
            score = obj.opt("vod_douban_score")?.toString()
                ?.takeIf { it.isNotBlank() && it != "0.0" && it != "0" }
                ?: obj.opt("vod_score")?.toString().orEmpty(),
            content = stripHtml(obj.optString("vod_content").ifBlank { obj.optString("vod_blurb") }),
            playLines = lines
        )
    }

    private fun parseMacCmsXmlFeed(
        xmlText: String,
        source: VideoSourceEntity,
        baseCategories: List<CategoryItem>
    ): SourceFeedResult {
        val categories = baseCategories.toMutableList()
        if (categories.isEmpty()) categories.add(CategoryItem("all", "全部"))
        val items = mutableListOf<VodItem>()

        val parser = Xml.newPullParser()
        parser.setInput(StringReader(xmlText))
        var event = parser.eventType
        var currentTag = ""
        var vodId = ""
        var title = ""
        var pic = ""
        var typeName = ""
        var remarks = ""
        var year = ""
        var area = ""
        var des = ""
        var inVideo = false

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name
                    if (currentTag == "ty") {
                        val cid = parser.getAttributeValue(null, "id").orEmpty()
                        val cname = runCatching { parser.nextText() }.getOrDefault("").trim()
                        if (cid.isNotBlank() && cname.isNotBlank()) {
                            categories.add(CategoryItem(cid, cname))
                        }
                    } else if (currentTag == "video") {
                        inVideo = true
                        vodId = ""; title = ""; pic = ""; typeName = ""; remarks = ""; year = ""; area = ""; des = ""
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inVideo) {
                        val text = parser.text.orEmpty().trim()
                        when (currentTag) {
                            "id" -> if (text.isNotEmpty()) vodId = text
                            "name" -> if (text.isNotEmpty()) title = text
                            "pic" -> if (text.isNotEmpty()) pic = text
                            "type" -> if (text.isNotEmpty()) typeName = text
                            "note" -> if (text.isNotEmpty()) remarks = text
                            "year" -> if (text.isNotEmpty()) year = text
                            "area" -> if (text.isNotEmpty()) area = text
                            "des" -> if (text.isNotEmpty()) des = stripHtml(text)
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "video" && inVideo) {
                        if (vodId.isNotBlank() && title.isNotBlank()) {
                            items.add(
                                VodItem(
                                    vodId = vodId,
                                    sourceId = source.id,
                                    sourceName = source.name,
                                    title = title,
                                    posterUrl = sanitizeImageUrl(pic),
                                    typeName = typeName,
                                    remarks = remarks,
                                    year = year,
                                    area = area,
                                    blurb = des
                                )
                            )
                        }
                        inVideo = false
                    }
                    currentTag = ""
                }
            }
            event = parser.next()
        }
        return SourceFeedResult(categories = categories.distinctBy { it.id }, items = items)
    }

    private fun parseMacCmsXmlDetail(xmlText: String, source: VideoSourceEntity): VodDetail {
        val parser = Xml.newPullParser()
        parser.setInput(StringReader(xmlText))
        var event = parser.eventType
        var currentTag = ""
        var vodId = ""; var title = ""; var pic = ""; var typeName = ""
        var remarks = ""; var year = ""; var area = ""; var lang = ""
        var director = ""; var actor = ""; var des = ""
        val lines = mutableListOf<PlayLine>()
        var currentFlag = "默认线路"

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name
                    if (currentTag == "dd") {
                        currentFlag = parser.getAttributeValue(null, "flag")?.ifBlank { "默认线路" } ?: "默认线路"
                        val rawEps = runCatching { parser.nextText() }.getOrDefault("")
                        val eps = parseEpisodeChunk(rawEps)
                        if (eps.isNotEmpty()) lines.add(PlayLine(currentFlag, eps))
                    }
                }
                XmlPullParser.TEXT -> {
                    val text = parser.text.orEmpty().trim()
                    if (text.isNotEmpty()) {
                        when (currentTag) {
                            "id" -> vodId = text
                            "name" -> title = text
                            "pic" -> pic = text
                            "type" -> typeName = text
                            "note" -> remarks = text
                            "year" -> year = text
                            "area" -> area = text
                            "lang" -> lang = text
                            "director" -> director = text
                            "actor" -> actor = text
                            "des" -> des = stripHtml(text)
                        }
                    }
                }
                XmlPullParser.END_TAG -> currentTag = ""
            }
            event = parser.next()
        }
        return VodDetail(
            vodId = vodId,
            sourceId = source.id,
            sourceName = source.name,
            title = title.ifBlank { "未知影片" },
            posterUrl = sanitizeImageUrl(pic),
            typeName = typeName,
            remarks = remarks,
            year = year,
            area = area,
            language = lang,
            director = director,
            actor = actor,
            content = des,
            playLines = lines
        )
    }

    private fun parseM3uPlaylist(
        raw: String,
        source: VideoSourceEntity,
        categoryId: String?
    ): SourceFeedResult {
        val lines = raw.lines()
        val items = mutableListOf<VodItem>()
        val groups = linkedSetOf<String>()
        var pendingName = ""
        var pendingGroup = "频道"
        var pendingLogo = ""
        var idx = 0

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("#EXTINF", ignoreCase = true)) {
                pendingName = trimmed.substringAfterLast(",", "").trim()
                pendingGroup = Regex("group-title=\"([^\"]+)\"").find(trimmed)?.groupValues?.get(1) ?: "频道"
                pendingLogo = Regex("tvg-logo=\"([^\"]+)\"").find(trimmed)?.groupValues?.get(1) ?: ""
                groups.add(pendingGroup)
            } else if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                idx++
                val name = pendingName.ifBlank { "频道 $idx" }
                if (categoryId.isNullOrBlank() || categoryId == "all" || categoryId == pendingGroup) {
                    items.add(
                        VodItem(
                            vodId = "m3u_$idx",
                            sourceId = source.id,
                            sourceName = source.name,
                            title = name,
                            posterUrl = sanitizeImageUrl(pendingLogo),
                            typeName = pendingGroup,
                            remarks = "直播 / 直链",
                            blurb = trimmed
                        )
                    )
                }
                pendingName = ""
                pendingLogo = ""
            }
        }
        val categories = listOf(CategoryItem("all", "全部")) + groups.map { CategoryItem(it, it) }
        return SourceFeedResult(categories = categories, items = items)
    }

    private fun parseM3uDetail(raw: String, source: VideoSourceEntity, vodId: String): VodDetail? {
        val all = parseM3uPlaylist(raw, source, null).items
        val target = all.find { it.vodId == vodId } ?: return null
        return VodDetail(
            vodId = target.vodId,
            sourceId = source.id,
            sourceName = source.name,
            title = target.title,
            posterUrl = target.posterUrl,
            typeName = target.typeName,
            remarks = target.remarks,
            content = "M3U8 直链播放源：${target.blurb}",
            playLines = listOf(
                PlayLine(
                    name = "M3U 直连线路",
                    episodes = listOf(PlayEpisode("立即播放", target.blurb))
                )
            )
        )
    }

    fun parsePlayLines(playFrom: String, playUrl: String): List<PlayLine> {
        if (playUrl.isBlank()) return emptyList()
        val fromParts = playFrom.split("$$$").map { it.trim() }
        val urlParts = playUrl.split("$$$")
        val result = mutableListOf<PlayLine>()

        for (i in urlParts.indices) {
            val lineName = fromParts.getOrNull(i)?.ifBlank { "线路 ${i + 1}" } ?: "线路 ${i + 1}"
            val episodes = parseEpisodeChunk(urlParts[i])
            if (episodes.isNotEmpty()) {
                result.add(PlayLine(name = lineName, episodes = episodes))
            }
        }
        // Prefer direct m3u8 / mp4 lines first
        return result.sortedByDescending { line ->
            val firstUrl = line.episodes.firstOrNull()?.url?.lowercase().orEmpty()
            when {
                firstUrl.contains(".m3u8") -> 3
                firstUrl.contains(".mp4") -> 2
                line.name.contains("m3u8", ignoreCase = true) -> 2
                else -> 1
            }
        }
    }

    private fun parseEpisodeChunk(chunk: String): List<PlayEpisode> {
        return chunk.split("#").mapNotNull { seg ->
            val clean = seg.trim()
            if (clean.isBlank()) return@mapNotNull null
            val parts = clean.split("$")
            val (name, url) = if (parts.size >= 2) {
                parts[0].trim().ifBlank { "正片" } to parts[1].trim()
            } else {
                "正片" to parts[0].trim()
            }
            if (url.startsWith("http://") || url.startsWith("https://")) {
                PlayEpisode(name = name, url = url)
            } else {
                null
            }
        }
    }

    private fun sanitizeImageUrl(url: String): String {
        val trimmed = url.trim()
        return when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.startsWith("//") -> "https:$trimmed"
            else -> ""
        }
    }

    private fun stripHtml(input: String): String {
        return input
            .replace(Regex("<[^>]*>"), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
