package com.fourdevs.scanvault.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

sealed class NavDestination(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    data object Home : NavDestination("home", "Home", Icons.Default.Home)
    data object Scanner : NavDestination("scanner", "Scan", Icons.Default.QrCodeScanner)
    data object Documents : NavDestination("documents", "Docs", Icons.Default.Description)
    data object Trash : NavDestination("trash", "Trash", Icons.Default.Delete)
    data object Profile : NavDestination("profile", "Profile", Icons.Default.Person)
}

val bottomNavItems = listOf(
    NavDestination.Home,
    NavDestination.Scanner,
    NavDestination.Documents,
    NavDestination.Profile
)