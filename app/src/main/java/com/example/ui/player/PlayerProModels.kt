package com.example.ui.player

import androidx.compose.ui.graphics.Color
import androidx.media3.common.C
import androidx.media3.common.Tracks

enum class CinemaPicturePreset(val label: String, val overlayColor: Color) {
    STANDARD("原画标准", Color.Transparent),
    ANIME_VIVID("动漫鲜艳", Color(0x14FF4DA6)),
    WARM_CINEMA("胶片暖影", Color(0x18F59E0B)),
    EYE_CARE("夜间护眼", Color(0x22FFB74D)),
    COOL_IMAX("冷峻IMAX", Color(0x1438BDF8))
}

data class TrackOption(
    val id: String,
    val label: String,
    val groupIndex: Int,
    val trackIndex: Int,
    val isSelected: Boolean,
    val isAuto: Boolean = false,
    val isOff: Boolean = false
)

data class PlayerTracksSnapshot(
    val videoQualities: List<TrackOption> = listOf(
        TrackOption("v_auto", "自动画质", -1, -1, true, isAuto = true)
    ),
    val audioTracks: List<TrackOption> = emptyList(),
    val subtitleTracks: List<TrackOption> = emptyList()
)

fun extractTracksSnapshot(tracks: Tracks): PlayerTracksSnapshot {
    val videoList = mutableListOf<TrackOption>()
    val audioList = mutableListOf<TrackOption>()
    val subList = mutableListOf<TrackOption>()

    var anyVideoOverride = false
    var anySubSelected = false

    for (gIdx in 0 until tracks.groups.size) {
        val group = tracks.groups[gIdx]
        when (group.type) {
            C.TRACK_TYPE_VIDEO -> {
                for (tIdx in 0 until group.length) {
                    if (!group.isTrackSupported(tIdx)) continue
                    val fmt = group.getTrackFormat(tIdx)
                    val selected = group.isTrackSelected(tIdx)
                    if (selected) anyVideoOverride = true
                    val label = buildString {
                        if (fmt.height > 0) append("${fmt.height}P") else append("轨道 ${tIdx + 1}")
                        if (fmt.bitrate > 0) append(" · ${fmt.bitrate / 1000}kbps")
                    }
                    videoList.add(TrackOption("v_${gIdx}_$tIdx", label, gIdx, tIdx, selected))
                }
            }
            C.TRACK_TYPE_AUDIO -> {
                for (tIdx in 0 until group.length) {
                    if (!group.isTrackSupported(tIdx)) continue
                    val fmt = group.getTrackFormat(tIdx)
                    val selected = group.isTrackSelected(tIdx)
                    val lang = fmt.language?.takeIf { it.isNotBlank() && it != "und" } ?: "音轨 ${audioList.size + 1}"
                    val ch = if (fmt.channelCount > 0) " ${fmt.channelCount}声道" else ""
                    audioList.add(TrackOption("a_${gIdx}_$tIdx", "$lang$ch", gIdx, tIdx, selected))
                }
            }
            C.TRACK_TYPE_TEXT -> {
                for (tIdx in 0 until group.length) {
                    if (!group.isTrackSupported(tIdx)) continue
                    val fmt = group.getTrackFormat(tIdx)
                    val selected = group.isTrackSelected(tIdx)
                    if (selected) anySubSelected = true
                    val label = fmt.label?.takeIf { it.isNotBlank() }
                        ?: fmt.language?.takeIf { it.isNotBlank() && it != "und" }
                        ?: "内嵌字幕 ${subList.size + 1}"
                    subList.add(TrackOption("s_${gIdx}_$tIdx", label, gIdx, tIdx, selected))
                }
            }
        }
    }

    val finalVideos = listOf(
        TrackOption("v_auto", "自动自适应", -1, -1, !anyVideoOverride || videoList.size <= 1, isAuto = true)
    ) + videoList.distinctBy { it.label }

    val finalSubs = listOf(
        TrackOption("s_off", "关闭字幕", -1, -1, !anySubSelected, isOff = true)
    ) + subList

    return PlayerTracksSnapshot(
        videoQualities = finalVideos,
        audioTracks = audioList,
        subtitleTracks = finalSubs
    )
}
