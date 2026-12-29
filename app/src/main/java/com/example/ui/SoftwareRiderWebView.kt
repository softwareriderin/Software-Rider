package com.example.ui

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Message
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Stable
import com.example.R

private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

@Stable
class WebViewController {
    var webView: WebView? = null
        internal set

    private var mobileUserAgent: String = ""

    fun configureUserAgent(view: WebView, isDesktopMode: Boolean) {
        if (mobileUserAgent.isEmpty()) {
            mobileUserAgent = view.settings.userAgentString + " SoftwareRiderApp/1.0"
        }
        view.settings.apply {
            userAgentString = if (isDesktopMode) DESKTOP_USER_AGENT else mobileUserAgent
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = true
            displayZoomControls = false
            setSupportZoom(true)
        }
    }

    fun goBack() {
        webView?.let { if (it.canGoBack()) it.goBack() }
    }

    fun goForward() {
        webView?.let { if (it.canGoForward()) it.goForward() }
    }

    fun loadUrl(url: String) {
        webView?.loadUrl(url)
    }

    fun reload() {
        webView?.reload()
    }

    fun stopLoading() {
        webView?.stopLoading()
    }

    fun clearCacheAndReload() {
        webView?.clearCache(true)
        webView?.reload()
    }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
fun createConfiguredWebView(
    context: Context,
    controller: WebViewController,
    isDesktopMode: Boolean,
    initialUrl: String,
    viewModel: BrowserViewModel,
    onRequestFileChooser: (ValueCallback<Array<Uri>>, Boolean) -> Unit,
    onEnterFullscreen: (View, WebChromeClient.CustomViewCallback) -> Unit,
    onExitFullscreen: () -> Unit,
): WebView {
    return WebView(context).apply {
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
        isFocusable = true
        isFocusableInTouchMode = true
        overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS

        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            @Suppress("DEPRECATION")
            databaseEnabled = true
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            allowFileAccess = false
            allowContentAccess = true
            mediaPlaybackRequiresUserGesture = true
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(true)
            textZoom = 100
        }

        controller.configureUserAgent(this, isDesktopMode)

        val targetWebView = this
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(targetWebView, true)
        }

        setOnScrollChangeListener { view, _, scrollY, _, _ ->
            viewModel.onScrollChanged(scrollY <= 0 && !view.canScrollVertically(-1))
        }

