package com.bridgesync.watch.presentation.navigation

/**
 * Navigation destinations for the app
 */
sealed class NavDestination(val route: String) {
    data object Home : NavDestination("home")
    data object Connection : NavDestination("connection")
    data object Notifications : NavDestination("notifications")
    data object Media : NavDestination("media")
    data object Health : NavDestination("health")
    data object Settings : NavDestination("settings")
    
    // New feature modules
    data object Control : NavDestination("control")           // BridgeControl Dashboard
    data object Remote : NavDestination("remote")             // BridgeRemote (Camera & Music)
    data object CameraRemote : NavDestination("camera_remote")
    data object MusicRemote : NavDestination("music_remote")
    data object Navigation : NavDestination("navigation")     // BridgeMaps Turn-by-Turn
}
