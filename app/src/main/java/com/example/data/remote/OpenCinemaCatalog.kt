package com.example.data.remote

import com.example.data.model.CategoryItem
import com.example.data.model.PlayEpisode
import com.example.data.model.PlayLine
import com.example.data.model.SourceFeedResult
import com.example.data.model.VodDetail
import com.example.data.model.VodItem

/**
 * Built-in curated open-license high-definition stream catalog (HLS & MP4)
 * ensuring instant, geo-unrestricted playback, multi-episode testing, and offline download testing
 * alongside live third-party MacCMS v10 API sources.
 */
object OpenCinemaCatalog {

    const val BUILTIN_URL = "builtin://open-cinema"
    const val SOURCE_NAME = "开放4K直连影库"

    val categories = listOf(
        CategoryItem("all", "全部精选"),
        CategoryItem("scifi", "科幻大片"),
        CategoryItem("anime", "动漫番剧"),
        CategoryItem("cinema", "院线文艺"),
        CategoryItem("hdr", "4K HDR 测试")
    )

    private data class OpenEntry(
        val id: String,
        val categoryId: String,
        val typeName: String,
        val title: String,
        val subTitle: String,
        val drawableName: String,
        val remarks: String,
        val year: String,
        val area: String,
        val language: String,
        val director: String,
        val actor: String,
        val score: String,
        val content: String,
        val lines: List<PlayLine>
    )

