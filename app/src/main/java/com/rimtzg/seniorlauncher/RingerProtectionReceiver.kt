package com.rimtzg.seniorlauncher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.util.Log

/**
 * Protección contra silenciamiento accidental (Sección 6.2).
 * Restaura el modo normal y el volumen máximo del timbre si el usuario baja el volumen
 * por debajo del 80% o activa silencio/vibración con los botones físicos.
 */
class RingerProtectionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != AudioManager.RINGER_MODE_CHANGED_ACTION &&
            action != VOLUME_CHANGED_ACTION
        ) {
            return
        }

        if (SeniorPreferences(context).desiredRingerMode != AudioManager.RINGER_MODE_NORMAL) {
            return
        }

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxRingVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_RING)
        if (maxRingVolume <= 0) return

        val currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_RING)
        val minAllowedVolume = (maxRingVolume * 0.8f).toInt().coerceAtLeast(1)

        if (audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
            try {
                audioManager.ringerMode = AudioManager.RINGER_MODE_NORMAL
            } catch (e: SecurityException) {
                Log.w(TAG, "No se pudo restaurar ringerMode sin permiso DND", e)
            }
        }

        if (currentVolume < minAllowedVolume) {
            try {
                audioManager.setStreamVolume(
                    AudioManager.STREAM_RING,
                    maxRingVolume,
                    0
                )
            } catch (e: SecurityException) {
                Log.w(TAG, "No se pudo restaurar volumen del timbre", e)
            }
        }
    }

    companion object {
        private const val TAG = "RingerProtection"
        const val VOLUME_CHANGED_ACTION = "android.media.VOLUME_CHANGED_ACTION"
    }
}
