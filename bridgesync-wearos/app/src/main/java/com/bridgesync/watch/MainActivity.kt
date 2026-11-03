package com.bridgesync.watch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.bridgesync.watch.presentation.screens.ConnectionScreen
import com.bridgesync.watch.presentation.screens.HomeScreen
import com.bridgesync.watch.presentation.screens.SettingsScreen
import com.bridgesync.watch.presentation.theme.BridgeSyncTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Main Activity for BridgeSync Wear OS app
 * 
 * Uses Jetpack Compose for Wear OS with SwipeDismissable navigation.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        setContent {
            BridgeSyncApp()
        }
    }
}

@Composable
fun BridgeSyncApp() {
    BridgeSyncTheme {
        val navController = rememberSwipeDismissableNavController()

        SwipeDismissableNavHost(
            navController = navController,
            startDestination = Screen.Home.route
        ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    onNavigateToConnection = { navController.navigate(Screen.Connection.route) },
                    onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
                )
            }

            composable(Screen.Connection.route) {
                ConnectionScreen(
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable(Screen.Settings.route) {
                SettingsScreen(
                    onBackClick = { navController.popBackStack() }
                )
            }
        }
    }
}

/**
 * Navigation destinations
 */
sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Connection : Screen("connection")
    data object Settings : Screen("settings")
}
