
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
    Color(0xFF332B19) to Color(0xFFE4C46A),
    Color(0xFF252525) to Color(0xFFD4AF37),
    Color(0xFF3A3020) to Color(0xFFFFE9A6),
    Color(0xFF292929) to Color(0xFFE5C76B)
)

fun initials(name: String) =
    name.split(" ").take(2)
        .mapNotNull { w -> w.firstOrNull { it.isLetterOrDigit() }?.uppercase() }
        .joinToString("")

@Composable
fun Avatar(name: String, size: Dp = 48.dp) {
    val (bg, fg) = AvatarColors[(name.hashCode() and 0x7fffffff) % AvatarColors.size]
    Box(
        Modifier.size(size).clip(CircleShape).background(bg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            initials(name),
            color = fg,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value / 3.2f).sp
        )
    }
}

@Composable
fun UnreadBadge(count: Int) {
    Box(
        Modifier.defaultMinSize(22.dp, 22.dp)
            .clip(CircleShape)
            .background(Amber)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text("$count", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AmberDark)
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text,
        Modifier.padding(16.dp, 12.dp, 16.dp, 4.dp),
        color = Amber,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GreenBar(
    title: @Composable () -> Unit,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) = TopAppBar(
    title = title,
    navigationIcon = {
        if (onBack != null) {
            IconButton(onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
            }
        }
    },
    actions = actions,
    colors = TopAppBarDefaults.topAppBarColors(
        containerColor = Color(0xFF080808),
        titleContentColor = Color(0xFFD4AF37),
        navigationIconContentColor = Color(0xFFD4AF37),
        actionIconContentColor = Color(0xFFD4AF37)
    )
)

@Composable
fun GreenBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) = GreenBar(
    { Text(title, fontWeight = FontWeight.Bold) },
    onBack,
    actions
)
