package com.allstarz.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.allstarz.app.core.design.AllStarzTheme
import com.allstarz.app.ui.core.AllStarzCoreViewModel
import com.allstarz.app.ui.navigation.AllStarzRootShell

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            val viewModel: AllStarzCoreViewModel = viewModel()
            val state by viewModel.uiState.collectAsState()

            AllStarzTheme(
                colorTheme = state.colorTheme,
                darkMode = state.darkMode,
                uiStyle = state.uiStyle
            ) {
                AllStarzRootShell(
                    state = state,
                    viewModel = viewModel
                )
            }
        }
    }
}
