package com.example.ui

import com.example.data.SavedPage

const val HOME_URL = "https://softwarerider.com"
const val SITE_HOST = "softwarerider.com"

sealed interface PageError {
    data object Offline : PageError
    data class LoadFailure(val description: String, val code: String? = null) : PageError
}

data class BrowserUiState(
    val currentUrl: String = HOME_URL,
    val pageTitle: String = "Software Rider",
    val progress: Int = 0,
    val isLoading: Boolean = true,
    val isInitialSplashVisible: Boolean = true,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isDesktopMode: Boolean = false,
    val isOffline: Boolean = false,
    val pageError: PageError? = null,
    val bookmarks: List<SavedPage> = emptyList(),
    val isBookmarksSheetOpen: Boolean = false,
    val isAtTop: Boolean = true,
    val pullProgress: Float = 0f,
    val hasCustomFullscreenView: Boolean = false,
) {
    val isSecure: Boolean
        get() = currentUrl.startsWith("https://", ignoreCase = true)

    val displayHost: String
        get() = runCatching {
            android.net.Uri.parse(currentUrl).host?.removePrefix("www.") ?: SITE_HOST
        }.getOrDefault(SITE_HOST)

    val isHomeUrl: Boolean
        get() {
            val normalized = currentUrl.trim().trimEnd('/').lowercase()
            return normalized == HOME_URL || normalized == "https://www.softwarerider.com"
        }

    val isCurrentBookmarked: Boolean
        get() {
            val target = com.example.data.BookmarkRepository.normalizeUrl(currentUrl)
            return bookmarks.any { com.example.data.BookmarkRepository.normalizeUrl(it.url) == target }
        }
}
