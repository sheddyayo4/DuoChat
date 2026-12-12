
package com.example.duochat.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Green = Color(0xFFD4AF37)
val GreenDark = Color(0xFFAA8625)
val GreenLight = Color(0xFFFFE9A6)
val Amber = Color(0xFFD4AF37)
val AmberDark = Color(0xFF17130A)
val ChatBg = Color(0xFF0A0A0A)
val Muted = Color(0xFFAAAAAA)
val Danger = Color(0xFFCF6679)

private val Scheme = darkColorScheme(
    primary = Color(0xFFD4AF37),
    onPrimary = Color(0xFF101010),
    secondary = Color(0xFFE5C76B),
    onSecondary = Color(0xFF17130A),
    background = Color(0xFF080808),
    surface = Color(0xFF151515),
    onBackground = Color.White,
    onSurface = Color.White,
    error = Danger
)

@Composable
fun Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Scheme,
        content = content
    )
}
