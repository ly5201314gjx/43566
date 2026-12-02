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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
    val currentEpisode = currentLine?.episodes?.getOrNull(currentEpIndex)
    val streamUrl = session.localFileOverride?.takeIf { it.isNotBlank() && File(it).exists() }
        ?: currentEpisode?.url.orEmpty()

    // Skip intro/outro effective values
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

    // Playback state
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var currentPositionMs by remember { mutableLongStateOf(session.startPositionMs) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var playbackSpeed by remember { mutableFloatStateOf(preferences.defaultSpeed) }
    var isLongPressBoosting by remember { mutableStateOf(false) }
    var aspectRatioMode by remember { mutableStateOf(preferences.defaultAspectRatio) }
    var loopSingle by remember { mutableStateOf(false) }
    var autoPlayNext by remember { mutableStateOf(preferences.autoPlayNext) }
    var sleepTimerMinutes by remember { mutableIntStateOf(0) }
    var showStatsHud by remember { mutableStateOf(preferences.showDebugStats) }
    var isFullscreen by remember { mutableStateOf(false) }
    var isScreenLocked by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }

    // Skip notifications
    var skipIntroBanner by remember { mutableStateOf<String?>(null) }
    var undoIntroPosition by remember { mutableLongStateOf(0L) }
    var outroTriggeredForEp by remember(currentLineIndex, currentEpIndex) { mutableStateOf(false) }
    var introTriggeredForEp by remember(currentLineIndex, currentEpIndex) { mutableStateOf(false) }

    // Gesture feedback pill
    var gestureFeedback by remember { mutableStateOf<String?>(null) }

    // Modal sheets
    var showSkipSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showCarrierSheet by remember { mutableStateOf(false) }
    var showEpisodeSheet by remember { mutableStateOf(false) }

    val externalPlayers = remember(showCarrierSheet) {
        ExternalPlayerHelper.getExternalPlayersWithStatus(context)
    }

    // Immersive fullscreen orientation management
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
                val window = activity.window
                WindowCompat.getInsetsController(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    BackHandler {
        if (isScreenLocked) {
            isScreenLocked = false
        } else if (isFullscreen) {
            isFullscreen = false
        } else {
            onBack()
        }
    }

    // Build Media3 ExoPlayer when carrier is EXO_HARDWARE or EXO_SOFTWARE
    val exoPlayer = remember(activeCarrier) {
        if (activeCarrier == PlayerCarrierType.EXO_HARDWARE || activeCarrier == PlayerCarrierType.EXO_SOFTWARE) {
            val okHttp = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .followRedirects(true)
                .build()
            val httpFactory = OkHttpDataSource.Factory(okHttp)
                .setUserAgent("Mozilla/5.0 (Linux; Android 15) CineGlassPlayer/1.0")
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

    // Switch to next episode helper
    fun playNextEpisodeIfAvailable(): Boolean {
        val eps = lines.getOrNull(currentLineIndex)?.episodes.orEmpty()
        return if (currentEpIndex + 1 < eps.size) {
            currentEpIndex += 1
            true
        } else {
            false
        }
    }

    // Load media item when streamUrl or exoPlayer changes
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
            if (resumePos > 0L) {
                exoPlayer.seekTo(resumePos)
            }
            exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
            exoPlayer.repeatMode = if (loopSingle) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            exoPlayer.playWhenReady = true
        }
    }

    // Sync speed & loop changes
    LaunchedEffect(exoPlayer, playbackSpeed, isLongPressBoosting, loopSingle) {
        exoPlayer?.let {
            val effectiveSpeed = if (isLongPressBoosting) preferences.longPressSpeed else playbackSpeed
            it.playbackParameters = PlaybackParameters(effectiveSpeed)
            it.repeatMode = if (loopSingle) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        }
    }

    // Listen to ExoPlayer state
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) {
                    durationMs = exoPlayer?.duration?.coerceAtLeast(0L) ?: 0L
                }
                if (state == Player.STATE_ENDED && autoPlayNext && !loopSingle) {
                    playNextEpisodeIfAvailable()
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                playerError = "播放失败 (${error.errorCodeName})，可尝试切换软解内核、WebView 载体或外部播放器"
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

    // Progress polling + Auto Skip Intro/Outro + Periodic history save
    LaunchedEffect(exoPlayer, introSec, outroSec, autoSkipIntro, autoSkipOutro, currentEpIndex) {
        var tick = 0
        while (true) {
            delay(500L)
            if (exoPlayer != null) {
                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration.coerceAtLeast(0L)
                currentPositionMs = pos
                if (dur > 0L) durationMs = dur

                // Auto Skip Intro
                if (autoSkipIntro && introSec > 5 && !introTriggeredForEp && dur > introSec * 1000L + 15000L) {
                    if (pos in 500L..(introSec * 1000L - 1500L)) {
                        introTriggeredForEp = true
                        undoIntroPosition = pos
                        exoPlayer.seekTo(introSec * 1000L)
                        skipIntroBanner = "已自动跳过片头 ${formatDurationMs(introSec * 1000L)}"
                    }
                }

                // Auto Skip Outro
                if (autoSkipOutro && outroSec > 5 && !outroTriggeredForEp && dur > outroSec * 1000L + 20000L) {
                    val remainingMs = dur - pos
                    if (remainingMs in 1000L..(outroSec * 1000L)) {
                        outroTriggeredForEp = true
                        if (autoPlayNext && playNextEpisodeIfAvailable()) {
                            Toast.makeText(context, "已跳过片尾，自动进入下一集", Toast.LENGTH_SHORT).show()
                        }
                    }
                }

                tick++
                if (tick % 10 == 0 && pos > 2000L) {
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

    // Auto-hide controls after 4 seconds
    LaunchedEffect(controlsVisible, isPlaying) {
        if (controlsVisible && isPlaying) {
            delay(4200L)
            controlsVisible = false
        }
    }

    // Auto-dismiss gesture feedback pill
    LaunchedEffect(gestureFeedback) {
        if (gestureFeedback != null) {
            delay(1100L)
            gestureFeedback = null
        }
    }

    // Auto-dismiss skip intro toast banner
    LaunchedEffect(skipIntroBanner) {
        if (skipIntroBanner != null) {
            delay(4000L)
            skipIntroBanner = null
        }
    }

    // Sleep timer countdown
    LaunchedEffect(sleepTimerMinutes) {
        if (sleepTimerMinutes > 0) {
            delay(sleepTimerMinutes * 60_000L)
            exoPlayer?.pause()
            sleepTimerMinutes = 0
            Toast.makeText(context, "定时关闭已生效，播放已暂停", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Video stage container (fullscreen fills screen, portrait uses 16:9 cinema stage)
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
                                    exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                                    gestureFeedback = "快退 10 秒"
                                }
                                offset.x > third * 2f -> {
                                    exoPlayer.seekTo((exoPlayer.currentPosition + 10_000L).coerceAtMost(durationMs.coerceAtLeast(10_000L)))
                                    gestureFeedback = "快进 10 秒"
                                }
                                else -> {
                                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                    gestureFeedback = if (exoPlayer.isPlaying) "继续播放" else "已暂停"
                                }
                            }
                        },
                        onLongPress = {
                            if (!isScreenLocked && exoPlayer != null) {
                                isLongPressBoosting = true
                                gestureFeedback = "${preferences.longPressSpeed}x 长按极速快进中"
                            }
                        },
                        onPress = {
                            tryAwaitRelease()
                            if (isLongPressBoosting) {
                                isLongPressBoosting = false
                                gestureFeedback = "恢复 ${playbackSpeed}x 播放"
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
                            if (abs(accumDx) > abs(accumDy) && abs(accumDx) > 36f && exoPlayer != null) {
                                val deltaMs = (accumDx * 80f).toLong()
                                val target = (exoPlayer.currentPosition + deltaMs).coerceIn(0L, durationMs.coerceAtLeast(1L))
                                exoPlayer.seekTo(target)
                                gestureFeedback = "定位至 ${formatDurationMs(target)}"
                                accumDx = 0f
                            } else if (abs(accumDy) > abs(accumDx) && abs(accumDy) > 26f) {
                                val isLeftSide = dragStartX < size.width / 2f
                                if (isLeftSide && activity != null) {
                                    val lp = activity.window.attributes
                                    val cur = if (lp.screenBrightness < 0f) 0.5f else lp.screenBrightness
                                    val next = (cur - accumDy / 600f).coerceIn(0.05f, 1f)
                                    lp.screenBrightness = next
                                    activity.window.attributes = lp
                                    gestureFeedback = "亮度 ${(next * 100).toInt()}%"
                                } else {
                                    val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                                    val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                    val curVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                                    val delta = if (accumDy < 0) 1 else -1
                                    val nextVol = (curVol + delta).coerceIn(0, maxVol)
                                    am.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                    gestureFeedback = "音量 ${(nextVol * 100 / maxVol.coerceAtLeast(1))}%"
                                }
                                accumDy = 0f
                            }
                        }
                    )
                }
        ) {
            // Render active playback carrier surface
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
                PlayerCarrierType.SYSTEM_NATIVE -> {
                    NativeSystemVideoCarrier(
                        streamUrl = streamUrl,
                        onReady = { isBuffering = false },
                        onError = {
                            isBuffering = false
                            playerError = "原生系统载体无法解码此流，请切换至 Media3 极速内核"
                        }
                    )
                }
                PlayerCarrierType.WEBVIEW_CARRIER -> {
                    WebViewSnifferCarrier(streamUrl = streamUrl)
                }
                PlayerCarrierType.EXTERNAL_APP -> Unit
            }

            // Real-time Stats HUD (optional toggle)
            if (showStatsHud && exoPlayer != null) {
                val videoFormat = exoPlayer.videoFormat
                Surface(
                    color = Color.Black.copy(alpha = 0.68f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 14.dp, top = 52.dp)
                ) {
                    Text(
                        text = buildString {
                            append("内核: ${activeCarrier.displayName}\n")
                            append("分辨率: ${videoFormat?.width ?: 0}x${videoFormat?.height ?: 0}  ")
                            append("帧率: ${videoFormat?.frameRate?.toInt() ?: 0}fps\n")
                            append("片头跳过: ${introSec}s  片尾跳过: ${outroSec}s")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF4ADE80),
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            // Buffering indicator
            if (isBuffering && activeCarrier != PlayerCarrierType.WEBVIEW_CARRIER && playerError == null) {
                CircularProgressIndicator(
                    color = cineColors.accentPrimary,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // Error overlay with quick carrier recovery
            if (playerError != null) {
                Surface(
                    color = Color.Black.copy(alpha = 0.86f),
                    shape = RoundedCornerShape(16.dp),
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
                                onClick = { showCarrierSheet = true },
                                color = cineColors.accentPrimary,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("切换内核/外部APP", color = Color.White, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                            }
                            Surface(
                                onClick = { showEpisodeSheet = true },
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("换源线路", color = Color.White, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                            }
                        }
                    }
                }
            }

            // Gesture feedback pill
            androidx.compose.animation.AnimatedVisibility(
                visible = gestureFeedback != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, cineColors.accentPrimary.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = gestureFeedback.orEmpty(),
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            // Skip intro undo toast pill
            androidx.compose.animation.AnimatedVisibility(
                visible = skipIntroBanner != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, bottom = 64.dp)
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, cineColors.accentPrimary)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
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

            // Crisp HUD Control Overlay (hidden when locked except unlock button)
            androidx.compose.animation.AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                if (isScreenLocked) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Surface(
                            onClick = { isScreenLocked = false },
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.7f),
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
                                    0.0f to Color.Black.copy(alpha = 0.72f),
                                    0.32f to Color.Transparent,
                                    0.68f to Color.Transparent,
                                    1.0f to Color.Black.copy(alpha = 0.82f)
                                )
                            )
                    ) {
                        // Top bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { if (isFullscreen) isFullscreen = false else onBack() },
                                modifier = Modifier.testTag("player_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = Color.White)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.vodDetail.title,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${currentEpisode?.name ?: "正片"} · ${activeCarrier.displayName}",
                                    color = Color.White.copy(alpha = 0.76f),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { showCarrierSheet = true }, modifier = Modifier.testTag("player_carrier_button")) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "切换内核或外部播放器", tint = Color.White)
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
                            IconButton(onClick = { isScreenLocked = true }) {
                                Icon(Icons.Filled.LockOpen, contentDescription = "锁屏", tint = Color.White)
                            }
                            IconButton(onClick = { showSettingsSheet = true }, modifier = Modifier.testTag("player_settings_button")) {
                                Icon(Icons.Filled.Tune, contentDescription = "播放设置", tint = Color.White)
                            }
                        }

                        // Center transport controls
                        if (exoPlayer != null) {
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalArrangement = Arrangement.spacedBy(26.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = {
                                    exoPlayer.seekTo((exoPlayer.currentPosition - 15_000L).coerceAtLeast(0L))
                                    gestureFeedback = "快退 15 秒"
                                }) {
                                    Icon(Icons.Filled.FastRewind, contentDescription = "快退15秒", tint = Color.White, modifier = Modifier.size(30.dp))
                                }
                                Surface(
                                    onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
                                    shape = CircleShape,
                                    color = cineColors.accentPrimary.copy(alpha = 0.92f),
                                    modifier = Modifier
                                        .size(56.dp)
                                        .testTag("player_play_pause_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = if (isPlaying) "暂停" else "播放",
                                            tint = Color.White,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                                IconButton(onClick = {
                                    exoPlayer.seekTo((exoPlayer.currentPosition + 15_000L).coerceAtMost(durationMs.coerceAtLeast(15_000L)))
                                    gestureFeedback = "快进 15 秒"
                                }) {
                                    Icon(Icons.Filled.FastForward, contentDescription = "快进15秒", tint = Color.White, modifier = Modifier.size(30.dp))
                                }
                            }
                        }

                        // Bottom scrubber + pro actions
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            if (exoPlayer != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = formatDurationMs(currentPositionMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                    Slider(
                                        value = currentPositionMs.toFloat().coerceIn(0f, durationMs.coerceAtLeast(1L).toFloat()),
                                        onValueChange = { pos ->
                                            currentPositionMs = pos.toLong()
                                            exoPlayer.seekTo(pos.toLong())
                                        },
                                        valueRange = 0f..durationMs.coerceAtLeast(1L).toFloat(),
                                        colors = SliderDefaults.colors(
                                            thumbColor = cineColors.accentPrimary,
                                            activeTrackColor = cineColors.accentPrimary,
                                            inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                            .height(26.dp)
                                    )
                                    Text(
                                        text = formatDurationMs(durationMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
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
                                    if ((currentLine?.episodes?.size ?: 0) > 1) {
                                        IconButton(onClick = { playNextEpisodeIfAvailable() }) {
                                            Icon(Icons.Filled.SkipNext, contentDescription = "下一集", tint = Color.White)
                                        }
                                    }
                                    Surface(
                                        onClick = { showSkipSheet = true },
                                        color = Color.White.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.testTag("player_skip_intro_button")
                                    ) {
                                        Text(
                                            text = "片头${introSec}s / 片尾${outroSec}s",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                        )
                                    }
                                    Surface(
                                        onClick = {
                                            val speeds = listOf(1.0f, 1.25f, 1.5f, 2.0f, 3.0f, 0.75f)
                                            val nextIdx = (speeds.indexOf(playbackSpeed) + 1) % speeds.size
                                            playbackSpeed = speeds[nextIdx]
                                            gestureFeedback = "倍速 ${playbackSpeed}x"
                                        },
                                        color = Color.White.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.testTag("player_speed_button")
                                    ) {
                                        Text(
                                            text = "${playbackSpeed}x",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { showEpisodeSheet = true }) {
                                        Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = "选集换源", tint = Color.White)
                                    }
                                    IconButton(onClick = { isFullscreen = !isFullscreen }, modifier = Modifier.testTag("player_fullscreen_button")) {
                                        Icon(
                                            imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                            contentDescription = if (isFullscreen) "退出全屏" else "全屏",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Portrait quick-action control deck below the 16:9 cinema stage
        if (!isFullscreen) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = session.vodDetail.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = cineColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${currentEpisode?.name ?: "正片"} · ${currentLine?.name ?: "默认线路"} · ${session.vodDetail.sourceName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = cineColors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Quick Pro Toolbar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlayerQuickChip(
                        icon = Icons.Filled.FastForward,
                        label = "片头片尾",
                        onClick = { showSkipSheet = true },
                        modifier = Modifier.weight(1f)
                    )
                    PlayerQuickChip(
                        icon = Icons.AutoMirrored.Filled.OpenInNew,
                        label = "内核/外播",
                        onClick = { showCarrierSheet = true },
                        modifier = Modifier.weight(1f)
                    )
                    PlayerQuickChip(
                        icon = Icons.Filled.Download,
                        label = "缓存本集",
                        onClick = {
                            if (streamUrl.startsWith("http")) {
                                onDownloadEpisode(currentEpIndex, currentEpisode?.name ?: "正片", streamUrl)
                                Toast.makeText(context, "已加入本地缓存队列", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "当前正在播放本地离线文件", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    PlayerQuickChip(
                        icon = Icons.Filled.Speed,
                        label = "高级设置",
                        onClick = { showSettingsSheet = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Quick Episode selector strip
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cineColors.cardSurface,
                    border = BorderStroke(1.dp, cineColors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "选集 (${currentLine?.episodes?.size ?: 0})",
                                style = MaterialTheme.typography.titleSmall,
                                color = cineColors.textPrimary
                            )
                            TextButton(onClick = { showEpisodeSheet = true }) {
                                Text("切换线路 / 全部选集", color = cineColors.accentPrimary)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        val eps = currentLine?.episodes.orEmpty()
                        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(eps.size) { idx ->
                                val ep = eps[idx]
                                val selected = idx == currentEpIndex
                                Surface(
                                    onClick = { currentEpIndex = idx },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) cineColors.accentPrimary else cineColors.cardElevated,
                                    border = BorderStroke(1.dp, if (selected) cineColors.accentPrimary else cineColors.hairlineBorder)
                                ) {
                                    Text(
                                        text = ep.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) Color.White else cineColors.textPrimary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Gesture hint card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cineColors.cardSurface,
                    border = BorderStroke(1.dp, cineColors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "手势提示：左侧上下滑动调节亮度 · 右侧上下滑动调节音量 · 左右滑动精准进度 · 双击左右快进退 10 秒 · 长按画面触发 ${preferences.longPressSpeed}x 极速快进",
                        style = MaterialTheme.typography.bodySmall,
                        color = cineColors.textSecondary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }

    // Bottom sheets
    if (showSkipSheet) {
        SkipIntroOutroSheet(
            initialIntroSec = introSec,
            initialOutroSec = outroSec,
            initialAutoIntro = autoSkipIntro,
            initialAutoOutro = autoSkipOutro,
            currentPositionMs = currentPositionMs,
            durationMs = durationMs,
            onSave = { i, o, ai, ao ->
                introSec = i
                outroSec = o
                autoSkipIntro = ai
                autoSkipOutro = ao
                onSaveSkipConfig(
                    SkipConfigEntity(
                        vodKey = session.vodDetail.vodKey,
                        introSeconds = i,
                        outroSeconds = o,
                        autoSkipIntro = ai,
                        autoSkipOutro = ao
                    )
                )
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
            onDownloadExternalApp = { extApp ->
                ExternalPlayerHelper.openPlayerDownloadPage(context, extApp)
            },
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

@Composable
private fun PlayerQuickChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cineColors = LocalCineColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = cineColors.cardSurface,
        border = BorderStroke(1.dp, cineColors.hairlineBorder),
        modifier = modifier.height(56.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = cineColors.accentPrimary, modifier = Modifier.size(19.dp))
            Spacer(Modifier.height(3.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = cineColors.textPrimary, maxLines = 1)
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
