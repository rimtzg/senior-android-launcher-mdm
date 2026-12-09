package com.rimtzg.seniorlauncher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rimtzg.seniorlauncher.R
import com.rimtzg.seniorlauncher.ui.theme.SeniorColors
import kotlinx.coroutines.delay

private val TIMER_PRESETS = listOf(5, 10, 15, 30, 45, 60)

/**
 * Pantalla de temporizador: seis tiempos predeterminados y cuenta regresiva.
 */
@Composable
fun TimerScreen(
    endTimeMs: Long,
    onStart: (minutes: Int) -> Unit,
    onCancel: () -> Unit,
    onAnnounce: (String) -> Unit,
    onBack: () -> Unit
) {
    val backLabel = stringResource(R.string.btn_back)
    var showCancelConfirm by remember { mutableStateOf(false) }
    var remaining by remember { mutableLongStateOf(0L) }

    LaunchedEffect(endTimeMs) {
        while (endTimeMs > 0L) {
            remaining = (endTimeMs - System.currentTimeMillis()).coerceAtLeast(0L)
            if (remaining <= 0L) break
            delay(250)
        }
    }
    val running = endTimeMs > System.currentTimeMillis() && remaining > 0L

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SeniorColors.PureBlack)
            .navigationBarsPadding()
            .padding(10.dp)
    ) {
        Button(
            onClick = {
                onAnnounce(backLabel)
                onBack()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SeniorColors.FavoritesBlue)
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = backLabel)
            Text(
                text = backLabel,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        if (running) {
            val totalSeconds = (remaining + 999) / 1000
            val h = totalSeconds / 3600
            val m = (totalSeconds % 3600) / 60
            val s = totalSeconds % 60
            val text = if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = text,
                    color = SeniorColors.HighContrastWhite,
                    fontSize = 72.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.clickable { onAnnounce(text) }
                )
            }
            val cancelLabel = stringResource(R.string.timer_cancel)
            Button(
                onClick = {
                    onAnnounce(cancelLabel)
                    showCancelConfirm = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SeniorColors.SosRed)
            ) {
                Text(cancelLabel, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TIMER_PRESETS.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { minutes ->
                            val label = if (minutes == 60) {
                                stringResource(R.string.timer_one_hour)
                            } else {
                                stringResource(R.string.timer_minutes_fmt, minutes)
                            }
                            val announce = stringResource(R.string.tts_timer_started, label)
                            Button(
                                onClick = {
                                    onAnnounce(announce)
                                    onStart(minutes)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize(),
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SeniorColors.TorchAmber
                                )
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCancelConfirm) {
        val title = stringResource(R.string.timer_cancel_confirm_title)
        val yes = stringResource(R.string.btn_yes)
        val no = stringResource(R.string.btn_no)
        LaunchedEffect(Unit) { onAnnounce(title) }
        AlertDialog(
            onDismissRequest = { showCancelConfirm = false },
            title = { Text(title, fontSize = 26.sp, fontWeight = FontWeight.Bold) },
            confirmButton = {
                Button(
                    onClick = {
                        onAnnounce(yes)
                        showCancelConfirm = false
                        onCancel()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SeniorColors.SosRed)
                ) { Text(yes, fontSize = 24.sp, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                Button(
                    onClick = {
                        onAnnounce(no)
                        showCancelConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SeniorColors.CallGreen)
                ) { Text(no, fontSize = 24.sp, fontWeight = FontWeight.Bold) }
            }
        )
    }
}
