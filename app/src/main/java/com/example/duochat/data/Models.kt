package com.example.duochat.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class User(val id: Int, val phone: String, val name: String, val about: String, val online: Boolean = false)
data class Message(val id: Int, val sender_id: Int, val receiver_id: Int, val text: String, val created_at: String, val status: Int)
data class ChatSummary(val user: User, val last: Message?, val unread: Int)
data class StatusItem(val id: Int, val user: User, val text: String, val created_at: String, val viewed: Boolean)
data class CallItem(val id: Int, val other: User, val kind: String, val direction: String, val created_at: String)
data class AuthResponse(val token: String, val user: User)
data class OtpResponse(val ok: Boolean, val dev_code: String? = null)
data class OkResponse(val ok: Boolean)
data class WsEvent(val type: String, val message: Message? = null, val by: Int? = null, val ids: List<Int>? = null)

data class PhoneBody(val phone: String)
data class VerifyBody(val phone: String, val code: String)
data class ProfileBody(val name: String, val about: String)
data class SendBody(val to: Int, val text: String)
data class StatusBody(val text: String)
data class CallBody(val to: Int, val kind: String)

private fun parseIso(s: String): Date? = runCatching {
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(s)
}.getOrNull()

fun clock(iso: String): String =
    parseIso(iso)?.let { SimpleDateFormat("HH:mm", Locale.getDefault()).format(it) } ?: ""

private fun sameDay(a: Calendar, b: Calendar) =
    a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

/** "10:16" for today, "Yesterday", otherwise "dd/MM/yy". */
fun dayLabel(iso: String): String {
    val d = parseIso(iso) ?: return ""
    val c = Calendar.getInstance().apply { time = d }
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    return when {
        sameDay(Calendar.getInstance(), c) -> clock(iso)
        sameDay(yesterday, c) -> "Yesterday"
        else -> SimpleDateFormat("dd/MM/yy", Locale.getDefault()).format(d)
    }
}
