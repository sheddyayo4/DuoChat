package com.example.duochat.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Green = Color(0xFF0E7C66)
val GreenDark = Color(0xFF0B5E4D)
val GreenLight = Color(0xFFD8F0E8)
val Amber = Color(0xFFF2A03D)
val AmberDark = Color(0xFF3A2200)
val ChatBg = Color(0xFFEEF3F1)
val Muted = Color(0xFF5B6570)
val Danger = Color(0xFFB3261E)

private val Scheme = lightColorScheme(
    primary = Green, onPrimary = Color.White,
    secondary = Amber, onSecondary = AmberDark,
    background = Color.White, surface = Color.White, error = Danger,
)

@Composable
fun Theme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = Scheme, content = content)
