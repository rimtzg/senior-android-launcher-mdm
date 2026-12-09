package com.rimtzg.seniorlauncher

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject

data class SmsMessage(
    val address: String,
    val body: String,
    val timestamp: Long,
    val isSent: Boolean
)

data class SmsConversation(
    val address: String,
    val displayName: String,
    val lastMessage: String,
    val lastTimestamp: Long
)

/**
 * Conversación abierta en pantalla: si llega un SMS de ese remitente, no se muestra la alerta
 * y se entrega al listener para vibrar y anunciar el texto.
 */
object ActiveConversation {
    @Volatile var address: String? = null
    @Volatile var listener: ((sender: String, body: String) -> Unit)? = null

    fun matches(sender: String): Boolean {
        val open = address ?: return false
        return MessagesRepository.normalize(open) == MessagesRepository.normalize(sender)
    }
}

/**
 * Lee los SMS recibidos del proveedor del sistema y guarda localmente los enviados desde el launcher.
 */
object MessagesRepository {
    private const val PREFS = "senior_messages_prefs"
    private const val KEY_SENT = "sent_json"

    fun canRead(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) ==
            PackageManager.PERMISSION_GRANTED

    fun normalize(address: String): String {
        val digits = address.filter { it.isDigit() }
        return if (digits.length > 10) digits.takeLast(10) else digits
    }

    private fun loadSent(context: Context): List<SmsMessage> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_SENT, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).map { i ->
                val o = array.getJSONObject(i)
                SmsMessage(o.getString("address"), o.getString("body"), o.getLong("ts"), true)
            }
        }.getOrDefault(emptyList())
    }

    private fun saveSent(context: Context, list: List<SmsMessage>) {
        val array = JSONArray()
        list.takeLast(500).forEach {
            array.put(
                JSONObject().put("address", it.address).put("body", it.body).put("ts", it.timestamp)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_SENT, array.toString()).apply()
    }

    private fun loadInbox(context: Context): List<SmsMessage> {
        if (!canRead(context)) return emptyList()
        return runCatching {
            context.contentResolver.query(
                Uri.parse("content://sms/inbox"),
                arrayOf("address", "body", "date"),
                null,
                null,
                "date DESC LIMIT 500"
            )?.use { c ->
                buildList {
                    while (c.moveToNext()) {
                        add(
                            SmsMessage(
                                address = c.getString(0).orEmpty(),
                                body = c.getString(1).orEmpty(),
                                timestamp = c.getLong(2),
                                isSent = false
                            )
                        )
                    }
                }
            }.orEmpty()
        }.getOrDefault(emptyList())
    }

    private fun allMessages(context: Context): List<SmsMessage> =
        loadInbox(context) + loadSent(context)

    fun resolveName(context: Context, address: String): String? {
        if (address.isBlank()) return null
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) !=
            PackageManager.PERMISSION_GRANTED
        ) return null
        val uri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(address)
        )
        return runCatching {
            context.contentResolver.query(
                uri, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null
            )?.use { if (it.moveToFirst()) it.getString(0)?.takeIf { n -> n.isNotBlank() } else null }
        }.getOrNull()
    }

    fun loadConversations(context: Context): List<SmsConversation> =
        allMessages(context)
            .groupBy { normalize(it.address).ifBlank { it.address } }
            .map { (_, msgs) ->
                val last = msgs.maxByOrNull { it.timestamp }!!
                val address = last.address
                SmsConversation(
                    address = address,
                    displayName = resolveName(context, address) ?: address,
                    lastMessage = last.body,
                    lastTimestamp = last.timestamp
                )
            }
            .sortedByDescending { it.lastTimestamp }

    fun loadThread(context: Context, address: String): List<SmsMessage> {
        val key = normalize(address).ifBlank { address }
        return allMessages(context)
            .filter { (normalize(it.address).ifBlank { it.address }) == key }
            .sortedBy { it.timestamp }
    }

    /** Envía el SMS y lo guarda localmente. Devuelve true si se envió. */
    fun send(context: Context, address: String, body: String): Boolean {
        if (address.isBlank() || body.isBlank()) return false
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) !=
            PackageManager.PERMISSION_GRANTED
        ) return false
        val ok = runCatching {
            val manager = context.getSystemService(SmsManager::class.java)
            val parts = manager.divideMessage(body)
            if (parts.size > 1) {
                manager.sendMultipartTextMessage(address, null, parts, null, null)
            } else {
                manager.sendTextMessage(address, null, body, null, null)
            }
        }.isSuccess
        if (ok) {
            saveSent(context, loadSent(context) + SmsMessage(address, body, System.currentTimeMillis(), true))
        }
        return ok
    }
}
