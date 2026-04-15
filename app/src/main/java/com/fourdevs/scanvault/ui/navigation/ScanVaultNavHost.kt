package com.fourdevs.scanvault.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.fourdevs.scanvault.ui.screens.*

@Composable
fun ScanVaultNavHost() {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar(tonalElevation = 10.dp) {
                bottomNavItems.forEach { destination ->
                    NavigationBarItem(
                        selected = entry?.destination?.route == destination.route,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                restoreState = true
                                launchSingleTop = true
                            }
                        },
                        icon = { Icon(destination.icon, destination.title) },
                        label = { Text(destination.title) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = NavDestination.Home.route,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(
                NavDestination.Home.route,
                enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(300)) },
                exitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(300)) }
            ) {
                HomeScreen(paddingValues = innerPadding)
            }
            composable(NavDestination.Scanner.route) {
                ScannerScreen(paddingValues = innerPadding)
            }
            composable(NavDestination.Documents.route) {
                DocumentsScreen(paddingValues = innerPadding)
            }
            composable(NavDestination.Profile.route) {
                ProfileScreen(paddingValues = innerPadding)
            }
            composable(NavDestination.Trash.route) {
                TrashScreen(paddingValues = innerPadding)
            }
        }
    }
}