        // Non-blocking pull-to-refresh gesture detector: never intercepts clicks or scrolls.
        var downY = 0f
        var trackingPull = false
        val pullThresholdPx = 180f * resources.displayMetrics.density / 2f
        setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downY = event.rawY
                    trackingPull = view.scrollY <= 0 && !view.canScrollVertically(-1)
                }
                MotionEvent.ACTION_MOVE -> {
                    if (trackingPull) {
                        val delta = event.rawY - downY
                        if (delta > 16f && view.scrollY <= 0) {
                            viewModel.onPullProgressChanged((delta / pullThresholdPx).coerceAtMost(1.2f))
                        } else if (delta < -8f || view.scrollY > 0) {
                            trackingPull = false
                            viewModel.onPullProgressChanged(0f)
                        }
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (trackingPull) {
                        val shouldReload = (event.rawY - downY) >= pullThresholdPx &&
                            view.scrollY <= 0 &&
                            !viewModel.uiState.value.isLoading
                        viewModel.onPullProgressChanged(0f)
                        trackingPull = false
                        if (shouldReload) {
                            viewModel.clearErrorForReload()
                            reload()
                        }
                    }
                }
            }
            false
        }

        setDownloadListener { url, _, _, _, _ ->
            val opened = openExternalUri(context, Uri.parse(url))
            viewModel.emitMessage(
                if (opened) R.string.msg_downloading_in_browser else R.string.msg_no_app_for_link
            )
        }

        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest,
            ): Boolean {
                val uri = request.url ?: return false
                return handleUriNavigation(context, uri, viewModel)
            }

            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                if (!url.isNullOrBlank()) {
                    viewModel.onPageStarted(url, view.canGoBack(), view.canGoForward())
                }
            }

            override fun onPageFinished(view: WebView, url: String?) {
                super.onPageFinished(view, url)
                CookieManager.getInstance().flush()
                if (!url.isNullOrBlank()) {
                    viewModel.onPageFinished(
                        url = url,
                        title = view.title,
                        canGoBack = view.canGoBack(),
                        canGoForward = view.canGoForward(),
                    )
                }
            }

            override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                super.doUpdateVisitedHistory(view, url, isReload)
                viewModel.onHistoryChanged(view.canGoBack(), view.canGoForward(), url)
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError,
            ) {
                super.onReceivedError(view, request, error)
                if (request.isForMainFrame) {
                    viewModel.onPageError(
                        description = error.description?.toString().orEmpty(),
                        code = error.errorCode.toString(),
                    )
                }
            }

            override fun onReceivedHttpError(
                view: WebView,
                request: WebResourceRequest,
                errorResponse: WebResourceResponse,
            ) {
                super.onReceivedHttpError(view, request, errorResponse)
                if (request.isForMainFrame && errorResponse.statusCode >= 500) {
                    viewModel.onPageError(
                        description = errorResponse.reasonPhrase.orEmpty(),
                        code = "HTTP ${errorResponse.statusCode}",
                    )
                }
            }

            override fun onReceivedSslError(
                view: WebView,
                handler: SslErrorHandler,
                error: SslError,
            ) {
                handler.cancel()
                viewModel.emitMessage(R.string.msg_ssl_blocked)
                viewModel.onPageError(
                    description = "Untrusted SSL certificate",
                    code = "SSL ${error.primaryError}",
                )
            }
        }

        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                super.onProgressChanged(view, newProgress)
                viewModel.onProgressChanged(newProgress)
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                super.onReceivedTitle(view, title)
                viewModel.onTitleChanged(title)
            }

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>,
                fileChooserParams: FileChooserParams,
            ): Boolean {
                val allowMultiple = fileChooserParams.mode == FileChooserParams.MODE_OPEN_MULTIPLE
                onRequestFileChooser(filePathCallback, allowMultiple)
                return true
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?,
            ): Boolean {
                val href = view?.hitTestResult?.extra
                if (!href.isNullOrBlank()) {
                    val uri = Uri.parse(href)
                    if (isSoftwareRiderHost(uri)) {
                        view.loadUrl(href)
                    } else {
                        openExternalUri(context, uri)
                    }
                    return true
                }
                return false
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (view != null && callback != null) {
                    viewModel.onFullscreenChanged(true)
                    onEnterFullscreen(view, callback)
                }
            }

            override fun onHideCustomView() {
                viewModel.onFullscreenChanged(false)
                onExitFullscreen()
            }
        }

        controller.webView = this
        loadUrl(initialUrl)
    }
}

fun isSoftwareRiderHost(uri: Uri): Boolean {
    val host = uri.host?.lowercase() ?: return false
    return host == SITE_HOST || host.endsWith(".$SITE_HOST")
}

private fun handleUriNavigation(
    context: Context,
    uri: Uri,
    viewModel: BrowserViewModel,
): Boolean {
    val scheme = uri.scheme?.lowercase().orEmpty()
    if (scheme == "http" || scheme == "https") {
        if (isSoftwareRiderHost(uri)) {
            return false // Load inside WebView
        }
        val opened = openExternalUri(context, uri)
        if (!opened) {
            viewModel.emitMessage(R.string.msg_no_app_for_link)
        }
        return true
    }

    val handled = openExternalUri(context, uri)
    if (!handled) {
        viewModel.emitMessage(R.string.msg_no_app_for_link)
    }
    return true
}

fun openExternalUri(context: Context, uri: Uri): Boolean {
    return try {
        val intent = if (uri.scheme.equals("intent", ignoreCase = true)) {
            Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME)
        } else {
            Intent(Intent.ACTION_VIEW, uri)
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: Exception) {
        false
    }
}
