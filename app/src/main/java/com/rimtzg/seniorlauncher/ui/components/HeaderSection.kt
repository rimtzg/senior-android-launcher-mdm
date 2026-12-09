package com.rimtzg.seniorlauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rimtzg.seniorlauncher.ui.theme.SeniorColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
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
    use24HourClock: Boolean,
    onAdminTrigger: () -> Unit,
    modifier: Modifier = Modifier
) {
    var now by remember { mutableStateOf(Date()) }
    var isHoldingClock by remember { mutableStateOf(false) }
    var adminHoldProgress by remember { mutableFloatStateOf(0f) }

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
            onAdminTrigger()
        }
    }

    val localeEs = remember { Locale("es", "MX") }
    val timePattern = if (use24HourClock) "HH:mm" else "h:mm a"
    val timeText = remember(now, timePattern) {
        SimpleDateFormat(timePattern, localeEs).format(now).uppercase(localeEs)
    }
    val dayText = remember(now) {
        SimpleDateFormat("EEEE d MMM", localeEs)
            .format(now)
            .replaceFirstChar { it.titlecase(localeEs) }
    }

    val batteryIcon = when {
        isCharging -> Icons.Filled.BatteryChargingFull
        batteryPercent < 20 -> Icons.Filled.BatteryAlert
        else -> Icons.Filled.BatteryFull
    }
    val batteryColor = when {
        isCharging -> SeniorColors.CallGreen
        batteryPercent < 20 -> SeniorColors.WarningRed
        else -> SeniorColors.HighContrastYellow
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(SeniorColors.PureBlack)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Reloj gigante con detección de pulsación de 5 segundos para puerta trasera Admin
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            isHoldingClock = true
                            tryAwaitRelease()
                            isHoldingClock = false
                        }
                    )
                }
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = timeText,
                        color = SeniorColors.HighContrastWhite,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF1A1A1A))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = batteryIcon,
                            contentDescription = "Batería",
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
                }

                Text(
                    text = dayText,
                    color = SeniorColors.HighContrastYellow,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (isHoldingClock && adminHoldProgress > 0.05f) {
                    LinearProgressIndicator(
                        progress = { adminHoldProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        color = SeniorColors.HighContrastYellow,
                        trackColor = Color.DarkGray
                    )
                }
            }
        }

        if (batteryPercent < 20 && !isCharging) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(SeniorColors.WarningRed)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = SeniorColors.HighContrastWhite,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "CONECTAR CARGADOR",
                    color = SeniorColors.HighContrastWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
