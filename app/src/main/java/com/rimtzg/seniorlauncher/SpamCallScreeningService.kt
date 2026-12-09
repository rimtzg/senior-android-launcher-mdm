package com.rimtzg.seniorlauncher

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallScreeningService
import androidx.core.content.ContextCompat

/**
 * Filtro de llamadas entrantes (Sección 6.2):
 * Consulta la agenda del dispositivo y los contactos de emergencia.
 * - Modo estricto: rechaza y silencia números desconocidos.
 * - Modo preventivo: permite la llamada y emite una alerta visual/TTS en el Launcher.
 */
class SpamCallScreeningService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        if (callDetails.callDirection != Call.Details.DIRECTION_INCOMING) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        val phoneNumber = callDetails.handle?.schemeSpecificPart?.trim().orEmpty()
        if (phoneNumber.isNotEmpty() && isKnownContact(phoneNumber)) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        val strictMode = SeniorPreferences(this).strictSpamBlocking
        if (strictMode) {
            val rejectResponse = CallResponse.Builder()
                .setDisallowCall(true)
                .setRejectCall(true)
                .setSilenceCall(true)
                .setSkipCallLog(false)
                .setSkipNotification(false)
                .build()
            respondToCall(callDetails, rejectResponse)
        } else {
            respondToCall(callDetails, CallResponse.Builder().build())
            val alertIntent = Intent(ACTION_UNKNOWN_CALLER_ALERT).apply {
                setPackage(packageName)
                putExtra(
                    EXTRA_PHONE_NUMBER,
                    phoneNumber.ifEmpty { getString(R.string.incall_private_number) }
                )
            }
            sendBroadcast(alertIntent)
        }
    }

    private fun isKnownContact(phoneNumber: String): Boolean {
        val cleanTarget = phoneNumber.filter { it.isDigit() }
        val isEmergency = SeniorPreferences(this).getEmergencyContactList().any { saved ->
            val cleanSaved = saved.filter { it.isDigit() }
            cleanSaved.isNotEmpty() &&
                (cleanSaved == cleanTarget ||
                    cleanSaved.endsWith(cleanTarget) ||
                    cleanTarget.endsWith(cleanSaved))
        }
        if (isEmergency) return true

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_CONTACTS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        val lookupUri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(phoneNumber)
        )
        return runCatching {
            contentResolver.query(
                lookupUri,
                arrayOf(ContactsContract.PhoneLookup._ID),
                null,
                null,
                null
            )?.use { cursor ->
                cursor.moveToFirst()
            } ?: false
        }.getOrDefault(false)
    }

    companion object {
        const val ACTION_UNKNOWN_CALLER_ALERT =
            "com.rimtzg.seniorlauncher.ACTION_UNKNOWN_CALLER_ALERT"
        const val EXTRA_PHONE_NUMBER = "phone_number"
    }
}
