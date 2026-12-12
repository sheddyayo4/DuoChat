package com.example.duochat.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val AvatarColors = listOf(
    Color(0xFFCFE8E0) to Color(0xFF0B5E4D), Color(0xFFFBE3C2) to Color(0xFF7A4300),
    Color(0xFFDDE3F7) to Color(0xFF2B3A82), Color(0xFFF6D5DF) to Color(0xFF8A1E3D),
)

fun initials(name: String) =
    name.split(" ").take(2).mapNotNull { w -> w.firstOrNull { it.isLetterOrDigit() }?.uppercase() }.joinToString("")

@Composable
fun Avatar(name: String, size: Dp = 48.dp) {
    val (bg, fg) = AvatarColors[(name.hashCode() and 0x7fffffff) % AvatarColors.size]
    Box(Modifier.size(size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Text(initials(name), color = fg, fontWeight = FontWeight.SemiBold, fontSize = (size.value / 3.2f).sp)
    }
}

@Composable
fun UnreadBadge(count: Int) {
    Box(
        Modifier.defaultMinSize(22.dp, 22.dp).clip(CircleShape).background(Amber).padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) { Text("$count", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AmberDark) }
}

@Composable
fun SectionLabel(text: String) =
    Text(text, Modifier.padding(16.dp, 12.dp, 16.dp, 4.dp), color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GreenBar(
    title: @Composable () -> Unit,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) = TopAppBar(
    title = title,
    navigationIcon = { if (onBack != null) IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
    actions = actions,
    colors = TopAppBarDefaults.topAppBarColors(
        containerColor = Green, titleContentColor = Color.White,
        navigationIconContentColor = Color.White, actionIconContentColor = Color.White,
    ),
)

@Composable
fun GreenBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) =
    GreenBar({ Text(title, fontWeight = FontWeight.SemiBold) }, onBack, actions)
