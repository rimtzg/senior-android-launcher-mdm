package com.rimtzg.seniorlauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rimtzg.seniorlauncher.R
import com.rimtzg.seniorlauncher.ui.theme.SeniorColors

/**
 * Diálogo de Puerta Trasera de Mantenimiento (Sección 6.1).
 * Solicita el PIN local y, tras validarlo, sale de LockTask y ofrece controles técnicos.
 */
@Composable
fun AdminPinDialog(
    expectedPin: String,
    initialEmergencyContacts: String,
    initialUse24hClock: Boolean,
    initialStrictSpamBlocking: Boolean,
    isDeviceOwner: Boolean,
    onPinValidated: () -> Unit,
    onOpenSettings: () -> Unit,
    onSaveConfig: (
        emergencyContacts: String,
        newPin: String?,
        use24hClock: Boolean,
        strictSpamBlocking: Boolean
    ) -> Unit,
    onReenterKiosk: () -> Unit,
    onDismiss: () -> Unit
) {
    var enteredPin by remember { mutableStateOf("") }
    var isUnlocked by remember { mutableStateOf(false) }
    var pinError by remember { mutableStateOf(false) }

    var contactsInput by remember { mutableStateOf(initialEmergencyContacts) }
    var newPinInput by remember { mutableStateOf("") }
    var use24h by remember { mutableStateOf(initialUse24hClock) }
    var strictSpam by remember { mutableStateOf(initialStrictSpamBlocking) }

    if (!isUnlocked) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = SeniorColors.CardDark,
            title = {
                Text(
                    text = stringResource(R.string.admin_title),
                    color = SeniorColors.HighContrastYellow,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "PIN: ${"•".repeat(enteredPin.length).ifEmpty { "____" }}",
                        color = SeniorColors.HighContrastWhite,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (pinError) {
                        Text(
                            text = stringResource(R.string.admin_pin_error),
                            color = SeniorColors.WarningRed,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    // Teclado numérico grande
                    val rows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("C", "0", "OK")
                    )
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { key ->
                                Button(
                                    onClick = {
                                        pinError = false
                                        when (key) {
                                            "C" -> enteredPin = ""
                                            "OK" -> {
                                                if (enteredPin == expectedPin) {
                                                    isUnlocked = true
                                                    onPinValidated()
                                                } else {
                                                    pinError = true
                                                    enteredPin = ""
                                                }
                                            }
                                            else -> if (enteredPin.length < 6) {
                                                enteredPin += key
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (key == "OK") SeniorColors.CallGreen else Color(0xFF2B2B2B)
                                    )
                                ) {
                                    Text(
                                        text = key,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SeniorColors.HighContrastWhite
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                OutlinedButton(onClick = onDismiss) {
                    Text(stringResource(R.string.btn_cancel), color = SeniorColors.HighContrastWhite)
                }
            }
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = SeniorColors.CardDark,
            title = {
                Text(
                    text = stringResource(R.string.admin_support_title),
                    color = SeniorColors.HighContrastYellow,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isDeviceOwner) {
                            stringResource(R.string.admin_mdm_active)
                        } else {
                            stringResource(R.string.admin_mdm_inactive)
                        },
                        color = if (isDeviceOwner) SeniorColors.CallGreen else SeniorColors.TorchActiveAmber,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = contactsInput,
                        onValueChange = { contactsInput = it },
                        label = { Text(stringResource(R.string.admin_sos_contacts_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = newPinInput,
                        onValueChange = { if (it.length <= 6) newPinInput = it },
                        label = { Text(stringResource(R.string.admin_new_pin_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF202020), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.admin_clock_24h),
                            color = SeniorColors.HighContrastWhite,
                            fontSize = 16.sp
                        )
                        Switch(checked = use24h, onCheckedChange = { use24h = it })
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF202020), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.admin_strict_spam),
                            color = SeniorColors.HighContrastWhite,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(checked = strictSpam, onCheckedChange = { strictSpam = it })
                    }

                    Button(
                        onClick = onOpenSettings,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = SeniorColors.FavoritesBlue)
                    ) {
                        Text(stringResource(R.string.admin_open_settings), color = SeniorColors.HighContrastWhite)
                    }

                    Button(
                        onClick = {
                            onSaveConfig(
                                contactsInput.trim(),
                                newPinInput.trim().takeIf { it.isNotEmpty() },
                                use24h,
                                strictSpam
                            )
                            onReenterKiosk()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = SeniorColors.CallGreen)
                    ) {
                        Text(stringResource(R.string.admin_save_lock), color = SeniorColors.HighContrastWhite)
                    }
                }
            },
            confirmButton = {
                OutlinedButton(onClick = {
                    onSaveConfig(
                        contactsInput.trim(),
                        newPinInput.trim().takeIf { it.isNotEmpty() },
                        use24h,
                        strictSpam
                    )
                    onDismiss()
                }) {
                    Text(stringResource(R.string.admin_save_close), color = SeniorColors.HighContrastWhite)
                }
            }
        )
    }
}
