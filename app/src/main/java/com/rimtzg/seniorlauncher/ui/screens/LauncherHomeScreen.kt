package com.rimtzg.seniorlauncher.ui.screens

import android.media.AudioManager
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rimtzg.seniorlauncher.R
import com.rimtzg.seniorlauncher.ui.components.HeaderSection
import com.rimtzg.seniorlauncher.ui.theme.SeniorColors
import kotlinx.coroutines.delay

/**
 * Pantalla principal del Launcher optimizada para 4.0" (Secciones 5.2, 6.3 y 6.4):
 * - 25% superior: Cabecera informativa gigante
 * - 75% inferior: Cuadrícula 2 columnas x 3 filas (6 botones >= 22sp, ícono >= 40dp)
 */
@Composable
fun LauncherHomeScreen(
    batteryPercent: Int,
    isCharging: Boolean,
    signalLevel: Int,
    wifiLevel: Int,
    use24HourClock: Boolean,
    isTorchOn: Boolean,
    isBluetoothOn: Boolean,
    ringerMode: Int,
    brightnessPercent: Int,
    statusMessage: String?,
    onCallClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onMessagesClick: () -> Unit,
    onCameraClick: () -> Unit,
    onPhotosClick: () -> Unit,
    onCalculatorClick: () -> Unit,
    onAlarmsClick: () -> Unit,
    onTasksClick: () -> Unit,
    onTimerClick: () -> Unit,
    onTorchClick: () -> Unit,
    onBluetoothClick: () -> Unit,
    onVolumeClick: () -> Unit,
    onBrightnessClick: () -> Unit,
    onSosHoldTick: (Float) -> Unit,
    onSosTriggered: () -> Unit,
    onClockClick: (String) -> Unit,
    onDateClick: (String) -> Unit,
    onAdminTrigger: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SeniorColors.PureBlack)
            .navigationBarsPadding()
    ) {
        // Cabecera informativa gigante
        HeaderSection(
            batteryPercent = batteryPercent,
            isCharging = isCharging,
            signalLevel = signalLevel,
            wifiLevel = wifiLevel,
            use24HourClock = use24HourClock,
            onClockClick = onClockClick,
            onDateClick = onDateClick,
            onAdminTrigger = onAdminTrigger,
            modifier = Modifier.fillMaxWidth()
        )

        if (!statusMessage.isNullOrBlank()) {
            Text(
                text = statusMessage,
                color = SeniorColors.HighContrastYellow,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF222222))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        // Fila de 5 controles rápidos sobre las 6 apps
        QuickControlsBar(
            isTorchOn = isTorchOn,
            isBluetoothOn = isBluetoothOn,
            ringerMode = ringerMode,
            brightnessPercent = brightnessPercent,
            onTorchClick = onTorchClick,
            onCameraClick = onCameraClick,
            onBluetoothClick = onBluetoothClick,
            onVolumeClick = onVolumeClick,
            onBrightnessClick = onBrightnessClick
        )

        // Cuadrícula desplazable de 2 columnas con iconos cuadrados
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                LauncherGridButton(
                    label = stringResource(R.string.btn_phone),
                    icon = Icons.Filled.Call,
                    backgroundColor = SeniorColors.CallGreen,
                    onClick = onCallClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                )
            }
            item {
                LauncherGridButton(
                    label = stringResource(R.string.btn_favorites),
                    icon = Icons.Filled.Contacts,
                    backgroundColor = SeniorColors.FavoritesBlue,
                    onClick = onFavoritesClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                )
            }
            item {
                LauncherGridButton(
                    label = stringResource(R.string.btn_messages),
                    icon = Icons.Filled.Sms,
                    backgroundColor = SeniorColors.WhatsAppTeal,
                    onClick = onMessagesClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                )
            }
            item {
                LauncherGridButton(
                    label = stringResource(R.string.btn_photos),
                    icon = Icons.Filled.PhotoLibrary,
                    backgroundColor = SeniorColors.CameraPurple,
                    onClick = onPhotosClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                )
            }
            item {
                LauncherGridButton(
                    label = stringResource(R.string.btn_calculator),
                    icon = Icons.Filled.Calculate,
                    backgroundColor = SeniorColors.TorchAmber,
                    onClick = onCalculatorClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                )
            }
            item {
                LauncherGridButton(
                    label = stringResource(R.string.btn_alarms),
                    icon = Icons.Filled.Alarm,
                    backgroundColor = Color(0xFF00695C),
                    onClick = onAlarmsClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                )
            }
            item {
                LauncherGridButton(
                    label = stringResource(R.string.btn_tasks),
                    icon = Icons.Filled.Checklist,
                    backgroundColor = Color(0xFF283593),
                    onClick = onTasksClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                )
            }
            item {
                LauncherGridButton(
                    label = stringResource(R.string.btn_timer),
                    icon = Icons.Filled.Timer,
                    backgroundColor = Color(0xFFAD1457),
                    onClick = onTimerClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                )
            }
            item {
                SosHoldButton(
                    onHoldTick = onSosHoldTick,
                    onSosTriggered = onSosTriggered,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                )
            }
        }
    }
}

