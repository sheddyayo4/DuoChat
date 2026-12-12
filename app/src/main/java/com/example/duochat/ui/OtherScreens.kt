package com.example.duochat.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.duochat.data.AppViewModel
import kotlinx.coroutines.delay

@Composable
fun NewChatScreen(vm: AppViewModel, onBack: () -> Unit, onOpen: (Int) -> Unit) {
    val people by vm.people.collectAsState()
    var q by remember { mutableStateOf("") }
    LaunchedEffect(q) { delay(250); vm.refreshPeople(q) }
    Scaffold(topBar = { GreenBar("New chat", onBack) }) { pad ->
        Column(Modifier.padding(pad)) {
            OutlinedTextField(
                q, { q = it }, Modifier.fillMaxWidth().padding(16.dp, 12.dp), singleLine = true,
                placeholder = { Text("Search name or number") },
            )
            SectionLabel("Contacts on DuoChat")
            if (people.isEmpty()) EmptyHint("No one here yet. Ask a friend to sign up!")
            LazyColumn {
                items(people, key = { it.id }) { p ->
                    Row(Modifier.fillMaxWidth().clickable { onOpen(p.id) }.padding(16.dp, 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(p.name)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(p.name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                            Text(p.about, color = Muted, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(vm: AppViewModel, onBack: () -> Unit) {
    val me by vm.me.collectAsState()
    val busy by vm.busy.collectAsState()
    var name by remember(me?.id) { mutableStateOf(me?.name ?: "") }
    var about by remember(me?.id) { mutableStateOf(me?.about ?: "") }
    Scaffold(topBar = { GreenBar("Profile", onBack) }) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Avatar(name.ifBlank { "?" }, 112.dp) }
            OutlinedTextField(name, { name = it.take(40) }, Modifier.fillMaxWidth(), label = { Text("Name") }, singleLine = true)
            OutlinedTextField(about, { about = it.take(140) }, Modifier.fillMaxWidth(), label = { Text("About") })
            OutlinedTextField(me?.phone ?: "", {}, Modifier.fillMaxWidth(), label = { Text("Phone") }, readOnly = true, enabled = false)
            Button({ vm.updateProfile(name, about, onBack) }, Modifier.fillMaxWidth().height(48.dp), enabled = name.isNotBlank() && !busy) {
                Text(if (busy) "Saving..." else "Save")
            }
        }
    }
}
