package com.roytech.diskova.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DiskovaColors = darkColorScheme(
    primary = RoyTechRed,
    onPrimary = BrilliantWhite,
    secondary = MetallicSilver,
    onSecondary = DeepBlack,
    background = DeepBlack,
    onBackground = BrilliantWhite,
    surface = SurfaceBlack,
    onSurface = BrilliantWhite,
    surfaceVariant = CardBlack,
    onSurfaceVariant = MutedWhite,
    error = RoyTechRed,
    onError = BrilliantWhite
)

@Composable
fun DiskovaTheme(content: @Composable () -> Unit) {
    // DISKOVA is always dark — retro-computing identity.
    MaterialTheme(colorScheme = DiskovaColors, typography = DiskovaTypography, content = content)
}