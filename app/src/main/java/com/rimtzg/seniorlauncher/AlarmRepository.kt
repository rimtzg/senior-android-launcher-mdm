package com.rimtzg.seniorlauncher

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class SeniorAlarm(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val label: String,
    val enabled: Boolean
)

/**
 * Persistencia y programación exacta de múltiples alarmas diarias usando AlarmManager.setAlarmClock.
 */
object AlarmRepository {

    private const val TAG = "AlarmRepository"
    private const val PREFS_NAME = "senior_alarms_prefs"
    private const val KEY_ALARMS_JSON = "alarms_json"
    private const val KEY_NEXT_ID = "next_alarm_id"

    fun loadAlarms(context: Context): List<SeniorAlarm> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ALARMS_JSON, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        SeniorAlarm(
                            id = obj.getInt("id"),
                            hour = obj.getInt("hour"),
                            minute = obj.getInt("minute"),
                            label = obj.optString("label", ""),
                            enabled = obj.optBoolean("enabled", true)
                        )
                    )
                }
            }.sortedWith(compareBy({ it.hour }, { it.minute }))
        }.getOrDefault(emptyList())
    }

    fun addAlarm(context: Context, hour: Int, minute: Int, label: String): List<SeniorAlarm> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val nextId = prefs.getInt(KEY_NEXT_ID, 100)
        prefs.edit().putInt(KEY_NEXT_ID, nextId + 1).apply()

        val alarm = SeniorAlarm(
            id = nextId,
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            label = label.trim(),
            enabled = true
        )
        val updated = (loadAlarms(context) + alarm).sortedWith(compareBy({ it.hour }, { it.minute }))
        saveAlarms(context, updated)
        scheduleAlarm(context, alarm)
        return updated
    }

    fun toggleAlarm(context: Context, alarmId: Int, enabled: Boolean): List<SeniorAlarm> {
        val updated = loadAlarms(context).map { alarm ->
            if (alarm.id == alarmId) {
                val next = alarm.copy(enabled = enabled)
                if (enabled) scheduleAlarm(context, next) else cancelAlarm(context, next.id)
                next
            } else {
                alarm
            }
        }
        saveAlarms(context, updated)
        return updated
    }

    fun updateAlarm(
        context: Context,
        alarmId: Int,
        hour: Int,
        minute: Int,
        label: String,
        enabled: Boolean
    ): List<SeniorAlarm> {
        val updated = loadAlarms(context).map { alarm ->
            if (alarm.id == alarmId) {
                val next = alarm.copy(
                    hour = hour.coerceIn(0, 23),
                    minute = minute.coerceIn(0, 59),
                    label = label.trim(),
                    enabled = enabled
                )
                if (enabled) scheduleAlarm(context, next) else cancelAlarm(context, next.id)
                next
            } else {
                alarm
            }
        }.sortedWith(compareBy({ it.hour }, { it.minute }))
        saveAlarms(context, updated)
        return updated
    }

    fun deleteAlarm(context: Context, alarmId: Int): List<SeniorAlarm> {
        cancelAlarm(context, alarmId)
        val updated = loadAlarms(context).filterNot { it.id == alarmId }
        saveAlarms(context, updated)
        return updated
    }

    fun scheduleAlarm(context: Context, alarm: SeniorAlarm) {
        if (!alarm.enabled) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val triggerCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, alarm.hour)
            set(Calendar.MINUTE, alarm.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val pendingIntent = buildPendingIntent(context, alarm)
        val showIntent = PendingIntent.getActivity(
            context,
            alarm.id,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val info = AlarmManager.AlarmClockInfo(triggerCal.timeInMillis, showIntent)

        runCatching {
            alarmManager.setAlarmClock(info, pendingIntent)
        }.onFailure {
            Log.w(TAG, "No se pudo programar alarma exacta ${alarm.id}", it)
        }
    }

    fun cancelAlarm(context: Context, alarmId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun rescheduleAllEnabled(context: Context) {
        loadAlarms(context).filter { it.enabled }.forEach { scheduleAlarm(context, it) }
    }

    private fun buildPendingIntent(context: Context, alarm: SeniorAlarm): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(EXTRA_ALARM_ID, alarm.id)
            putExtra(EXTRA_ALARM_LABEL, alarm.label)
            putExtra(EXTRA_ALARM_HOUR, alarm.hour)
            putExtra(EXTRA_ALARM_MINUTE, alarm.minute)
        }
        return PendingIntent.getBroadcast(
            context,
            alarm.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun saveAlarms(context: Context, alarms: List<SeniorAlarm>) {
        val array = JSONArray()
        alarms.forEach { alarm ->
            array.put(
                JSONObject().apply {
                    put("id", alarm.id)
                    put("hour", alarm.hour)
                    put("minute", alarm.minute)
                    put("label", alarm.label)
                    put("enabled", alarm.enabled)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ALARMS_JSON, array.toString())
            .apply()
    }

    const val EXTRA_ALARM_ID = "alarm_id"
    const val EXTRA_ALARM_LABEL = "alarm_label"
    const val EXTRA_ALARM_HOUR = "alarm_hour"
    const val EXTRA_ALARM_MINUTE = "alarm_minute"
}
