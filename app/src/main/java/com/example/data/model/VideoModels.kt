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
    val episodes: List<PlayEpisode>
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

data class ActivePlayerSession(
    val vodDetail: VodDetail,
    val lineIndex: Int = 0,
    val episodeIndex: Int = 0,
    val startPositionMs: Long = 0L,
    val localFileOverride: String? = null
)
