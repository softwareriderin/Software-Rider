package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.components.ErrorOverlayView
import com.example.ui.components.PullToRefreshPill
import com.example.ui.components.SavedPagesSheet
import com.example.ui.components.SoftwareRiderBottomBar
import com.example.ui.components.SoftwareRiderNavigationRail
import com.example.ui.components.SoftwareRiderTopBar
import com.example.ui.components.SplashOverlay

@Composable
fun SoftwareRiderApp(
    initialUrl: String = HOME_URL,
    viewModel: BrowserViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val webViewController = remember { WebViewController() }

    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customFullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    val singleFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        pendingFileCallback?.onReceiveValue(if (uri != null) arrayOf(uri) else null)
        pendingFileCallback = null
    }

    val multiFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        pendingFileCallback?.onReceiveValue(if (uris.isNotEmpty()) uris.toTypedArray() else null)
        pendingFileCallback = null
    }

    // Handle deep links when Activity receives a new intent
    LaunchedEffect(initialUrl) {
        if (initialUrl.isNotBlank() && webViewController.webView != null) {
            val current = webViewController.webView?.url
            if (current != initialUrl) {
                viewModel.clearErrorForReload()
                webViewController.loadUrl(initialUrl)
            }
        }
    }

    // Apply mobile/desktop mode dynamically when toggled
    LaunchedEffect(uiState.isDesktopMode) {
        webViewController.webView?.let { wv ->
            val previousUrl = wv.url
            webViewController.configureUserAgent(wv, uiState.isDesktopMode)
            if (!previousUrl.isNullOrBlank() && uiState.progress == 100) {
                viewModel.clearErrorForReload()
                wv.reload()
            }
        }
    }

    // Observe one-shot messages and reconnection reloads
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is BrowserEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(
                        message = context.getString(event.messageRes),
                        duration = SnackbarDuration.Short,
                    )
                }
                BrowserEvent.ReloadAfterReconnect -> {
                    viewModel.clearErrorForReload()
                    val activeUrl = webViewController.webView?.url
                    if (activeUrl.isNullOrBlank()) {
                        webViewController.loadUrl(initialUrl.ifBlank { HOME_URL })
                    } else {
                        webViewController.reload()
                    }
                }
            }
        }
    }

    // Keep WebView lifecycle synced with Compose LifecycleOwner
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> webViewController.webView?.onResume()
                Lifecycle.Event.ON_PAUSE -> webViewController.webView?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = null
            webViewController.webView?.destroy()
            webViewController.webView = null
        }
    }

    // Back gesture exits fullscreen video first, then navigates WebView history
    BackHandler(enabled = uiState.hasCustomFullscreenView || uiState.canGoBack) {
        if (uiState.hasCustomFullscreenView) {
            customFullscreenCallback?.onCustomViewHidden()
            customFullscreenView = null
            customFullscreenCallback = null
            viewModel.onFullscreenChanged(false)
        } else {
            webViewController.goBack()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 840.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavigationRail) {
                    SoftwareRiderNavigationRail(
                        uiState = uiState,
                        onBack = { webViewController.goBack() },
                        onForward = { webViewController.goForward() },
                        onHome = {
                            viewModel.clearErrorForReload()
                            webViewController.loadUrl(HOME_URL)
                        },
                        onSaved = { viewModel.setBookmarksSheetOpen(true) },
                        onReloadOrStop = {
                            if (uiState.isLoading) {
                                webViewController.stopLoading()
                            } else {
                                viewModel.clearErrorForReload()
                                webViewController.reload()
                            }
                        },
                    )
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        SoftwareRiderTopBar(
                            uiState = uiState,
                            onToggleBookmark = { viewModel.toggleCurrentBookmark() },
                            onShare = { sharePage(context, uiState.pageTitle, uiState.currentUrl) },
                            onOpenInBrowser = {
                                val opened = openExternalUri(context, Uri.parse(uiState.currentUrl))
                                if (!opened) viewModel.emitMessage(R.string.msg_no_app_for_link)
                            },
                            onCopyLink = {
                                copyLinkToClipboard(context, uiState.currentUrl)
                                viewModel.emitMessage(R.string.msg_link_copied)
                            },
                            onToggleDesktopMode = { viewModel.toggleDesktopMode() },
                            onClearCache = {
                                viewModel.clearErrorForReload()
                                webViewController.clearCacheAndReload()
                                viewModel.emitMessage(R.string.msg_cache_cleared)
                            },
                            onOpenSaved = { viewModel.setBookmarksSheetOpen(true) },
                        )
                    },
                    bottomBar = {
                        if (!useNavigationRail) {
                            SoftwareRiderBottomBar(
                                uiState = uiState,
                                onBack = { webViewController.goBack() },
                                onForward = { webViewController.goForward() },
                                onHome = {
                                    viewModel.clearErrorForReload()
                                    webViewController.loadUrl(HOME_URL)
                                },
                                onSaved = { viewModel.setBookmarksSheetOpen(true) },
                                onReloadOrStop = {
                                    if (uiState.isLoading) {
                                        webViewController.stopLoading()
                                    } else {
                                        viewModel.clearErrorForReload()
                                        webViewController.reload()
                                    }
                                },
                            )
                        }
                    },
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .imePadding()
                    ) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                createConfiguredWebView(
                                    context = ctx,
                                    controller = webViewController,
                                    isDesktopMode = uiState.isDesktopMode,
                                    initialUrl = initialUrl,
                                    viewModel = viewModel,
                                    onRequestFileChooser = { callback, allowMultiple ->
                                        pendingFileCallback?.onReceiveValue(null)
                                        pendingFileCallback = callback
                                        if (allowMultiple) {
                                            multiFilePicker.launch("*/*")
                                        } else {
                                            singleFilePicker.launch("*/*")
                                        }
                                    },
                                    onEnterFullscreen = { view, callback ->
                                        customFullscreenView = view
                                        customFullscreenCallback = callback
                                    },
                                    onExitFullscreen = {
                                        customFullscreenView = null
                                        customFullscreenCallback = null
                                    },
                                )
                            },
                        )

                        // Pull-to-refresh floating indicator pill
                        PullToRefreshPill(
                            pullProgress = uiState.pullProgress,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 14.dp),
                        )

                        // Offline / error recovery overlay
                        uiState.pageError?.let { pageError ->
                            ErrorOverlayView(
                                error = pageError,
                                hasSavedBookmarks = uiState.bookmarks.isNotEmpty(),
                                onRetry = {
                                    viewModel.clearErrorForReload()
                                    val activeUrl = webViewController.webView?.url
                                    if (activeUrl.isNullOrBlank()) {
                                        webViewController.loadUrl(initialUrl.ifBlank { HOME_URL })
                                    } else {
                                        webViewController.reload()
                                    }
                                },
                                onOpenSaved = { viewModel.setBookmarksSheetOpen(true) },
                            )
                        }
                    }
                }
            }
        }

        // Fullscreen HTML5 video container when requested by page
        customFullscreenView?.let { fullscreenView ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        FrameLayout(ctx).apply {
                            (fullscreenView.parent as? ViewGroup)?.removeView(fullscreenView)
                            addView(
                                fullscreenView,
                                FrameLayout.LayoutParams(
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                ),
                            )
                        }
                    },
                )
            }
        }

        // Branded first-launch splash overlay (fades away once site begins rendering)
        SplashOverlay(
            visible = uiState.isInitialSplashVisible,
            progress = uiState.progress,
        )

        // Locally saved bookmarks bottom sheet
        if (uiState.isBookmarksSheetOpen) {
            SavedPagesSheet(
                bookmarks = uiState.bookmarks,
                onDismiss = { viewModel.setBookmarksSheetOpen(false) },
                onSelectPage = { url ->
                    viewModel.clearErrorForReload()
                    webViewController.loadUrl(url)
                },
                onDeletePage = { url -> viewModel.removeBookmark(url) },
                onClearAll = { viewModel.clearAllBookmarks() },
            )
        }
    }
}

private fun sharePage(context: Context, title: String, url: String) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, "$title\n$url")
    }
    val chooser = Intent.createChooser(shareIntent, context.getString(R.string.action_share))
    runCatching { context.startActivity(chooser) }
}

private fun copyLinkToClipboard(context: Context, url: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Software Rider URL", url))
}
