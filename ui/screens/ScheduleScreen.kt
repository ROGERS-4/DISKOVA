package com.roytech.diskova.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.roytech.diskova.ui.components.EmptyState
import com.roytech.diskova.ui.theme.BrilliantWhite

@Composable
fun ScheduleScreen() {
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("SCHEDULE", color = BrilliantWhite); Spacer(Modifier.height(12.dp))
        EmptyState("Schedule engine coming online", "Implemented in Stage 3.")
    }
}