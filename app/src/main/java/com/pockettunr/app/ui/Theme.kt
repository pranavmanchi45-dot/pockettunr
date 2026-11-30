package com.pockettunr.app.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

// MONOLITH × CHROMA: obsidian editorial surfaces with adaptive-spectrum accents.
val Red = Color(0xFFB5E64B) // Kept as the legacy accent token; now acid lime.
val Black = Color(0xFF080808)
val Charcoal = Color(0xFF17151C)
val Surface2 = Color(0xFF25212D)
val Grey = Color(0xFFAAA5B3)
val Lime = Color(0xFFB5E64B)
val Magenta = Color(0xFFE51B9B)
val Violet = Color(0xFF6525B8)
val Cyan = Color(0xFF00D9FF)
val Bone = Color(0xFFF5F5F0)

@Composable
fun PocketTunrTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Lime, onPrimary = Black,
            secondary = Magenta, onSecondary = Color.White,
            tertiary = Cyan, onTertiary = Black,
            background = Black, onBackground = Bone,
            surface = Charcoal, onSurface = Bone,
            surfaceVariant = Surface2, onSurfaceVariant = Grey
        )
    ) {
        Surface(Modifier.fillMaxSize(), color = Black, contentColor = Bone) { content() }
    }
}
