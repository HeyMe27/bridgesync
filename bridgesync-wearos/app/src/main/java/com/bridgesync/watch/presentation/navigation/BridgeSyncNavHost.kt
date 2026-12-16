package com.bridgesync.watch.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import com.bridgesync.watch.presentation.screens.*

/**
 * Navigation host for BridgeSync
 */
@Composable
fun BridgeSyncNavHost(
    navController: NavHostController,
    startDestination: String = NavDestination.Home.route
) {
    SwipeDismissableNavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(NavDestination.Home.route) {
            HomeScreen(
                onNavigateToConnection = {
                    navController.navigate(NavDestination.Connection.route)
                },
                onNavigateToNotifications = {
                    navController.navigate(NavDestination.Notifications.route)
                },
                onNavigateToMedia = {
                    navController.navigate(NavDestination.Media.route)
                },
                onNavigateToHealth = {
                    navController.navigate(NavDestination.Health.route)
                },
                onNavigateToSettings = {
                    navController.navigate(NavDestination.Settings.route)
                },
                onNavigateToControl = {
                    navController.navigate(NavDestination.Control.route)
                },
                onNavigateToRemote = {
                    navController.navigate(NavDestination.Remote.route)
                },
                onNavigateToNavigation = {
                    navController.navigate(NavDestination.Navigation.route)
                }
            )
        }

        composable(NavDestination.Connection.route) {
            ConnectionScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(NavDestination.Notifications.route) {
            NotificationScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(NavDestination.Media.route) {
            MediaScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(NavDestination.Health.route) {
            HealthScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(NavDestination.Settings.route) {
            SettingsScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // ========================================
        // New Feature Modules
        // ========================================

        // BridgeControl Dashboard
        composable(NavDestination.Control.route) {
            ControlScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // BridgeRemote Home (Camera & Music selection)
        composable(NavDestination.Remote.route) {
            RemoteHomeScreen(
                onNavigateToCamera = {
                    navController.navigate(NavDestination.CameraRemote.route)
                },
                onNavigateToMusic = {
                    navController.navigate(NavDestination.MusicRemote.route)
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // Camera Remote
        composable(NavDestination.CameraRemote.route) {
            CameraRemoteScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // Music Remote
        composable(NavDestination.MusicRemote.route) {
            MusicRemoteScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // BridgeMaps Navigation
        composable(NavDestination.Navigation.route) {
            NavigationScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
