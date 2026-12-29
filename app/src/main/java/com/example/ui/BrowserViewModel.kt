package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.BookmarkRepository
import com.example.util.NetworkMonitor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface BrowserEvent {
    data class ShowMessage(val messageRes: Int) : BrowserEvent
    data object ReloadAfterReconnect : BrowserEvent
}

class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val bookmarkRepository = BookmarkRepository(application)
    private val networkMonitor = NetworkMonitor(application)

    private val _uiState = MutableStateFlow(
        BrowserUiState(
            isOffline = !networkMonitor.isCurrentlyConnected(),
            pageError = null,
            isInitialSplashVisible = true,
        )
    )
    val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<BrowserEvent>()
    val events: SharedFlow<BrowserEvent> = _events.asSharedFlow()

    init {
        observeBookmarks()
        observeDesktopMode()
        observeNetwork()
        scheduleSplashSafetyTimeout()
    }

    private fun observeBookmarks() {
        viewModelScope.launch {
            bookmarkRepository.bookmarksFlow.collect { saved ->
                _uiState.update { it.copy(bookmarks = saved) }
            }
        }
    }

    private fun observeDesktopMode() {
        viewModelScope.launch {
            bookmarkRepository.desktopModeFlow.collect { desktopEnabled ->
                _uiState.update { it.copy(isDesktopMode = desktopEnabled) }
            }
        }
    }

    private fun observeNetwork() {
        viewModelScope.launch {
            var previouslyOffline = _uiState.value.isOffline
            networkMonitor.isOnline.collect { online ->
                _uiState.update { state ->
                    state.copy(
                        isOffline = !online,
                        pageError = if (!online && state.isLoading && state.progress < 30) {
                            PageError.Offline
                        } else {
                            state.pageError
                        },
                    )
                }
                if (online && previouslyOffline) {
                    if (_uiState.value.pageError != null) {
                        _events.emit(BrowserEvent.ShowMessage(R.string.msg_back_online))
                        _events.emit(BrowserEvent.ReloadAfterReconnect)
                    }
                }
                previouslyOffline = !online
            }
        }
    }

    private fun scheduleSplashSafetyTimeout() {
        viewModelScope.launch {
            delay(3600L)
            dismissSplash()
        }
    }

    fun dismissSplash() {
        _uiState.update { state ->
            if (state.isInitialSplashVisible) state.copy(isInitialSplashVisible = false) else state
        }
    }

    fun onPageStarted(url: String, canGoBack: Boolean, canGoForward: Boolean) {
        _uiState.update {
            it.copy(
                currentUrl = url,
                isLoading = true,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
                pageError = null,
            )
        }
    }

    fun onPageFinished(url: String, title: String?, canGoBack: Boolean, canGoForward: Boolean) {
        val cleanTitle = title?.takeIf { it.isNotBlank() && !it.startsWith("http") } ?: "Software Rider"
        _uiState.update { state ->
            state.copy(
                currentUrl = url,
                pageTitle = cleanTitle,
                isLoading = false,
                progress = 100,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
                isInitialSplashVisible = false,
            )
        }
    }

    fun onProgressChanged(progress: Int) {
        _uiState.update { state ->
            val shouldHideSplash = state.isInitialSplashVisible && progress >= 75
            state.copy(
                progress = progress.coerceIn(0, 100),
                isLoading = progress < 100,
                isInitialSplashVisible = if (shouldHideSplash) false else state.isInitialSplashVisible,
            )
        }
    }

    fun onTitleChanged(title: String?) {
        if (title.isNullOrBlank() || title.startsWith("http")) return
        _uiState.update { it.copy(pageTitle = title) }
    }

    fun onHistoryChanged(canGoBack: Boolean, canGoForward: Boolean, url: String?) {
        _uiState.update { state ->
            state.copy(
                canGoBack = canGoBack,
                canGoForward = canGoForward,
                currentUrl = if (!url.isNullOrBlank()) url else state.currentUrl,
            )
        }
    }

    fun onPageError(description: String, code: String?) {
        val isOfflineNow = !networkMonitor.isCurrentlyConnected()
        _uiState.update {
            it.copy(
                isLoading = false,
                isOffline = isOfflineNow,
                isInitialSplashVisible = false,
                pageError = if (isOfflineNow) {
                    PageError.Offline
                } else {
                    PageError.LoadFailure(description = description, code = code)
                },
            )
        }
    }

    fun clearErrorForReload() {
        _uiState.update {
            it.copy(
                pageError = null,
                isLoading = true,
                progress = 10,
            )
        }
    }

    fun onScrollChanged(isAtTop: Boolean) {
        _uiState.update { if (it.isAtTop != isAtTop) it.copy(isAtTop = isAtTop) else it }
    }

    fun onPullProgressChanged(progress: Float) {
        _uiState.update { it.copy(pullProgress = progress.coerceIn(0f, 1.2f)) }
    }

    fun onFullscreenChanged(isFullscreen: Boolean) {
        _uiState.update { it.copy(hasCustomFullscreenView = isFullscreen) }
    }

    fun toggleCurrentBookmark() {
        val current = _uiState.value
        viewModelScope.launch {
            val saved = bookmarkRepository.toggleBookmark(
                url = current.currentUrl,
                title = current.pageTitle,
            )
            _events.emit(
                BrowserEvent.ShowMessage(
                    if (saved) R.string.msg_bookmark_saved else R.string.msg_bookmark_removed
                )
            )
        }
    }

    fun removeBookmark(url: String) {
        viewModelScope.launch {
            bookmarkRepository.removeBookmark(url)
        }
    }

    fun clearAllBookmarks() {
        viewModelScope.launch {
            bookmarkRepository.clearAllBookmarks()
        }
    }

    fun setBookmarksSheetOpen(open: Boolean) {
        _uiState.update { it.copy(isBookmarksSheetOpen = open) }
    }

    fun toggleDesktopMode() {
        val nextValue = !_uiState.value.isDesktopMode
        viewModelScope.launch {
            bookmarkRepository.setDesktopMode(nextValue)
            _events.emit(
                BrowserEvent.ShowMessage(
                    if (nextValue) R.string.msg_switched_desktop else R.string.msg_switched_mobile
                )
            )
        }
    }

    fun emitMessage(messageRes: Int) {
        viewModelScope.launch {
            _events.emit(BrowserEvent.ShowMessage(messageRes))
        }
    }
}
