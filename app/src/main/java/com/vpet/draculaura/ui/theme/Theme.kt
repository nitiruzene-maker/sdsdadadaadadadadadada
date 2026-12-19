package com.vpet.draculaura.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val GothicPinkScheme = lightColorScheme(
    primary = Color(0xFFFF2A8E),
    onPrimary = Color.White,
    secondary = Color(0xFF4B1F63),
    background = Color(0xFF1D1120),
    surface = Color(0xFFFFF0F7),
    onSurface = Color(0xFF2A0A24)
)

@Composable
fun DraculauraVPetTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GothicPinkScheme,
        content = content
    )
}
