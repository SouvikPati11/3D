package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.AppThemeMode
import com.example.ui.navigation.LudoNavGraph
import com.example.ui.theme.LudoMaster3DTheme
import com.example.viewmodel.LudoViewModel
import com.example.viewmodel.SnakesViewModel

class MainActivity : ComponentActivity() {

    private val ludoViewModel: LudoViewModel by viewModels()
    private val snakesViewModel: SnakesViewModel by viewModels()

    override fun getSystemService(name: String): Any? {
        if (AdServicesGuard.shouldSuppressMeasurementService(this, name)) {
            return null
        }
        return AdServicesGuard.filterReturnedService(this, super.getSystemService(name))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            val settings by ludoViewModel.settings.collectAsStateWithLifecycle()
            val isDark = when (settings.themeMode) {
                AppThemeMode.SYSTEM_DEFAULT -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            LaunchedEffect(isDark) {
                val barStyle = if (isDark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            LudoMaster3DTheme(
                themeMode = settings.themeMode,
                boardThemeId = settings.selectedBoardTheme
            ) {
                LudoNavGraph(
                    viewModel = ludoViewModel,
                    snakesViewModel = snakesViewModel
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        ludoViewModel.onAppForegrounded()
    }

    override fun onStop() {
        super.onStop()
        ludoViewModel.onAppBackgrounded()
        snakesViewModel.onAppBackgrounded()
    }
}
