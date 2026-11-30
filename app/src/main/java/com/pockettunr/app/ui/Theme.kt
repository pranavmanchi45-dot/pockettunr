package com.pockettunr.app.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

val Red = Color(0xFFE50914)
val Black = Color(0xFF000000)
val Charcoal = Color(0xFF161618)
val Surface2 = Color(0xFF242427)
val Grey = Color(0xFF9E9EA6)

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
