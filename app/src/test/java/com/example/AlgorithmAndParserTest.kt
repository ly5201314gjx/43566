package com.example

import com.example.data.model.CatalogFilterState
import com.example.data.model.CatalogSortOrder
import com.example.data.model.VodItem
import com.example.data.remote.MacCmsApiClient
import com.example.data.remote.OpenCinemaCatalog
import com.example.data.remote.StreamResolverEngine
import com.example.data.repository.CineRepository
import com.example.ui.viewmodel.HomeUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlgorithmAndParserTest {

    private val client = MacCmsApiClient()

    @Test
    fun `extractJsonObject recovers payload from BOM and PHP warnings`() {
        val dirty = "\uFEFF<br /><b>Warning</b>: Undefined variable in /var/www/api.php on line 12<br />" +
            """{"code":1,"list":[{"vod_id":101,"vod_name":"沙丘2"}]}""" + "<!-- end -->"
        val extracted = StreamResolverEngine.extractJsonObject(dirty)
        assertNotNull(extracted)
        assertTrue(extracted!!.startsWith("{"))
        assertTrue(extracted.endsWith("}"))
        assertTrue(extracted.contains("沙丘2"))
    }

    @Test
    fun `extractXmlPayload recovers XML after BOM and PHP notice`() {
        val dirty = "\uFEFFPHP Notice: deprecated\n<?xml version=\"1.0\" encoding=\"utf-8\"?><rss><list></list></rss>"
        val extracted = StreamResolverEngine.extractXmlPayload(dirty)
        assertNotNull(extracted)
        assertTrue(extracted!!.startsWith("<?xml"))
    }

    @Test
    fun `extractStreamUrlFromHtml handles escaped, encoded, relative, and mp4 streams`() {
        val escapedHtml = """<script>var config = {"url":"https:\/\/cdn.play.com\/2025\/index.m3u8?token=abc"};</script>"""
        assertEquals(
            "https://cdn.play.com/2025/index.m3u8?token=abc",
            StreamResolverEngine.extractStreamUrlFromHtml(escapedHtml, "https://share.play.com/share/123")
        )

        val encodedHtml = """<iframe src="player.html?url=https%3A%2F%2Fhls.site.net%2Fvideo%2Fmaster.m3u8"></iframe>"""
        assertEquals(
            "https://hls.site.net/video/master.m3u8",
            StreamResolverEngine.extractStreamUrlFromHtml(encodedHtml, "https://share.site.net/share/1")
        )

        val relativeHtml = """<script>var main = "/20260101/ep01/index.m3u8?sign=9";</script>"""
        assertEquals(
            "https://share.site.net/20260101/ep01/index.m3u8?sign=9",
            StreamResolverEngine.extractStreamUrlFromHtml(relativeHtml, "https://share.site.net/share/abc")
        )

        val mp4Html = """<video poster="https://img.cdn.com/thumb.mp4" src="https://vid.cdn.com/movie_1080p.mp4"></video>"""
        assertEquals(
            "https://vid.cdn.com/movie_1080p.mp4",
            StreamResolverEngine.extractStreamUrlFromHtml(mp4Html, "https://vid.cdn.com/watch")
        )
    }

    @Test
    fun `media url classification distinguishes direct streams from web share pages`() {
        assertTrue(StreamResolverEngine.isDirectMediaUrl("https://cdn.example.com/2025/index.m3u8?t=1"))
        assertTrue(StreamResolverEngine.isDirectMediaUrl("//cdn.example.com/movie.mp4"))
        assertTrue(StreamResolverEngine.isDirectMediaUrl("/storage/emulated/0/movie.mp4"))
        assertFalse(StreamResolverEngine.isDirectMediaUrl("https://vip.example.com/share/abcdef12345"))
        assertTrue(StreamResolverEngine.isLikelyWebShareUrl("https://vip.example.com/share/abcdef12345"))
    }

    @Test
    fun `title similarity ranks normalized matches accurately`() {
        val exact = StreamResolverEngine.computeTitleSimilarity("沙丘2", "【4K蓝光】沙丘2 (国语中字)")
        val contained = StreamResolverEngine.computeTitleSimilarity("流浪地球2", "流浪地球2 特别加长版")
        val unrelated = StreamResolverEngine.computeTitleSimilarity("沙丘2", "鬼灭之刃 柱训练篇")

        assertEquals(1.0f, exact, 0.001f)
        assertTrue("Contained title should score high: $contained", contained >= 0.72f)
        assertTrue("Unrelated title should score low: $unrelated", unrelated < 0.25f)
    }

    @Test
    fun `parsePlayLines supports multi-separators, escaped slashes, dedup, and direct-stream priority`() {
        val playFrom = "webshare\$\$\$ffm3u8"
        val playUrl = "第1集\$https://share.site.com/share/111#第2集\$https://share.site.com/share/222" +
            "\$\$\$" +
            "第1集\$https:\\/\\/cdn.site.com\\/ep1\\/index.m3u8\$m3u8\n" +
            "第1集重复\$https://cdn.site.com/ep1/index.m3u8#第2集\$//cdn.site.com/ep2/index.m3u8"

        val lines = client.parsePlayLines(playFrom, playUrl)
        assertEquals(2, lines.size)

        // Direct m3u8 line MUST be ranked first ahead of webshare line
        assertEquals("ffm3u8", lines[0].name)
        assertTrue(lines[0].isDirectStream)
        assertEquals(2, lines[0].episodes.size) // duplicate URL deduplicated
        assertEquals("https://cdn.site.com/ep1/index.m3u8", lines[0].episodes[0].url)
        assertEquals("https://cdn.site.com/ep2/index.m3u8", lines[0].episodes[1].url)

        assertEquals("webshare", lines[1].name)
        assertFalse(lines[1].isDirectStream)
    }

    @Test
    fun `parsePlayLines handles double-dollar separator and empty chunks safely`() {
        val playFrom = "lineA\$\$lineB"
        val playUrl = "正片\$https://cdn.a.com/video.mp4\$\$"
        val lines = client.parsePlayLines(playFrom, playUrl)
        assertEquals(1, lines.size)
        assertEquals("lineA", lines[0].name)
        assertTrue(lines[0].isDirectStream)
        assertEquals(0, client.parsePlayLines("", "").size)
    }

    @Test
    fun `rankSearchResults prioritizes exact similarity, posters, and lower latency`() {
        val items = listOf(
            VodItem("1", 1L, "慢源", "沙丘2", posterUrl = "https://img/1.jpg"),
            VodItem("2", 2L, "快源", "沙丘2", posterUrl = "https://img/2.jpg"),
            VodItem("2", 2L, "快源", "沙丘2", posterUrl = "https://img/2.jpg"), // duplicate vodKey
            VodItem("3", 2L, "快源", "沙丘2 幕后花絮纪录片", posterUrl = "")
        )
        val ranked = CineRepository.rankSearchResults(
            items = items,
            keyword = "沙丘2",
            latencyBySourceId = mapOf(1L to 1200L, 2L to 80L)
        )
        assertEquals(3, ranked.size) // deduplicated
        assertEquals("2:2", ranked[0].vodKey) // exact + poster + fast source
        assertEquals("1:1", ranked[1].vodKey) // exact + poster + slow source
        assertEquals("2:3", ranked[2].vodKey) // partial + no poster
    }

    @Test
    fun `HomeUiState filtering and sorting safely handles malformed scores and years`() {
        val items = listOf(
            VodItem("1", 1L, "S", "电影A", posterUrl = "", year = "2024", area = "中国大陆", score = "8.2"),
            VodItem("2", 1L, "S", "电影B", posterUrl = "", year = "2025", area = "日本", score = "9.5"),
            VodItem("3", 1L, "S", "电影C", posterUrl = "", year = "未知", area = "日本", score = "N/A")
        )
        val state = HomeUiState(
            items = items,
            filterState = CatalogFilterState(year = "全部", area = "日本", sortBy = CatalogSortOrder.SCORE_DESC)
        )
        val displayed = state.displayItems
        assertEquals(2, displayed.size)
        assertEquals("电影B", displayed[0].title)
        assertEquals("电影C", displayed[1].title)

        val yearSorted = state.copy(
            filterState = CatalogFilterState(year = "全部", area = "全部", sortBy = CatalogSortOrder.YEAR_DESC)
        ).displayItems
        assertEquals("电影B", yearSorted[0].title)
        assertEquals("电影A", yearSorted[1].title)
        assertEquals("电影C", yearSorted[2].title)
    }

    @Test
    fun `OpenCinemaCatalog items have unique keys and valid playable direct lines`() {
        val feed = OpenCinemaCatalog.fetchFeed(1L, null)
        assertTrue(feed.items.isNotEmpty())
        assertEquals(feed.items.size, feed.items.map { it.vodKey }.distinct().size)
        feed.items.forEach { item ->
            val detail = OpenCinemaCatalog.getDetail(1L, item.vodId)
            assertNotNull(detail)
            assertTrue(detail!!.playLines.isNotEmpty())
            assertTrue(detail.playLines.first().episodes.isNotEmpty())
        }
    }
}
