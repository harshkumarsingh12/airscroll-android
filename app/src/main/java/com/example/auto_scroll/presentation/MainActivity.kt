package com.example.auto_scroll.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.compose.rememberNavController
import com.example.auto_scroll.presentation.navigation.AppNavHost
import com.example.auto_scroll.presentation.navigation.Routes
import com.example.auto_scroll.ui.theme.AirScrollTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val navTarget = intent?.getStringExtra(EXTRA_NAVIGATE_TO)

        setContent {
            AirScrollTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    val navController = rememberNavController()
                    AppNavHost(navController = navController)

                    // Deep-link from the overlay "settings" button.
                    LaunchedEffect(navTarget) {
                        if (navTarget == NAV_SETTINGS) {
                            navController.navigate(Routes.SETTINGS)
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_NAVIGATE_TO = "extra_navigate_to"
        const val NAV_SETTINGS = "settings"
    }
}
