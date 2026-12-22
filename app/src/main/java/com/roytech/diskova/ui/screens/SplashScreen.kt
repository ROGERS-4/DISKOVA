package com.roytech.diskova.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roytech.diskova.ui.theme.BrilliantWhite
import com.roytech.diskova.ui.theme.CardBlack
import com.roytech.diskova.ui.theme.DeepBlack
import com.roytech.diskova.ui.theme.MetallicSilver
import com.roytech.diskova.ui.theme.MutedWhite
import com.roytech.diskova.ui.theme.RoyTechRed
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    var skipped by remember { mutableStateOf(false) }
    var drawerOpen by remember { mutableStateOf(false) }
    var titleText by remember { mutableStateOf("") }
    var tagText by remember { mutableStateOf("") }
    var ready by remember { mutableStateOf(false) }
    var caretVisible by remember { mutableStateOf(true) }

    val frontOffset by animateFloatAsState(
        targetValue = if (drawerOpen) 1f else 0f,
        animationSpec = tween(durationMillis = 650),
        label = "drawerFront"
    )
    val fileOffset by animateFloatAsState(
        targetValue = if (drawerOpen) 1f else 0f,
        animationSpec = tween(durationMillis = 700),
        label = "drawerFile"
    )
    val fileAlpha by animateFloatAsState(
        targetValue = if (drawerOpen) 0.5f else 0f,
        animationSpec = tween(durationMillis = 600),
        label = "fileAlpha"
    )

    // Blinking caret
    LaunchedEffect(ready) {
        if (ready) {
            caretVisible = false
        } else {
            while (true) {
                caretVisible = !caretVisible
                delay(500)
            }
        }
    }

    // Typing sequence
    LaunchedEffect(Unit) {
        delay(400)
        drawerOpen = true
        delay(350)

        val fullTitle = "DISKOVA"
        for (ch in fullTitle) {
            if (skipped) {
                titleText = fullTitle
                break
            }
            titleText += ch
            delay(90)
        }
        if (!skipped) delay(280)

        val fullTag = "Everything worth keeping. One place."
        for (ch in fullTag) {
            if (skipped) {
                tagText = fullTag
                break
            }
            tagText += ch
            delay(35)
        }

        ready = true
        if (!skipped) {
            delay(1400)
        }
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepBlack)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                skipped = true
                titleText = "DISKOVA"
                tagText = "Everything worth keeping. One place."
                drawerOpen = true
                ready = true
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Retro Drawer graphic
            Box(
                modifier = Modifier
                    .size(width = 112.dp, height = 92.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(CardBlack)
                    .border(2.dp, MetallicSilver.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
            ) {
                // File popping out
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 36.dp)
                        .size(width = 64.dp, height = 30.dp)
                        .alpha(fileAlpha)
                        .graphicsLayer {
                            translationY = -14f * fileOffset * 2f
                        }
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .background(RoyTechRed)
                )
                // Drawer front
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 8.dp, end = 8.dp, bottom = 8.dp)
                        .fillMaxWidth()
                        .height(40.dp)
                        .graphicsLayer {
                            translationY = 10f * frontOffset * 2f
                        }
                        .clip(RoundedCornerShape(10.dp))
                        .background(RoyTechRed),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .width(28.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(BrilliantWhite)
                    )
                }
            }

            Spacer(Modifier.height(40.dp))

            // Typewriter title + caret
            Text(
                text = titleText,
                color = BrilliantWhite,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 34.sp,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(10.dp))

            // Typewriter tagline + blinking caret
            Text(
                text = if (caretVisible && !ready) "$tagText▌" else tagText,
                color = MetallicSilver,
                fontFamily = FontFamily.SansSerif,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(48.dp))

            // Bottom button appears when ready
            if (ready) {
                Button(
                    onClick = onFinished,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyTechRed,
                        contentColor = BrilliantWhite
                    )
                ) {
                    Text(
                        "GET STARTED",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Subtle brand footer on splash
        Text(
            text = "ROYTECH • V1.0",
            color = MutedWhite.copy(alpha = 0.45f),
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            letterSpacing = 1.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 20.dp)
        )
    }
}