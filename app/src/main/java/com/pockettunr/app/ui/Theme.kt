package com.pockettunr.app.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

val Red = Color(0xFFD51B86)
val Black = Color(0xFF4B0754)
val Charcoal = Color(0xFF741267)
val Surface2 = Color(0xFF8B176F)
val Grey = Color(0xFFE4B9DA)

@Composable
fun PocketTunrTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Red, onPrimary = Color.White, secondary = Red,
            background = Black, onBackground = Color.White,
            surface = Charcoal, onSurface = Color.White,
            surfaceVariant = Surface2, onSurfaceVariant = Grey
        )
    ) {
        Surface(Modifier.fillMaxSize(), color = Black, contentColor = Color.White) { content() }
    }
}
