package com.privacyvaultpro.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Note
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.privacyvaultpro.ui.screens.AuthScreen
import com.privacyvaultpro.ui.screens.BackupScreen
import com.privacyvaultpro.ui.screens.DashboardScreen
import com.privacyvaultpro.ui.screens.FileVaultScreen
import com.privacyvaultpro.ui.screens.OnboardingScreen
import com.privacyvaultpro.ui.screens.PasswordsScreen
import com.privacyvaultpro.ui.screens.PhotoVaultScreen
import com.privacyvaultpro.ui.screens.SettingsScreen
import com.privacyvaultpro.ui.screens.SplashScreen
import com.privacyvaultpro.ui.screens.UnlockScreen
import com.privacyvaultpro.viewmodel.AppViewModel
import com.privacyvaultpro.viewmodel.VaultViewModel

private data class Destination(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val destinations = listOf(
    Destination("dashboard", "Dashboard", Icons.Outlined.Dashboard),
    Destination("passwords", "Passwords", Icons.Outlined.Key),
    Destination("notes", "Notes", Icons.Outlined.Note),
    Destination("files", "Files", Icons.Outlined.Folder),
    Destination("photos", "Photos", Icons.Outlined.PhotoLibrary),
    Destination("auth", "Codes", Icons.Outlined.Timer),
    Destination("settings", "More", Icons.Outlined.MoreHoriz)
)

@Composable
fun PrivacyVaultAppRoot(appViewModel: AppViewModel) {
    val appState by appViewModel.state.collectAsState()
    val vaultViewModel: VaultViewModel = hiltViewModel()
    val vaultState by vaultViewModel.state.collectAsState()
    val nav = rememberNavController()

    LaunchedEffect(Unit) { vaultViewModel.addSampleSecureData() }

    when {
        !appState.initialized -> SplashScreen()
        !appState.masterPasswordSet -> OnboardingScreen(appViewModel)
        appState.locked -> UnlockScreen(appViewModel, appState)
        else -> Scaffold(
            bottomBar = {
                val current by nav.currentBackStackEntryAsState()
                NavigationBar {
                    destinations.forEach { destination ->
                        NavigationBarItem(
                            selected = current?.destination?.route == destination.route,
                            onClick = { nav.navigate(destination.route) { launchSingleTop = true } },
                            icon = { Icon(destination.icon, destination.label) },
                            label = { Text(destination.label) }
                        )
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize()) {
                NavHost(navController = nav, startDestination = "dashboard") {
                    composable("dashboard") { DashboardScreen(padding, vaultState, nav, appViewModel) }
                    composable("passwords") { PasswordsScreen(padding, vaultState, vaultViewModel) }
                    composable("notes") { com.privacyvaultpro.ui.screens.NotesScreen(padding, vaultState, vaultViewModel) }
                    composable("files") { FileVaultScreen(padding, vaultState) }
                    composable("photos") { PhotoVaultScreen(padding, vaultState) }
                    composable("auth") { AuthScreen(padding, vaultState, vaultViewModel) }
                    composable("settings") { SettingsScreen(padding, appState, appViewModel, onBackup = { nav.navigate("backup") }) }
                    composable("backup") { BackupScreen(padding, vaultState, vaultViewModel) }
                }
            }
        }
    }
}
