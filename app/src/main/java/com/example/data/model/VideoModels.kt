package com.example.data.model

data class CategoryItem(
    val id: String,
    val name: String
)

data class VodItem(
    val vodId: String,
    val sourceId: Long,
    val sourceName: String,
    val title: String,
    val posterUrl: String,
    val localDrawableName: String = "",
    val typeName: String = "",
    val remarks: String = "",
    val year: String = "",
    val area: String = "",
    val score: String = "",
    val blurb: String = "",
    val updateTime: String = ""
) {
    val vodKey: String get() = "$sourceId:$vodId"
}

data class PlayEpisode(
    val name: String,
    val url: String
)

data class PlayLine(
    val name: String,
    val episodes: List<PlayEpisode>,
    val isDirectStream: Boolean = true
)

data class VodDetail(
    val vodId: String,
    val sourceId: Long,
    val sourceName: String,
    val title: String,
    val subTitle: String = "",
    val posterUrl: String = "",
    val localDrawableName: String = "",
    val typeName: String = "",
    val remarks: String = "",
    val year: String = "",
    val area: String = "",
    val language: String = "",
    val director: String = "",
    val actor: String = "",
    val score: String = "",
    val content: String = "",
    val playLines: List<PlayLine> = emptyList()
) {
    val vodKey: String get() = "$sourceId:$vodId"
}

data class SourceFeedResult(
    val categories: List<CategoryItem>,
    val items: List<VodItem>,
    val page: Int = 1,
    val pageCount: Int = 1,
    val fromFallback: Boolean = false,
    val noticeMessage: String? = null
)

data class ExternalPlayerApp(
    val name: String,
    val packageName: String,
    val description: String,
    val supportedFormats: String,
    val storeUrl: String,
    val isInstalled: Boolean = false
)

enum class CatalogSortOrder(val label: String) {
    DEFAULT("默认推荐"),
    SCORE_DESC("高分优先"),
    YEAR_DESC("最新年份")
}

data class CatalogFilterState(
    val year: String = "全部",
    val area: String = "全部",
    val sortBy: CatalogSortOrder = CatalogSortOrder.DEFAULT
) {
    val isFiltered: Boolean
        get() = year != "全部" || area != "全部" || sortBy != CatalogSortOrder.DEFAULT
}

data class CrossSourceMatch(
    val item: VodItem,
    val similarity: Float,
    val latencyMs: Long
)

data class ActivePlayerSession(
    val vodDetail: VodDetail,
    val lineIndex: Int = 0,
    val episodeIndex: Int = 0,
    val startPositionMs: Long = 0L,
    val localFileOverride: String? = null,
    val customUserAgent: String = "",
    val customReferer: String = ""
)
