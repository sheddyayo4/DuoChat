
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
import androidx.compose.foundation.shape.RoundedCornerShape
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

private val Black = Color(0xFF080808)
private val SurfaceDark = Color(0xFF151515)
private val Gold = Color(0xFFD4AF37)
private val SoftWhite = Color(0xFFEDEDED)
private val LineDark = Color(0xFF292929)

@Composable
fun MainScreen(
    vm: AppViewModel,
    onOpenChat: (Int) -> Unit,
    onNewChat: () -> Unit,
    onProfile: () -> Unit
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var addingStatus by remember { mutableStateOf(false) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchText by rememberSaveable { mutableStateOf("") }
    var menuOpen by remember { mutableStateOf(false) }

    val tabs: List<Pair<String, ImageVector>> = listOf(
        "Chats" to Icons.Outlined.ChatBubbleOutline,
        "Status" to Icons.Outlined.DonutLarge,
        "Calls" to Icons.Outlined.Call,
        "Profile" to Icons.Outlined.AccountCircle
    )

    LaunchedEffect(tab) {
        vm.refreshAll()
        searchOpen = false
        searchText = ""
    }

    Scaffold(
        containerColor = Black,

        topBar = {
            GreenBar(
                title = {
                    Column(verticalArrangement = Arrangement.Center) {
                        Text(
                            tabs[tab].first,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = Gold
                        )
                        Text(
                            if (tab == 0) "DuoChat  •  Connect. Chat. Share."
                            else "DuoChat",
                            fontSize = 11.sp,
                            color = Color(0xFFAAAAAA)
                        )
                    }
                },
                actions = {
                    if (tab == 0) {
                        IconButton(onClick = { searchOpen = !searchOpen }) {
                            Icon(
                                Icons.Filled.Search,
                                "Search chats",
                                tint = Gold
                            )
                        }
                    }

                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(
                                Icons.Filled.MoreVert,
                                "More options",
                                tint = Gold
                            )
                        }

                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                            modifier = Modifier.background(SurfaceDark)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Profile", color = SoftWhite) },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Person, null, tint = Gold)
                                },
                                onClick = {
                                    menuOpen = false
                                    onProfile()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Log out", color = Color(0xFFCF6679)) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Logout, null, tint = Color(0xFFCF6679))
                                },
                                onClick = {
                                    menuOpen = false
                                    vm.logout()
                                }
                            )
                        }
                    }
                }
            )
        },

        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF111111),
                contentColor = Gold
            ) {
                tabs.forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index },
                        icon = {
                            Icon(item.second, contentDescription = item.first)
                        },
                        label = {
                            Text(item.first, fontSize = 11.sp)
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Gold,
                            selectedTextColor = Gold,
                            unselectedIconColor = Color(0xFF888888),
                            unselectedTextColor = Color(0xFF888888),
                            indicatorColor = Color(0xFF332B19)
                        )
                    )
                }
            }
        },

        floatingActionButton = {
            if (tab == 0 || tab == 1) {
                FloatingActionButton(
                    onClick = {
                        if (tab == 0) onNewChat()
                        else addingStatus = true
                    },
                    containerColor = Gold,
                    contentColor = Color(0xFF17130A),
                    shape = CircleShape
                ) {
                    Icon(
                        Icons.Filled.Add,
                        if (tab == 0) "New chat" else "Add status"
                    )
                }
            }
        }
    ) { pad ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(pad)
                .background(Black)
        ) {
            when (tab) {
                0 -> ChatsTab(
                    vm = vm,
                    onOpen = onOpenChat,
                    searchOpen = searchOpen,
                    searchText = searchText,
                    onSearchChange = { searchText = it }
                )

                1 -> UpdatesTab(vm) {
                    addingStatus = true
                }

                2 -> CallsTab(vm)

                else -> SettingsTab(vm, onProfile)
            }
        }
    }

    if (addingStatus) {
        StatusDialog(
            onDismiss = { addingStatus = false }
        ) {
            vm.addStatus(it)
            addingStatus = false
        }
    }
}

@Composable
fun EmptyHint(text: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = Muted,
            fontSize = 14.sp
        )
    }
}

