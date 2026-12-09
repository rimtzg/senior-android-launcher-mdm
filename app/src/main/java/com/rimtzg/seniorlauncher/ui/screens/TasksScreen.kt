package com.rimtzg.seniorlauncher.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.RadioButtonUnchecked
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rimtzg.seniorlauncher.R
import com.rimtzg.seniorlauncher.SeniorTask
import com.rimtzg.seniorlauncher.ui.theme.SeniorColors

/**
 * Pantalla de lista de tareas (agregar, editar, completar y eliminar).
 */
@Composable
fun TasksScreen(
    tasks: List<SeniorTask>,
    onAddTask: (title: String) -> Unit,
    onUpdateTask: (taskId: Int, title: String, done: Boolean) -> Unit,
    onDeleteTask: (taskId: Int) -> Unit,
    onAnnounce: (String) -> Unit,
    onBack: () -> Unit
) {
    var showAddForm by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<SeniorTask?>(null) }

    val addTaskLabel = stringResource(R.string.btn_add_task)
    val backLabel = stringResource(R.string.btn_back)

    val activeTask = editingTask
    if (showAddForm || activeTask != null) {
        TaskEditorForm(
            existingTask = activeTask,
            onAnnounce = onAnnounce,
            onSave = { title, done ->
                if (activeTask != null) {
                    onUpdateTask(activeTask.id, title, done)
                    editingTask = null
                } else {
                    onAddTask(title)
                    showAddForm = false
                }
            },
            onToggleDone = { savedTitle, done ->
                activeTask?.let { onUpdateTask(it.id, savedTitle, done) }
                editingTask = null
            },
            onDelete = activeTask?.let { target ->
                {
                    onDeleteTask(target.id)
                    editingTask = null
                }
            },
            onBack = {
                onAnnounce(backLabel)
                showAddForm = false
                editingTask = null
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

        if (tasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.tasks_empty),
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
                items(tasks, key = { it.id }) { task ->
                    TaskCard(
                        task = task,
                        onClick = {
                            onAnnounce(task.title)
                            editingTask = task
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = {
                onAnnounce(addTaskLabel)
                showAddForm = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SeniorColors.CallGreen)
        ) {
            Icon(
                imageVector = Icons.Filled.AddTask,
                contentDescription = addTaskLabel,
                tint = SeniorColors.HighContrastWhite,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = addTaskLabel,
                color = SeniorColors.HighContrastWhite,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun TaskCard(
    task: SeniorTask,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SeniorColors.CardDark)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (task.done) {
                    Icons.Filled.CheckCircle
                } else {
                    Icons.Filled.RadioButtonUnchecked
                },
                contentDescription = task.title,
                tint = if (task.done) SeniorColors.CallGreen else SeniorColors.HighContrastYellow,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = task.title,
                color = if (task.done) Color.Gray else SeniorColors.HighContrastWhite,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TaskEditorForm(
    existingTask: SeniorTask?,
    onAnnounce: (String) -> Unit,
    onSave: (title: String, done: Boolean) -> Unit,
    onToggleDone: (title: String, done: Boolean) -> Unit,
    onDelete: (() -> Unit)?,
    onBack: () -> Unit
) {
    var title by remember(existingTask) { mutableStateOf(existingTask?.title.orEmpty()) }
    var done by remember(existingTask) { mutableStateOf(existingTask?.done ?: false) }
    var wasTitleFocused by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val titleHint = stringResource(R.string.task_title_hint)
    val deleteConfirmTitle = stringResource(R.string.task_delete_confirm_title)
    val yesLabel = stringResource(R.string.btn_yes)
    val noLabel = stringResource(R.string.btn_no)
    val doneSpeech = stringResource(R.string.tts_task_done)
    val pendingSpeech = stringResource(R.string.tts_task_pending)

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
                        contentDescription = stringResource(R.string.cd_delete_task),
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
            verticalArrangement = Arrangement.Center
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = {
                    Text(
                        text = titleHint,
                        fontSize = 18.sp
                    )
                },
                textStyle = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { state ->
                        if (state.isFocused && !wasTitleFocused) {
                            val spoken = if (title.isBlank()) titleHint else "$titleHint, $title"
                            onAnnounce(spoken)
                        }
                        wasTitleFocused = state.isFocused
                    }
            )

            if (existingTask != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        val next = !done
                        done = next
                        if (existingTask != null) {
                            onToggleDone(existingTask.title, next)
                        }
                        onAnnounce(if (next) doneSpeech else pendingSpeech)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (done) SeniorColors.TorchAmber else SeniorColors.FavoritesBlue
                    )
                ) {
                    Text(
                        text = stringResource(
                            if (done) R.string.btn_mark_pending else R.string.btn_mark_done
                        ),
                        color = SeniorColors.HighContrastWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        Button(
            onClick = { onSave(title.trim(), done) },
            enabled = title.isNotBlank(),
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
                imageVector = Icons.Filled.Check,
                contentDescription = stringResource(R.string.btn_save_task),
                tint = SeniorColors.HighContrastWhite,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.btn_save_task),
                color = SeniorColors.HighContrastWhite,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }

    if (showDeleteConfirm && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = SeniorColors.CardDark,
            title = {
                Text(
                    text = deleteConfirmTitle,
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
                        onClick = {
                            onAnnounce(noLabel)
                            showDeleteConfirm = false
                        },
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
                        onClick = {
                            showDeleteConfirm = false
                            onDelete()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(60.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SeniorColors.SosRed)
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
}
