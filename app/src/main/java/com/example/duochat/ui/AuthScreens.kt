package com.example.duochat.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.duochat.data.AppViewModel

@Composable
fun WelcomeScreen(vm: AppViewModel, onNext: (String) -> Unit) {
    var phone by remember { mutableStateOf("") }
    val busy by vm.busy.collectAsState()
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(72.dp))
        Box(Modifier.size(72.dp).clip(RoundedCornerShape(18.dp)).background(Green), contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Filled.Chat, null, tint = Color.White, modifier = Modifier.size(40.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text("DuoChat", fontSize = 32.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text("Simple, private chats with the people who matter.", color = Muted, textAlign = TextAlign.Center)
        Spacer(Modifier.height(48.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField("+255", {}, Modifier.width(96.dp), readOnly = true, singleLine = true)
            OutlinedTextField(
                phone, { phone = it.filter(Char::isDigit).take(9) }, Modifier.weight(1f),
                label = { Text("Phone number") }, placeholder = { Text("712345678") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            )
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { vm.requestOtp("255$phone") { onNext("255$phone") } },
            modifier = Modifier.fillMaxWidth().height(48.dp), enabled = phone.length == 9 && !busy,
        ) { Text(if (busy) "Please wait..." else "Continue") }
        Spacer(Modifier.weight(1f))
        Text("By continuing you agree to our Terms and Privacy Policy.", fontSize = 12.sp, color = Muted, textAlign = TextAlign.Center)
    }
}

@Composable
fun OtpScreen(vm: AppViewModel, phone: String, onBack: () -> Unit, onVerified: () -> Unit) {
    var code by remember { mutableStateOf("") }
    val busy by vm.busy.collectAsState()
    val dev by vm.devCode.collectAsState()
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Scaffold(topBar = { GreenBar("Verify number", onBack) }) { pad ->
        Column(Modifier.padding(pad).padding(24.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Text("Enter the 6-digit code we sent to +$phone.")
            if (dev != null) Text("Dev mode: your code is $dev", color = GreenDark, fontWeight = FontWeight.SemiBold)
            BasicTextField(
                value = code,
                modifier = Modifier.focusRequester(focus),
                onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) code = it },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                decorationBox = { inner ->
                    Box { Box(Modifier.size(1.dp).alpha(0f)) { inner() }
                    Row(Modifier.clickable { focus.requestFocus() }, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(6) { i ->
                            val active = i == code.length
                            Box(
                                Modifier.weight(1f).height(56.dp).border(
                                    BorderStroke(if (active) 2.dp else 1.dp, if (active) Green else Color(0xFF8D9893)),
                                    RoundedCornerShape(12.dp),
                                ),
                                contentAlignment = Alignment.Center,
                            ) { Text(code.getOrNull(i)?.toString() ?: "", fontSize = 24.sp, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                    }
                },
            )
            TextButton({ vm.requestOtp(phone) {} }, Modifier.fillMaxWidth()) { Text("Resend code") }
            Button(
                onClick = { vm.verify(phone, code, onVerified) },
                modifier = Modifier.fillMaxWidth().height(48.dp), enabled = code.length == 6 && !busy,
            ) { Text(if (busy) "Verifying..." else "Verify") }
        }
    }
}
