package com.fourdevs.scanvault.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.fourdevs.scanvault.ui.screens.DocumentsScreen
import com.fourdevs.scanvault.ui.screens.HomeScreen
import com.fourdevs.scanvault.ui.screens.ProfileScreen
import com.fourdevs.scanvault.ui.screens.ScannerScreen
import com.fourdevs.scanvault.viewmodel.DocumentsViewModel
import com.fourdevs.scanvault.viewmodel.HomeViewModel
import com.fourdevs.scanvault.viewmodel.ProfileViewModel
import com.fourdevs.scanvault.viewmodel.ScannerViewModel

@Composable
fun ScanVaultNavHost() {
    val navController = rememberNavController()
    val entry = navController.currentBackStackEntryAsState().value

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                bottomNavItems.forEach { destination ->
                    NavigationBarItem(
                        selected = entry?.destination?.route == destination.route,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(destination.icon, destination.title) },
                        label = { Text(destination.title) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = NavDestination.Home.route,
            modifier = Modifier.fillMaxSize(),
        ) {
            composable(
                route = NavDestination.Home.route,
                enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(300)) },
                exitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(300)) },
            ) {
                HomeScreen(padding, hiltViewModel<HomeViewModel>())
            }
            composable(route = NavDestination.Scanner.route) {
                ScannerScreen(padding, hiltViewModel<ScannerViewModel>())
            }
            composable(route = NavDestination.Documents.route) {
                DocumentsScreen(padding, hiltViewModel<DocumentsViewModel>())
            }
            composable(route = NavDestination.Profile.route) {
                ProfileScreen(padding, hiltViewModel<ProfileViewModel>())
            }
        }
    }
}
