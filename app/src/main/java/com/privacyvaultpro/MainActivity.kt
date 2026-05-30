package com.privacyvaultpro

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.privacyvaultpro.ui.navigation.PrivacyVaultAppRoot
import com.privacyvaultpro.ui.theme.PrivacyVaultTheme
import com.privacyvaultpro.viewmodel.AppViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val appViewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val uiState by appViewModel.state.collectAsState()
            DisposableEffect(uiState.screenshotProtection) {
                if (uiState.screenshotProtection) {
                    window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
                onDispose { }
            }
            PrivacyVaultTheme(themeMode = uiState.themeMode) {
                PrivacyVaultAppRoot(appViewModel)
            }
        }
    }
}
