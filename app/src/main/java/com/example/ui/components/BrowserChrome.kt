package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.BrowserUiState
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandIndigo

@Composable
fun SoftwareRiderTopBar(
    uiState: BrowserUiState,
    onToggleBookmark: () -> Unit,
    onShare: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onCopyLink: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onClearCache: () -> Unit,
    onOpenSaved: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val animatedProgress by animateFloatAsState(
        targetValue = (uiState.progress / 100f).coerceIn(0.05f, 1f),
        animationSpec = spring(),
        label = "load_progress",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(BrandIndigo, BrandCyan)
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "S",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        ),
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = uiState.pageTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("top_bar_title"),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (uiState.isSecure) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = stringResource(
                                if (uiState.isSecure) R.string.cd_secure_connection else R.string.cd_insecure_connection
                            ),
                            modifier = Modifier.size(12.dp),
                            tint = if (uiState.isSecure) BrandEmerald else MaterialTheme.colorScheme.error,
                        )
                        Text(
                            text = uiState.displayHost,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.testTag("bookmark_toggle_button"),
                ) {
                    Icon(
                        imageVector = if (uiState.isCurrentBookmarked) {
                            Icons.Rounded.Bookmark
                        } else {
                            Icons.Outlined.BookmarkAdd
                        },
                        contentDescription = stringResource(
                            if (uiState.isCurrentBookmarked) R.string.action_bookmark_remove else R.string.action_bookmark_add
                        ),
                        tint = if (uiState.isCurrentBookmarked) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }

                IconButton(
                    onClick = onShare,
                    modifier = Modifier.testTag("share_page_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = stringResource(R.string.action_share),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("more_options_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.action_more_options),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_open_browser)) },
                            leadingIcon = {
                                Icon(Icons.Rounded.OpenInBrowser, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onOpenInBrowser()
                            },
                            modifier = Modifier.testTag("menu_open_browser"),
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_copy_link)) },
                            leadingIcon = {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onCopyLink()
                            },
                            modifier = Modifier.testTag("menu_copy_link"),
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_view_saved)) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Bookmarks, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onOpenSaved()
                            },
                            modifier = Modifier.testTag("menu_saved_pages"),
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(
                                        if (uiState.isDesktopMode) R.string.action_mobile_view else R.string.action_desktop_view
                                    )
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    if (uiState.isDesktopMode) Icons.Rounded.PhoneAndroid else Icons.Rounded.DesktopWindows,
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onToggleDesktopMode()
                            },
                            modifier = Modifier.testTag("menu_toggle_view_mode"),
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_clear_cache)) },
                            leadingIcon = {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onClearCache()
                            },
                            modifier = Modifier.testTag("menu_clear_cache"),
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
            ) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    thickness = 0.75.dp,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.isLoading && uiState.pageError == null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    )
                }
            }
        }
    }
}

