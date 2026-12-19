package com.slatecalc.app.data.browser

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Message
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import com.slatecalc.app.domain.core.BlockDecisionType
import com.slatecalc.app.domain.core.BlockReason
import com.slatecalc.app.domain.core.classifyMediaStream
import com.slatecalc.app.domain.core.evaluateNetworkRequest
import com.slatecalc.app.domain.core.getCosmeticSelectorsForPage
import com.slatecalc.app.domain.core.normalizePlaybackHeaders
import com.slatecalc.app.domain.model.AdBlockRule
import com.slatecalc.app.domain.model.BrowserPreferences
import com.slatecalc.app.domain.model.ContentBlockerState
import com.slatecalc.app.domain.model.DetectedMedia
import com.slatecalc.app.domain.model.ResourceType
import com.slatecalc.app.domain.model.StreamProtocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

private const val MOBILE_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 15; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36"
private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36"
private const val SANDBOX_DOWNLOADS_DIR = "sandbox_downloads"

data class WebEngineCallbacks(
    val getBlockerState: () -> ContentBlockerState,
    val getActiveRules: () -> List<AdBlockRule>,
    val getPreferences: () -> BrowserPreferences,
    val isCosmeticEnabled: () -> Boolean,
    val isAntiRedirectEnabled: () -> Boolean,
    val isRefererStrippingEnabled: () -> Boolean,
    val onPageStarted: (url: String) -> Unit,
    val onPageFinished: (url: String, title: String, canGoBack: Boolean, canGoForward: Boolean) -> Unit,
    val onProgressChanged: (progress: Int) -> Unit,
    val onRequestBlocked: (reason: BlockReason) -> Unit,
    val onMediaDetected: (DetectedMedia) -> Unit,
    val onFindResult: (activeIndex: Int, totalCount: Int) -> Unit,
    val onDownloadStarted: (fileName: String, url: String, totalBytes: Long) -> Unit,
    val onDownloadProgress: (fileName: String, downloadedBytes: Long, totalBytes: Long, completed: Boolean) -> Unit,
)

/**
 * Host controller for Android [WebView] integrating:
 * - Multi-layer `shouldInterceptRequest` filtering via `evaluateNetworkRequest`
 * - Popup / redirect trap protection in `onCreateWindow`
 * - Cosmetic CSS selector injection via `evaluateJavascript`
 * - DOM `<video>`/`<source>` MutationObserver & network stream sniffer
 * - Optional third-party cookie blocking, Referer stripping, DNT/GPC headers
 * - Desktop/Mobile UA toggle, find-in-page, and app-private sandboxed downloads
 */
