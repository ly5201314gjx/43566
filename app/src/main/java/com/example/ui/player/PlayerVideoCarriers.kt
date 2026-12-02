package com.example.ui.player

import android.annotation.SuppressLint
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.VideoView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.remote.StreamResolverEngine

@Composable
fun NativeSystemVideoCarrier(
    streamUrl: String,
    onReady: () -> Unit,
    onError: () -> Unit
) {
    val latestOnReady by rememberUpdatedState(onReady)
    val latestOnError by rememberUpdatedState(onError)
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { videoViewRef?.stopPlayback() }
            videoViewRef = null
        }
    }

    AndroidView(
        factory = { ctx ->
            VideoView(ctx).apply {
                videoViewRef = this
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setOnPreparedListener { mp ->
                    latestOnReady()
                    runCatching { mp.start() }
                }
                setOnErrorListener { _, _, _ ->
                    latestOnError()
                    true
                }
                if (streamUrl.isNotBlank()) {
                    tag = streamUrl
                    runCatching { setVideoURI(Uri.parse(streamUrl)) }
                        .onFailure { latestOnError() }
                } else {
                    latestOnError()
                }
            }
        },
        update = { view ->
            if (streamUrl.isNotBlank() && view.tag != streamUrl) {
                view.tag = streamUrl
                runCatching { view.setVideoURI(Uri.parse(streamUrl)) }
                    .onFailure { latestOnError() }
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}

/**
 * Hardened WebView playback & real-time M3U8/MP4 network sniffer carrier.
 * Intercepts background media requests made by web-share HTML5 players and surfaces
 * real direct stream URLs so the user can jump straight back to Media3 ExoPlayer.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebViewSnifferCarrier(
    streamUrl: String,
    customUserAgent: String = "",
    customReferer: String = "",
    onStreamSniffed: (String) -> Unit
) {
    val latestOnSniffed by rememberUpdatedState(onStreamSniffed)
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var lastReportedUrl by remember(streamUrl) { mutableStateOf("") }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webViewRef?.apply {
                    stopLoading()
                    loadUrl("about:blank")
                    clearHistory()
                    removeAllViews()
                    destroy()
                }
            }
            webViewRef = null
        }
    }

    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                webViewRef = this
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                settings.userAgentString = customUserAgent.ifBlank { StreamResolverEngine.DEFAULT_UA }
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? {
                        val reqUrl = request?.url?.toString().orEmpty()
                        if (reqUrl.isNotBlank() &&
                            reqUrl != lastReportedUrl &&
                            StreamResolverEngine.isDirectMediaUrl(reqUrl) &&
                            !reqUrl.contains("thumb", ignoreCase = true) &&
                            !reqUrl.contains("preview", ignoreCase = true) &&
                            !reqUrl.endsWith(".ts", ignoreCase = true)
                        ) {
                            lastReportedUrl = reqUrl
                            mainHandler.post { latestOnSniffed(reqUrl) }
                        }
                        return super.shouldInterceptRequest(view, request)
                    }
                }
                if (streamUrl.startsWith("http://") || streamUrl.startsWith("https://")) {
                    tag = streamUrl
                    val headers = if (customReferer.isNotBlank()) mapOf("Referer" to customReferer) else emptyMap()
                    loadUrl(streamUrl, headers)
                }
            }
        },
        update = { webView ->
            if (webView.tag != streamUrl && (streamUrl.startsWith("http://") || streamUrl.startsWith("https://"))) {
                webView.tag = streamUrl
                val headers = if (customReferer.isNotBlank()) mapOf("Referer" to customReferer) else emptyMap()
                webView.loadUrl(streamUrl, headers)
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}
