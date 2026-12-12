package com.example.duochat.ui

import android.widget.Toast
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.duochat.data.AppViewModel

@Composable
fun DuoChatApp(vm: AppViewModel = viewModel()) {
    val nav = rememberNavController()
    val ctx = LocalContext.current
    val token by vm.token.collectAsState()
    val err by vm.error.collectAsState()
    val start = remember { if (vm.token.value != null) "main" else "welcome" }

    LaunchedEffect(err) { err?.let { Toast.makeText(ctx, it, Toast.LENGTH_LONG).show(); vm.clearError() } }
    LaunchedEffect(token) {   // logged out (or token rejected) -> back to Welcome
        val r = nav.currentDestination?.route
        if (token == null && r != null && r != "welcome" && r != "otp/{phone}") {
            nav.navigate("welcome") { popUpTo(nav.graph.id) { inclusive = true } }
        }
    }

    NavHost(nav, startDestination = start) {
        composable("welcome") { WelcomeScreen(vm) { phone -> nav.navigate("otp/$phone") } }
        composable("otp/{phone}") { e ->
            OtpScreen(vm, e.arguments?.getString("phone") ?: "", onBack = { nav.popBackStack() }) {
                nav.navigate("main") { popUpTo("welcome") { inclusive = true } }
            }
        }
        composable("main") {
            MainScreen(vm, onOpenChat = { nav.navigate("chat/$it") }, onNewChat = { nav.navigate("newchat") }, onProfile = { nav.navigate("profile") })
        }
        composable("chat/{id}", listOf(navArgument("id") { type = NavType.IntType })) { e ->
            val id = e.arguments!!.getInt("id")
            ChatRoomScreen(vm, id, onBack = { nav.popBackStack() }, onInfo = { nav.navigate("info/$id") })
        }
        composable("info/{id}", listOf(navArgument("id") { type = NavType.IntType })) { e ->
            ContactInfoScreen(vm, e.arguments!!.getInt("id"), onBack = { nav.popBackStack() })
        }
        composable("newchat") {
            NewChatScreen(vm, onBack = { nav.popBackStack() }, onOpen = { id ->
                nav.navigate("chat/$id") { popUpTo("newchat") { inclusive = true } }
            })
        }
        composable("profile") { ProfileScreen(vm) { nav.popBackStack() } }
    }
}
