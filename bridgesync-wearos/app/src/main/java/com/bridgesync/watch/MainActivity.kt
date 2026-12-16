package com.bridgesync.watch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.bridgesync.watch.presentation.navigation.BridgeSyncNavHost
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
        BridgeSyncNavHost(navController = navController)
    }
}
