package com.rimtzg.seniorlauncher.ui.screens

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAlarm
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rimtzg.seniorlauncher.R
import com.rimtzg.seniorlauncher.SeniorAlarm
import com.rimtzg.seniorlauncher.ui.theme.SeniorColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Pantalla de gestión de múltiples alarmas:
 * - Lista limpia con hora y etiqueta (sin switch ni eliminar).
 * - Al tocar una alarma anuncia "<etiqueta> a las <hora> <minuto>" y abre el modo edición.
 */
@Composable
fun AlarmsScreen(
    alarms: List<SeniorAlarm>,
    onAddAlarm: (hour: Int, minute: Int, label: String) -> Unit,
    onUpdateAlarm: (alarmId: Int, hour: Int, minute: Int, label: String, enabled: Boolean) -> Unit,
    onDeleteAlarm: (alarmId: Int) -> Unit,
    onAnnounce: (String) -> Unit,
    onBack: () -> Unit
) {
    var showAddForm by remember { mutableStateOf(false) }
    var editingAlarm by remember { mutableStateOf<SeniorAlarm?>(null) }
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)

    val addAlarmLabel = stringResource(R.string.btn_add_alarm)
    val backLabel = stringResource(R.string.btn_back)
    val defaultAlarmLabel = stringResource(R.string.alarm_default_label)

    val activeEditorAlarm = editingAlarm
    if (showAddForm || activeEditorAlarm != null) {
        AlarmEditorForm(
            existingAlarm = activeEditorAlarm,
            is24Hour = is24Hour,
            onAnnounce = onAnnounce,
            onSave = { hour, minute, label, enabled ->
                if (activeEditorAlarm != null) {
                    onUpdateAlarm(activeEditorAlarm.id, hour, minute, label, enabled)
                    editingAlarm = null
                } else {
                    onAddAlarm(hour, minute, label)
                    showAddForm = false
                }
            },
            onDelete = activeEditorAlarm?.let { target ->
                {
                    onDeleteAlarm(target.id)
                    editingAlarm = null
                }
            },
            onBack = {
                onAnnounce(backLabel)
                showAddForm = false
                editingAlarm = null
            }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SeniorColors.PureBlack)
            .navigationBarsPadding()
            .padding(10.dp)
    ) {
        Button(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SeniorColors.FavoritesBlue)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.btn_back),
                tint = SeniorColors.HighContrastWhite,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.btn_back),
                color = SeniorColors.HighContrastWhite,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (alarms.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.alarms_empty),
                    color = SeniorColors.HighContrastYellow,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(alarms, key = { it.id }) { alarm ->
                    AlarmCard(
                        alarm = alarm,
                        is24Hour = is24Hour,
                        defaultLabel = defaultAlarmLabel,
                        onClick = {
                            onAnnounce(buildSpokenAlarm(alarm, defaultAlarmLabel, is24Hour))
                            editingAlarm = alarm
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = {
                onAnnounce(addAlarmLabel)
                showAddForm = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SeniorColors.CallGreen)
        ) {
            Icon(
                imageVector = Icons.Filled.AddAlarm,
                contentDescription = stringResource(R.string.btn_add_alarm),
                tint = SeniorColors.HighContrastWhite,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.btn_add_alarm),
                color = SeniorColors.HighContrastWhite,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun AlarmCard(
    alarm: SeniorAlarm,
    is24Hour: Boolean,
    defaultLabel: String,
    onClick: () -> Unit
) {
    val timeText = formatAlarmTime(alarm.hour, alarm.minute, is24Hour)
    val labelText = alarm.label.ifBlank { defaultLabel }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SeniorColors.CardDark)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Text(
                text = timeText,
                color = if (alarm.enabled) SeniorColors.HighContrastYellow else Color.Gray,
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = labelText,
                color = if (alarm.enabled) SeniorColors.HighContrastWhite else Color.Gray,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AlarmEditorForm(
    existingAlarm: SeniorAlarm?,
    is24Hour: Boolean,
    onAnnounce: (String) -> Unit,
    onSave: (hour: Int, minute: Int, label: String, enabled: Boolean) -> Unit,
    onDelete: (() -> Unit)?,
    onBack: () -> Unit
) {
    var hour by remember(existingAlarm) { mutableIntStateOf(existingAlarm?.hour ?: 8) }
    var minute by remember(existingAlarm) { mutableIntStateOf(existingAlarm?.minute ?: 0) }
    var label by remember(existingAlarm) { mutableStateOf(existingAlarm?.label.orEmpty()) }
    var enabled by remember(existingAlarm) { mutableStateOf(existingAlarm?.enabled ?: true) }
    var wasLabelFocused by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showToggleConfirm by remember { mutableStateOf(false) }

    val hourTitle = stringResource(R.string.alarm_hour_label)
    val minuteTitle = stringResource(R.string.alarm_minute_label)
    val labelHint = stringResource(R.string.alarm_label_hint)
    val alarmOnSpeech = stringResource(R.string.tts_alarm_on)
    val alarmOffSpeech = stringResource(R.string.tts_alarm_off)
    val deleteConfirmTitle = stringResource(R.string.alarm_delete_confirm_title)
    val disableConfirmTitle = stringResource(R.string.alarm_disable_confirm_title)
    val enableConfirmTitle = stringResource(R.string.alarm_enable_confirm_title)
    val yesLabel = stringResource(R.string.btn_yes)
    val noLabel = stringResource(R.string.btn_no)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SeniorColors.PureBlack)
            .navigationBarsPadding()
            .padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onBack,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SeniorColors.FavoritesBlue)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.btn_back),
                    tint = SeniorColors.HighContrastWhite,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.btn_back),
                    color = SeniorColors.HighContrastWhite,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            if (onDelete != null) {
                Button(
                    onClick = {
                        onAnnounce(deleteConfirmTitle)
                        showDeleteConfirm = true
                    },
                    modifier = Modifier
                        .width(72.dp)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(0.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SeniorColors.SosRed)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.cd_delete_alarm),
                        tint = SeniorColors.HighContrastWhite,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val displayedHour = if (is24Hour) {
                hour
            } else {
                when (val h = hour % 12) {
                    0 -> 12
                    else -> h
                }
            }
            val hourStepperTitle = if (is24Hour) {
                hourTitle
            } else {
                val period = if (hour < 12) "AM" else "PM"
                "$hourTitle ($period)"
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TimeStepper(
                    title = hourStepperTitle,
                    value = displayedHour,
                    onIncrement = {
                        val next = (hour + 1) % 24
                        hour = next
                        val spokenHour = if (is24Hour) next else if (next % 12 == 0) 12 else next % 12
                        onAnnounce("$hourTitle $spokenHour")
                    },
                    onDecrement = {
                        val next = (hour + 23) % 24
                        hour = next
                        val spokenHour = if (is24Hour) next else if (next % 12 == 0) 12 else next % 12
                        onAnnounce("$hourTitle $spokenHour")
                    },
                    modifier = Modifier.weight(1f)
                )
                TimeStepper(
                    title = minuteTitle,
                    value = minute,
                    onIncrement = {
                        val next = (minute + 5) % 60
                        minute = next
                        onAnnounce("$minuteTitle $next")
                    },
                    onDecrement = {
                        val next = (minute + 55) % 60
                        minute = next
                        onAnnounce("$minuteTitle $next")
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = {
                    Text(
                        text = labelHint,
                        fontSize = 16.sp
                    )
                },
                singleLine = true,
                textStyle = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { state ->
                        if (state.isFocused && !wasLabelFocused) {
                            val spoken = if (label.isBlank()) labelHint else "$labelHint, $label"
                            onAnnounce(spoken)
                        }
                        wasLabelFocused = state.isFocused
                    }
            )

            if (existingAlarm != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        onAnnounce(if (enabled) disableConfirmTitle else enableConfirmTitle)
                        showToggleConfirm = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (enabled) SeniorColors.TorchAmber else SeniorColors.FavoritesBlue
                    )
                ) {
                    Text(
                        text = stringResource(
                            if (enabled) R.string.btn_disable_alarm else R.string.btn_enable_alarm
                        ),
                        color = SeniorColors.HighContrastWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        Button(
            onClick = { onSave(hour, minute, label, enabled) },
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SeniorColors.CallGreen)
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = stringResource(R.string.btn_save_alarm),
                tint = SeniorColors.HighContrastWhite,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.btn_save_alarm),
                color = SeniorColors.HighContrastWhite,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }

    if (showDeleteConfirm && onDelete != null) {
        ConfirmActionDialog(
            title = deleteConfirmTitle,
            yesLabel = yesLabel,
            noLabel = noLabel,
            yesColor = SeniorColors.SosRed,
            onNo = {
                onAnnounce(noLabel)
                showDeleteConfirm = false
            },
            onYes = {
                showDeleteConfirm = false
                onDelete()
            }
        )
    }

    if (showToggleConfirm) {
        ConfirmActionDialog(
            title = if (enabled) disableConfirmTitle else enableConfirmTitle,
            yesLabel = yesLabel,
            noLabel = noLabel,
            yesColor = if (enabled) SeniorColors.TorchAmber else SeniorColors.CallGreen,
            onNo = {
                onAnnounce(noLabel)
                showToggleConfirm = false
            },
            onYes = {
                val next = !enabled
                enabled = next
                showToggleConfirm = false
                onAnnounce(if (next) alarmOnSpeech else alarmOffSpeech)
            }
        )
    }
}

@Composable
private fun ConfirmActionDialog(
    title: String,
    yesLabel: String,
    noLabel: String,
    yesColor: Color,
    onNo: () -> Unit,
    onYes: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onNo,
        containerColor = SeniorColors.CardDark,
        title = {
            Text(
                text = title,
                color = SeniorColors.HighContrastYellow,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onNo,
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SeniorColors.FavoritesBlue)
                ) {
                    Text(
                        text = noLabel,
                        color = SeniorColors.HighContrastWhite,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Button(
                    onClick = onYes,
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = yesColor)
                ) {
                    Text(
                        text = yesLabel,
                        color = SeniorColors.HighContrastWhite,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    )
}

@Composable
private fun TimeStepper(
    title: String,
    value: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(SeniorColors.CardDark)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            color = SeniorColors.HighContrastYellow,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Button(
            onClick = onIncrement,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            contentPadding = PaddingValues(0.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2B2B2B))
        ) {
            Text("+", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        }
        Text(
            text = String.format(Locale.getDefault(), "%02d", value),
            color = SeniorColors.HighContrastWhite,
            fontSize = 40.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Button(
            onClick = onDecrement,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            contentPadding = PaddingValues(0.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2B2B2B))
        ) {
            Text("−", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        }
    }
}

private fun formatAlarmTime(hour: Int, minute: Int, is24Hour: Boolean): String {
    val locale = Locale.getDefault()
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
    }
    val pattern = if (is24Hour) "HH:mm" else "h:mm a"
    return SimpleDateFormat(pattern, locale).format(cal.time).uppercase(locale)
}

private fun buildSpokenAlarm(alarm: SeniorAlarm, defaultLabel: String, is24Hour: Boolean): String {
    val label = alarm.label.ifBlank { defaultLabel }
    val spokenHour = if (is24Hour) {
        alarm.hour
    } else {
        when (val h = alarm.hour % 12) {
            0 -> 12
            else -> h
        }
    }
    return if (Locale.getDefault().language == "es") {
        val hourPart = if (spokenHour == 1) "a la 1" else "a las $spokenHour"
        val minPart = if (alarm.minute == 0) "en punto" else "${alarm.minute}"
        "$label $hourPart $minPart"
    } else {
        val minPart = if (alarm.minute == 0) "o'clock" else "${alarm.minute}"
        "$label at $spokenHour $minPart"
    }
}
