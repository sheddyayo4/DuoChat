package com.example.duochat.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.duochat.data.*

@Composable
private fun Bubble(m: Message, mine: Boolean) {
    val shape = if (mine) RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp) else RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp)
    val meta = buildAnnotatedString {
        append(clock(m.created_at))
        if (mine) {
            append("  ")
            withStyle(SpanStyle(color = if (m.status >= 2) Color(0xFF0D47A1) else Color(0xFF44505A))) {
                append(if (m.status >= 1) "✓✓" else "✓")
            }
        }
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
        Column(Modifier.widthIn(max = 290.dp).clip(shape).background(if (mine) GreenLight else Color.White).padding(12.dp, 8.dp)) {
            Text(m.text, fontSize = 15.sp)
            Text(meta, Modifier.align(Alignment.End), fontSize = 11.sp, color = Color(0xFF44505A))
        }
    }
}

@Composable
fun ChatRoomScreen(vm: AppViewModel, id: Int, onBack: () -> Unit, onInfo: () -> Unit) {
    val users by vm.users.collectAsState()
    val all by vm.messages.collectAsState()
    val me by vm.me.collectAsState()
    val user = users[id]
    val msgs = all[id] ?: emptyList()
    var text by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    DisposableEffect(id) { vm.openChat(id); onDispose { vm.closeChat() } }
    LaunchedEffect(msgs.size) { if (msgs.isNotEmpty()) listState.animateScrollToItem(msgs.size - 1) }

    Scaffold(topBar = {
        GreenBar(
            title = {
                Row(Modifier.clickable(onClick = onInfo), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(user?.name ?: "?", 40.dp)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(user?.name ?: "", fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                        Text(if (user?.online == true) "online" else "offline", fontSize = 12.sp)
                    }
                }
            },
            onBack = onBack,
        )
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().background(ChatBg), state = listState,
                contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            ) { items(msgs, key = { it.id }) { Bubble(it, it.sender_id == me?.id) } }
            Row(Modifier.fillMaxWidth().background(Color.White).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    text, { text = it }, Modifier.weight(1f), placeholder = { Text("Type a message") },
                    shape = RoundedCornerShape(24.dp), maxLines = 4,
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = { vm.send(id, text); text = "" },
                    enabled = text.isNotBlank(),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = Green, contentColor = Color.White,
                        disabledContainerColor = Color(0xFFB8C2BE), disabledContentColor = Color.White,
                    ),
                ) { Icon(Icons.AutoMirrored.Filled.Send, "Send") }
            }
        }
    }
}

@Composable
private fun RowScope.ActionButton(label: String, icon: ImageVector, onClick: () -> Unit) = OutlinedButton(
    onClick = onClick, modifier = Modifier.weight(1f).height(72.dp), shape = RoundedCornerShape(16.dp),
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, null); Text(label, fontSize = 12.sp)
    }
}

@Composable
fun ContactInfoScreen(vm: AppViewModel, id: Int, onBack: () -> Unit) {
    val users by vm.users.collectAsState()
    val ctx = LocalContext.current
    val p = users[id] ?: return
    fun call(kind: String) {
        vm.logCall(id, kind)
        Toast.makeText(ctx, "Call logged (voice/video calling isn't built yet)", Toast.LENGTH_SHORT).show()
    }
    Scaffold(topBar = { GreenBar("Contact info", onBack) }) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState())) {
            Column(Modifier.fillMaxWidth().padding(24.dp, 24.dp, 24.dp, 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Avatar(p.name, 96.dp)
                Spacer(Modifier.height(12.dp))
                Text(p.name, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Text(p.phone, color = Muted, fontSize = 14.sp)
                Spacer(Modifier.height(4.dp))
                Text(p.about, fontSize = 14.sp)
            }
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionButton("Message", Icons.AutoMirrored.Filled.Chat, onBack)
                ActionButton("Call", Icons.Filled.Call) { call("audio") }
                ActionButton("Video", Icons.Filled.Videocam) { call("video") }
            }
            Spacer(Modifier.height(12.dp))
            SettingRow("Mute notifications")
            SettingRow("Block ${p.name}", Danger)
            SettingRow("Report", Danger)
        }
    }
}
