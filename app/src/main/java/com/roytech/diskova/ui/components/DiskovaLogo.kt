package com.roytech.diskova.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.roytech.diskova.R
import com.roytech.diskova.ui.theme.MetallicSilver

@Composable
fun DiskovaLogo(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val rasterId = remember {
        ctx.resources.getIdentifier("diskova_logo", "drawable", ctx.packageName)
    }
    val shape = RoundedCornerShape(10.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .background(Color.Black)
            .border(1.dp, MetallicSilver.copy(alpha = 0.35f), shape),
        contentAlignment = Alignment.Center
    ) {
        if (rasterId != 0) {
            Image(
                painter = painterResource(id = rasterId),
                contentDescription = "DISKOVA",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp),
                contentScale = ContentScale.Crop
            )
        } else {
            Icon(
                painter = painterResource(id = R.drawable.ic_diskova_emblem),
                contentDescription = "DISKOVA",
                tint = Color.Unspecified,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
            )
        }
    }
}