@Composable
fun SoftwareRiderBottomBar(
    uiState: BrowserUiState,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onSaved: () -> Unit,
    onReloadOrStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                thickness = 0.75.dp,
            )
            NavigationBar(
                modifier = Modifier.height(64.dp),
                containerColor = Color.Transparent,
                tonalElevation = 0.dp,
                windowInsets = WindowInsets(0, 0, 0, 0),
            ) {
                val itemColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    disabledIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f),
                    disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f),
                )

                NavigationBarItem(
                    selected = false,
                    enabled = uiState.canGoBack,
                    onClick = onBack,
                    icon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.nav_back),
                        )
                    },
                    label = { Text(stringResource(R.string.nav_back), maxLines = 1) },
                    colors = itemColors,
                    modifier = Modifier.testTag("nav_back_button"),
                )

                NavigationBarItem(
                    selected = false,
                    enabled = uiState.canGoForward,
                    onClick = onForward,
                    icon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = stringResource(R.string.nav_forward),
                        )
                    },
                    label = { Text(stringResource(R.string.nav_forward), maxLines = 1) },
                    colors = itemColors,
                    modifier = Modifier.testTag("nav_forward_button"),
                )

                NavigationBarItem(
                    selected = uiState.isHomeUrl,
                    onClick = onHome,
                    icon = {
                        Icon(
                            imageVector = if (uiState.isHomeUrl) Icons.Rounded.Home else Icons.Outlined.Home,
                            contentDescription = stringResource(R.string.nav_home),
                        )
                    },
                    label = { Text(stringResource(R.string.nav_home), maxLines = 1) },
                    colors = itemColors,
                    modifier = Modifier.testTag("nav_home_button"),
                )

                NavigationBarItem(
                    selected = uiState.isBookmarksSheetOpen,
                    onClick = onSaved,
                    icon = {
                        BadgedBox(
                            badge = {
                                if (uiState.bookmarks.isNotEmpty()) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = Color.White,
                                    ) {
                                        Text(
                                            text = uiState.bookmarks.size.coerceAtMost(99).toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (uiState.isBookmarksSheetOpen) {
                                    Icons.Rounded.Bookmarks
                                } else {
                                    Icons.Outlined.Bookmarks
                                },
                                contentDescription = stringResource(R.string.nav_saved),
                            )
                        }
                    },
                    label = { Text(stringResource(R.string.nav_saved), maxLines = 1) },
                    colors = itemColors,
                    modifier = Modifier.testTag("nav_saved_button"),
                )

                NavigationBarItem(
                    selected = false,
                    onClick = onReloadOrStop,
                    icon = {
                        Icon(
                            imageVector = if (uiState.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                            contentDescription = stringResource(
                                if (uiState.isLoading) R.string.nav_stop else R.string.nav_reload
                            ),
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(
                                if (uiState.isLoading) R.string.nav_stop else R.string.nav_reload
                            ),
                            maxLines = 1,
                        )
                    },
                    colors = itemColors,
                    modifier = Modifier.testTag("nav_reload_button"),
                )
            }
        }
    }
}

@Composable
fun SoftwareRiderNavigationRail(
    uiState: BrowserUiState,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onSaved: () -> Unit,
    onReloadOrStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val itemColors = NavigationRailItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f),
        disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f),
    )

    NavigationRail(
        modifier = modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding(),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        NavigationRailItem(
            selected = uiState.isHomeUrl,
            onClick = onHome,
            icon = {
                Icon(
                    imageVector = if (uiState.isHomeUrl) Icons.Rounded.Home else Icons.Outlined.Home,
                    contentDescription = stringResource(R.string.nav_home),
                )
            },
            label = { Text(stringResource(R.string.nav_home)) },
            colors = itemColors,
        )
        NavigationRailItem(
            selected = false,
            enabled = uiState.canGoBack,
            onClick = onBack,
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.nav_back),
                )
            },
            label = { Text(stringResource(R.string.nav_back)) },
            colors = itemColors,
        )
        NavigationRailItem(
            selected = false,
            enabled = uiState.canGoForward,
            onClick = onForward,
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = stringResource(R.string.nav_forward),
                )
            },
            label = { Text(stringResource(R.string.nav_forward)) },
            colors = itemColors,
        )
        NavigationRailItem(
            selected = uiState.isBookmarksSheetOpen,
            onClick = onSaved,
            icon = {
                BadgedBox(
                    badge = {
                        if (uiState.bookmarks.isNotEmpty()) {
                            Badge {
                                Text(uiState.bookmarks.size.coerceAtMost(99).toString())
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (uiState.isBookmarksSheetOpen) {
                            Icons.Rounded.Bookmarks
                        } else {
                            Icons.Outlined.Bookmarks
                        },
                        contentDescription = stringResource(R.string.nav_saved),
                    )
                }
            },
            label = { Text(stringResource(R.string.nav_saved)) },
            colors = itemColors,
        )
        Spacer(modifier = Modifier.weight(1f))
        NavigationRailItem(
            selected = false,
            onClick = onReloadOrStop,
            icon = {
                Icon(
                    imageVector = if (uiState.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                    contentDescription = stringResource(
                        if (uiState.isLoading) R.string.nav_stop else R.string.nav_reload
                    ),
                )
            },
            label = {
                Text(
                    stringResource(if (uiState.isLoading) R.string.nav_stop else R.string.nav_reload)
                )
            },
            colors = itemColors,
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
fun PullToRefreshPill(
    pullProgress: Float,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = pullProgress > 0.15f,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        val ready = pullProgress >= 0.95f
        Surface(
            shape = CircleShape,
            color = if (ready) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 6.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = if (ready) Color.White else MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.msg_pull_to_refresh),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (ready) Color.White else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
