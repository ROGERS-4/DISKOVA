package com.roytech.diskova.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.roytech.diskova.ui.screens.DocumentsScreen
import com.roytech.diskova.ui.screens.HomeScreen
import com.roytech.diskova.ui.screens.MediaScreen
import com.roytech.diskova.ui.screens.ScheduleScreen
import com.roytech.diskova.ui.screens.VaultScreen

@Composable
fun DiskovaNavHost(openUpdateOnLaunch: Boolean = false) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                DiskovaDestination.values().forEach { dest ->
                    NavigationBarItem(
                        selected = current == dest.route,
                        onClick = {
                            nav.navigate(dest.route) {
                                popUpTo(nav.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                        label = { Text(dest.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = DiskovaDestination.Home.route,
            modifier = Modifier.padding(padding)
        ) {
            composable(DiskovaDestination.Home.route) {
                HomeScreen(openUpdateOnLaunch = openUpdateOnLaunch)
            }
            composable(DiskovaDestination.Media.route) { MediaScreen() }
            composable(DiskovaDestination.Documents.route) { DocumentsScreen() }
            composable(DiskovaDestination.Vault.route) { VaultScreen() }
            composable(DiskovaDestination.Schedule.route) { ScheduleScreen() }
        }
    }
}