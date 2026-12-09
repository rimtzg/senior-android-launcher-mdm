package com.rimtzg.seniorlauncher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rimtzg.seniorlauncher.ActiveConversation
import com.rimtzg.seniorlauncher.FavoriteContact
import com.rimtzg.seniorlauncher.R
import com.rimtzg.seniorlauncher.SmsConversation
import com.rimtzg.seniorlauncher.SmsMessage
import com.rimtzg.seniorlauncher.ui.theme.SeniorColors

private data class ThreadTarget(val address: String, val name: String, val isNew: Boolean)

/**
 * App de mensajes SMS: lista de conversaciones, conversación y nuevo mensaje.
 */
@Composable
fun MessagesScreen(
    conversations: List<SmsConversation>,
    contacts: List<FavoriteContact>,
    initialContact: FavoriteContact? = null,
    loadThread: (address: String) -> List<SmsMessage>,
    resolveName: (address: String) -> String?,
    onSend: (address: String, body: String) -> Boolean,
    onAnnounce: (String) -> Unit,
    onBack: () -> Unit
) {
    var target by remember {
        mutableStateOf<ThreadTarget?>(
            initialContact?.let { ThreadTarget(it.phoneNumber, it.name, false) }
        )
    }
    val backLabel = stringResource(R.string.btn_back)

    val current = target
    if (current != null) {
        ThreadView(
            target = current,
            contacts = contacts,
            loadThread = loadThread,
            resolveName = resolveName,
            onSend = onSend,
            onAnnounce = onAnnounce,
            onBack = {
                onAnnounce(backLabel)
                target = null
            }
        )
        return
    }

    val newLabel = stringResource(R.string.btn_new_message)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SeniorColors.PureBlack)
            .navigationBarsPadding()
            .padding(10.dp)
    ) {
        BackButton(backLabel, onBack = {
            onAnnounce(backLabel)
            onBack()
        })
        Spacer(modifier = Modifier.height(10.dp))

        if (conversations.isEmpty()) {
            val emptyText = stringResource(R.string.msg_empty)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = emptyText,
                    color = SeniorColors.HighContrastWhite,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onAnnounce(emptyText) }
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(conversations, key = { it.address }) { conv ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onAnnounce(conv.displayName)
                                target = ThreadTarget(conv.address, conv.displayName, false)
                            },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = SeniorColors.CardDark)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = conv.displayName,
                                color = SeniorColors.HighContrastYellow,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = conv.lastMessage,
                                color = SeniorColors.HighContrastWhite,
                                fontSize = 18.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = {
                onAnnounce(newLabel)
                target = ThreadTarget("", "", true)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SeniorColors.CallGreen)
        ) {
            Icon(Icons.Filled.Add, contentDescription = newLabel, modifier = Modifier.size(30.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(newLabel, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun BackButton(label: String, onBack: () -> Unit) {
    Button(
        onClick = onBack,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = SeniorColors.FavoritesBlue)
    ) {
        Icon(
            Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = label,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun ThreadView(
    target: ThreadTarget,
    contacts: List<FavoriteContact>,
    loadThread: (String) -> List<SmsMessage>,
    resolveName: (String) -> String?,
    onSend: (String, String) -> Boolean,
    onAnnounce: (String) -> Unit,
    onBack: () -> Unit
) {
    var address by remember { mutableStateOf(target.address) }
    var contactName by remember { mutableStateOf(target.name) }
    var picking by remember { mutableStateOf(false) }
    var body by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf(if (target.isNew) emptyList() else loadThread(target.address)) }
    var addressFocused by remember { mutableStateOf(false) }
    var bodyFocused by remember { mutableStateOf(false) }

    val recipientHint = stringResource(R.string.msg_recipient_hint)
    val bodyHint = stringResource(R.string.msg_body_hint)
    val sendLabel = stringResource(R.string.btn_send_message)
    val sentSpeech = stringResource(R.string.tts_message_sent)
    val failedSpeech = stringResource(R.string.tts_message_failed)
    val backLabel = stringResource(R.string.btn_back)
    val contactButtonLabel = stringResource(R.string.btn_choose_contact)
    val forContactTemplate = stringResource(R.string.tts_message_for)
    val listState = rememberLazyListState()

    if (picking) {
        ContactPicker(
            contacts = contacts,
            onAnnounce = onAnnounce,
            onPick = { contact ->
                address = contact.phoneNumber
                contactName = contact.name
                picking = false
                onAnnounce(forContactTemplate.format(contact.name))
            },
            onBack = {
                onAnnounce(backLabel)
                picking = false
            }
        )
        return
    }

    val groups = remember(messages) {
        buildList<SmsMessage> {
            messages.forEach { m ->
                val last = lastOrNull()
                if (last != null && last.isSent == m.isSent && sameDay(last.timestamp, m.timestamp)) {
                    this[lastIndex] = last.copy(body = last.body + " " + m.body, timestamp = m.timestamp)
                } else {
                    add(m)
                }
            }
        }
    }
    val saysTemplate = stringResource(R.string.msg_says)
    val threadTitle = stringResource(R.string.msg_thread_title, target.name)
    val youSaidTemplate = stringResource(R.string.msg_you_said)

    LaunchedEffect(groups.size) {
        if (groups.isNotEmpty()) listState.scrollToItem(groups.lastIndex)
    }

    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    val currentName by androidx.compose.runtime.rememberUpdatedState(contactName.ifBlank { address })
    androidx.compose.runtime.DisposableEffect(lifecycleOwner, address) {
        fun activate() {
            if (address.isBlank()) return
            ActiveConversation.address = address
            ActiveConversation.listener = { sender, text ->
                messages = messages + SmsMessage(sender, text, System.currentTimeMillis(), false)
                onAnnounce(saysTemplate.format(currentName, text))
            }
        }
        fun deactivate() {
            ActiveConversation.address = null
            ActiveConversation.listener = null
        }
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> activate()
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> deactivate()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) {
            activate()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            deactivate()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SeniorColors.PureBlack)
            .navigationBarsPadding()
            .imePadding()
            .padding(10.dp)
    ) {
        BackButton(backLabel, onBack)
        Spacer(modifier = Modifier.height(8.dp))

        if (target.isNew) {
            Button(
                onClick = {
                    onAnnounce(contactButtonLabel)
                    picking = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SeniorColors.FavoritesBlue)
            ) {
                Icon(
                    Icons.Filled.Contacts,
                    contentDescription = contactButtonLabel,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = contactName.ifBlank { contactButtonLabel },
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Text(
                text = threadTitle,
                color = SeniorColors.HighContrastYellow,
                fontSize = 34.sp,
                lineHeight = 40.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onAnnounce(threadTitle) }
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 8.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(groups) { msg ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (msg.isSent) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Text(
                        text = msg.body,
                        color = SeniorColors.HighContrastWhite,
                        fontSize = 22.sp,
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .background(
                                if (msg.isSent) Color(0xFF1B5E20) else Color(0xFF1A237E),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                val who = contactName.ifBlank { address }
                                onAnnounce(
                                    if (msg.isSent) youSaidTemplate.format(msg.body)
                                    else saysTemplate.format(who, msg.body)
                                )
                            }
                            .padding(12.dp)
                    )
                }
            }
        }

        OutlinedTextField(
            value = body,
            onValueChange = { body = it },
            label = { Text(bodyHint, fontSize = 16.sp) },
            textStyle = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            maxLines = 3,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { state ->
                    if (state.isFocused && !bodyFocused) {
                        onAnnounce(if (body.isBlank()) bodyHint else "$bodyHint, $body")
                    }
                    bodyFocused = state.isFocused
                }
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = {
                onAnnounce(sendLabel)
                if (onSend(address.trim(), body.trim())) {
                    onAnnounce(sentSpeech.format(body.trim()))
                    body = ""
                    messages = loadThread(address.trim())
                } else {
                    onAnnounce(failedSpeech)
                }
            },
            enabled = body.isNotBlank() && address.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SeniorColors.CallGreen,
                disabledContainerColor = Color(0xFF1E3A26)
            )
        ) {
            Icon(
                Icons.AutoMirrored.Filled.Send,
                contentDescription = sendLabel,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(sendLabel, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun ContactPicker(
    contacts: List<FavoriteContact>,
    onAnnounce: (String) -> Unit,
    onPick: (FavoriteContact) -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SeniorColors.PureBlack)
            .navigationBarsPadding()
            .padding(10.dp)
    ) {
        BackButton(stringResource(R.string.btn_back), onBack)
        Spacer(modifier = Modifier.height(10.dp))
        if (contacts.isEmpty()) {
            val emptyText = stringResource(R.string.msg_no_contacts)
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = emptyText,
                    color = SeniorColors.HighContrastWhite,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onAnnounce(emptyText) }
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(contacts, key = { it.id }) { contact ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(contact) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = SeniorColors.CardDark)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = contact.name,
                                color = SeniorColors.HighContrastYellow,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = contact.phoneNumber,
                                color = SeniorColors.HighContrastWhite,
                                fontSize = 20.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun sameDay(a: Long, b: Long): Boolean {
    val ca = java.util.Calendar.getInstance().apply { timeInMillis = a }
    val cb = java.util.Calendar.getInstance().apply { timeInMillis = b }
    return ca.get(java.util.Calendar.YEAR) == cb.get(java.util.Calendar.YEAR) &&
        ca.get(java.util.Calendar.DAY_OF_YEAR) == cb.get(java.util.Calendar.DAY_OF_YEAR)
}
