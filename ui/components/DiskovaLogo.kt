package com.roytech.diskova.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.roytech.diskova.R
import com.roytech.diskova.ui.theme.RoyTechRed

/**
 * Renders the supplied raster logo if present at res/drawable/diskova_logo.png,
 * otherwise falls back to the bundled vector emblem.
 */
@Composable
fun DiskovaLogo(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val rasterId = remember { ctx.resources.getIdentifier("diskova_logo", "drawable", ctx.packageName) }
    Box(
        modifier = modifier.background(Color.Black, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (rasterId != 0) {
            Image(painter = painterResource(id = rasterId), contentDescription = "DISKOVA", modifier = Modifier.fillMaxSize())
        } else {
            Icon(
                painter = painterResource(id = R.drawable.ic_diskova_emblem),
                contentDescription = "DISKOVA",
                tint = RoyTechRed,
                modifier = Modifier.fillMaxSize(0.8f)
            )
        }
    }
}