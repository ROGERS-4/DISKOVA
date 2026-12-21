package com.roytech.diskova.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.*
import com.roytech.diskova.ui.screens.*

@Composable
fun DiskovaNavHost() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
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
        NavHost(nav, startDestination = DiskovaDestination.Home.route, modifier = Modifier.padding(padding)) {
            composable(DiskovaDestination.Home.route) { HomeScreen() }
            composable(DiskovaDestination.Media.route) { MediaScreen() }
            composable(DiskovaDestination.Documents.route) { DocumentsScreen() }
            composable(DiskovaDestination.Vault.route) { VaultScreen() }
            composable(DiskovaDestination.Schedule.route) { ScheduleScreen() }
        }
    }
}