package com.rimtzg.seniorlauncher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Receptor que se activa cuando suena una alarma programada, reprograma la siguiente ocurrencia
 * diaria y lanza la pantalla AlarmRingActivity.
 */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getIntExtra(AlarmRepository.EXTRA_ALARM_ID, -1)
        val label = intent.getStringExtra(AlarmRepository.EXTRA_ALARM_LABEL).orEmpty()
        val hour = intent.getIntExtra(AlarmRepository.EXTRA_ALARM_HOUR, 0)
        val minute = intent.getIntExtra(AlarmRepository.EXTRA_ALARM_MINUTE, 0)

        if (alarmId != -1) {
            AlarmRepository.loadAlarms(context)
                .firstOrNull { it.id == alarmId && it.enabled }
                ?.let { AlarmRepository.scheduleAlarm(context, it) }
        }

        val ringIntent = Intent(context, AlarmRingActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(AlarmRepository.EXTRA_ALARM_LABEL, label)
            putExtra(AlarmRepository.EXTRA_ALARM_HOUR, hour)
            putExtra(AlarmRepository.EXTRA_ALARM_MINUTE, minute)
        }
        context.startActivity(ringIntent)
    }
}

/**
 * Reprograma todas las alarmas activas tras reiniciar el teléfono.
 */
class AlarmBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            AlarmRepository.rescheduleAllEnabled(context)
            TimerRepository.rescheduleIfRunning(context)
        }
    }
}
