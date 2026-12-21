package com.roytech.diskova.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.roytech.diskova.ui.theme.BrilliantWhite
import com.roytech.diskova.ui.theme.CardBlack
import com.roytech.diskova.ui.theme.MutedWhite

@Composable
fun DiskovaCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CardBlack, RoundedCornerShape(10.dp))
            .padding(14.dp),
        content = content
    )
}

@Composable
fun EmptyState(title: String, subtitle: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
    ) {
        Text(title, color = BrilliantWhite)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, color = MutedWhite)
    }
}