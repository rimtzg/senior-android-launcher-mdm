package com.rimtzg.seniorlauncher

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.telephony.SmsManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

/**
 * Orquestador de emergencias SOS y telemetría pasiva por SMS (Sección 6.3).
 */
object SosManager {

    private const val TAG = "SosManager"

    fun triggerSos(
        context: Context,
        onStatusUpdate: (String) -> Unit
    ) {
        val prefs = SeniorPreferences(context)
        val contacts = prefs.getEmergencyContactList()
        if (contacts.isEmpty()) {
            onStatusUpdate("Configura al menos un contacto de emergencia en Modo Admin.")
            return
        }

        onStatusUpdate("Obteniendo ubicación GPS...")
        fetchBestLocation(context) { location ->
            val smsBody = if (location != null) {
                "ALERTA SOS: Necesito ayuda. Mi ubicacion actual: https://maps.google.com/?q=${location.latitude},${location.longitude}"
            } else {
                "ALERTA SOS: Necesito ayuda. Ubicacion GPS no disponible en este momento."
            }

            sendSmsToContacts(context, contacts, smsBody)
            onStatusUpdate("SMS SOS enviado. Llamando al contacto principal...")
            callPrimaryWithSpeaker(context, contacts.first())
        }
    }

    fun sendLowBatteryAlertSms(context: Context, batteryPercent: Int) {
        val primary = SeniorPreferences(context).getPrimaryEmergencyContact() ?: return
        val message = "AVISO BATERIA BAJA ($batteryPercent%): El telefono esta por apagarse. Por favor recuerda conectarlo al cargador."
        sendSmsToContacts(context, listOf(primary), message)
    }

    @SuppressLint("MissingPermission")
    private fun fetchBestLocation(
        context: Context,
        onResult: (Location?) -> Unit
    ) {
        val hasLocationPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        if (!hasLocationPermission) {
            onResult(null)
            return
        }

        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        val cancellationToken = CancellationTokenSource()

        fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellationToken.token)
            .addOnSuccessListener { current ->
                if (current != null) {
                    onResult(current)
                } else {
                    fusedClient.lastLocation
                        .addOnSuccessListener { last ->
                            onResult(last ?: getFallbackLocationManager(context))
                        }
                        .addOnFailureListener {
                            onResult(getFallbackLocationManager(context))
                        }
                }
            }
            .addOnFailureListener {
                onResult(getFallbackLocationManager(context))
            }
    }

    @SuppressLint("MissingPermission")
    private fun getFallbackLocationManager(context: Context): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        return providers.firstNotNullOfOrNull { provider ->
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        }
    }

    private fun sendSmsToContacts(
        context: Context,
        contacts: List<String>,
        message: String
    ) {
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.SEND_SMS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.w(TAG, "Permiso SEND_SMS no concedido")
            return
        }

        val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        }

        contacts.forEach { phone ->
            try {
                val parts = smsManager.divideMessage(message)
                smsManager.sendMultipartTextMessage(phone, null, parts, null, null)
            } catch (e: Exception) {
                Log.e(TAG, "Error enviando SMS a $phone", e)
            }
        }
    }

    private fun callPrimaryWithSpeaker(context: Context, phoneNumber: String) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        @Suppress("DEPRECATION")
        audioManager.isSpeakerphoneOn = true

        val hasCallPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        val action = if (hasCallPermission) Intent.ACTION_CALL else Intent.ACTION_DIAL
        val callIntent = Intent(action, Uri.parse("tel:$phoneNumber")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(callIntent) }
            .onFailure { Log.e(TAG, "Error iniciando llamada SOS", it) }
    }
}
