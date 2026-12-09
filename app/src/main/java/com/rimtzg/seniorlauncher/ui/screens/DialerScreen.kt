package com.rimtzg.seniorlauncher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rimtzg.seniorlauncher.R
import com.rimtzg.seniorlauncher.ui.theme.SeniorColors

/**
 * Marcador telefónico simplificado con teclado numérico gigante para pantalla de 4.0".
 */
@Composable
fun DialerScreen(
    phoneNumber: String,
    onPhoneNumberChange: (String) -> Unit,
    onDigitPressed: (String) -> Unit,
    onCallNumber: (String) -> Unit,
    onOpenCallHistory: () -> Unit,
    onBack: () -> Unit
) {
    val keypadRows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("*", "0", "#")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SeniorColors.PureBlack)
            .navigationBarsPadding()
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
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

            Button(
                onClick = onOpenCallHistory,
                modifier = Modifier
                    .width(72.dp)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(0.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2B2B2B))
            ) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = stringResource(R.string.cd_call_history),
                    tint = SeniorColors.HighContrastYellow,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        // Visor del número centrado horizontalmente
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(SeniorColors.CardDark)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            val formattedNumber = formatDialedNumber(phoneNumber)
            val displayFontSize = when {
                phoneNumber.isEmpty() -> 24.sp
                phoneNumber.length <= 10 -> 44.sp
                else -> 32.sp
            }
            Text(
                text = formattedNumber.ifEmpty { stringResource(R.string.dialer_placeholder) },
                color = if (phoneNumber.isEmpty()) Color.Gray else SeniorColors.HighContrastYellow,
                fontSize = displayFontSize,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Cuadrícula numérica gigante 3x4
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            keypadRows.forEach { row ->
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { digit ->
                        Button(
                            onClick = {
                                if (phoneNumber.length < 18) {
                                    onPhoneNumberChange(phoneNumber + digit)
                                    onDigitPressed(digit)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentPadding = PaddingValues(0.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF232323))
                        ) {
                            Text(
                                text = digit,
                                color = SeniorColors.HighContrastWhite,
                                fontSize = 42.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    if (phoneNumber.isNotBlank()) {
                        onCallNumber(phoneNumber)
                    }
                },
                enabled = phoneNumber.isNotBlank(),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SeniorColors.CallGreen,
                    disabledContainerColor = Color(0xFF1E3A26)
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.Call,
                    contentDescription = stringResource(R.string.btn_dial_call),
                    tint = SeniorColors.HighContrastWhite,
                    modifier = Modifier.size(42.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.btn_dial_call),
                    color = SeniorColors.HighContrastWhite,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Box(
                modifier = Modifier
                    .width(92.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF2B2B2B))
                    .pointerInput(phoneNumber) {
                        detectTapGestures(
                            onTap = {
                                if (phoneNumber.isNotEmpty()) {
                                    onPhoneNumberChange(phoneNumber.dropLast(1))
                                }
                            },
                            onLongPress = {
                                onPhoneNumberChange("")
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = stringResource(R.string.cd_backspace),
                    tint = SeniorColors.HighContrastWhite,
                    modifier = Modifier.size(38.dp)
                )
            }
        }
    }
}

private fun formatDialedNumber(raw: String): String {
    if (raw.isEmpty() || raw.any { !it.isDigit() }) return raw
    return buildString {
        raw.forEachIndexed { index, c ->
            if (index == 3 || index == 6 || index == 10) {
                append(' ')
            }
            append(c)
        }
    }
}