@Composable
fun ChatsTab(
    vm: AppViewModel,
    onOpen: (Int) -> Unit,
    searchOpen: Boolean = false,
    searchText: String = "",
    onSearchChange: (String) -> Unit = {}
) {
    val chats by vm.chats.collectAsState()
    val me by vm.me.collectAsState()

    var filter by rememberSaveable { mutableStateOf("All") }

    val filtered = chats.filter { chat ->
        val matchesSearch =
            chat.user.name.contains(searchText, ignoreCase = true) ||
            (chat.last?.text ?: "").contains(searchText, ignoreCase = true)

        val matchesFilter = when (filter) {
            "Unread" -> chat.unread > 0
            "Groups" -> false
            "Personal" -> true
            else -> true
        }

        matchesSearch && matchesFilter
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Black)
    ) {
        if (searchOpen) {
            OutlinedTextField(
                value = searchText,
                onValueChange = onSearchChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                singleLine = true,
                placeholder = {
                    Text("Search chats...", color = Muted)
                },
                leadingIcon = {
                    Icon(Icons.Filled.Search, null, tint = Gold)
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = SoftWhite,
                    unfocusedTextColor = SoftWhite,
                    focusedBorderColor = Gold,
                    unfocusedBorderColor = LineDark,
                    cursorColor = Gold
                ),
                shape = RoundedCornerShape(14.dp)
            )
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Unread", "Groups", "Personal").forEach { item ->
                FilterChip(
                    selected = filter == item,
                    onClick = { filter = item },
                    label = {
                        Text(item, fontSize = 12.sp)
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Gold,
                        selectedLabelColor = Black,
                        containerColor = SurfaceDark,
                        labelColor = SoftWhite
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = filter == item,
                        borderColor = LineDark,
                        selectedBorderColor = Gold
                    )
                )
            }
        }

        HorizontalDivider(color = LineDark)

        if (filtered.isEmpty()) {
            EmptyHint(
                when {
                    filter == "Groups" ->
                        "Group chats are not available yet."

                    filter == "Unread" ->
                        "No unread chats."

                    searchText.isNotBlank() ->
                        "No chats match your search."

                    else ->
                        "No chats yet. Tap + to start a conversation."
                }
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 80.dp)
            ) {
                items(filtered, key = { it.user.id }) { chat ->
                    val prefix =
                        if (chat.last?.sender_id == me?.id) "You: " else ""

                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onOpen(chat.user.id) }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Avatar(chat.user.name, 54.dp)

                        Spacer(Modifier.width(13.dp))

                        Column(
                            Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                chat.user.name,
                                color = SoftWhite,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                prefix + (chat.last?.text ?: "Start a conversation"),
                                color = Muted,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                chat.last?.let { dayLabel(it.created_at) } ?: "",
                                color = if (chat.unread > 0) Gold else Muted,
                                fontSize = 11.sp
                            )

                            if (chat.unread > 0) {
                                UnreadBadge(chat.unread)
                            } else if (chat.last?.sender_id == me?.id) {
                                Text(
                                    "✓✓",
                                    color = Gold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        Modifier.padding(start = 82.dp),
                        color = LineDark
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusRow(
    s: StatusItem,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .border(
                    2.dp,
                    if (s.viewed) Color(0xFF555555) else Gold,
                    CircleShape
                )
                .padding(3.dp)
        ) {
            Avatar(s.user.name, 48.dp)
        }

        Spacer(Modifier.width(14.dp))

        Column {
            Text(
                s.user.name,
                color = SoftWhite,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
            Text(
                dayLabel(s.created_at),
                color = Muted,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
fun UpdatesTab(vm: AppViewModel, onAdd: () -> Unit) {
    val list by vm.statuses.collectAsState()
    val me by vm.me.collectAsState()

    var open by remember { mutableStateOf<StatusItem?>(null) }

    val mine = list.filter { it.user.id == me?.id }
    val others = list.filter { it.user.id != me?.id }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Black)
    ) {
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (mine.isEmpty()) onAdd()
                        else open = mine.first()
                    }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    Avatar(me?.name ?: "You", 54.dp)

                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .size(21.dp)
                            .clip(CircleShape)
                            .background(Gold),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Add,
                            null,
                            tint = Black,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Spacer(Modifier.width(13.dp))

                Column {
                    Text(
                        "My status",
                        color = SoftWhite,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    )
                    Text(
                        mine.firstOrNull()?.text ?: "Tap to add a status update",
                        color = Muted,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        item { SectionLabel("NEW UPDATES") }

        items(others.filter { !it.viewed }, key = { it.id }) { status ->
            StatusRow(status) { open = status }
        }

        item { SectionLabel("VIEWED UPDATES") }

        items(others.filter { it.viewed }, key = { it.id }) { status ->
            StatusRow(status) { open = status }
        }

        if (others.isEmpty()) {
            item {
                EmptyHint("Statuses from your contacts will appear here.")
            }
        }
    }

    open?.let { status ->
        LaunchedEffect(status.id) {
            if (!status.viewed) vm.viewStatus(status.id)
        }

        AlertDialog(
            onDismissRequest = { open = null },
            confirmButton = {
                TextButton(onClick = { open = null }) {
                    Text("Close", color = Gold)
                }
            },
            title = {
                Text(status.user.name, color = Gold)
            },
            text = {
                Column {
                    Text(status.text, color = SoftWhite)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        dayLabel(status.created_at),
                        color = Muted,
                        fontSize = 12.sp
                    )
                }
            },
            containerColor = SurfaceDark
        )
    }
}

@Composable
fun StatusDialog(
    onDismiss: () -> Unit,
    onPost: (String) -> Unit
) {
    var text by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("New status", color = Gold)
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(500) },
                placeholder = { Text("What's on your mind?") },
                minLines = 2,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = SoftWhite,
                    unfocusedTextColor = SoftWhite,
                    focusedBorderColor = Gold,
                    unfocusedBorderColor = LineDark,
                    cursorColor = Gold
                )
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onPost(text) },
                enabled = text.isNotBlank()
            ) {
                Text("Post", color = Gold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Muted)
            }
        },
        containerColor = SurfaceDark
    )
}

