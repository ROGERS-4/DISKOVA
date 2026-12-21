package com.roytech.diskova.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

enum class DiskovaDestination(val route: String, val label: String, val icon: ImageVector) {
    Home("home", "Home", Icons.Filled.Home),
    Media("media", "Media", Icons.Filled.PermMedia),
    Documents("docs", "Documents", Icons.Filled.Description),
    Vault("vault", "Vault", Icons.Filled.Lock),
    Schedule("schedule", "Schedule", Icons.Filled.Event)
}