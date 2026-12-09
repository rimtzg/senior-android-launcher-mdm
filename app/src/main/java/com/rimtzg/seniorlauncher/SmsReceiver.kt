package com.rimtzg.seniorlauncher

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

/**
 * Recibe SMS entrantes y, solo si el remitente es un contacto, muestra la alerta
 * "Nuevo mensaje de {contacto}" con sonido y voz.
 */
class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        val sender = messages.firstOrNull()?.originatingAddress ?: return

        if (ActiveConversation.matches(sender)) {
            val body = messages.joinToString(" ") { it.messageBody.orEmpty() }
            ActiveConversation.listener?.invoke(sender, body)
            return
        }

        val name = MessagesRepository.resolveName(context, sender) ?: return

        val alertIntent = Intent(context, NewMessageActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(NewMessageActivity.EXTRA_CONTACT_NAME, name)
        }

        postFullScreenNotification(context, name, alertIntent)
        runCatching { context.startActivity(alertIntent) }
    }

    private fun postFullScreenNotification(context: Context, name: String, alertIntent: Intent) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.btn_messages),
                NotificationManager.IMPORTANCE_HIGH
            )
        )
        val pending = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            alertIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle(context.getString(R.string.msg_new_from, name))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .setFullScreenIntent(pending, true)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val CHANNEL_ID = "new_message"
        const val NOTIFICATION_ID = 7001
    }
}
