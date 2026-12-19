package com.slatecalc.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.ui.graphics.vector.ImageVector
import com.slatecalc.app.R
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppDestination {
    @Serializable
    data object Calculator : AppDestination

    @Serializable
    data object Browse : AppDestination

    @Serializable
    data object Tabs : AppDestination

    @Serializable
    data object Bookmarks : AppDestination

    @Serializable
    data object Shield : AppDestination

    @Serializable
    data object Downloads : AppDestination

    @Serializable
    data object History : AppDestination

    @Serializable
    data object Settings : AppDestination

    @Serializable
    data object PlayerFullscreen : AppDestination
}

enum class BottomNavTab(
    val destination: AppDestination,
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    BROWSE(
        destination = AppDestination.Browse,
        labelRes = R.string.nav_browse,
        selectedIcon = Icons.Rounded.Public,
        unselectedIcon = Icons.Outlined.Public,
        testTag = "bottom_nav_browse",
    ),
    BOOKMARKS(
        destination = AppDestination.Bookmarks,
        labelRes = R.string.nav_bookmarks,
        selectedIcon = Icons.Rounded.Bookmarks,
        unselectedIcon = Icons.Outlined.Bookmarks,
        testTag = "bottom_nav_bookmarks",
    ),
    SHIELD(
        destination = AppDestination.Shield,
        labelRes = R.string.nav_shield,
        selectedIcon = Icons.Rounded.Shield,
        unselectedIcon = Icons.Outlined.Shield,
        testTag = "bottom_nav_shield",
    ),
    DOWNLOADS(
        destination = AppDestination.Downloads,
        labelRes = R.string.nav_downloads,
        selectedIcon = Icons.Rounded.Download,
        unselectedIcon = Icons.Outlined.Download,
        testTag = "bottom_nav_downloads",
    ),
}
