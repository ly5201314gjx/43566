package com.example.ui.player

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.ExternalPlayerApp
import java.io.File

object ExternalPlayerHelper {

    private val knownPlayers = listOf(
        ExternalPlayerApp(
            name = "VLC for Android",
            packageName = "org.videolan.vlc",
            description = "开源全格式播放神器，强力支持 HLS / MKV / 字幕轨与局域网流",
            supportedFormats = "HLS · DASH · MKV · AVI · FLAC",
            storeUrl = "https://play.google.com/store/apps/details?id=org.videolan.vlc"
        ),
        ExternalPlayerApp(
            name = "MX Player",
            packageName = "com.mxtech.videoplayer.ad",
            description = "经典安卓硬解/软解双核播放器，手势丝滑，支持多音轨字幕",
            supportedFormats = "HW+ · SW · M3U8 · MP4 · ASS",
            storeUrl = "https://play.google.com/store/apps/details?id=com.mxtech.videoplayer.ad"
        ),
        ExternalPlayerApp(
            name = "MX Player Pro",
            packageName = "com.mxtech.videoplayer.pro",
            description = "MX 专业无广告版，支持自定义解码器与精准进退",
            supportedFormats = "HW+ · SW · M3U8 · 4K HDR",
            storeUrl = "https://play.google.com/store/apps/details?id=com.mxtech.videoplayer.pro"
        ),
        ExternalPlayerApp(
            name = "mpv-android",
            packageName = "is.xyz.mpv",
            description = "极客向 libmpv 渲染内核，支持 Anime4K 着色器与极速软硬解",
            supportedFormats = "Anime4K · ASS · 10-bit HEVC · HLS",
            storeUrl = "https://play.google.com/store/apps/details?id=is.xyz.mpv"
        ),
        ExternalPlayerApp(
            name = "Nova Video Player",
            packageName = "org.courville.nova",
            description = "开源影院级播放器，支持海报刮削与 HDR 色调映射",
            supportedFormats = "HDR10 · MKV · MP4 · SMB",
            storeUrl = "https://play.google.com/store/apps/details?id=org.courville.nova"
        ),
        ExternalPlayerApp(
            name = "Kodi 媒体中心",
            packageName = "org.xbmc.kodi",
            description = "家庭影院级开源媒体中心，支持杜比直通与插件生态",
            supportedFormats = "蓝光原盘 · HLS · 杜比全景声",
            storeUrl = "https://play.google.com/store/apps/details?id=org.xbmc.kodi"
        )
    )

    fun getExternalPlayersWithStatus(context: Context): List<ExternalPlayerApp> {
        val pm = context.packageManager
        return knownPlayers.map { app ->
            val installed = try {
                pm.getPackageInfo(app.packageName, 0)
                true
            } catch (_: PackageManager.NameNotFoundException) {
                false
            }
            app.copy(isInstalled = installed)
        }.sortedByDescending { it.isInstalled }
    }

    fun launchInExternalPlayer(
        context: Context,
        streamOrFilePath: String,
        title: String,
        positionMs: Long = 0L,
        packageName: String? = null
    ): Boolean {
        return try {
            val isLocalFile = !streamOrFilePath.startsWith("http://") && !streamOrFilePath.startsWith("https://")
            val uri: Uri = if (isLocalFile) {
                val file = File(streamOrFilePath)
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            } else {
                Uri.parse(streamOrFilePath)
            }

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "video/*")
                putExtra("title", title)
                putExtra("name", title)
                if (positionMs > 0L) {
                    putExtra("position", positionMs.toInt())
                    putExtra("from_start", false)
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (isLocalFile) {
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                if (!packageName.isNullOrBlank()) {
                    setPackage(packageName)
                }
            }

            if (!packageName.isNullOrBlank()) {
                context.startActivity(intent)
            } else {
                val chooser = Intent.createChooser(intent, "选择外部 APP 播放器").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            }
            true
        } catch (_: Exception) {
            Toast.makeText(context, "未找到可用的外部播放器，可在「我的 - 播放器中心」获取安装", Toast.LENGTH_SHORT).show()
            false
        }
    }

    fun openPlayerDownloadPage(context: Context, playerApp: ExternalPlayerApp) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(playerApp.storeUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "无法打开下载页面：${playerApp.name}", Toast.LENGTH_SHORT).show()
        }
    }
}
