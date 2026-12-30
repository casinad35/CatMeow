package com.miaoulink.ai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.Typography
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF5B3A8E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFE0CC),
    onPrimaryContainer = Color(0xFF3B1D0B),
    secondaryContainer = Color(0xFFEDE3FA),
    background = Color(0xFFFFFBF7),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF4EEF7),
    onSurface = Color(0xFF221A2B),
    onSurfaceVariant = Color(0xFF5A5064),
)
private val Dark = darkColorScheme(
    primary = Color(0xFFD3B8FF),
    onPrimary = Color(0xFF32185C),
    primaryContainer = Color(0xFF5C3520),
    onPrimaryContainer = Color(0xFFFFE0CC),
    secondaryContainer = Color(0xFF453763),
    background = Color(0xFF17121D),
    surface = Color(0xFF221B2A),
    surfaceVariant = Color(0xFF2E2538),
    onSurface = Color(0xFFEEE6F5),
    onSurfaceVariant = Color(0xFFCDC1D8),
)

private val Type = Typography().let { t ->
    val title = FontFamily.Serif
    t.copy(headlineMedium = t.headlineMedium.copy(fontFamily = title),
        headlineSmall = t.headlineSmall.copy(fontFamily = title),
        titleLarge = t.titleLarge.copy(fontFamily = title))
}

@Composable
fun MiaouLinkTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, typography = Type, content = content)
}
