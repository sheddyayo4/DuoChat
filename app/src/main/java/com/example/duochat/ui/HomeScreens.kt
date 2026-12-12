package com.example.duochat.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.duochat.data.*

@Composable
fun MainScreen(vm: AppViewModel, onOpenChat: (Int) -> Unit, onNewChat: () -> Unit, onProfile: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var addingStatus by remember { mutableStateOf(false) }
    val tabs: List<Pair<String, ImageVector>> = listOf(
        "Chats" to Icons.Outlined.ChatBubbleOutline, "Updates" to Icons.Outlined.DonutLarge,
        "Calls" to Icons.Outlined.Call, "Settings" to Icons.Outlined.Tune,
    )
    LaunchedEffect(tab) { vm.refreshAll() }
    Scaffold(
        topBar = { GreenBar(if (tab == 0) "DuoChat" else tabs[tab].first) },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                tabs.forEachIndexed { i, (label, icon) ->
                    NavigationBarItem(
                        selected = tab == i, onClick = { tab = i },
                        icon = { Icon(icon, null) }, label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Green, selectedTextColor = Green, indicatorColor = GreenLight,
                        ),
                    )
                }
            }
        },
        floatingActionButton = {
            if (tab < 2) FloatingActionButton(
                onClick = { if (tab == 0) onNewChat() else addingStatus = true },
                containerColor = Amber, contentColor = AmberDark,
            ) { Icon(Icons.Filled.Add, if (tab == 0) "New chat" else "Add status") }
        },
    ) { pad ->
        Box(Modifier.padding(pad)) {
            when (tab) {
                0 -> ChatsTab(vm, onOpenChat)
                1 -> UpdatesTab(vm) { addingStatus = true }
                2 -> CallsTab(vm)
                else -> SettingsTab(vm, onProfile)
            }
        }
    }
    if (addingStatus) StatusDialog(onDismiss = { addingStatus = false }) { vm.addStatus(it); addingStatus = false }
}

@Composable
fun EmptyHint(text: String) = Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
    Text(text, color = Muted, fontSize = 14.sp)
}

