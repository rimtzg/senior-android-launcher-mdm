package com.rimtzg.seniorlauncher

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.telecom.Call
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.rimtzg.seniorlauncher.ui.theme.SeniorColors
import com.rimtzg.seniorlauncher.ui.theme.SeniorLauncherTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Pantalla de llamada simplificada y de alto contraste para 4.0":
 * - Botones gigantes de CONTESTAR (Verde) y COLGAR (Rojo) cuando entra una llamada.
 * - Botones gigantes de ALTAVOZ y COLGAR cuando la llamada está en curso.
 */
class InCallActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            SeniorLauncherTheme {
                val callState by CallManager.activeCallState.collectAsState()

                LaunchedEffect(callState) {
                    if (callState == null) {
                        finish()
                    } else if (callState?.callState == Call.STATE_DISCONNECTED) {
                        delay(1000L)
                        finish()
                    }
                }

                callState?.let { state ->
                    InCallScreen(
                        state = state,
                        onAnswer = { CallManager.answer() },
                        onHangup = { CallManager.hangup() },
                        onToggleSpeaker = { CallManager.toggleSpeaker() }
                    )
                }
            }
        }

        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.statusBars())
    }
}

@Composable
private fun InCallScreen(
    state: ActiveCallState,
    onAnswer: () -> Unit,
    onHangup: () -> Unit,
    onToggleSpeaker: () -> Unit
) {
    var elapsedSeconds by remember { mutableLongStateOf(0L) }

    LaunchedEffect(state.callState, state.connectTimeMillis) {
        if (state.callState == Call.STATE_ACTIVE && state.connectTimeMillis > 0L) {
            while (true) {
                elapsedSeconds = ((System.currentTimeMillis() - state.connectTimeMillis) / 1000L)
                    .coerceAtLeast(0L)
                delay(1000L)
            }
        } else {
            elapsedSeconds = 0L
        }
    }

    val statusText = when (state.callState) {
        Call.STATE_RINGING -> stringResource(R.string.incall_status_ringing)
        Call.STATE_DIALING, Call.STATE_CONNECTING -> stringResource(R.string.incall_status_dialing)
        Call.STATE_ACTIVE -> {
            val mins = elapsedSeconds / 60L
            val secs = elapsedSeconds % 60L
            stringResource(R.string.incall_status_active, mins, secs)
        }
        Call.STATE_DISCONNECTED -> stringResource(R.string.incall_status_ended)
        else -> stringResource(R.string.incall_status_connecting)
    }

    val displayName = state.contactName ?: stringResource(R.string.incall_unknown_caller)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SeniorColors.PureBlack)
            .navigationBarsPadding()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        if (state.isUnknownNumber && state.callState == Call.STATE_RINGING) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SeniorColors.WarningRed)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = SeniorColors.HighContrastYellow,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.incall_unknown_banner),
                    color = SeniorColors.HighContrastWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Spacer(modifier = Modifier.height(8.dp))
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CallerAvatar(name = displayName, photoUri = state.photoUri)

            Text(
                text = displayName,
                color = SeniorColors.HighContrastWhite,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = state.phoneNumber,
                color = SeniorColors.HighContrastYellow,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = statusText,
                color = Color(0xFFBDBDBD),
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state.callState == Call.STATE_RINGING) {
                Button(
                    onClick = onAnswer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SeniorColors.CallGreen)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Call,
                        contentDescription = stringResource(R.string.btn_answer),
                        tint = SeniorColors.HighContrastWhite,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.btn_answer),
                        color = SeniorColors.HighContrastWhite,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            } else {
                Button(
                    onClick = onToggleSpeaker,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isSpeakerOn) {
                            SeniorColors.TorchActiveAmber
                        } else {
                            SeniorColors.FavoritesBlue
                        }
                    )
                ) {
                    Icon(
                        imageVector = if (state.isSpeakerOn) {
                            Icons.AutoMirrored.Filled.VolumeUp
                        } else {
                            Icons.Filled.VolumeOff
                        },
                        contentDescription = stringResource(R.string.btn_speaker_on),
                        tint = if (state.isSpeakerOn) SeniorColors.PureBlack else SeniorColors.HighContrastWhite,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (state.isSpeakerOn) {
                            stringResource(R.string.btn_speaker_on)
                        } else {
                            stringResource(R.string.btn_speaker_off)
                        },
                        color = if (state.isSpeakerOn) SeniorColors.PureBlack else SeniorColors.HighContrastWhite,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Button(
                onClick = onHangup,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SeniorColors.SosRed)
            ) {
                Icon(
                    imageVector = Icons.Filled.CallEnd,
                    contentDescription = stringResource(R.string.btn_hangup),
                    tint = SeniorColors.HighContrastWhite,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.btn_hangup),
                    color = SeniorColors.HighContrastWhite,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun CallerAvatar(name: String, photoUri: String?) {
    val context = LocalContext.current
    var bitmap by remember(photoUri) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(photoUri) {
        bitmap = if (!photoUri.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(Uri.parse(photoUri))?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }.getOrNull()
            }
        } else {
            null
        }
    }

    val loaded = bitmap
    if (loaded != null) {
        Image(
            bitmap = loaded.asImageBitmap(),
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(110.dp)
                .clip(CircleShape)
        )
    } else {
        val initial = name.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
        Box(
            modifier = Modifier
                .size(110.dp)
                .clip(CircleShape)
                .background(SeniorColors.FavoritesBlue),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initial,
                color = SeniorColors.HighContrastWhite,
                fontSize = 46.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
