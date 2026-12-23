package com.roytech.diskova.ui.components

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.roytech.diskova.ui.theme.BrilliantWhite
import com.roytech.diskova.ui.theme.CardBlack
import com.roytech.diskova.ui.theme.MetallicSilver
import com.roytech.diskova.ui.theme.MutedWhite
import com.roytech.diskova.ui.theme.RoyTechRed

@Composable
fun DiskovaCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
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
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, color = BrilliantWhite)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, color = MutedWhite, textAlign = TextAlign.Center)
    }
}

@Composable
fun DiskovaFooter(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val versionName = remember {
        try {
            val pkgInfo = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                ctx.packageManager.getPackageInfo(
                    ctx.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                ctx.packageManager.getPackageInfo(ctx.packageName, 0)
            }
            pkgInfo.versionName ?: "1.0"
        } catch (_: Exception) {
            "1.0"
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "DISKOVA BY ROYTECH  •  V$versionName",
            color = RoyTechRed,
            style = MaterialTheme.typography.labelSmall
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "Everything worth keeping. One place.",
            color = MetallicSilver.copy(alpha = 0.7f),
            style = MaterialTheme.typography.labelSmall
        )
    }
}