@Composable
fun CallsTab(vm: AppViewModel) {
    val calls by vm.calls.collectAsState()
    val ctx = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Black)
    ) {
        item {
            SectionLabel("RECENT CALLS")
        }

        if (calls.isEmpty()) {
            item {
                EmptyHint("No calls yet. Open a chat and tap the phone icon.")
            }
        }

        items(calls, key = { it.id }) { call ->
            val label = when (call.direction) {
                "outgoing" -> "Outgoing"
                "missed" -> "Missed"
                else -> "Incoming"
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Avatar(call.other.name, 50.dp)

                Spacer(Modifier.width(13.dp))

                Column(Modifier.weight(1f)) {
                    Text(
                        call.other.name,
                        color = SoftWhite,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    )
                    Text(
                        "$label · ${dayLabel(call.created_at)}",
                        fontSize = 13.sp,
                        color = if (call.direction == "missed") Danger else Muted
                    )
                }

                IconButton(
                    onClick = {
                        vm.logCall(call.other.id)
                        Toast.makeText(
                            ctx,
                            "Call logged (voice calling isn't built yet)",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                ) {
                    Icon(
                        Icons.Filled.Call,
                        "Call ${call.other.name}",
                        tint = Gold
                    )
                }
            }

            HorizontalDivider(
                Modifier.padding(start = 80.dp),
                color = LineDark
            )
        }
    }
}

@Composable
fun SettingsTab(vm: AppViewModel, onProfile: () -> Unit) {
    val me by vm.me.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .background(Black)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onProfile)
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(me?.name ?: "?", 68.dp)

            Spacer(Modifier.width(16.dp))

            Column {
                Text(
                    me?.name ?: "",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = SoftWhite
                )
                Text(
                    me?.about ?: "",
                    color = Muted,
                    fontSize = 13.sp
                )
            }

            Spacer(Modifier.weight(1f))

            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                null,
                tint = Gold
            )
        }

        HorizontalDivider(color = LineDark)

        SettingRow("Profile", onClick = onProfile)
        SettingRow("Privacy")
        SettingRow("Notifications")
        SettingRow("Storage and data")
        SettingRow("Help")
        SettingRow("Log out", Danger) {
            vm.logout()
        }
    }
}

@Composable
fun SettingRow(
    title: String,
    color: Color = SoftWhite,
    onClick: () -> Unit = {}
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 17.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            Modifier.weight(1f),
            fontSize = 15.sp,
            color = color
        )

        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            null,
            tint = Muted
        )
    }

    HorizontalDivider(
        Modifier.padding(start = 20.dp),
        color = LineDark
    )
}