@Composable
private fun QuickControlsBar(
    isTorchOn: Boolean,
    isBluetoothOn: Boolean,
    ringerMode: Int,
    brightnessPercent: Int,
    onTorchClick: () -> Unit,
    onCameraClick: () -> Unit,
    onBluetoothClick: () -> Unit,
    onVolumeClick: () -> Unit,
    onBrightnessClick: () -> Unit
) {
    val volumeIcon = when (ringerMode) {
        AudioManager.RINGER_MODE_VIBRATE -> Icons.Filled.Vibration
        AudioManager.RINGER_MODE_SILENT -> Icons.AutoMirrored.Filled.VolumeOff
        else -> Icons.AutoMirrored.Filled.VolumeUp
    }
    val volumeLabel = when (ringerMode) {
        AudioManager.RINGER_MODE_VIBRATE -> stringResource(R.string.quick_vol_vibrate)
        AudioManager.RINGER_MODE_SILENT -> stringResource(R.string.quick_vol_silent)
        else -> stringResource(R.string.quick_vol_normal)
    }
    val volumeColor = when (ringerMode) {
        AudioManager.RINGER_MODE_VIBRATE -> SeniorColors.HighContrastYellow
        AudioManager.RINGER_MODE_SILENT -> SeniorColors.SosRed
        else -> SeniorColors.CallGreen
    }
    val volumeContentColor = if (ringerMode == AudioManager.RINGER_MODE_VIBRATE) {
        SeniorColors.PureBlack
    } else {
        SeniorColors.HighContrastWhite
    }

    val brightnessIcon = when {
        brightnessPercent <= 25 -> Icons.Filled.BrightnessLow
        brightnessPercent <= 50 -> Icons.Filled.BrightnessMedium
        else -> Icons.Filled.BrightnessHigh
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        QuickControlButton(
            label = if (isTorchOn) stringResource(R.string.quick_torch_on) else stringResource(R.string.quick_torch_off),
            icon = if (isTorchOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
            backgroundColor = if (isTorchOn) SeniorColors.TorchActiveAmber else Color(0xFF262626),
            contentColor = if (isTorchOn) SeniorColors.PureBlack else SeniorColors.HighContrastWhite,
            onClick = onTorchClick,
            modifier = Modifier.weight(1f)
        )
        QuickControlButton(
            label = stringResource(R.string.quick_camera),
            icon = Icons.Filled.CameraAlt,
            backgroundColor = Color(0xFF262626),
            contentColor = SeniorColors.HighContrastWhite,
            onClick = onCameraClick,
            modifier = Modifier.weight(1f)
        )
        QuickControlButton(
            label = stringResource(R.string.quick_bluetooth),
            icon = if (isBluetoothOn) Icons.Filled.Bluetooth else Icons.Filled.BluetoothDisabled,
            backgroundColor = if (isBluetoothOn) SeniorColors.FavoritesBlue else Color(0xFF262626),
            contentColor = SeniorColors.HighContrastWhite,
            onClick = onBluetoothClick,
            modifier = Modifier.weight(1f)
        )
        QuickControlButton(
            label = volumeLabel,
            icon = volumeIcon,
            backgroundColor = volumeColor,
            contentColor = volumeContentColor,
            onClick = onVolumeClick,
            modifier = Modifier.weight(1f)
        )
        QuickControlButton(
            label = stringResource(R.string.quick_brightness_fmt, brightnessPercent),
            icon = brightnessIcon,
            backgroundColor = Color(0xFF262626),
            contentColor = SeniorColors.HighContrastYellow,
            onClick = onBrightnessClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickControlButton(
    label: String,
    icon: ImageVector,
    backgroundColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(58.dp),
        contentPadding = PaddingValues(0.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = backgroundColor,
            contentColor = contentColor
        )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(34.dp)
        )
    }
}

@Composable
private fun LauncherGridButton(
    label: String,
    icon: ImageVector,
    backgroundColor: Color,
    contentColor: Color = SeniorColors.HighContrastWhite,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = backgroundColor,
            contentColor = contentColor
        )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

/**
 * Botón SOS con pulsación continua de 2.0 segundos y barra de progreso (Sección 6.3).
 */
@Composable
private fun SosHoldButton(
    onHoldTick: (Float) -> Unit,
    onSosTriggered: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isHolding by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isHolding) {
        if (!isHolding) {
            progress = 0f
            return@LaunchedEffect
        }
        val stepMs = 50L
        val totalMs = 2000L
        var elapsed = 0L
        while (isHolding && elapsed < totalMs) {
            delay(stepMs)
            elapsed += stepMs
            progress = (elapsed.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
            if (elapsed % 250L == 0L) {
                onHoldTick(progress)
            }
        }
        if (isHolding && elapsed >= totalMs) {
            isHolding = false
            progress = 0f
            onSosTriggered()
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(SeniorColors.SosRed)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isHolding = true
                        tryAwaitRelease()
                        isHolding = false
                    }
                )
            }
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Filled.Sos,
                contentDescription = stringResource(R.string.btn_sos),
                tint = SeniorColors.HighContrastWhite,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isHolding) {
                    stringResource(R.string.sos_holding)
                } else {
                    stringResource(R.string.btn_sos)
                },
                color = SeniorColors.HighContrastWhite,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            if (isHolding) {
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = SeniorColors.HighContrastYellow,
                    trackColor = Color(0xFF5A0000)
                )
            } else {
                Text(
                    text = stringResource(R.string.sos_hold_hint),
                    color = SeniorColors.HighContrastYellow,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
