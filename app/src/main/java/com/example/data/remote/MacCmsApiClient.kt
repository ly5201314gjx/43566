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
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.IOException
import java.io.StringReader
import java.net.URLEncoder
import java.util.Collections

/**
 * Universal multi-protocol movie API adapter supporting:
 * 1. MacCMS v10 JSON VOD API (?ac=list / ?ac=detail / ?ac=videolist / ?wd=... / ?t=... / ?ids=...)
 * 2. MacCMS XML VOD API (<rss><list><video>...</video></list></rss>)
 * 3. M3U / M3U8 Live & VOD Playlists (#EXTM3U / #EXTINF)
 * 4. Built-in Open Cinema HD streams
 *
 * Hardened against real-world free API quirks:
 * - Tolerates UTF-8 BOM, PHP warnings/notices, and trailing noise around JSON/XML.
 * - Parallelizes category fetching with short timeout so slow ac=list never blocks the feed.
 * - Auto-negotiates ac=detail -> ac=videolist fallback when endpoints omit fields or fail.
 * - Caches inline play lines from detail feed responses for instant detail opening & failover.
 * - Parses $$$, $$, #, newline, 3-part $, escaped slashes, and protocol-relative URLs cleanly.
 */
class MacCmsApiClient(
    private val okHttpClient: OkHttpClient = defaultClient()
) {
    // LRU cache of parsed inline details from feed responses (key = "$sourceId:$vodId")
    private val detailCache: MutableMap<String, VodDetail> = Collections.synchronizedMap(
        object : LinkedHashMap<String, VodDetail>(128, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, VodDetail>?): Boolean {
                return size > 240
            }
        }
    )

    companion object {
        fun defaultClient(): OkHttpClient = StreamResolverEngine.createResilientClient(
            connectTimeoutSec = 9L,
            readTimeoutSec = 12L
        )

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
            val body = executeGet(testUrl, source, allowRetry = false)
            val validPayload = body.isNotBlank() && (
                StreamResolverEngine.extractJsonObject(body) != null ||
                    StreamResolverEngine.extractXmlPayload(body) != null ||
                    body.contains("#EXTM3U", ignoreCase = true)
                )
            if (validPayload) {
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

        coroutineScope {
            // 1. Fetch categories concurrently on page 1 with a short timeout so slow endpoints never stall UI
            val categoriesDeferred = if (page <= 1) {
                async {
                    withTimeoutOrNull(4000L) {
                        fetchCategoriesSafely(source)
                    }.orEmpty()
                }
            } else {
                null
            }

            // 2. Fetch detailed items with ac=detail -> ac=videolist automatic negotiation
            val baseParams = mutableMapOf(
                "ac" to "detail",
                "pg" to page.coerceAtLeast(1).toString()
            )
            if (!categoryId.isNullOrBlank() && categoryId != "all") {
                baseParams["t"] = categoryId
            }

            val firstBody = runCatching {
                executeGet(appendParams(source.apiUrl, baseParams), source)
            }.getOrNull()

            var parsed = firstBody?.let { tryParseFeedBody(it, source, emptyList()) }

            // Fallback to ac=videolist if ac=detail failed or returned 0 items
            if (parsed == null || parsed.items.isEmpty()) {
                val fallbackParams = baseParams.toMutableMap().apply { put("ac", "videolist") }
                val secondBody = runCatching {
                    executeGet(appendParams(source.apiUrl, fallbackParams), source)
                }.getOrNull()
                val secondParsed = secondBody?.let { tryParseFeedBody(it, source, emptyList()) }
                if (secondParsed != null && (parsed == null || secondParsed.items.isNotEmpty())) {
                    parsed = secondParsed
                }
            }

            val finalFeed = parsed ?: throw IllegalStateException("该影视源暂时无法解析或已失效，请切换其他片源")
            val fetchedCats = categoriesDeferred?.await().orEmpty()
            val mergedCats = buildList {
                add(CategoryItem("all", "全部"))
                addAll(fetchedCats)
                addAll(finalFeed.categories)
            }.distinctBy { it.id }

            finalFeed.copy(
                categories = mergedCats,
                items = finalFeed.items.distinctBy { it.vodKey }
            )
        }
    }

    private fun fetchCategoriesSafely(source: VideoSourceEntity): List<CategoryItem> {
        val listUrl = appendParams(source.apiUrl, mapOf("ac" to "list", "pg" to "1"))
        val listBody = runCatching { executeGet(listUrl, source, allowRetry = false) }.getOrNull() ?: return emptyList()
        val jsonPayload = StreamResolverEngine.extractJsonObject(listBody)
        if (jsonPayload != null) {
            return parseCategoriesFromJson(jsonPayload)
        }
        val xmlPayload = StreamResolverEngine.extractXmlPayload(listBody)
        if (xmlPayload != null) {
            return runCatching { parseMacCmsXmlFeed(xmlPayload, source, emptyList()).categories }
                .getOrDefault(emptyList())
        }
        return emptyList()
    }

    private fun parseCategoriesFromJson(jsonText: String): List<CategoryItem> {
        val categories = mutableListOf<CategoryItem>()
        runCatching {
            val root = JSONObject(jsonText)
            val classArr = root.optJSONArray("class") ?: return@runCatching
            for (i in 0 until classArr.length()) {
                val obj = classArr.optJSONObject(i) ?: continue
                val cid = obj.opt("type_id")?.toString()?.trim().orEmpty()
                val cname = obj.optString("type_name").trim()
                if (cid.isNotBlank() && cname.isNotBlank()) {
                    categories.add(CategoryItem(cid, cname))
                }
            }
        }
        return categories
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
        // Try ac=detail first (gives posters & caches play lines), fallback to ac=videolist, then ac=list
        for (action in listOf("detail", "videolist")) {
            val url = appendParams(
                source.apiUrl,
                mapOf("ac" to action, "wd" to encoded, "pg" to page.toString())
            )
            val body = runCatching { executeGet(url, source, allowRetry = false) }.getOrNull() ?: continue
            val feed = tryParseFeedBody(body, source, emptyList())
            if (feed != null && feed.items.isNotEmpty()) {
                return@withContext feed.items.distinctBy { it.vodKey }
            }
        }
        emptyList()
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

        val cacheKey = "${source.id}:$vodId"
        val cached = detailCache[cacheKey]

        // Try ac=detail then ac=videolist
        var lastError: Exception? = null
        for (action in listOf("detail", "videolist")) {
            try {
                val url = appendParams(source.apiUrl, mapOf("ac" to action, "ids" to vodId))
                val body = executeGet(url, source)
                val detail = parseDetailPayload(body, source)
                if (detail != null && (detail.playLines.isNotEmpty() || cached == null)) {
                    detailCache[cacheKey] = detail
                    return@withContext detail
                }
            } catch (e: Exception) {
                lastError = e
            }
        }

        if (cached != null) {
            return@withContext cached
        }
        throw lastError ?: IllegalStateException("影片详情解析失败，请尝试切换其他片源")
    }

    private fun tryParseFeedBody(
        body: String,
        source: VideoSourceEntity,
        categories: List<CategoryItem>
    ): SourceFeedResult? {
        val json = StreamResolverEngine.extractJsonObject(body)
        if (json != null) {
            return runCatching { parseMacCmsJsonFeed(json, source, categories) }.getOrNull()
        }
        val xml = StreamResolverEngine.extractXmlPayload(body)
        if (xml != null) {
            return runCatching { parseMacCmsXmlFeed(xml, source, categories) }.getOrNull()
        }
        return null
    }

    private fun parseDetailPayload(body: String, source: VideoSourceEntity): VodDetail? {
        val json = StreamResolverEngine.extractJsonObject(body)
        if (json != null) {
            return runCatching { parseMacCmsJsonDetail(json, source) }.getOrNull()
        }
        val xml = StreamResolverEngine.extractXmlPayload(body)
        if (xml != null) {
            return runCatching { parseMacCmsXmlDetail(xml, source) }.getOrNull()
        }
        return null
    }

    private fun executeGet(
        url: String,
        source: VideoSourceEntity,
        allowRetry: Boolean = true
    ): String {
        val ua = source.customUserAgent.ifBlank { StreamResolverEngine.DEFAULT_UA }
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", ua)
            .header("Accept", "application/json, text/xml, application/xml, text/plain, */*")
            .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
        if (source.customReferer.isNotBlank()) {
            builder.header("Referer", source.customReferer)
        }
        val request = builder.build()

        var attempt = 0
        val maxAttempts = if (allowRetry) 2 else 1
        var lastException: Exception? = null
        while (attempt < maxAttempts) {
            attempt++
            try {
                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("HTTP ${response.code}")
                    }
                    return response.body?.string().orEmpty()
                }
            } catch (e: IOException) {
                lastException = e
                if (attempt >= maxAttempts) throw e
            }
        }
        throw lastException ?: IOException("网络请求失败")
    }

    private fun appendParams(baseUrl: String, params: Map<String, String>): String {
        val trimmed = baseUrl.trim()
        val separator = if (trimmed.contains("?")) "&" else "?"
        val query = params.entries.joinToString("&") { "${it.key}=${it.value}" }
        return "$trimmed$separator$query"
    }

    internal fun parseMacCmsJsonFeed(
        jsonText: String,
        source: VideoSourceEntity,
        categories: List<CategoryItem>
    ): SourceFeedResult {
        val cleaned = StreamResolverEngine.extractJsonObject(jsonText)
            ?: throw IllegalStateException("无效的 JSON 数据")
        val root = JSONObject(cleaned)
        val mergedCats = categories.toMutableList()
        val classArr = root.optJSONArray("class")
        if (classArr != null) {
            for (i in 0 until classArr.length()) {
                val obj = classArr.optJSONObject(i) ?: continue
                val cid = obj.opt("type_id")?.toString()?.trim().orEmpty()
                val cname = obj.optString("type_name").trim()
                if (cid.isNotBlank() && cname.isNotBlank()) {
                    mergedCats.add(CategoryItem(cid, cname))
                }
            }
        }

        val list = root.optJSONArray("list") ?: JSONArray()
        val items = mutableListOf<VodItem>()
        for (i in 0 until list.length()) {
            val obj = list.optJSONObject(i) ?: continue
            val vodId = obj.opt("vod_id")?.toString()?.trim().orEmpty()
            val title = obj.optString("vod_name").trim()
            if (vodId.isBlank() || title.isBlank()) continue

            val poster = sanitizeImageUrl(obj.optString("vod_pic"))
            val typeName = obj.optString("type_name")
            val remarks = obj.optString("vod_remarks")
            val year = obj.opt("vod_year")?.toString()?.takeUnless { it == "0" || it == "null" }.orEmpty()
            val area = obj.optString("vod_area")
            val score = extractScore(obj)
            val blurb = stripHtml(obj.optString("vod_blurb").ifBlank { obj.optString("vod_content") })

            items.add(
                VodItem(
                    vodId = vodId,
                    sourceId = source.id,
                    sourceName = source.name,
                    title = title,
                    posterUrl = poster,
                    typeName = typeName,
                    remarks = remarks,
                    year = year,
                    area = area,
                    score = score,
                    blurb = blurb,
                    updateTime = obj.optString("vod_time")
                )
            )

            // Pre-cache inline detail whenever feed already includes vod_play_url
            val playUrl = obj.optString("vod_play_url")
            if (playUrl.isNotBlank()) {
                val lines = parsePlayLines(obj.optString("vod_play_from"), playUrl)
                if (lines.isNotEmpty()) {
                    val detail = VodDetail(
                        vodId = vodId,
                        sourceId = source.id,
                        sourceName = source.name,
                        title = title,
                        subTitle = obj.optString("vod_sub"),
                        posterUrl = poster,
                        typeName = typeName,
                        remarks = remarks,
                        year = year,
                        area = area,
                        language = obj.optString("vod_lang"),
                        director = obj.optString("vod_director"),
                        actor = obj.optString("vod_actor"),
                        score = score,
                        content = stripHtml(obj.optString("vod_content").ifBlank { obj.optString("vod_blurb") }),
                        playLines = lines
                    )
                    detailCache[detail.vodKey] = detail
                }
            }
        }
        val page = root.optInt("page", 1).coerceAtLeast(1)
        val pageCount = root.optInt("pagecount", 1).coerceAtLeast(1)
        return SourceFeedResult(
            categories = mergedCats.distinctBy { it.id },
            items = items.distinctBy { it.vodKey },
            page = page,
            pageCount = pageCount
        )
    }

    internal fun parseMacCmsJsonDetail(jsonText: String, source: VideoSourceEntity): VodDetail {
        val cleaned = StreamResolverEngine.extractJsonObject(jsonText)
            ?: throw IllegalStateException("详情 JSON 格式异常")
        val root = JSONObject(cleaned)
        val list = root.optJSONArray("list") ?: throw IllegalStateException("影片详情为空")
        val obj = list.optJSONObject(0) ?: throw IllegalStateException("影片详情为空")
        val playFrom = obj.optString("vod_play_from")
        val playUrl = obj.optString("vod_play_url")
        val lines = parsePlayLines(playFrom, playUrl)
        return VodDetail(
            vodId = obj.opt("vod_id")?.toString().orEmpty(),
            sourceId = source.id,
            sourceName = source.name,
            title = obj.optString("vod_name").ifBlank { "未知影片" },
            subTitle = obj.optString("vod_sub"),
            posterUrl = sanitizeImageUrl(obj.optString("vod_pic")),
            typeName = obj.optString("type_name"),
            remarks = obj.optString("vod_remarks"),
            year = obj.opt("vod_year")?.toString()?.takeUnless { it == "0" || it == "null" }.orEmpty(),
            area = obj.optString("vod_area"),
            language = obj.optString("vod_lang"),
            director = obj.optString("vod_director"),
            actor = obj.optString("vod_actor"),
            score = extractScore(obj),
            content = stripHtml(obj.optString("vod_content").ifBlank { obj.optString("vod_blurb") }),
            playLines = lines
        )
    }

    private fun extractScore(obj: JSONObject): String {
        val douban = obj.opt("vod_douban_score")?.toString()?.trim().orEmpty()
        if (douban.isNotBlank() && douban != "0.0" && douban != "0" && douban != "null") return douban
        val score = obj.opt("vod_score")?.toString()?.trim().orEmpty()
        if (score.isNotBlank() && score != "0.0" && score != "0" && score != "null") return score
        return ""
    }

    internal fun parseMacCmsXmlFeed(
        xmlText: String,
        source: VideoSourceEntity,
        baseCategories: List<CategoryItem>
    ): SourceFeedResult {
        val cleaned = StreamResolverEngine.extractXmlPayload(xmlText)
            ?: throw IllegalStateException("XML 格式异常")
        val categories = baseCategories.toMutableList()
        if (categories.isEmpty()) categories.add(CategoryItem("all", "全部"))
        val items = mutableListOf<VodItem>()

        val parser = Xml.newPullParser()
        parser.setInput(StringReader(cleaned))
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
        return SourceFeedResult(
            categories = categories.distinctBy { it.id },
            items = items.distinctBy { it.vodKey }
        )
    }

    internal fun parseMacCmsXmlDetail(xmlText: String, source: VideoSourceEntity): VodDetail {
        val cleaned = StreamResolverEngine.extractXmlPayload(xmlText)
            ?: throw IllegalStateException("XML 详情格式异常")
        val parser = Xml.newPullParser()
        parser.setInput(StringReader(cleaned))
        var event = parser.eventType
        var currentTag = ""
        var vodId = ""; var title = ""; var pic = ""; var typeName = ""
        var remarks = ""; var year = ""; var area = ""; var lang = ""
        var director = ""; var actor = ""; var des = ""
        val rawLines = mutableListOf<Pair<String, String>>()

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name
                    if (currentTag == "dd") {
                        val flag = parser.getAttributeValue(null, "flag")?.ifBlank { "默认线路" } ?: "默认线路"
                        val rawEps = runCatching { parser.nextText() }.getOrDefault("")
                        if (rawEps.isNotBlank()) rawLines.add(flag to rawEps)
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

        val combinedFrom = rawLines.joinToString("$$$") { it.first }
        val combinedUrl = rawLines.joinToString("$$$") { it.second }
        val rankedLines = parsePlayLines(combinedFrom, combinedUrl)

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
            playLines = rankedLines
        )
    }

    private fun parseM3uPlaylist(
        raw: String,
        source: VideoSourceEntity,
        categoryId: String?
    ): SourceFeedResult {
        val lines = raw.removePrefix("\uFEFF").lines()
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
                pendingGroup = Regex("""group-title="([^"]+)"""").find(trimmed)?.groupValues?.get(1) ?: "频道"
                pendingLogo = Regex("""tvg-logo="([^"]+)"""").find(trimmed)?.groupValues?.get(1) ?: ""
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
                    episodes = listOf(PlayEpisode("立即播放", target.blurb)),
                    isDirectStream = true
                )
            )
        )
    }

    /**
     * Resilient MacCMS multi-line parser & intelligent direct-stream ranking algorithm.
     * Supports:
     * - $$$ and $$ line separators
     * - # and newline (\r\n / \n) episode separators
     * - 1-part, 2-part (name$url), and 3-part (name$url$flag) segments
     * - Escaped JSON slashes (https:\/\/) and protocol-relative URLs (//cdn.../index.m3u8)
     * - Ranks direct .m3u8 / .mp4 / .mpd lines strictly ahead of HTML /share/ web-embed lines
     */
    fun parsePlayLines(playFrom: String, playUrl: String): List<PlayLine> {
        if (playUrl.isBlank()) return emptyList()
        val lineSeparator = if (playUrl.contains("$$$")) "$$$" else "$$"
        val fromParts = playFrom.split(lineSeparator).map { it.trim() }
        val urlParts = playUrl.split(lineSeparator)
        val result = mutableListOf<PlayLine>()

        for (i in urlParts.indices) {
            val rawName = fromParts.getOrNull(i)?.ifBlank { "线路 ${i + 1}" } ?: "线路 ${i + 1}"
            val episodes = parseEpisodeChunk(urlParts[i])
            if (episodes.isNotEmpty()) {
                val directCount = episodes.count { StreamResolverEngine.isDirectMediaUrl(it.url) }
                val isDirect = directCount > 0 && directCount >= (episodes.size + 1) / 2
                result.add(
                    PlayLine(
                        name = rawName,
                        episodes = episodes,
                        isDirectStream = isDirect
                    )
                )
            }
        }

        // Smart ranking: Direct M3U8 > Direct MP4/MKV/MPD > Other Direct > Web-Share pages (more episodes as tiebreaker)
        return result.sortedWith(
            compareByDescending<PlayLine> { line ->
                val sampleUrl = line.episodes.firstOrNull()?.url?.lowercase().orEmpty()
                when {
                    sampleUrl.contains(".m3u8") -> 50
                    sampleUrl.contains(".mp4") || sampleUrl.contains(".mpd") -> 40
                    line.isDirectStream -> 30
                    line.name.contains("m3u8", ignoreCase = true) -> 20
                    else -> 10
                }
            }.thenByDescending { it.episodes.size }
        )
    }

    internal fun parseEpisodeChunk(chunk: String): List<PlayEpisode> {
        val seenUrls = HashSet<String>()
        val rawSegments = chunk.split('#', '\n', '\r')
        val parsed = mutableListOf<PlayEpisode>()

        for (seg in rawSegments) {
            val clean = seg.trim()
            if (clean.isBlank()) continue
            val parts = clean.split("$")
            val (name, rawUrl) = when {
                parts.size >= 2 -> {
                    val candidateUrl = parts.drop(1)
                        .map { StreamResolverEngine.normalizeMediaUrl(it) }
                        .firstOrNull { it.startsWith("http://") || it.startsWith("https://") }
                        ?: StreamResolverEngine.normalizeMediaUrl(parts[1])
                    parts[0].trim().ifBlank { "正片" } to candidateUrl
                }
                else -> "正片" to StreamResolverEngine.normalizeMediaUrl(parts[0])
            }
            if ((rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) && seenUrls.add(rawUrl)) {
                parsed.add(PlayEpisode(name = name, url = rawUrl))
            }
        }
        return parsed
    }

    private fun sanitizeImageUrl(url: String): String {
        val trimmed = StreamResolverEngine.normalizeMediaUrl(url)
        return when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            else -> ""
        }
    }

    private fun stripHtml(input: String): String {
        return input
            .replace(Regex("<[^>]*>"), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
