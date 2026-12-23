package com.arav.ai.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AravColorScheme = darkColorScheme(
    primary = AravGold,
    onPrimary = AravBlack,
    secondary = AravGoldLight,
    background = AravBlack,
    onBackground = AravTextPrimary,
    surface = AravBlackSurface,
    onSurface = AravTextPrimary
)

@Composable
fun AravTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AravColorScheme,
        typography = MaterialTheme.typography,
        content = content
    )
}
