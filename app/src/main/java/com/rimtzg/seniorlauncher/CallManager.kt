package com.rimtzg.seniorlauncher

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.VideoProfile
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveCallState(
    val phoneNumber: String,
    val contactName: String?,
    val photoUri: String?,
    val isUnknownNumber: Boolean,
    val callState: Int,
    val isSpeakerOn: Boolean,
    val connectTimeMillis: Long
)

/**
 * Administrador singleton de la llamada activa gestionada por SeniorInCallService.
 */
object CallManager {

    private val _activeCallState = MutableStateFlow<ActiveCallState?>(null)
    val activeCallState: StateFlow<ActiveCallState?> = _activeCallState.asStateFlow()

    private var currentCall: Call? = null
    private var inCallService: InCallService? = null

    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            val current = _activeCallState.value ?: return
            val connectTime = if (state == Call.STATE_ACTIVE && current.connectTimeMillis == 0L) {
                System.currentTimeMillis()
            } else {
                current.connectTimeMillis
            }
            _activeCallState.value = current.copy(
                callState = state,
                connectTimeMillis = connectTime
            )
        }
    }

    fun onCallAdded(service: InCallService, call: Call) {
        inCallService = service
        currentCall?.unregisterCallback(callCallback)
        currentCall = call
        call.registerCallback(callCallback)

        val phoneNumber = call.details?.handle?.schemeSpecificPart?.trim().orEmpty()
        val (contactName, photoUri) = resolveContact(service, phoneNumber)
        @Suppress("DEPRECATION")
        val initialState = call.state
        @Suppress("DEPRECATION")
        val speakerOn = (service.callAudioState?.route ?: 0) == CallAudioState.ROUTE_SPEAKER

        _activeCallState.value = ActiveCallState(
            phoneNumber = phoneNumber.ifEmpty { service.getString(R.string.incall_private_number) },
            contactName = contactName,
            photoUri = photoUri,
            isUnknownNumber = contactName == null,
            callState = initialState,
            isSpeakerOn = speakerOn,
            connectTimeMillis = if (initialState == Call.STATE_ACTIVE) System.currentTimeMillis() else 0L
        )
    }

    fun onCallRemoved(call: Call) {
        if (currentCall == call) {
            call.unregisterCallback(callCallback)
            currentCall = null
            _activeCallState.value = null
            inCallService = null
        }
    }

    fun onAudioStateChanged(audioState: CallAudioState) {
        val current = _activeCallState.value ?: return
        _activeCallState.value = current.copy(
            isSpeakerOn = audioState.route == CallAudioState.ROUTE_SPEAKER
        )
    }

    fun answer() {
        currentCall?.answer(VideoProfile.STATE_AUDIO_ONLY)
    }

    fun hangup() {
        val call = currentCall ?: return
        @Suppress("DEPRECATION")
        if (call.state == Call.STATE_RINGING) {
            call.reject(false, null)
        } else {
            call.disconnect()
        }
    }

    fun toggleSpeaker() {
        val service = inCallService ?: return
        val currentlyOn = _activeCallState.value?.isSpeakerOn ?: false
        val targetRoute = if (currentlyOn) {
            CallAudioState.ROUTE_EARPIECE
        } else {
            CallAudioState.ROUTE_SPEAKER
        }
        @Suppress("DEPRECATION")
        service.setAudioRoute(targetRoute)
        _activeCallState.value = _activeCallState.value?.copy(isSpeakerOn = !currentlyOn)
    }

    private fun resolveContact(context: Context, phoneNumber: String): Pair<String?, String?> {
        if (phoneNumber.isEmpty()) return null to null
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CONTACTS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return null to null
        }

        val lookupUri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(phoneNumber)
        )
        return runCatching {
            context.contentResolver.query(
                lookupUri,
                arrayOf(
                    ContactsContract.PhoneLookup.DISPLAY_NAME,
                    ContactsContract.PhoneLookup.PHOTO_URI
                ),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val name = cursor.getString(0)
                    val photo = cursor.getString(1)
                    name to photo
                } else {
                    null to null
                }
            } ?: (null to null)
        }.getOrDefault(null to null)
    }
}
