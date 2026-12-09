package com.rimtzg.seniorlauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.SignalCellularOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rimtzg.seniorlauncher.R
import com.rimtzg.seniorlauncher.ui.theme.SeniorColors
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Cabecera de alto contraste (25% superior, Sección 6.4):
 * - Reloj gigante 12h/24h
 * - Día de la semana completo en español
 * - Porcentaje de batería con ícono grande y alerta < 20%
 * - Puerta trasera de administración: mantener presionado el reloj 5 segundos
 */
@Composable
fun HeaderSection(
    batteryPercent: Int,
    isCharging: Boolean,
    signalLevel: Int,
    wifiLevel: Int,
    use24HourClock: Boolean,
    onClockClick: (String) -> Unit,
    onDateClick: (String) -> Unit,
    onAdminTrigger: () -> Unit,
    modifier: Modifier = Modifier
) {
    var now by remember { mutableStateOf(Date()) }
    var isHoldingClock by remember { mutableStateOf(false) }
    var adminHoldProgress by remember { mutableFloatStateOf(0f) }
    var adminTriggeredThisPress by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(1000L)
        }
    }

    LaunchedEffect(isHoldingClock) {
        if (!isHoldingClock) {
            adminHoldProgress = 0f
            return@LaunchedEffect
        }
        val stepMs = 50L
        val totalMs = 5000L
        var elapsed = 0L
        while (isHoldingClock && elapsed < totalMs) {
            delay(stepMs)
            elapsed += stepMs
            adminHoldProgress = (elapsed.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
        }
        if (isHoldingClock && elapsed >= totalMs) {
            isHoldingClock = false
            adminHoldProgress = 0f
            adminTriggeredThisPress = true
            onAdminTrigger()
        }
    }

    val locale = remember { Locale.getDefault() }
    val timePattern = if (use24HourClock) "HH:mm" else "h:mm a"
    val timeText = remember(now, timePattern, locale) {
        SimpleDateFormat(timePattern, locale).format(now).uppercase(locale)
    }
    val dayText = remember(now, locale) {
        SimpleDateFormat("EEEE d MMM", locale)
            .format(now)
            .replaceFirstChar { it.titlecase(locale) }
    }
    val spokenDate = remember(now, locale) {
        DateFormat.getDateInstance(DateFormat.FULL, locale).format(now)
    }
    val spokenTime by rememberUpdatedState(
        buildSpokenTime(now = now, use24HourClock = use24HourClock, locale = locale)
    )

    val batteryIcon = when {
        isCharging -> Icons.Filled.BatteryChargingFull
        batteryPercent < 20 -> Icons.Filled.BatteryAlert
        else -> Icons.Filled.BatteryFull
    }
    val batteryColor = when {
        batteryPercent < 20 -> SeniorColors.WarningRed
        batteryPercent <= 50 -> SeniorColors.HighContrastYellow
        else -> SeniorColors.CallGreen
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(SeniorColors.PureBlack)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.pointerInput(timeText) {
                                detectTapGestures(
                                    onPress = {
                                        adminTriggeredThisPress = false
                                        isHoldingClock = true
                                        tryAwaitRelease()
                                        isHoldingClock = false
                                    },
                                    onTap = {
                                        if (!adminTriggeredThisPress) {
                                            onClockClick(spokenTime)
                                        }
                                    }
                                )
                            }
                        ) {
                            Text(
                                text = timeText,
                                color = SeniorColors.HighContrastWhite,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Clip
                            )
                            if (isHoldingClock && adminHoldProgress > 0.05f) {
                                CircularProgressIndicator(
                                    progress = { adminHoldProgress },
                                    modifier = Modifier
                                        .padding(start = 8.dp)
                                        .size(28.dp),
                                    color = SeniorColors.HighContrastYellow,
                                    trackColor = Color.DarkGray,
                                    strokeWidth = 4.dp
                                )
                            }
                        }
                        Text(
                            text = dayText,
                            color = SeniorColors.HighContrastYellow,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .clickable { onDateClick(spokenDate) }
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF1A1A1A))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = batteryIcon,
                                contentDescription = stringResource(R.string.cd_battery),
                                tint = batteryColor,
                                modifier = Modifier.size(42.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "$batteryPercent%",
                                color = batteryColor,
                                fontSize = 33.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF1A1A1A))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                SignalBarsIndicator(level = signalLevel)
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF1A1A1A))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                WifiSignalIndicator(level = wifiLevel)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SignalBarsIndicator(level: Int) {
    if (level <= 0) {
        Icon(
            imageVector = Icons.Filled.SignalCellularOff,
            contentDescription = stringResource(R.string.cd_signal),
            tint = Color(0xFF888888),
            modifier = Modifier.size(28.dp)
        )
        return
    }

    val activeColor = signalColorForLevel(level)
    val inactiveColor = Color(0xFF3A3A3A)
    val barHeights = listOf(10.dp, 15.dp, 21.dp, 26.dp)

    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        barHeights.forEachIndexed { index, height ->
            val isActive = level > index
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(height)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (isActive) activeColor else inactiveColor)
            )
        }
    }
}

@Composable
private fun WifiSignalIndicator(level: Int) {
    if (level <= 0) {
        Icon(
            imageVector = Icons.Filled.WifiOff,
            contentDescription = stringResource(R.string.cd_wifi),
            tint = Color(0xFF888888),
            modifier = Modifier.size(28.dp)
        )
    } else {
        Icon(
            imageVector = Icons.Filled.Wifi,
            contentDescription = stringResource(R.string.cd_wifi),
            tint = signalColorForLevel(level),
            modifier = Modifier.size(28.dp)
        )
    }
}

private fun signalColorForLevel(level: Int): Color = when {
    level >= 3 -> SeniorColors.CallGreen
    level == 2 -> SeniorColors.HighContrastYellow
    level == 1 -> SeniorColors.WarningRed
    else -> Color(0xFF888888)
}

private fun buildSpokenTime(now: Date, use24HourClock: Boolean, locale: Locale): String {
    val cal = Calendar.getInstance().apply { time = now }
    val hour24 = cal.get(Calendar.HOUR_OF_DAY)
    val minute = cal.get(Calendar.MINUTE)

    if (locale.language == "es") {
        if (use24HourClock) {
            return if (minute == 0) {
                "Son las $hour24 horas"
            } else {
                "Son las $hour24 horas con $minute minutos"
            }
        }

        val hour12 = when (val h = hour24 % 12) {
            0 -> 12
            else -> h
        }
        val hourPrefix = if (hour12 == 1) "Es la 1" else "Son las $hour12"
        val minutePart = if (minute == 0) "en punto" else "con $minute minutos"
        val period = when (hour24) {
            in 0..5 -> "de la madrugada"
            in 6..11 -> "de la mañana"
            in 12..18 -> "de la tarde"
            else -> "de la noche"
        }
        return "$hourPrefix $minutePart $period"
    }

    val pattern = if (use24HourClock) "HH:mm" else "h:mm a"
    val formatted = SimpleDateFormat(pattern, Locale.US).format(now)
    return "It is $formatted"
}
