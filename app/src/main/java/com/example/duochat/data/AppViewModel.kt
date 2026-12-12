package com.example.duochat.data

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import retrofit2.HttpException
import java.io.IOException

fun errMsg(e: Throwable): String = when (e) {
    is HttpException ->
        if (e.code() == 422) "Please check what you typed"
        else runCatching {
            JSONObject(e.response()?.errorBody()?.string() ?: "")
                .getString("detail")
        }.getOrDefault("Server error (${e.code()})")

    is IOException ->
        "Network error (${e.javaClass.simpleName}): ${e.message ?: e.cause?.message ?: "No details"}"

    else -> "${e.javaClass.simpleName}: ${e.message ?: "Something went wrong"}"
}


class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("duochat", Context.MODE_PRIVATE)
    private val gson = Gson()

    private val _token = MutableStateFlow<String?>(null); val token = _token.asStateFlow()
    private val _me = MutableStateFlow<User?>(null); val me = _me.asStateFlow()
    private val _chats = MutableStateFlow<List<ChatSummary>>(emptyList()); val chats = _chats.asStateFlow()
    private val _people = MutableStateFlow<List<User>>(emptyList()); val people = _people.asStateFlow()
    private val _users = MutableStateFlow<Map<Int, User>>(emptyMap()); val users = _users.asStateFlow()
    private val _messages = MutableStateFlow<Map<Int, List<Message>>>(emptyMap()); val messages = _messages.asStateFlow()
    private val _statuses = MutableStateFlow<List<StatusItem>>(emptyList()); val statuses = _statuses.asStateFlow()
    private val _calls = MutableStateFlow<List<CallItem>>(emptyList()); val calls = _calls.asStateFlow()
    private val _error = MutableStateFlow<String?>(null); val error = _error.asStateFlow()
    private val _busy = MutableStateFlow(false); val busy = _busy.asStateFlow()
    private val _devCode = MutableStateFlow<String?>(null); val devCode = _devCode.asStateFlow()
    private val openChatId = MutableStateFlow<Int?>(null)
    private var wsJob: Job? = null
    private var ws: WebSocket? = null

    init {
        prefs.getString("token", null)?.let { t ->
            Net.token = t; _token.value = t; startSession()
        }
    }

    fun clearError() { _error.value = null }
    private fun fail(e: Throwable) { _error.value = errMsg(e) }

    // ---------- auth ----------
    fun requestOtp(phone: String, onOk: () -> Unit) = viewModelScope.launch {
        _busy.value = true
        runCatching { Net.api.requestOtp(PhoneBody(phone)) }
            .onSuccess { _devCode.value = it.dev_code; onOk() }.onFailure(::fail)
        _busy.value = false
    }

    fun verify(phone: String, code: String, onOk: () -> Unit) = viewModelScope.launch {
        _busy.value = true
        runCatching { Net.api.verify(VerifyBody(phone, code)) }.onSuccess { r ->
            Net.token = r.token
            prefs.edit().putString("token", r.token).apply()
            _token.value = r.token; _me.value = r.user; _devCode.value = null
            startSession(); onOk()
        }.onFailure(::fail)
        _busy.value = false
    }

    fun logout() {
        wsJob?.cancel(); ws?.close(1000, null)
        prefs.edit().clear().apply()
        Net.token = null
        _token.value = null; _me.value = null
        _chats.value = emptyList(); _people.value = emptyList(); _users.value = emptyMap()
        _messages.value = emptyMap(); _statuses.value = emptyList(); _calls.value = emptyList()
    }

    private fun startSession() {
        viewModelScope.launch {
            runCatching { Net.api.me() }.onSuccess { _me.value = it }
                .onFailure { if (it is HttpException && it.code() == 401) logout() }
            refreshAll()
        }
        connectWs()
    }

    // ---------- loading (failures are silent: lists simply stay as they were) ----------
    fun refreshAll() { refreshChats(); refreshStatuses(); refreshCalls() }

    fun refreshChats() = viewModelScope.launch {
        runCatching { Net.api.chats() }.onSuccess { list ->
            _chats.value = list
            _users.update { it + list.associate { c -> c.user.id to c.user } }
        }
    }
    fun refreshPeople(q: String = "") = viewModelScope.launch {
        runCatching { Net.api.users(q.ifBlank { null }) }.onSuccess { list ->
            _people.value = list
            _users.update { it + list.associateBy { u -> u.id } }
        }
    }
    fun refreshStatuses() = viewModelScope.launch { runCatching { Net.api.statuses() }.onSuccess { _statuses.value = it } }
    fun refreshCalls() = viewModelScope.launch { runCatching { Net.api.calls() }.onSuccess { _calls.value = it } }

    // ---------- chat ----------
    fun openChat(id: Int) {
        openChatId.value = id
        viewModelScope.launch {
            runCatching { Net.api.user(id) }.onSuccess { u -> _users.update { it + (id to u) } }
            runCatching { Net.api.messages(id) }.onSuccess { list -> _messages.update { it + (id to list) } }
                .onFailure(::fail)
            runCatching { Net.api.markRead(id) }
            refreshChats()
        }
    }
    fun closeChat() { openChatId.value = null }

    fun send(to: Int, text: String) {
        val t = text.trim()
        if (t.isEmpty()) return
        viewModelScope.launch {
            runCatching { Net.api.send(SendBody(to, t)) }.onSuccess { m ->
                _messages.update { map -> map + (to to ((map[to] ?: emptyList()).filter { it.id != m.id } + m)) }
                refreshChats()
            }.onFailure(::fail)
        }
    }

    // ---------- profile, status, calls ----------
    fun updateProfile(name: String, about: String, onOk: () -> Unit) = viewModelScope.launch {
        _busy.value = true
        runCatching { Net.api.updateMe(ProfileBody(name.trim(), about.trim())) }
            .onSuccess { _me.value = it; onOk() }.onFailure(::fail)
        _busy.value = false
    }
    fun addStatus(text: String) = viewModelScope.launch {
        runCatching { Net.api.addStatus(StatusBody(text.trim())) }.onSuccess { refreshStatuses() }.onFailure(::fail)
    }
    fun viewStatus(id: Int) = viewModelScope.launch {
        runCatching { Net.api.viewStatus(id) }; refreshStatuses()
    }
    fun logCall(to: Int, kind: String = "audio") = viewModelScope.launch {
        runCatching { Net.api.addCall(CallBody(to, kind)) }.onSuccess { refreshCalls() }.onFailure(::fail)
    }

    // ---------- realtime ----------
    private fun connectWs() {
        wsJob?.cancel()
        wsJob = viewModelScope.launch(Dispatchers.IO) {
            while (isActive && Net.token != null) {
                val closed = CompletableDeferred<Unit>()
                val url = Config.BASE_URL.replaceFirst("http", "ws") + "ws?token=" + Net.token
                ws = Net.client.newWebSocket(Request.Builder().url(url).build(), object : WebSocketListener() {
                    override fun onMessage(webSocket: WebSocket, text: String) = handleEvent(text)
                    override fun onClosed(webSocket: WebSocket, code: Int, reason: String) { closed.complete(Unit) }
                    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) { closed.complete(Unit) }
                })
                closed.await()
                delay(3000)   // reconnect
            }
        }
    }

    private fun handleEvent(text: String) {
        val e = runCatching { gson.fromJson(text, WsEvent::class.java) }.getOrNull() ?: return
        when (e.type) {
            "message" -> e.message?.let { m ->
                _messages.update { map ->
                    val list = map[m.sender_id]
                    if (list == null || list.any { it.id == m.id }) map else map + (m.sender_id to (list + m))
                }
                if (openChatId.value == m.sender_id) viewModelScope.launch { runCatching { Net.api.markRead(m.sender_id) } }
                refreshChats()
            }
            "read" -> {
                val by = e.by ?: return
                val ids = e.ids?.toSet() ?: return
                _messages.update { map ->
                    val list = map[by] ?: return@update map
                    map + (by to list.map { if (it.id in ids) it.copy(status = 2) else it })
                }
            }
        }
    }

    override fun onCleared() { wsJob?.cancel(); ws?.close(1000, null) }
}
