package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cineSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cineglass_settings"
)

enum class AppThemeStyle(val displayName: String, val subtitle: String) {
    NETFLIX_CINEMA("奈飞暗黑影院", "OLED 极黑影院 · 经典绯红与杜比金层次"),
    ANIME_VIBRANT("二次元元气漫境", "高饱和日系漫感 · 樱红天蓝明快撞色"),
    ULTRA_MINIMAL("极致简约画廊", "Apple 钛灰留白 · 瑞士级极简排版秩序")
}

enum class PlayerCarrierType(val displayName: String, val subtitle: String) {
    EXO_HARDWARE("Media3 极速硬解内核", "原生 HLS / DASH / MP4 硬件加速"),
    EXO_SOFTWARE("Media3 兼容软解内核", "高兼容性回退解码，解决花屏黑屏"),
    SYSTEM_NATIVE("原生系统载体播放器", "Android MediaPlayer 轻量低功耗载体"),
    WEBVIEW_CARRIER("WebView 网页嗅探载体", "适配网页直链与第三方解析线路"),
    EXTERNAL_APP("外部 APP 播放器", "自动调用已安装的 VLC / MX / mpv 等")
}

enum class AspectRatioMode(val label: String) {
    FIT("自适应"),
    FILL("铺满全屏"),
    ZOOM("居中裁剪"),
    RATIO_16_9("16:9 宽银幕"),
    RATIO_4_3("4:3 经典")
}

data class UserPreferences(
    val themeStyle: AppThemeStyle = AppThemeStyle.NETFLIX_CINEMA,
    val playerCarrier: PlayerCarrierType = PlayerCarrierType.EXO_HARDWARE,
    val preferredExternalPackage: String = "",
    val globalSkipIntroSec: Int = 90,
    val globalSkipOutroSec: Int = 60,
    val autoSkipIntro: Boolean = true,
    val autoSkipOutro: Boolean = true,
    val defaultSpeed: Float = 1.0f,
    val longPressSpeed: Float = 2.0f,
    val defaultAspectRatio: AspectRatioMode = AspectRatioMode.FIT,
    val autoPlayNext: Boolean = true,
    val gestureControlsEnabled: Boolean = true,
    val showDebugStats: Boolean = false
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_STYLE = stringPreferencesKey("theme_style")
        val PLAYER_CARRIER = stringPreferencesKey("player_carrier")
        val EXTERNAL_PACKAGE = stringPreferencesKey("external_package")
        val GLOBAL_SKIP_INTRO = intPreferencesKey("global_skip_intro_sec")
        val GLOBAL_SKIP_OUTRO = intPreferencesKey("global_skip_outro_sec")
        val AUTO_SKIP_INTRO = booleanPreferencesKey("auto_skip_intro")
        val AUTO_SKIP_OUTRO = booleanPreferencesKey("auto_skip_outro")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val LONG_PRESS_SPEED = floatPreferencesKey("long_press_speed")
        val ASPECT_RATIO = stringPreferencesKey("aspect_ratio")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val GESTURES_ENABLED = booleanPreferencesKey("gestures_enabled")
        val SHOW_DEBUG_STATS = booleanPreferencesKey("show_debug_stats")
    }

    val preferencesFlow: Flow<UserPreferences> = context.cineSettingsDataStore.data.map { prefs ->
        UserPreferences(
            themeStyle = prefs[Keys.THEME_STYLE]?.let {
                runCatching { AppThemeStyle.valueOf(it) }.getOrNull()
            } ?: AppThemeStyle.NETFLIX_CINEMA,
            playerCarrier = prefs[Keys.PLAYER_CARRIER]?.let {
                runCatching { PlayerCarrierType.valueOf(it) }.getOrNull()
            } ?: PlayerCarrierType.EXO_HARDWARE,
            preferredExternalPackage = prefs[Keys.EXTERNAL_PACKAGE] ?: "",
            globalSkipIntroSec = prefs[Keys.GLOBAL_SKIP_INTRO] ?: 90,
            globalSkipOutroSec = prefs[Keys.GLOBAL_SKIP_OUTRO] ?: 60,
            autoSkipIntro = prefs[Keys.AUTO_SKIP_INTRO] ?: true,
            autoSkipOutro = prefs[Keys.AUTO_SKIP_OUTRO] ?: true,
            defaultSpeed = prefs[Keys.DEFAULT_SPEED] ?: 1.0f,
            longPressSpeed = prefs[Keys.LONG_PRESS_SPEED] ?: 2.0f,
            defaultAspectRatio = prefs[Keys.ASPECT_RATIO]?.let {
                runCatching { AspectRatioMode.valueOf(it) }.getOrNull()
            } ?: AspectRatioMode.FIT,
            autoPlayNext = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
            gestureControlsEnabled = prefs[Keys.GESTURES_ENABLED] ?: true,
            showDebugStats = prefs[Keys.SHOW_DEBUG_STATS] ?: false
        )
    }

    suspend fun setThemeStyle(style: AppThemeStyle) {
        context.cineSettingsDataStore.edit { it[Keys.THEME_STYLE] = style.name }
    }

    suspend fun setPlayerCarrier(carrier: PlayerCarrierType) {
        context.cineSettingsDataStore.edit { it[Keys.PLAYER_CARRIER] = carrier.name }
    }

    suspend fun setPreferredExternalPackage(pkg: String) {
        context.cineSettingsDataStore.edit { it[Keys.EXTERNAL_PACKAGE] = pkg }
    }

    suspend fun setGlobalSkipConfig(
        introSec: Int,
        outroSec: Int,
        autoIntro: Boolean,
        autoOutro: Boolean
    ) {
        context.cineSettingsDataStore.edit {
            it[Keys.GLOBAL_SKIP_INTRO] = introSec.coerceIn(0, 600)
            it[Keys.GLOBAL_SKIP_OUTRO] = outroSec.coerceIn(0, 600)
            it[Keys.AUTO_SKIP_INTRO] = autoIntro
            it[Keys.AUTO_SKIP_OUTRO] = autoOutro
        }
    }

    suspend fun setPlaybackDefaults(
        defaultSpeed: Float? = null,
        longPressSpeed: Float? = null,
        aspectRatio: AspectRatioMode? = null,
        autoPlayNext: Boolean? = null,
        gesturesEnabled: Boolean? = null,
        showDebugStats: Boolean? = null
    ) {
        context.cineSettingsDataStore.edit { prefs ->
            defaultSpeed?.let { prefs[Keys.DEFAULT_SPEED] = it }
            longPressSpeed?.let { prefs[Keys.LONG_PRESS_SPEED] = it }
            aspectRatio?.let { prefs[Keys.ASPECT_RATIO] = it.name }
            autoPlayNext?.let { prefs[Keys.AUTO_PLAY_NEXT] = it }
            gesturesEnabled?.let { prefs[Keys.GESTURES_ENABLED] = it }
            showDebugStats?.let { prefs[Keys.SHOW_DEBUG_STATS] = it }
        }
    }
}
