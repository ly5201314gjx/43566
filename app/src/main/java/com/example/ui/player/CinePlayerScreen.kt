package com.example.ui.player

import android.annotation.SuppressLint
import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.util.Rational
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.local.AspectRatioMode
import com.example.data.local.PlayerCarrierType
import com.example.data.local.SkipConfigEntity
import com.example.data.local.UserPreferences
import com.example.data.local.WatchHistoryEntity
import com.example.data.model.ActivePlayerSession
import com.example.ui.components.CineSegmentedControl
import com.example.ui.components.tactilePressScale
import com.example.ui.theme.LocalCineColors
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.abs

@OptIn(UnstableApi::class)
@Composable
fun CinePlayerScreen(
    session: ActivePlayerSession,
    preferences: UserPreferences,
    savedSkipConfig: SkipConfigEntity?,
    onBack: () -> Unit,
    onSaveProgress: (WatchHistoryEntity) -> Unit,
    onSaveSkipConfig: (SkipConfigEntity) -> Unit,
    onDownloadEpisode: (episodeIndex: Int, episodeName: String, streamUrl: String) -> Unit,
    onCarrierSelected: (PlayerCarrierType) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val cineColors = LocalCineColors.current

    var currentLineIndex by remember(session) { mutableIntStateOf(session.lineIndex) }
    var currentEpIndex by remember(session) { mutableIntStateOf(session.episodeIndex) }
    var activeCarrier by remember(preferences.playerCarrier) {
        mutableStateOf(
            if (preferences.playerCarrier == PlayerCarrierType.EXTERNAL_APP) {
                PlayerCarrierType.EXO_HARDWARE
            } else {
                preferences.playerCarrier
            }
        )
    }

    val lines = session.vodDetail.playLines
    val currentLine = lines.getOrNull(currentLineIndex)
    val episodes = currentLine?.episodes.orEmpty()
    val currentEpisode = episodes.getOrNull(currentEpIndex)
    val nextEpisode = episodes.getOrNull(currentEpIndex + 1)
    val streamUrl = session.localFileOverride?.takeIf { it.isNotBlank() && File(it).exists() }
        ?: currentEpisode?.url.orEmpty()

    // Skip intro / outro
    var introSec by remember(savedSkipConfig, preferences) {
        mutableIntStateOf(savedSkipConfig?.introSeconds ?: preferences.globalSkipIntroSec)
    }
    var outroSec by remember(savedSkipConfig, preferences) {
        mutableIntStateOf(savedSkipConfig?.outroSeconds ?: preferences.globalSkipOutroSec)
    }
    var autoSkipIntro by remember(savedSkipConfig, preferences) {
        mutableStateOf(savedSkipConfig?.autoSkipIntro ?: preferences.autoSkipIntro)
    }
    var autoSkipOutro by remember(savedSkipConfig, preferences) {
        mutableStateOf(savedSkipConfig?.autoSkipOutro ?: preferences.autoSkipOutro)
    }

    // Core playback states
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var currentPositionMs by remember { mutableLongStateOf(session.startPositionMs) }
    var bufferedPositionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var playbackSpeed by remember { mutableFloatStateOf(preferences.defaultSpeed) }
    var isLongPressBoosting by remember { mutableStateOf(false) }
    var aspectRatioMode by remember { mutableStateOf(preferences.defaultAspectRatio) }
    var isMirrored by remember { mutableStateOf(false) }
    var loopSingle by remember { mutableStateOf(false) }
    var autoPlayNext by remember { mutableStateOf(preferences.autoPlayNext) }
    var sleepTimerMinutes by remember { mutableIntStateOf(0) }
    var showStatsHud by remember { mutableStateOf(preferences.showDebugStats) }
    var isFullscreen by remember { mutableStateOf(false) }
    var isScreenLocked by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }

    // A-B Loop Repeat
    var abStartMs by remember(currentLineIndex, currentEpIndex) { mutableStateOf<Long?>(null) }
    var abEndMs by remember(currentLineIndex, currentEpIndex) { mutableStateOf<Long?>(null) }

    // Skip notifications & Outro countdown
    var skipIntroBanner by remember { mutableStateOf<String?>(null) }
    var undoIntroPosition by remember { mutableLongStateOf(0L) }
    var introTriggeredForEp by remember(currentLineIndex, currentEpIndex) { mutableStateOf(false) }
    var outroCountdownSec by remember(currentLineIndex, currentEpIndex) { mutableStateOf<Int?>(null) }
    var outroCancelledForEp by remember(currentLineIndex, currentEpIndex) { mutableStateOf(false) }

    // Gesture HUD state
    var gestureHud by remember { mutableStateOf<GestureHudState?>(null) }

    // Landscape Slide-Over Side Drawer vs Portrait Sheets
    var drawerTab by remember { mutableStateOf<PlayerDrawerTab?>(null) }
    var showSkipSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showCarrierSheet by remember { mutableStateOf(false) }
    var showEpisodeSheet by remember { mutableStateOf(false) }

    // Portrait bottom cinema deck tab
    var portraitDeckTab by remember { mutableIntStateOf(0) }
    var reverseEpisodeList by remember { mutableStateOf(false) }

    val externalPlayers = remember(showCarrierSheet, drawerTab) {
        ExternalPlayerHelper.getExternalPlayersWithStatus(context)
    }

    fun openControlPanel(tab: PlayerDrawerTab) {
        if (isFullscreen) {
            drawerTab = tab
        } else {
            when (tab) {
                PlayerDrawerTab.EPISODES -> showEpisodeSheet = true
                PlayerDrawerTab.SKIP_AB -> showSkipSheet = true
                PlayerDrawerTab.PRO_SETTINGS -> showSettingsSheet = true
                PlayerDrawerTab.CARRIER -> showCarrierSheet = true
            }
        }
    }

    // Orientation & immersive system bars
    DisposableEffect(isFullscreen) {
        if (activity != null) {
            val window = activity.window
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            if (isFullscreen) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            if (activity != null) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    BackHandler {
        when {
            drawerTab != null -> drawerTab = null
            isScreenLocked -> isScreenLocked = false
            isFullscreen -> isFullscreen = false
            else -> onBack()
        }
    }

    // Build Media3 ExoPlayer
    val exoPlayer = remember(activeCarrier) {
        if (activeCarrier == PlayerCarrierType.EXO_HARDWARE || activeCarrier == PlayerCarrierType.EXO_SOFTWARE) {
            val okHttp = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .followRedirects(true)
                .build()
            val httpFactory = OkHttpDataSource.Factory(okHttp)
                .setUserAgent("Mozilla/5.0 (Linux; Android 15) CineGlassPlayer/2.0")
            val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
            val renderersFactory = DefaultRenderersFactory(context).apply {
                setEnableDecoderFallback(true)
                if (activeCarrier == PlayerCarrierType.EXO_SOFTWARE) {
                    setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
                }
            }
            ExoPlayer.Builder(context, renderersFactory)
                .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
                .build()
        } else {
            null
        }
    }

    fun playNextEpisode(): Boolean {
        return if (currentEpIndex + 1 < episodes.size) {
            currentEpIndex += 1
            true
        } else {
            false
        }
    }

    // Load media item on episode/source change
    LaunchedEffect(exoPlayer, streamUrl, currentLineIndex, currentEpIndex) {
        if (exoPlayer != null && streamUrl.isNotBlank()) {
            playerError = null
            isBuffering = true
            val mediaUri = if (streamUrl.startsWith("http://") || streamUrl.startsWith("https://")) {
                Uri.parse(streamUrl)
            } else {
                Uri.fromFile(File(streamUrl))
            }
            exoPlayer.setMediaItem(MediaItem.fromUri(mediaUri))
            exoPlayer.prepare()
            val resumePos = if (currentEpIndex == session.episodeIndex && currentLineIndex == session.lineIndex && session.startPositionMs > 3000L) {
                session.startPositionMs
            } else {
                0L
            }
            if (resumePos > 0L) exoPlayer.seekTo(resumePos)
            exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
            exoPlayer.repeatMode = if (loopSingle) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            exoPlayer.playWhenReady = true
        }
    }

    LaunchedEffect(exoPlayer, playbackSpeed, isLongPressBoosting, loopSingle) {
        exoPlayer?.let {
            val effectiveSpeed = if (isLongPressBoosting) preferences.longPressSpeed else playbackSpeed
            it.playbackParameters = PlaybackParameters(effectiveSpeed)
            it.repeatMode = if (loopSingle) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) {
                    durationMs = exoPlayer?.duration?.coerceAtLeast(0L) ?: 0L
                }
                if (state == Player.STATE_ENDED && autoPlayNext && !loopSingle) {
                    playNextEpisode()
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                playerError = "播放解码受限 (${error.errorCodeName})，可切换软解内核、WebView 嗅探或投播外部 APP"
            }
        }
        exoPlayer?.addListener(listener)
        onDispose {
            if (exoPlayer != null) {
                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration.coerceAtLeast(0L)
                if (pos > 1000L) {
                    onSaveProgress(
                        WatchHistoryEntity(
                            vodKey = session.vodDetail.vodKey,
                            sourceId = session.vodDetail.sourceId,
                            sourceName = session.vodDetail.sourceName,
                            vodId = session.vodDetail.vodId,
                            title = session.vodDetail.title,
                            posterUrl = session.vodDetail.posterUrl,
                            localDrawableName = session.vodDetail.localDrawableName,
                            episodeIndex = currentEpIndex,
                            episodeName = currentEpisode?.name ?: "正片",
                            lineIndex = currentLineIndex,
                            playUrl = streamUrl,
                            positionMs = pos,
                            durationMs = dur
                        )
                    )
                }
                exoPlayer.removeListener(listener)
                exoPlayer.release()
            }
        }
    }

    // Progress polling, A-B Repeat, Auto Skip Intro & Outro Countdown, Auto History Save
    LaunchedEffect(exoPlayer, introSec, outroSec, autoSkipIntro, autoSkipOutro, abStartMs, abEndMs, currentEpIndex) {
        var tick = 0
        while (true) {
            delay(400L)
            if (exoPlayer != null) {
                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration.coerceAtLeast(0L)
                currentPositionMs = pos
                bufferedPositionMs = exoPlayer.bufferedPosition.coerceAtLeast(0L)
                if (dur > 0L) durationMs = dur

                // A-B Repeat Loop
                val start = abStartMs
                val end = abEndMs
                if (start != null && end != null && end > start + 1000L && pos >= end) {
                    exoPlayer.seekTo(start)
                }

                // Auto Skip Intro
                if (autoSkipIntro && introSec > 5 && !introTriggeredForEp && dur > introSec * 1000L + 15000L) {
                    if (pos in 400L..(introSec * 1000L - 1500L)) {
                        introTriggeredForEp = true
                        undoIntroPosition = pos
                        exoPlayer.seekTo(introSec * 1000L)
                        skipIntroBanner = "已跳过片头 ${formatDurationMs(introSec * 1000L)}"
                    }
                }

                // Smart Outro Countdown
                if (autoSkipOutro && outroSec > 5 && !outroCancelledForEp && nextEpisode != null && dur > outroSec * 1000L + 20000L) {
                    val remainingMs = dur - pos
                    if (remainingMs in 1000L..(outroSec * 1000L)) {
                        if (outroCountdownSec == null) {
                            outroCountdownSec = 3
                        }
                    } else {
                        outroCountdownSec = null
                    }
                }

                tick++
                if (tick % 12 == 0 && pos > 2000L) {
                    onSaveProgress(
                        WatchHistoryEntity(
                            vodKey = session.vodDetail.vodKey,
                            sourceId = session.vodDetail.sourceId,
                            sourceName = session.vodDetail.sourceName,
                            vodId = session.vodDetail.vodId,
                            title = session.vodDetail.title,
                            posterUrl = session.vodDetail.posterUrl,
                            localDrawableName = session.vodDetail.localDrawableName,
                            episodeIndex = currentEpIndex,
                            episodeName = currentEpisode?.name ?: "正片",
                            lineIndex = currentLineIndex,
                            playUrl = streamUrl,
                            positionMs = pos,
                            durationMs = dur
                        )
                    )
                }
            }
        }
    }

    // Outro countdown ticker
    LaunchedEffect(outroCountdownSec) {
        val current = outroCountdownSec ?: return@LaunchedEffect
        if (current <= 0) {
            outroCountdownSec = null
            playNextEpisode()
        } else {
            delay(1000L)
            if (outroCountdownSec == current) {
                outroCountdownSec = current - 1
            }
        }
    }

    LaunchedEffect(controlsVisible, isPlaying, drawerTab) {
        if (controlsVisible && isPlaying && drawerTab == null) {
            delay(4500L)
            controlsVisible = false
        }
    }

    LaunchedEffect(gestureHud) {
        if (gestureHud != null) {
            delay(1150L)
            gestureHud = null
        }
    }

    LaunchedEffect(skipIntroBanner) {
        if (skipIntroBanner != null) {
            delay(4200L)
            skipIntroBanner = null
        }
    }

    LaunchedEffect(sleepTimerMinutes) {
        if (sleepTimerMinutes > 0) {
            delay(sleepTimerMinutes * 60_000L)
            exoPlayer?.pause()
            sleepTimerMinutes = 0
            Toast.makeText(context, "定时关闭生效，已为您暂停播放", Toast.LENGTH_SHORT).show()
        }
    }

    val videoFmt = exoPlayer?.videoFormat
    val audioFmt = exoPlayer?.audioFormat
    val resolutionTag = if (videoFmt != null && videoFmt.height > 0) {
        when {
            videoFmt.height >= 2100 -> "4K UHD"
            videoFmt.height >= 1400 -> "2K QHD"
            videoFmt.height >= 1000 -> "1080P"
            videoFmt.height >= 700 -> "720P"
            else -> "${videoFmt.height}P"
        }
    } else if (streamUrl.contains(".m3u8", ignoreCase = true)) {
        "HLS"
    } else {
        "HD"
    }

    val trackSummaryText = buildString {
        append("载体：${activeCarrier.displayName}\n")
        append("视频：${videoFmt?.width ?: 0}x${videoFmt?.height ?: 0} · ${videoFmt?.frameRate?.toInt() ?: 0}fps · ${videoFmt?.sampleMimeType ?: "auto"}\n")
        append("音频：${audioFmt?.channelCount ?: 2}ch · ${(audioFmt?.sampleRate ?: 48000) / 1000}kHz · ${audioFmt?.sampleMimeType ?: "aac"}")
    }

    val showManualSkipIntroPill = !autoSkipIntro && introSec > 5 &&
        currentPositionMs in 1000L..(introSec * 1000L) &&
        durationMs > introSec * 1000L + 10000L

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // ============================================================
        // CINEMA VIDEO STAGE (16:9 Portrait or Fullscreen Immersive)
        // ============================================================
        Box(
            modifier = if (isFullscreen) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .aspectRatio(16f / 9f)
            }
                .background(Color.Black)
                .pointerInput(isScreenLocked, preferences.gestureControlsEnabled) {
                    detectTapGestures(
                        onTap = { controlsVisible = !controlsVisible },
                        onDoubleTap = { offset ->
                            if (isScreenLocked || exoPlayer == null) return@detectTapGestures
                            val third = size.width / 3f
                            when {
                                offset.x < third -> {
                                    val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                    exoPlayer.seekTo(target)
                                    gestureHud = GestureHudState(GestureHudType.SEEK, "快退 10 秒 · ${formatDurationMs(target)}")
                                }
                                offset.x > third * 2f -> {
                                    val target = (exoPlayer.currentPosition + 10_000L).coerceAtMost(durationMs.coerceAtLeast(10_000L))
                                    exoPlayer.seekTo(target)
                                    gestureHud = GestureHudState(GestureHudType.SEEK, "快进 10 秒 · ${formatDurationMs(target)}")
                                }
                                else -> {
                                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                    gestureHud = GestureHudState(GestureHudType.INFO, if (exoPlayer.isPlaying) "继续播放" else "已暂停")
                                }
                            }
                        },
                        onLongPress = {
                            if (!isScreenLocked && exoPlayer != null) {
                                isLongPressBoosting = true
                            }
                        },
                        onPress = {
                            tryAwaitRelease()
                            if (isLongPressBoosting) {
                                isLongPressBoosting = false
                            }
                        }
                    )
                }
                .pointerInput(isScreenLocked, preferences.gestureControlsEnabled, exoPlayer) {
                    if (!preferences.gestureControlsEnabled) return@pointerInput
                    var dragStartX = 0f
                    var accumDx = 0f
                    var accumDy = 0f
                    detectDragGestures(
                        onDragStart = { start ->
                            dragStartX = start.x
                            accumDx = 0f
                            accumDy = 0f
                        },
                        onDrag = { change, dragAmount ->
                            if (isScreenLocked) return@detectDragGestures
                            change.consume()
                            accumDx += dragAmount.x
                            accumDy += dragAmount.y
                            if (abs(accumDx) > abs(accumDy) && abs(accumDx) > 34f && exoPlayer != null) {
                                val deltaMs = (accumDx * 85f).toLong()
                                val target = (exoPlayer.currentPosition + deltaMs).coerceIn(0L, durationMs.coerceAtLeast(1L))
                                exoPlayer.seekTo(target)
                                gestureHud = GestureHudState(
                                    GestureHudType.SEEK,
                                    "${formatDurationMs(target)} / ${formatDurationMs(durationMs)}",
                                    (target.toFloat() / durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
                                )
                                accumDx = 0f
                            } else if (abs(accumDy) > abs(accumDx) && abs(accumDy) > 24f) {
                                val isLeft = dragStartX < size.width / 2f
                                if (isLeft && activity != null) {
                                    val lp = activity.window.attributes
                                    val cur = if (lp.screenBrightness < 0f) 0.5f else lp.screenBrightness
                                    val next = (cur - accumDy / 580f).coerceIn(0.05f, 1f)
                                    lp.screenBrightness = next
                                    activity.window.attributes = lp
                                    gestureHud = GestureHudState(GestureHudType.BRIGHTNESS, "屏幕亮度 ${(next * 100).toInt()}%", next)
                                } else {
                                    val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                                    val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                    val curVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                                    val nextVol = (curVol + if (accumDy < 0) 1 else -1).coerceIn(0, maxVol)
                                    am.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                    val pct = nextVol.toFloat() / maxVol.toFloat()
                                    gestureHud = GestureHudState(GestureHudType.VOLUME, "媒体音量 ${(pct * 100).toInt()}%", pct)
                                }
                                accumDy = 0f
                            }
                        }
                    )
                }
        ) {
            // Video Surface with Hardware Mirror Flip support
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = if (isMirrored) -1f else 1f
                    }
            ) {
                when (activeCarrier) {
                    PlayerCarrierType.EXO_HARDWARE, PlayerCarrierType.EXO_SOFTWARE -> {
                        if (exoPlayer != null) {
                            AndroidView(
                                factory = { ctx ->
                                    PlayerView(ctx).apply {
                                        useController = false
                                        layoutParams = ViewGroup.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                        player = exoPlayer
                                    }
                                },
                                update = { view ->
                                    view.player = exoPlayer
                                    view.resizeMode = when (aspectRatioMode) {
                                        AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                                        AspectRatioMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                                        AspectRatioMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                        AspectRatioMode.RATIO_16_9 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH
                                        AspectRatioMode.RATIO_4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    PlayerCarrierType.SYSTEM_NATIVE -> NativeSystemVideoCarrier(
                        streamUrl = streamUrl,
                        onReady = { isBuffering = false },
                        onError = {
                            isBuffering = false
                            playerError = "原生系统载体无法解码此流，请切换至 Media3 极速内核"
                        }
                    )
                    PlayerCarrierType.WEBVIEW_CARRIER -> WebViewSnifferCarrier(streamUrl = streamUrl)
                    PlayerCarrierType.EXTERNAL_APP -> Unit
                }
            }

            // Real-time Stats HUD
            if (showStatsHud && exoPlayer != null) {
                Surface(
                    color = Color(0xBB09090D),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.7.dp, Color(0xFF4ADE80).copy(alpha = 0.4f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 14.dp, top = 54.dp)
                ) {
                    Text(
                        text = "$trackSummaryText\n片头:${introSec}s · 片尾:${outroSec}s · 镜像:${if (isMirrored) "开" else "关"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF4ADE80),
                        modifier = Modifier.padding(9.dp)
                    )
                }
            }

            // Long-Press Speed Boost Ribbon
            androidx.compose.animation.AnimatedVisibility(
                visible = isLongPressBoosting,
                enter = fadeIn(tween(120)),
                exit = fadeOut(tween(120)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 18.dp)
            ) {
                LongPressSpeedRibbon(speed = preferences.longPressSpeed, accentColor = cineColors.accentPrimary)
            }

            // Buffering Spinner
            if (isBuffering && activeCarrier != PlayerCarrierType.WEBVIEW_CARRIER && playerError == null) {
                Surface(
                    color = Color.Black.copy(alpha = 0.56f),
                    shape = CircleShape,
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    CircularProgressIndicator(
                        color = cineColors.accentPrimary,
                        strokeWidth = 3.dp,
                        modifier = Modifier
                            .padding(14.dp)
                            .size(30.dp)
                    )
                }
            }

            // Error Recovery Card
            if (playerError != null) {
                Surface(
                    color = Color(0xE8101016),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, cineColors.accentPrimary.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(playerError.orEmpty(), color = Color.White, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                onClick = { openControlPanel(PlayerDrawerTab.CARRIER) },
                                color = cineColors.accentPrimary,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("切换内核/外播", color = Color.White, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                            }
                            Surface(
                                onClick = { openControlPanel(PlayerDrawerTab.EPISODES) },
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("切换线路", color = Color.White, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                            }
                        }
                    }
                }
            }

            // iOS Gesture Meter Capsule
            androidx.compose.animation.AnimatedVisibility(
                visible = gestureHud != null,
                enter = fadeIn(tween(120)),
                exit = fadeOut(tween(160)),
                modifier = Modifier.align(Alignment.Center)
            ) {
                gestureHud?.let { hud ->
                    GestureMeterOverlay(hud = hud, accentColor = cineColors.accentPrimary)
                }
            }

            // Auto-Skip Intro Undo Banner
            androidx.compose.animation.AnimatedVisibility(
                visible = skipIntroBanner != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, bottom = 72.dp)
            ) {
                Surface(
                    color = Color(0xE60F0F14),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.9.dp, cineColors.accentPrimary.copy(alpha = 0.8f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                    ) {
                        Text(skipIntroBanner.orEmpty(), color = Color.White, style = MaterialTheme.typography.labelMedium)
                        TextButton(onClick = {
                            exoPlayer?.seekTo(undoIntroPosition)
                            skipIntroBanner = null
                        }) {
                            Text("撤销", color = cineColors.accentPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Netflix-style Manual Skip Intro Pill (when auto-skip is off)
            androidx.compose.animation.AnimatedVisibility(
                visible = showManualSkipIntroPill,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 76.dp)
            ) {
                NetflixSkipIntroPill(
                    introSec = introSec,
                    onSkipNow = { exoPlayer?.seekTo(introSec * 1000L) }
                )
            }

            // Auto-Skip Outro Countdown Card
            androidx.compose.animation.AnimatedVisibility(
                visible = outroCountdownSec != null && nextEpisode != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 76.dp)
            ) {
                OutroNextEpisodeCard(
                    secondsLeft = outroCountdownSec ?: 3,
                    nextEpisodeName = nextEpisode?.name.orEmpty(),
                    accentColor = cineColors.accentPrimary,
                    onNextNow = {
                        outroCountdownSec = null
                        playNextEpisode()
                    },
                    onCancel = {
                        outroCountdownSec = null
                        outroCancelledForEp = true
                    }
                )
            }

            // ============================================================
            // CINEMA CONTROL HUD OVERLAY
            // ============================================================
            androidx.compose.animation.AnimatedVisibility(
                visible = controlsVisible && drawerTab == null,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(180)),
                modifier = Modifier.fillMaxSize()
            ) {
                if (isScreenLocked) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Surface(
                            onClick = { isScreenLocked = false },
                            shape = CircleShape,
                            color = Color(0xCC0D0D12),
                            border = BorderStroke(1.dp, cineColors.accentPrimary),
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 18.dp)
                                .size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Lock, contentDescription = "解锁屏幕", tint = cineColors.accentPrimary)
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.78f),
                                    0.28f to Color.Transparent,
                                    0.70f to Color.Transparent,
                                    1.0f to Color.Black.copy(alpha = 0.88f)
                                )
                            )
                    ) {
                        // TOP BAR
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .padding(horizontal = if (isFullscreen) 18.dp else 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { if (isFullscreen) isFullscreen = false else onBack() },
                                modifier = Modifier.testTag("player_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = Color.White)
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = session.vodDetail.title,
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        color = cineColors.accentPrimary.copy(alpha = 0.88f),
                                        shape = RoundedCornerShape(5.dp)
                                    ) {
                                        Text(
                                            text = resolutionTag,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${currentEpisode?.name ?: "正片"} · ${currentLine?.name ?: "主线"}",
                                    color = Color.White.copy(alpha = 0.74f),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isFullscreen) {
                                FullscreenClockBatteryPill(modifier = Modifier.padding(end = 6.dp))
                            }

                            IconButton(
                                onClick = { openControlPanel(PlayerDrawerTab.CARRIER) },
                                modifier = Modifier.testTag("player_carrier_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "内核与外部播放器", tint = Color.White)
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
                                IconButton(onClick = {
                                    runCatching {
                                        val params = PictureInPictureParams.Builder()
                                            .setAspectRatio(Rational(16, 9))
                                            .build()
                                        activity.enterPictureInPictureMode(params)
                                    }
                                }) {
                                    Icon(Icons.Filled.PictureInPictureAlt, contentDescription = "画中画", tint = Color.White)
                                }
                            }
                            IconButton(
                                onClick = { openControlPanel(PlayerDrawerTab.PRO_SETTINGS) },
                                modifier = Modifier.testTag("player_settings_button")
                            ) {
                                Icon(Icons.Filled.Tune, contentDescription = "高级设置", tint = Color.White)
                            }
                        }

                        // LEFT FLOATING QUICK TOOLS (Fullscreen Lock + Mirror)
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = if (isFullscreen) 18.dp else 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = { isScreenLocked = true },
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.45f),
                                border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.2f)),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.LockOpen, contentDescription = "锁屏", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (isFullscreen) {
                                Surface(
                                    onClick = {
                                        isMirrored = !isMirrored
                                        gestureHud = GestureHudState(GestureHudType.INFO, if (isMirrored) "已开启水平镜像翻转" else "已关闭镜像翻转")
                                    },
                                    shape = CircleShape,
                                    color = if (isMirrored) cineColors.accentPrimary.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.45f),
                                    border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.2f)),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.Flip, contentDescription = "镜像翻转", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        // CENTER SUBTLE CINEMA TRANSPORT CLUSTER
                        if (exoPlayer != null) {
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalArrangement = Arrangement.spacedBy(28.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = {
                                        val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                        exoPlayer.seekTo(target)
                                        gestureHud = GestureHudState(GestureHudType.SEEK, "快退 10 秒")
                                    },
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.36f),
                                    modifier = Modifier
                                        .size(44.dp)
                                        .tactilePressScale(0.9f)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.FastRewind, contentDescription = "快退10秒", tint = Color.White, modifier = Modifier.size(24.dp))
                                    }
                                }

                                Surface(
                                    onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.56f),
                                    border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.38f)),
                                    modifier = Modifier
                                        .size(60.dp)
                                        .tactilePressScale(0.9f)
                                        .testTag("player_play_pause_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = if (isPlaying) "暂停" else "播放",
                                            tint = Color.White,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }

                                Surface(
                                    onClick = {
                                        val target = (exoPlayer.currentPosition + 10_000L).coerceAtMost(durationMs.coerceAtLeast(10_000L))
                                        exoPlayer.seekTo(target)
                                        gestureHud = GestureHudState(GestureHudType.SEEK, "快进 10 秒")
                                    },
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.36f),
                                    modifier = Modifier
                                        .size(44.dp)
                                        .tactilePressScale(0.9f)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.FastForward, contentDescription = "快进10秒", tint = Color.White, modifier = Modifier.size(24.dp))
                                    }
                                }
                            }
                        }

                        // BOTTOM PRECISION TIMELINE & PRO CONTROLS
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = if (isFullscreen) 20.dp else 12.dp, vertical = 8.dp)
                        ) {
                            if (exoPlayer != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = formatDurationMs(currentPositionMs),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White
                                    )
                                    CinemaTimelineScrubber(
                                        positionMs = currentPositionMs,
                                        bufferedMs = bufferedPositionMs,
                                        durationMs = durationMs,
                                        introSec = introSec,
                                        outroSec = outroSec,
                                        abLoopStartMs = abStartMs,
                                        abLoopEndMs = abEndMs,
                                        accentColor = cineColors.accentPrimary,
                                        onSeekTo = { target ->
                                            currentPositionMs = target
                                            exoPlayer.seekTo(target)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = formatDurationMs(durationMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (episodes.size > 1) {
                                        IconButton(
                                            onClick = { playNextEpisode() },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(Icons.Filled.SkipNext, contentDescription = "下一集", tint = Color.White)
                                        }
                                    }
                                    HudActionPill(
                                        label = "片头${introSec}s · 片尾${outroSec}s",
                                        highlighted = autoSkipIntro || autoSkipOutro,
                                        accent = cineColors.accentPrimary,
                                        onClick = { openControlPanel(PlayerDrawerTab.SKIP_AB) },
                                        modifier = Modifier.testTag("player_skip_intro_button")
                                    )
                                    HudActionPill(
                                        label = "${playbackSpeed}x",
                                        highlighted = playbackSpeed != 1.0f,
                                        accent = cineColors.accentPrimary,
                                        onClick = {
                                            val speeds = listOf(1.0f, 1.25f, 1.5f, 2.0f, 3.0f, 0.75f)
                                            playbackSpeed = speeds[(speeds.indexOf(playbackSpeed) + 1) % speeds.size]
                                            gestureHud = GestureHudState(GestureHudType.INFO, "倍速切换至 ${playbackSpeed}x")
                                        },
                                        modifier = Modifier.testTag("player_speed_button")
                                    )
                                    if (isFullscreen) {
                                        HudActionPill(
                                            label = aspectRatioMode.label,
                                            highlighted = aspectRatioMode != AspectRatioMode.FIT,
                                            accent = cineColors.accentSecondary,
                                            onClick = {
                                                val all = AspectRatioMode.entries
                                                aspectRatioMode = all[(all.indexOf(aspectRatioMode) + 1) % all.size]
                                                gestureHud = GestureHudState(GestureHudType.INFO, "画面比例：${aspectRatioMode.label}")
                                            }
                                        )
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    HudActionPill(
                                        label = "选集 (${currentEpIndex + 1}/${episodes.size.coerceAtLeast(1)})",
                                        highlighted = false,
                                        accent = cineColors.accentPrimary,
                                        onClick = { openControlPanel(PlayerDrawerTab.EPISODES) }
                                    )
                                    IconButton(
                                        onClick = { isFullscreen = !isFullscreen },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .testTag("player_fullscreen_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                            contentDescription = if (isFullscreen) "退出全屏" else "全屏播放",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // FULLSCREEN SLIDE-OVER SIDE DRAWER
            androidx.compose.animation.AnimatedVisibility(
                visible = isFullscreen && drawerTab != null,
                enter = slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium)
                ) + fadeIn(tween(160)),
                exit = slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(180)
                ) + fadeOut(tween(150)),
                modifier = Modifier.fillMaxSize()
            ) {
                drawerTab?.let { tab ->
                    FullscreenCinemaSideDrawer(
                        initialTab = tab,
                        accentColor = cineColors.accentPrimary,
                        playLines = lines,
                        currentLineIndex = currentLineIndex,
                        currentEpisodeIndex = currentEpIndex,
                        introSec = introSec,
                        outroSec = outroSec,
                        autoSkipIntro = autoSkipIntro,
                        autoSkipOutro = autoSkipOutro,
                        currentPositionMs = currentPositionMs,
                        durationMs = durationMs,
                        abStartMs = abStartMs,
                        abEndMs = abEndMs,
                        speed = playbackSpeed,
                        aspectRatio = aspectRatioMode,
                        isMirrored = isMirrored,
                        loopSingle = loopSingle,
                        autoPlayNext = autoPlayNext,
                        sleepTimerMinutes = sleepTimerMinutes,
                        showStatsHud = showStatsHud,
                        activeCarrier = activeCarrier,
                        externalPlayers = externalPlayers,
                        trackSummary = trackSummaryText,
                        onSelectLineEpisode = { l, e ->
                            currentLineIndex = l
                            currentEpIndex = e
                        },
                        onSaveSkip = { i, o, ai, ao ->
                            introSec = i; outroSec = o; autoSkipIntro = ai; autoSkipOutro = ao
                            onSaveSkipConfig(
                                SkipConfigEntity(session.vodDetail.vodKey, i, o, ai, ao)
                            )
                        },
                        onSetAbStart = {
                            abStartMs = currentPositionMs
                            gestureHud = GestureHudState(GestureHudType.INFO, "已设定循环起点 A：${formatDurationMs(currentPositionMs)}")
                        },
                        onSetAbEnd = {
                            abEndMs = currentPositionMs
                            gestureHud = GestureHudState(GestureHudType.INFO, "已设定循环终点 B：${formatDurationMs(currentPositionMs)}")
                        },
                        onClearAbLoop = {
                            abStartMs = null
                            abEndMs = null
                        },
                        onSpeedChange = { playbackSpeed = it },
                        onAspectChange = { aspectRatioMode = it },
                        onMirrorToggle = { isMirrored = it },
                        onLoopToggle = { loopSingle = it },
                        onAutoNextToggle = { autoPlayNext = it },
                        onSleepTimerChange = { sleepTimerMinutes = it },
                        onShowStatsToggle = { showStatsHud = it },
                        onSelectCarrier = {
                            activeCarrier = it
                            onCarrierSelected(it)
                        },
                        onLaunchExternal = { extApp ->
                            exoPlayer?.pause()
                            ExternalPlayerHelper.launchInExternalPlayer(
                                context = context,
                                streamOrFilePath = streamUrl,
                                title = "${session.vodDetail.title} - ${currentEpisode?.name ?: ""}",
                                positionMs = currentPositionMs,
                                packageName = extApp?.packageName
                            )
                        },
                        onDownloadExternalApp = { ExternalPlayerHelper.openPlayerDownloadPage(context, it) },
                        onDismiss = { drawerTab = null }
                    )
                }
            }
        }

        // ============================================================
        // PORTRAIT FLAGSHIP TABBED CINEMA DECK (Bilibili / Infuse style)
        // ============================================================
        if (!isFullscreen) {
            PortraitCinemaDeck(
                session = session,
                currentLineIndex = currentLineIndex,
                currentEpIndex = currentEpIndex,
                activeCarrier = activeCarrier,
                resolutionTag = resolutionTag,
                introSec = introSec,
                outroSec = outroSec,
                isMirrored = isMirrored,
                abActive = abStartMs != null && abEndMs != null,
                selectedTab = portraitDeckTab,
                reverseEpisodes = reverseEpisodeList,
                trackSummary = trackSummaryText,
                onSelectTab = { portraitDeckTab = it },
                onToggleReverse = { reverseEpisodeList = !reverseEpisodeList },
                onSelectLineEpisode = { l, e ->
                    currentLineIndex = l
                    currentEpIndex = e
                },
                onOpenSkipSheet = { showSkipSheet = true },
                onOpenCarrierSheet = { showCarrierSheet = true },
                onOpenSettingsSheet = { showSettingsSheet = true },
                onToggleMirror = {
                    isMirrored = !isMirrored
                    gestureHud = GestureHudState(GestureHudType.INFO, if (isMirrored) "水平镜像已开启" else "水平镜像已关闭")
                },
                onToggleAbPoint = {
                    when {
                        abStartMs == null -> {
                            abStartMs = currentPositionMs
                            Toast.makeText(context, "已标记 A 点 (${formatDurationMs(currentPositionMs)})，再点一次标记 B 点", Toast.LENGTH_SHORT).show()
                        }
                        abEndMs == null -> {
                            abEndMs = currentPositionMs
                            Toast.makeText(context, "A-B 区间循环已启动", Toast.LENGTH_SHORT).show()
                        }
                        else -> {
                            abStartMs = null
                            abEndMs = null
                            Toast.makeText(context, "已取消 A-B 循环", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onDownloadCurrent = {
                    if (streamUrl.startsWith("http")) {
                        onDownloadEpisode(currentEpIndex, currentEpisode?.name ?: "正片", streamUrl)
                        Toast.makeText(context, "已加入本地离线缓存队列", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "当前正在播放本地离线文件", Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }
    }

    // Portrait Bottom Sheets
    if (showSkipSheet) {
        SkipIntroOutroSheet(
            initialIntroSec = introSec,
            initialOutroSec = outroSec,
            initialAutoIntro = autoSkipIntro,
            initialAutoOutro = autoSkipOutro,
            currentPositionMs = currentPositionMs,
            durationMs = durationMs,
            onSave = { i, o, ai, ao ->
                introSec = i; outroSec = o; autoSkipIntro = ai; autoSkipOutro = ao
                onSaveSkipConfig(SkipConfigEntity(session.vodDetail.vodKey, i, o, ai, ao))
            },
            onDismiss = { showSkipSheet = false }
        )
    }

    if (showSettingsSheet) {
        PlayerAdvancedSettingsSheet(
            speed = playbackSpeed,
            aspectRatio = aspectRatioMode,
            loopSingle = loopSingle,
            autoPlayNext = autoPlayNext,
            sleepTimerMinutes = sleepTimerMinutes,
            showStatsHud = showStatsHud,
            onSpeedChange = { playbackSpeed = it },
            onAspectChange = { aspectRatioMode = it },
            onLoopChange = { loopSingle = it },
            onAutoNextChange = { autoPlayNext = it },
            onSleepTimerChange = { sleepTimerMinutes = it },
            onShowStatsChange = { showStatsHud = it },
            onDismiss = { showSettingsSheet = false }
        )
    }

    if (showCarrierSheet) {
        CarrierAndExternalPlayerSheet(
            activeCarrier = activeCarrier,
            externalPlayers = externalPlayers,
            onSelectCarrier = { chosen ->
                activeCarrier = chosen
                onCarrierSelected(chosen)
            },
            onLaunchExternal = { extApp ->
                exoPlayer?.pause()
                ExternalPlayerHelper.launchInExternalPlayer(
                    context = context,
                    streamOrFilePath = streamUrl,
                    title = "${session.vodDetail.title} - ${currentEpisode?.name ?: ""}",
                    positionMs = currentPositionMs,
                    packageName = extApp?.packageName
                )
            },
            onDownloadExternalApp = { ExternalPlayerHelper.openPlayerDownloadPage(context, it) },
            onDismiss = { showCarrierSheet = false }
        )
    }

    if (showEpisodeSheet) {
        EpisodeAndLineSheet(
            playLines = lines,
            currentLineIndex = currentLineIndex,
            currentEpisodeIndex = currentEpIndex,
            onSelectLineAndEpisode = { lIdx, eIdx ->
                currentLineIndex = lIdx
                currentEpIndex = eIdx
            },
            onDismiss = { showEpisodeSheet = false }
        )
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PortraitCinemaDeck(
    session: ActivePlayerSession,
    currentLineIndex: Int,
    currentEpIndex: Int,
    activeCarrier: PlayerCarrierType,
    resolutionTag: String,
    introSec: Int,
    outroSec: Int,
    isMirrored: Boolean,
    abActive: Boolean,
    selectedTab: Int,
    reverseEpisodes: Boolean,
    trackSummary: String,
    onSelectTab: (Int) -> Unit,
    onToggleReverse: () -> Unit,
    onSelectLineEpisode: (Int, Int) -> Unit,
    onOpenSkipSheet: () -> Unit,
    onOpenCarrierSheet: () -> Unit,
    onOpenSettingsSheet: () -> Unit,
    onToggleMirror: () -> Unit,
    onToggleAbPoint: () -> Unit,
    onDownloadCurrent: () -> Unit
) {
    val cineColors = LocalCineColors.current
    val lines = session.vodDetail.playLines
    val currentLine = lines.getOrNull(currentLineIndex)
    val episodes = currentLine?.episodes.orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Title & Technical Specs Bar
        item(key = "portrait_title") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = session.vodDetail.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = cineColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = cineColors.accentPrimary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(7.dp)
                    ) {
                        Text(
                            text = resolutionTag,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                            color = cineColors.accentPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = "${session.vodDetail.sourceName} · ${activeCarrier.displayName} · 片头${introSec}s / 片尾${outroSec}s",
                    style = MaterialTheme.typography.labelMedium,
                    color = cineColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Pro Quick Tool Dock (6 crisp actions in horizontal rail)
        item(key = "pro_dock") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    PortraitProToolButton(Icons.Filled.FastForward, "片头片尾", true, onOpenSkipSheet)
                }
                item {
                    PortraitProToolButton(Icons.AutoMirrored.Filled.OpenInNew, "内核/外播", false, onOpenCarrierSheet)
                }
                item {
                    PortraitProToolButton(Icons.Filled.Download, "缓存本集", false, onDownloadCurrent)
                }
                item {
                    PortraitProToolButton(Icons.Filled.Flip, if (isMirrored) "镜像:开" else "镜像翻转", isMirrored, onToggleMirror)
                }
                item {
                    PortraitProToolButton(Icons.Filled.Repeat, if (abActive) "AB:循环" else "A-B复读", abActive, onToggleAbPoint)
                }
                item {
                    PortraitProToolButton(Icons.Filled.Speed, "高级参数", false, onOpenSettingsSheet)
                }
            }
        }

        // Spring Sliding Segmented Control
        item(key = "deck_segmented") {
            CineSegmentedControl(
                items = listOf("选集与线路", "画质与手势", "影片档案"),
                selectedIndex = selectedTab,
                onSelect = onSelectTab
            )
        }

        when (selectedTab) {
            0 -> {
                item(key = "lines_and_episodes") {
                    Surface(
                        shape = RoundedCornerShape(cineColors.cardCornerRadius),
                        color = cineColors.cardSurface,
                        border = BorderStroke(cineColors.borderWidth, cineColors.hairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (lines.size > 1) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    itemsIndexed(lines) { idx, line ->
                                        val selected = idx == currentLineIndex
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onSelectLineEpisode(idx, 0) },
                                            label = { Text("${line.name} (${line.episodes.size})") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = cineColors.accentPrimary,
                                                selectedLabelColor = Color.White
                                            )
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "全部选集 (${episodes.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cineColors.textPrimary
                                )
                                Surface(
                                    onClick = onToggleReverse,
                                    shape = RoundedCornerShape(8.dp),
                                    color = cineColors.cardElevated
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    ) {
                                        Icon(Icons.Filled.SwapVert, contentDescription = null, tint = cineColors.textSecondary, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = if (reverseEpisodes) "倒序" else "正序",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cineColors.textSecondary
                                        )
                                    }
                                }
                            }

                            val indexed = episodes.mapIndexed { i, ep -> i to ep }.let { if (reverseEpisodes) it.reversed() else it }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                indexed.forEach { (idx, ep) ->
                                    val selected = idx == currentEpIndex
                                    Surface(
                                        onClick = { onSelectLineEpisode(currentLineIndex, idx) },
                                        shape = RoundedCornerShape(cineColors.chipCornerRadius),
                                        color = if (selected) cineColors.accentPrimary else cineColors.cardElevated,
                                        border = BorderStroke(
                                            cineColors.borderWidth,
                                            if (selected) cineColors.accentPrimary else cineColors.hairlineBorder
                                        ),
                                        modifier = Modifier.tactilePressScale(0.94f)
                                    ) {
                                        Text(
                                            text = ep.name,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) Color.White else cineColors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                item(key = "codec_and_gestures") {
                    Surface(
                        shape = RoundedCornerShape(cineColors.cardCornerRadius),
                        color = cineColors.cardSurface,
                        border = BorderStroke(cineColors.borderWidth, cineColors.hairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("实时流媒体引擎诊断", style = MaterialTheme.typography.titleSmall, color = cineColors.textPrimary)
                            Surface(
                                color = cineColors.cardElevated,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = trackSummary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cineColors.speedGreen,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            Text("沉浸影院手势指南", style = MaterialTheme.typography.titleSmall, color = cineColors.textPrimary)
                            Text(
                                text = "• 左侧上下滑动：无极调节屏幕亮度\n• 右侧上下滑动：精细调节媒体音量\n• 左右滑动 / 拖动时间轴：实时预览定位进度\n• 双击左/中/右：快退10秒 / 暂停播放 / 快进10秒\n• 长按画面：临时触发 2.0x / 3.0x 极速快进\n• 横屏全屏：右侧平滑滑出专业控制抽屉面板",
                                style = MaterialTheme.typography.bodySmall,
                                color = cineColors.textSecondary
                            )
                        }
                    }
                }
            }

            else -> {
                item(key = "vod_dossier") {
                    Surface(
                        shape = RoundedCornerShape(cineColors.cardCornerRadius),
                        color = cineColors.cardSurface,
                        border = BorderStroke(cineColors.borderWidth, cineColors.hairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(session.vodDetail.title, style = MaterialTheme.typography.titleMedium, color = cineColors.textPrimary)
                            if (session.vodDetail.director.isNotBlank()) {
                                Text("导演：${session.vodDetail.director}", style = MaterialTheme.typography.bodySmall, color = cineColors.textSecondary)
                            }
                            if (session.vodDetail.actor.isNotBlank()) {
                                Text("演员：${session.vodDetail.actor}", style = MaterialTheme.typography.bodySmall, color = cineColors.textSecondary)
                            }
                            Text(
                                text = session.vodDetail.content.ifBlank { "暂无剧情简介" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = cineColors.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudActionPill(
    label: String,
    highlighted: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = if (highlighted) accent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.75.dp, if (highlighted) accent else Color.White.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun PortraitProToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    val cineColors = LocalCineColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(cineColors.chipCornerRadius + 2.dp),
        color = if (highlighted) cineColors.accentPrimary.copy(alpha = 0.14f) else cineColors.cardSurface,
        border = BorderStroke(
            cineColors.borderWidth,
            if (highlighted) cineColors.accentPrimary.copy(alpha = 0.5f) else cineColors.hairlineBorder
        ),
        modifier = Modifier
            .width(82.dp)
            .height(58.dp)
            .tactilePressScale(0.94f)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlighted) cineColors.accentPrimary else cineColors.textPrimary,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) cineColors.accentPrimary else cineColors.textSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun NativeSystemVideoCarrier(
    streamUrl: String,
    onReady: () -> Unit,
    onError: () -> Unit
) {
    AndroidView(
        factory = { ctx ->
            VideoView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setOnPreparedListener { mp ->
                    onReady()
                    mp.start()
                }
                setOnErrorListener { _, _, _ ->
                    onError()
                    true
                }
                setVideoURI(Uri.parse(streamUrl))
            }
        },
        update = { view ->
            if (view.tag != streamUrl) {
                view.tag = streamUrl
                view.setVideoURI(Uri.parse(streamUrl))
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WebViewSnifferCarrier(streamUrl: String) {
    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                webChromeClient = WebChromeClient()
                webViewClient = WebViewClient()
                if (streamUrl.startsWith("http://") || streamUrl.startsWith("https://")) {
                    loadUrl(streamUrl)
                }
            }
        },
        update = { webView ->
            if (webView.tag != streamUrl && (streamUrl.startsWith("http://") || streamUrl.startsWith("https://"))) {
                webView.tag = streamUrl
                webView.loadUrl(streamUrl)
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}
