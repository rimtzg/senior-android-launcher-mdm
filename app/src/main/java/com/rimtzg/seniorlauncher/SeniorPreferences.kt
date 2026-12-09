package com.rimtzg.seniorlauncher

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioManager

/**
 * Persistencia local para configuración del Launcher y puerta trasera de administración.
 */
class SeniorPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var adminPin: String
        get() = prefs.getString(KEY_ADMIN_PIN, DEFAULT_PIN) ?: DEFAULT_PIN
        set(value) = prefs.edit().putString(KEY_ADMIN_PIN, value).apply()

    /**
     * Lista de teléfonos de emergencia separados por coma. El primero es el contacto principal.
     */
    var emergencyContactsRaw: String
        get() = prefs.getString(KEY_EMERGENCY_CONTACTS, "") ?: ""
        set(value) = prefs.edit().putString(KEY_EMERGENCY_CONTACTS, value).apply()

    var use24HourClock: Boolean
        get() = prefs.getBoolean(KEY_USE_24H_CLOCK, false)
        set(value) = prefs.edit().putBoolean(KEY_USE_24H_CLOCK, value).apply()

    var strictSpamBlocking: Boolean
        get() = prefs.getBoolean(KEY_STRICT_SPAM_BLOCKING, false)
        set(value) = prefs.edit().putBoolean(KEY_STRICT_SPAM_BLOCKING, value).apply()

    var desiredRingerMode: Int
        get() = prefs.getInt(KEY_DESIRED_RINGER_MODE, AudioManager.RINGER_MODE_NORMAL)
        set(value) = prefs.edit().putInt(KEY_DESIRED_RINGER_MODE, value).apply()

    var lowBatterySmsSentThisCycle: Boolean
        get() = prefs.getBoolean(KEY_LOW_BATTERY_SMS_SENT, false)
        set(value) = prefs.edit().putBoolean(KEY_LOW_BATTERY_SMS_SENT, value).apply()

    fun getEmergencyContactList(): List<String> =
        emergencyContactsRaw
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    fun getPrimaryEmergencyContact(): String? =
        getEmergencyContactList().firstOrNull()

    companion object {
        private const val PREFS_NAME = "senior_launcher_prefs"
        private const val KEY_ADMIN_PIN = "admin_pin"
        private const val KEY_EMERGENCY_CONTACTS = "emergency_contacts"
        private const val KEY_USE_24H_CLOCK = "use_24h_clock"
        private const val KEY_STRICT_SPAM_BLOCKING = "strict_spam_blocking"
        private const val KEY_DESIRED_RINGER_MODE = "desired_ringer_mode"
        private const val KEY_LOW_BATTERY_SMS_SENT = "low_battery_sms_sent"
        const val DEFAULT_PIN = "1234"
    }
}
