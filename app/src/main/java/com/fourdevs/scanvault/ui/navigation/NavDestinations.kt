package com.fourdevs.scanvault.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.ui.graphics.vector.ImageVector

sealed class NavDestination(val route: String, val title: String, val icon: ImageVector) {
    data object Home : NavDestination("home", "Home", Icons.Default.Home)
    data object Scanner : NavDestination("scanner", "Scanner", Icons.Default.QrCodeScanner)
    data object Documents : NavDestination("documents", "Documents", Icons.Default.Description)
    data object Profile : NavDestination("profile", "Profile", Icons.Default.Person)
}

val bottomNavItems = listOf(
    NavDestination.Home,
    NavDestination.Scanner,
    NavDestination.Documents,
    NavDestination.Profile,
)
