package com.rimtzg.seniorlauncher

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * Temporizador único: guarda la hora de fin y la programa con AlarmManager.
 */
object TimerRepository {
    private const val TAG = "TimerRepository"
    private const val PREFS = "senior_timer"
    private const val KEY_END = "end_time_ms"
    private const val REQUEST_CODE = 9001

    fun getEndTime(context: Context): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_END, 0L)

    fun remainingMs(context: Context): Long {
        val end = getEndTime(context)
        return if (end <= 0L) 0L else (end - System.currentTimeMillis()).coerceAtLeast(0L)
    }

    fun isRunning(context: Context): Boolean {
        val end = getEndTime(context)
        return end > System.currentTimeMillis()
    }

    fun start(context: Context, minutes: Int) {
        val end = System.currentTimeMillis() + minutes * 60_000L
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(KEY_END, end).apply()
        schedule(context, end)
    }

    fun cancel(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_END).apply()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(buildPendingIntent(context))
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_END).apply()
    }

    fun rescheduleIfRunning(context: Context) {
        val end = getEndTime(context)
        if (end > System.currentTimeMillis()) schedule(context, end)
    }

    private fun schedule(context: Context, endMs: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val showIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(endMs, showIntent),
                buildPendingIntent(context)
            )
        }.onFailure { Log.w(TAG, "No se pudo programar el temporizador", it) }
    }

    private fun buildPendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, TimerReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
}

/** Se activa cuando termina el temporizador y lanza la pantalla de aviso. */
class TimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        TimerRepository.clear(context)
        context.startActivity(
            Intent(context, TimerRingActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
        )
    }
}