@Composable
fun ChatsTab(vm: AppViewModel, onOpen: (Int) -> Unit) {
    val chats by vm.chats.collectAsState()
    val me by vm.me.collectAsState()
    var unreadOnly by remember { mutableStateOf(false) }
    val shown = chats.filter { !unreadOnly || it.unread > 0 }
    Column {
        Row(Modifier.padding(16.dp, 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !unreadOnly, onClick = { unreadOnly = false }, label = { Text("All") })
            FilterChip(selected = unreadOnly, onClick = { unreadOnly = true }, label = { Text("Unread") })
        }
        if (shown.isEmpty()) EmptyHint(if (unreadOnly) "No unread chats." else "No chats yet. Tap + to start one.")
        LazyColumn {
            items(shown, key = { it.user.id }) { c ->
                val prefix = if (c.last?.sender_id == me?.id) "You: " else ""
                Row(
                    Modifier.fillMaxWidth().clickable { onOpen(c.user.id) }.padding(16.dp, 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(c.user.name)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.user.name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(prefix + (c.last?.text ?: ""), color = Muted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(c.last?.let { dayLabel(it.created_at) } ?: "", fontSize = 12.sp, color = if (c.unread > 0) GreenDark else Muted)
                        if (c.unread > 0) UnreadBadge(c.unread)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusRow(s: StatusItem, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp, 10.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Box(Modifier.border(2.dp, if (s.viewed) Color(0xFF8D9893) else Green, CircleShape).padding(3.dp)) { Avatar(s.user.name, 44.dp) }
    Spacer(Modifier.width(14.dp))
    Column {
        Text(s.user.name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Text(dayLabel(s.created_at), color = Muted, fontSize = 14.sp)
    }
}

@Composable
fun UpdatesTab(vm: AppViewModel, onAdd: () -> Unit) {
    val list by vm.statuses.collectAsState()
    val me by vm.me.collectAsState()
    var open by remember { mutableStateOf<StatusItem?>(null) }
    val mine = list.filter { it.user.id == me?.id }
    val others = list.filter { it.user.id != me?.id }
    LazyColumn {
        item {
            Row(
                Modifier.fillMaxWidth().clickable { if (mine.isEmpty()) onAdd() else open = mine.first() }.padding(16.dp, 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box {
                    Avatar(me?.name ?: "You", 48.dp)
                    Box(
                        Modifier.align(Alignment.BottomEnd).size(20.dp).clip(CircleShape).background(Green),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("My status", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Text(mine.firstOrNull()?.text ?: "Tap to add a status update", color = Muted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        item { SectionLabel("New") }
        items(others.filter { !it.viewed }, key = { it.id }) { s -> StatusRow(s) { open = s } }
        item { SectionLabel("Viewed") }
        items(others.filter { it.viewed }, key = { it.id }) { s -> StatusRow(s) { open = s } }
        if (others.isEmpty()) item { EmptyHint("Statuses from your contacts show up here for 24 hours.") }
    }
    open?.let { s ->
        LaunchedEffect(s.id) { if (!s.viewed) vm.viewStatus(s.id) }
        AlertDialog(
            onDismissRequest = { open = null },
            confirmButton = { TextButton({ open = null }) { Text("Close") } },
            title = { Text(s.user.name) },
            text = { Column { Text(s.text); Spacer(Modifier.height(8.dp)); Text(dayLabel(s.created_at), color = Muted, fontSize = 12.sp) } },
        )
    }
}

@Composable
fun StatusDialog(onDismiss: () -> Unit, onPost: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New status") },
        text = { OutlinedTextField(text, { text = it.take(500) }, placeholder = { Text("What's on your mind?") }, minLines = 2) },
        confirmButton = { TextButton({ onPost(text) }, enabled = text.isNotBlank()) { Text("Post") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun CallsTab(vm: AppViewModel) {
    val calls by vm.calls.collectAsState()
    val ctx = LocalContext.current
    LazyColumn {
        item { SectionLabel("Recent") }
        if (calls.isEmpty()) item { EmptyHint("No calls yet. Open a chat and tap the phone icon.") }
        items(calls, key = { it.id }) { c ->
            val label = when (c.direction) { "outgoing" -> "Outgoing"; "missed" -> "Missed"; else -> "Incoming" }
            Row(Modifier.fillMaxWidth().padding(16.dp, 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(c.other.name)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(c.other.name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Text("$label · ${dayLabel(c.created_at)}", fontSize = 14.sp, color = if (c.direction == "missed") Danger else Muted)
                }
                IconButton({ vm.logCall(c.other.id); Toast.makeText(ctx, "Call logged (voice calling isn't built yet)", Toast.LENGTH_SHORT).show() }) {
                    Icon(Icons.Filled.Call, "Call ${c.other.name}", tint = Green)
                }
            }
        }
    }
}

@Composable
fun SettingsTab(vm: AppViewModel, onProfile: () -> Unit) {
    val me by vm.me.collectAsState()
    Column(Modifier.verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onProfile).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(me?.name ?: "?", 64.dp)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(me?.name ?: "", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text(me?.about ?: "", color = Muted, fontSize = 14.sp)
            }
        }
        HorizontalDivider()
        SettingRow("Profile", onClick = onProfile)
        listOf("Privacy", "Notifications", "Storage and data", "Help").forEach { SettingRow(it) }
        SettingRow("Log out", Danger) { vm.logout() }
    }
}

@Composable
fun SettingRow(title: String, color: Color = Color.Unspecified, onClick: () -> Unit = {}) = Row(
    Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Text(title, Modifier.weight(1f), fontSize = 16.sp, color = color)
    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Color(0xFF8D9893))
}