    private val entries = listOf(
        OpenEntry(
            id = "open_cyber_steel",
            categoryId = "scifi",
            typeName = "科幻大片",
            title = "钢铁之泪 · 霓虹纪元",
            subTitle = "Tears of Steel · 4K 蓝光修复版",
            drawableName = "img_hero_cyber_cinema_1796189006689",
            remarks = "4K HDR · 更新至3集",
            year = "2025",
            area = "荷兰 / 国际",
            language = "英语 / 中字",
            director = "Ian Hubert",
            actor = "Derek de Lint / Sergio Hasselbaink",
            score = "9.4",
            content = "在雨夜霓虹笼罩的未来阿姆斯特丹，一群工程师与反叛者试图重启一段尘封的时空记忆，在机械浪潮吞噬城市前改写人类的命运。支持多线路切换与片头片尾自动跳过。",
            lines = listOf(
                PlayLine(
                    name = "极速 MP4 蓝光线路",
                    episodes = listOf(
                        PlayEpisode("第01集 霓虹序幕", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4"),
                        PlayEpisode("第02集 机械觉醒", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4"),
                        PlayEpisode("第03集 终局破晓", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4")
                    )
                ),
                PlayLine(
                    name = "HLS 自适应码率线路",
                    episodes = listOf(
                        PlayEpisode("第01集 HLS 超清", "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"),
                        PlayEpisode("第02集 HLS 杜比测试", "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8")
                    )
                )
            )
        ),
        OpenEntry(
            id = "open_anime_horizon",
            categoryId = "anime",
            typeName = "动漫番剧",
            title = "星海玻璃列车",
            subTitle = "Glass Train Across The Horizon · 剧场版",
            drawableName = "img_anime_horizon_1796189008189",
            remarks = "全12话 · 1080P 高帧",
            year = "2026",
            area = "日本 / 开放动画",
            language = "日语 / 英语",
            director = "Colin Levy",
            actor = "Halina Reijn / Thom Hoffman",
            score = "9.6",
            content = "樱粉暮色与流星划破海天交界，一列穿梭于云端轨道的透明玻璃列车载着少年与少女驶向失落之境。高饱和二次元美学呈现，内置片头 90 秒与片尾 60 秒精准跳过支持。",
            lines = listOf(
                PlayLine(
                    name = "番剧超清主线",
                    episodes = listOf(
                        PlayEpisode("第01话 樱云启程", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4"),
                        PlayEpisode("第02话 苍穹之轨", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"),
                        PlayEpisode("第03话 流星海岸", "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"),
                        PlayEpisode("第04话 玻璃回响", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4")
                    )
                ),
                PlayLine(
                    name = "备用极速线",
                    episodes = listOf(
                        PlayEpisode("全集连播 · HLS", "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8")
                    )
                )
            )
        ),
        OpenEntry(
            id = "open_scifi_odyssey",
            categoryId = "scifi",
            typeName = "科幻大片",
            title = "星环漫游：沙海彼岸",
            subTitle = "Stargazer Odyssey · IMAX 典藏",
            drawableName = "img_scifi_odyssey_1796189009857",
            remarks = "IMAX 4K · 完结",
            year = "2026",
            area = "国际联合制作",
            language = "英语原声",
            director = "Sacha Goedegebure",
            actor = "Open Movie Cast",
            score = "9.2",
            content = "跨越巨型行星环的星际勘探船降落在金色沙海之上，船员们在恒星引力潮汐来临前展开惊心动魄的深空救援行动。",
            lines = listOf(
                PlayLine(
                    name = "IMAX 直连 MP4",
                    episodes = listOf(
                        PlayEpisode("正片 · IMAX版", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"),
                        PlayEpisode("导演剪辑版", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4")
                    )
                ),
                PlayLine(
                    name = "HLS 流媒体线",
                    episodes = listOf(
                        PlayEpisode("正片 · HLS", "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8")
                    )
                )
            )
        ),
        OpenEntry(
            id = "open_minimal_pavilion",
            categoryId = "cinema",
            typeName = "院线文艺",
            title = "晨雾湖畔的建筑诗",
            subTitle = "Stillness by the Lake · 电影节展映",
            drawableName = "img_minimal_film_1796189009693",
            remarks = "杜比视界 · 精选",
            year = "2025",
            area = "北欧 / 艺术院线",
            language = "原声 / 无对白诗篇",
            director = "Bassam Kurdali",
            actor = "Tygo Gernandt / Cas Jansen",
            score = "9.1",
            content = "清晨薄雾笼罩静谧湖面，一座极简清水混凝土亭台倒映在微光中。以克制冷静的长镜头记录光影、时间与空间对话。",
            lines = listOf(
                PlayLine(
                    name = "原盘高清线",
                    episodes = listOf(
                        PlayEpisode("第01幕 晨雾", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4"),
                        PlayEpisode("第02幕 倒影", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4"),
                        PlayEpisode("第03幕 归寂", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerMeltdowns.mp4")
                    )
                )
            )
        ),
        OpenEntry(
            id = "open_hdr_showcase",
            categoryId = "hdr",
            typeName = "4K HDR 测试",
            title = "极境光影 · HLS 码率演示",
            subTitle = "Adaptive Bitrate & Low Latency Stream",
            drawableName = "img_hero_cyber_cinema_1796189006689",
            remarks = "多码率 · 60FPS",
            year = "2026",
            area = "技术实验室",
            language = "多音轨",
            director = "Mux / Apple Streaming Lab",
            actor = "Media3 ExoPlayer 引擎",
            score = "9.8",
            content = "专为测试 Media3 ExoPlayer 硬解/软解、HLS 自适应码率、倍速播放、画中画及本地 M3U8 离线缓存打造的官方高质量流媒体演示集。",
            lines = listOf(
                PlayLine(
                    name = "Apple fMP4 HLS",
                    episodes = listOf(
                        PlayEpisode("Apple fMP4 主流", "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8"),
                        PlayEpisode("Mux 大雄兔 HLS", "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8")
                    )
                ),
                PlayLine(
                    name = "MP4 极速下载测试",
                    episodes = listOf(
                        PlayEpisode("极速短片 15s (快速缓存测试)", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4"),
                        PlayEpisode("风景短片 15s", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoyrides.mp4")
                    )
                )
            )
        ),
        OpenEntry(
            id = "open_anime_dragon",
            categoryId = "anime",
            typeName = "动漫番剧",
            title = "龙之少女：寻翼物语",
            subTitle = "Sintel · 奇幻冒险动画",
            drawableName = "img_anime_horizon_1796189008189",
            remarks = "完结 · 蓝光1080P",
            year = "2024",
            area = "开放动画工作室",
            language = "英语 / 中字",
            director = "Colin Levy",
            actor = "Halina Reijn",
            score = "9.3",
            content = "少女辛特尔踏遍冰原与古城，只为寻找曾经相依为命的幼龙伙伴，在漫天风雪与火焰中揭开感人至深的羁绊真相。",
            lines = listOf(
                PlayLine(
                    name = "蓝光直连",
                    episodes = listOf(
                        PlayEpisode("全集 · 蓝光", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4")
                    )
                )
            )
        )
    )

    fun fetchFeed(sourceId: Long, categoryId: String?, query: String? = null): SourceFeedResult {
        val filtered = entries.filter { entry ->
            val catOk = categoryId.isNullOrBlank() || categoryId == "all" || entry.categoryId == categoryId
            val queryOk = query.isNullOrBlank() ||
                entry.title.contains(query, ignoreCase = true) ||
                entry.subTitle.contains(query, ignoreCase = true) ||
                entry.typeName.contains(query, ignoreCase = true) ||
                entry.content.contains(query, ignoreCase = true)
            catOk && queryOk
        }
        return SourceFeedResult(
            categories = categories,
            items = filtered.map { it.toVodItem(sourceId) },
            page = 1,
            pageCount = 1
        )
    }

    fun getDetail(sourceId: Long, vodId: String): VodDetail? {
        val entry = entries.find { it.id == vodId } ?: return null
        return VodDetail(
            vodId = entry.id,
            sourceId = sourceId,
            sourceName = SOURCE_NAME,
            title = entry.title,
            subTitle = entry.subTitle,
            posterUrl = "",
            localDrawableName = entry.drawableName,
            typeName = entry.typeName,
            remarks = entry.remarks,
            year = entry.year,
            area = entry.area,
            language = entry.language,
            director = entry.director,
            actor = entry.actor,
            score = entry.score,
            content = entry.content,
            playLines = entry.lines
        )
    }

    private fun OpenEntry.toVodItem(sourceId: Long) = VodItem(
        vodId = id,
        sourceId = sourceId,
        sourceName = SOURCE_NAME,
        title = title,
        posterUrl = "",
        localDrawableName = drawableName,
        typeName = typeName,
        remarks = remarks,
        year = year,
        area = area,
        score = score,
        blurb = content,
        updateTime = year
    )
}