class WebEngineAdapter(
    private val context: Context,
    private val callbacks: WebEngineCallbacks,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    var webView: WebView? = null
        private set

    private var currentPageUrl: String = "about:blank"

    @SuppressLint("SetJavaScriptEnabled")
    fun createOrReuseWebView(isDesktopUserAgent: Boolean): WebView {
        val existing = webView
        if (existing != null) {
            applyUserAgent(existing, isDesktopUserAgent)
            return existing
        }

        val view = WebView(context).apply {
            configureSettings(this, isDesktopUserAgent)
            addJavascriptInterface(MediaSnifferBridge(), "SlateMediaBridge")

            setFindListener { activeOrdinal, numberOfMatches, _ ->
                callbacks.onFindResult(activeOrdinal, numberOfMatches)
            }

            setDownloadListener { url, userAgent, contentDisposition, mimeType, contentLength ->
                if (url.startsWith("https://") || url.startsWith("http://")) {
                    val fileName = deriveSafeFileName(url, contentDisposition)
                    enqueueSandboxDownload(
                        downloadUrl = url,
                        fileName = fileName,
                        userAgent = userAgent,
                        reportedLength = contentLength,
                    )
                }
            }

            webViewClient = SlateWebViewClient()
            webChromeClient = SlateWebChromeClient()
        }

        webView = view
        return view
    }

    fun loadUrl(url: String) {
        val view = webView ?: return
        if (url.isBlank() || url == "about:blank") {
            currentPageUrl = "about:blank"
            return
        }
        val prefs = callbacks.getPreferences()
        val extraHeaders = buildPrivacyHeaders(
            sourceUrl = currentPageUrl,
            targetUrl = url,
            prefs = prefs,
        )
        view.loadUrl(url, extraHeaders)
    }

    fun applyUserAgent(view: WebView, isDesktop: Boolean) {
        view.settings.userAgentString = if (isDesktop) DESKTOP_USER_AGENT else MOBILE_USER_AGENT
        view.settings.useWideViewPort = isDesktop
        view.settings.loadWithOverviewMode = isDesktop
    }

    fun reload() {
        webView?.reload()
    }

    fun goBack() {
        webView?.takeIf { it.canGoBack() }?.goBack()
    }

    fun goForward() {
        webView?.takeIf { it.canGoForward() }?.goForward()
    }

    fun findInPage(query: String) {
        val view = webView ?: return
        if (query.isBlank()) {
            view.clearMatches()
            callbacks.onFindResult(0, 0)
        } else {
            view.findAllAsync(query)
        }
    }

    fun findNextMatch(forward: Boolean) {
        webView?.findNext(forward)
    }

    fun clearFindMatches() {
        webView?.clearMatches()
    }

    fun wipeWebSessionData() {
        webView?.let { view ->
            view.stopLoading()
            view.clearHistory()
            view.clearCache(true)
            view.clearFormData()
            view.loadUrl("about:blank")
        }
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
        WebStorage.getInstance().deleteAllData()
        currentPageUrl = "about:blank"
    }

    fun release() {
        webView?.destroy()
        webView = null
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureSettings(view: WebView, isDesktop: Boolean) {
        val prefs = callbacks.getPreferences()
        with(view.settings) {
            javaScriptEnabled = prefs.javaScriptEnabled
            domStorageEnabled = true
            databaseEnabled = false
            allowFileAccess = false
            allowContentAccess = false
            setSupportMultipleWindows(true)
            javaScriptCanOpenWindowsAutomatically = false
            mediaPlaybackRequiresUserGesture = true
            mixedContentMode = if (prefs.forceHttps) {
                WebSettings.MIXED_CONTENT_NEVER_ALLOW
            } else {
                WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            }
            userAgentString = if (isDesktop) DESKTOP_USER_AGENT else MOBILE_USER_AGENT
        }

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(view, !prefs.blockThirdPartyCookies)
        }
    }

    private fun buildPrivacyHeaders(
        sourceUrl: String,
        targetUrl: String,
        prefs: BrowserPreferences,
    ): Map<String, String> {
        val headers = mutableMapOf<String, String>()
        if (prefs.doNotTrackEnabled) {
            headers["DNT"] = "1"
            headers["Sec-GPC"] = "1"
        }
        if (callbacks.isRefererStrippingEnabled() && sourceUrl.startsWith("http")) {
            val origin = extractOrigin(sourceUrl)
            if (origin != null && !targetUrl.startsWith(origin)) {
                headers["Referer"] = "$origin/"
            }
        }
        return headers
    }

    private fun injectCosmeticCssAndMediaObserver(view: WebView, pageUrl: String) {
        val selectors = getCosmeticSelectorsForPage(
            pageUrl = pageUrl,
            blocker = callbacks.getBlockerState(),
            activeRules = callbacks.getActiveRules(),
            cosmeticFilteringEnabled = callbacks.isCosmeticEnabled(),
        )
        if (selectors.isNotEmpty()) {
            val joined = selectors.joinToString(", ") { it.replace("'", "\\'") }
            val cssScript = """
                (function() {
                    var style = document.getElementById('slate-cosmetic-filter');
                    if (!style) {
                        style = document.createElement('style');
                        style.id = 'slate-cosmetic-filter';
                        (document.head || document.documentElement).appendChild(style);
                    }
                    style.textContent = '$joined { display: none !important; visibility: hidden !important; }';
                })();
            """.trimIndent()
            view.evaluateJavascript(cssScript, null)
        }

        val mediaObserverScript = """
            (function() {
                if (window.__slateMediaObserverAttached) return;
                window.__slateMediaObserverAttached = true;
                function reportUrl(src, mime) {
                    if (!src || (src.indexOf('http://') !== 0 && src.indexOf('https://') !== 0)) return;
                    if (window.SlateMediaBridge && window.SlateMediaBridge.onStreamFound) {
                        window.SlateMediaBridge.onStreamFound(src, mime || '', document.title || '');
                    }
                }
                function scan() {
                    var videos = document.querySelectorAll('video, source');
                    for (var i = 0; i < videos.length; i++) {
                        var el = videos[i];
                        var src = el.currentSrc || el.src || el.getAttribute('src');
                        var type = el.type || el.getAttribute('type') || '';
                        reportUrl(src, type);
                    }
                }
                scan();
                var obs = new MutationObserver(function() { scan(); });
                obs.observe(document.documentElement || document.body, { childList: true, subtree: true, attributes: true, attributeFilter: ['src'] });
            })();
        """.trimIndent()
        view.evaluateJavascript(mediaObserverScript, null)
    }

    private fun enqueueSandboxDownload(
        downloadUrl: String,
        fileName: String,
        userAgent: String?,
        reportedLength: Long,
    ) {
        val dir = File(context.filesDir, SANDBOX_DOWNLOADS_DIR).apply { mkdirs() }
        val targetFile = File(dir, fileName)
        callbacks.onDownloadStarted(fileName, downloadUrl, reportedLength.coerceAtLeast(0L))

        scope.launch {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 20_000
                    if (!userAgent.isNullOrBlank()) {
                        setRequestProperty("User-Agent", userAgent)
                    }
                    connect()
                }
                val total = connection.contentLengthLong.takeIf { it > 0L } ?: reportedLength.coerceAtLeast(0L)
                var downloaded = 0L
                val buffer = ByteArray(8 * 1024)
                connection.inputStream.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            withContext(Dispatchers.Main) {
                                callbacks.onDownloadProgress(fileName, downloaded, total, false)
                            }
                        }
                    }
                }
                withContext(Dispatchers.Main) {
                    callbacks.onDownloadProgress(fileName, downloaded, total.coerceAtLeast(downloaded), true)
                }
            } catch (_: Exception) {
                if (targetFile.exists()) targetFile.delete()
            } finally {
                connection?.disconnect()
            }
        }
    }

    private inner class MediaSnifferBridge {
        @JavascriptInterface
        fun onStreamFound(streamUrl: String, mimeType: String, pageTitle: String) {
            val protocol = classifyMediaStream(streamUrl, mimeType.ifBlank { null })
            if (protocol == StreamProtocol.UNKNOWN) return
            val headers = normalizePlaybackHeaders(
                rawHeaders = mapOf(
                    "Referer" to currentPageUrl,
                    "Origin" to (extractOrigin(currentPageUrl) ?: ""),
                    "User-Agent" to MOBILE_USER_AGENT,
                ),
                sourcePageUrl = currentPageUrl,
                streamUrl = streamUrl,
            )
            val media = DetectedMedia(
                id = UUID.nameUUIDFromBytes(streamUrl.toByteArray()).toString(),
                streamUrl = streamUrl,
                sourcePageUrl = currentPageUrl,
                title = pageTitle.ifBlank { "Stream (${protocol.name})" },
                mimeType = mimeType.ifBlank { null },
                protocol = protocol,
                headers = headers,
                detectedAtEpochMs = System.currentTimeMillis(),
            )
            webView?.post { callbacks.onMediaDetected(media) }
        }
    }

    private inner class SlateWebViewClient : WebViewClient() {

        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
            super.onPageStarted(view, url, favicon)
            if (!url.isNullOrBlank()) {
                currentPageUrl = url
                callbacks.onPageStarted(url)
            }
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            super.onPageFinished(view, url)
            val resolvedUrl = url ?: currentPageUrl
            currentPageUrl = resolvedUrl
            if (view != null && resolvedUrl.startsWith("http")) {
                injectCosmeticCssAndMediaObserver(view, resolvedUrl)
            }
            callbacks.onPageFinished(
                resolvedUrl,
                view?.title.orEmpty(),
                view?.canGoBack() == true,
                view?.canGoForward() == true,
            )
        }

        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
            val targetUrl = request?.url?.toString() ?: return false
            val decision = evaluateNetworkRequest(
                reqUrl = targetUrl,
                pageUrl = currentPageUrl,
                resourceType = ResourceType.DOCUMENT,
                isNewTab = false,
                blocker = callbacks.getBlockerState(),
                antiRedirectEnabled = callbacks.isAntiRedirectEnabled(),
                activeRules = callbacks.getActiveRules(),
            )
            if (decision.action == BlockDecisionType.BLOCK) {
                callbacks.onRequestBlocked(decision.reason)
                return true
            }
            if (callbacks.getPreferences().forceHttps && targetUrl.startsWith("http://")) {
                val upgraded = "https://" + targetUrl.substring(7)
                view?.loadUrl(upgraded)
                return true
            }
            return !(targetUrl.startsWith("https://") || targetUrl.startsWith("http://"))
        }

        override fun shouldInterceptRequest(
            view: WebView?,
            request: WebResourceRequest?,
        ): WebResourceResponse? {
            if (request == null) return null
            val reqUrl = request.url?.toString() ?: return null
            val resType = guessResourceType(reqUrl, request.requestHeaders["Accept"])

            val decision = evaluateNetworkRequest(
                reqUrl = reqUrl,
                pageUrl = currentPageUrl,
                resourceType = resType,
                isNewTab = false,
                blocker = callbacks.getBlockerState(),
                antiRedirectEnabled = callbacks.isAntiRedirectEnabled(),
                activeRules = callbacks.getActiveRules(),
            )

            if (decision.action == BlockDecisionType.BLOCK) {
                view?.post { callbacks.onRequestBlocked(decision.reason) }
                return WebResourceResponse("text/plain", "UTF-8", ByteArrayInputStream(ByteArray(0)))
            }

            // Network sniffer for HLS/DASH/MP4/WEBM streams
            val protocol = classifyMediaStream(reqUrl, request.requestHeaders["Accept"])
            if (protocol != StreamProtocol.UNKNOWN) {
                val cookieValue = CookieManager.getInstance().getCookie(reqUrl).orEmpty()
                val rawHeaders = request.requestHeaders.toMutableMap().apply {
                    if (cookieValue.isNotBlank()) put("Cookie", cookieValue)
                }
                val safeHeaders = normalizePlaybackHeaders(rawHeaders, currentPageUrl, reqUrl)
                val detected = DetectedMedia(
                    id = UUID.nameUUIDFromBytes(reqUrl.toByteArray()).toString(),
                    streamUrl = reqUrl,
                    sourcePageUrl = currentPageUrl,
                    title = "Stream (${protocol.name})",
                    mimeType = request.requestHeaders["Accept"],
                    protocol = protocol,
                    headers = safeHeaders,
                    detectedAtEpochMs = System.currentTimeMillis(),
                )
                view?.post { callbacks.onMediaDetected(detected) }
            }

            return super.shouldInterceptRequest(view, request)
        }
    }

    private inner class SlateWebChromeClient : WebChromeClient() {
        override fun onProgressChanged(view: WebView?, newProgress: Int) {
            super.onProgressChanged(view, newProgress)
            callbacks.onProgressChanged(newProgress)
        }

        override fun onCreateWindow(
            view: WebView?,
            isDialog: Boolean,
            isUserGesture: Boolean,
            resultMsg: Message?,
        ): Boolean {
            if (callbacks.getPreferences().blockPopups && !isUserGesture) {
                callbacks.onRequestBlocked(BlockReason.REDIRECT_TRAP)
                return false
            }
            val hitTest = view?.hitTestResult
            val candidateUrl = hitTest?.extra ?: return false
            val decision = evaluateNetworkRequest(
                reqUrl = candidateUrl,
                pageUrl = currentPageUrl,
                resourceType = ResourceType.DOCUMENT,
                isNewTab = true,
                blocker = callbacks.getBlockerState(),
                antiRedirectEnabled = callbacks.isAntiRedirectEnabled(),
                activeRules = callbacks.getActiveRules(),
            )
            if (decision.action == BlockDecisionType.BLOCK) {
                callbacks.onRequestBlocked(decision.reason)
                return false
            }
            view.loadUrl(candidateUrl)
            return false
        }
    }

    private fun guessResourceType(url: String, acceptHeader: String?): ResourceType {
        val path = url.substringBefore('?').lowercase()
        val accept = acceptHeader?.lowercase().orEmpty()
        return when {
            path.endsWith(".js") || accept.contains("javascript") -> ResourceType.SCRIPT
            path.endsWith(".css") || accept.contains("text/css") -> ResourceType.STYLESHEET
            path.endsWith(".png") || path.endsWith(".jpg") || path.endsWith(".jpeg") ||
                path.endsWith(".webp") || path.endsWith(".svg") || accept.contains("image/") -> ResourceType.IMAGE
            path.endsWith(".m3u8") || path.endsWith(".mpd") || path.endsWith(".mp4") ||
                path.endsWith(".webm") || accept.contains("video/") || accept.contains("audio/") -> ResourceType.MEDIA
            url.startsWith("ws://") || url.startsWith("wss://") -> ResourceType.WEBSOCKET
            accept.contains("json") -> ResourceType.XHR
            else -> ResourceType.OTHER
        }
    }

    private fun extractOrigin(url: String): String? {
        return try {
            val uri = Uri.parse(url)
            val scheme = uri.scheme ?: return null
            val host = uri.host ?: return null
            "$scheme://$host"
        } catch (_: Exception) {
            null
        }
    }

    private fun deriveSafeFileName(url: String, contentDisposition: String?): String {
        val fromHeader = contentDisposition
            ?.substringAfter("filename=", "")
            ?.trim('"', '\'', ' ')
            ?.takeIf { it.isNotBlank() }
        val fromUrl = Uri.parse(url).lastPathSegment?.takeIf { it.isNotBlank() }
        val raw = fromHeader ?: fromUrl ?: "download_${System.currentTimeMillis()}"
        return raw.replace(Regex("""[^a-zA-Z0-9._-]"""), "_").take(100)
    }
}
