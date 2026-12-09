package com.rimtzg.seniorlauncher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Sos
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
    statusMessage: String?,
    onCallClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
    onCameraClick: () -> Unit,
    onTorchClick: () -> Unit,
    onSosHoldTick: (Float) -> Unit,
    onSosTriggered: () -> Unit,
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

        // Cuadrícula 2 columnas x 3 filas
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LauncherGridButton(
                    label = stringResource(R.string.btn_call),
                    icon = Icons.Filled.Call,
                    backgroundColor = SeniorColors.CallGreen,
                    onClick = onCallClick,
                    modifier = Modifier.weight(1f)
                )
                LauncherGridButton(
                    label = stringResource(R.string.btn_favorites),
                    icon = Icons.Filled.Contacts,
                    backgroundColor = SeniorColors.FavoritesBlue,
                    onClick = onFavoritesClick,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LauncherGridButton(
                    label = stringResource(R.string.btn_whatsapp),
                    icon = Icons.Filled.Chat,
                    backgroundColor = SeniorColors.WhatsAppTeal,
                    onClick = onWhatsAppClick,
                    modifier = Modifier.weight(1f)
                )
                LauncherGridButton(
                    label = stringResource(R.string.btn_camera),
                    icon = Icons.Filled.CameraAlt,
                    backgroundColor = SeniorColors.CameraPurple,
                    onClick = onCameraClick,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LauncherGridButton(
                    label = if (isTorchOn) {
                        stringResource(R.string.btn_torch_on)
                    } else {
                        stringResource(R.string.btn_torch)
                    },
                    icon = if (isTorchOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                    backgroundColor = if (isTorchOn) SeniorColors.TorchActiveAmber else SeniorColors.TorchAmber,
                    contentColor = if (isTorchOn) SeniorColors.PureBlack else SeniorColors.HighContrastWhite,
                    onClick = onTorchClick,
                    modifier = Modifier.weight(1f)
                )
                SosHoldButton(
                    onHoldTick = onSosHoldTick,
                    onSosTriggered = onSosTriggered,
                    modifier = Modifier.weight(1f)
                )
            }
        }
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
        modifier = modifier.fillMaxHeight(),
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
            .fillMaxHeight()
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
