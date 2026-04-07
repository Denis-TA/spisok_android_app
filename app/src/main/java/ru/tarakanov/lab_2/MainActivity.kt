package ru.tarakanov.lab_2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private lateinit var db: AppDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = AppDatabase.getDatabase(this)

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    TaskListScreen(db)
                }
            }
        }
    }
}

@Composable
fun TaskListScreen(db: AppDatabase) {
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var tasks by remember { mutableStateOf(emptyList<Note>()) }
    var editingId by rememberSaveable { mutableStateOf<Int?>(null) }
    var editingDone by rememberSaveable { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        tasks = withContext(Dispatchers.IO) {
            db.noteDao().getAll()
        }
    }

    fun clearEditor() {
        title = ""
        description = ""
        editingId = null
        editingDone = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Список задач",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Название") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Описание") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                if (editingId == null) {
                                    db.noteDao().insert(
                                        Note(
                                            title = title.trim(),
                                            description = description.trim()
                                        )
                                    )
                                } else {
                                    db.noteDao().update(
                                        Note(
                                            id = editingId!!,
                                            title = title.trim(),
                                            description = description.trim(),
                                            isDone = editingDone
                                        )
                                    )
                                }
                            }

                            tasks = withContext(Dispatchers.IO) {
                                db.noteDao().getAll()
                            }

                            clearEditor()
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(if (editingId == null) "Добавить" else "Сохранить")
            }

            if (editingId != null) {
                Spacer(modifier = Modifier.width(8.dp))

                OutlinedButton(
                    onClick = { clearEditor() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Отмена")
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (tasks.isEmpty()) {
            Text(
                text = "Список пуст",
                style = MaterialTheme.typography.bodyLarge
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tasks, key = { it.id }) { task ->
                    TaskItem(
                        note = task,
                        onToggleDone = { checked ->
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    db.noteDao().update(task.copy(isDone = checked))
                                }
                                tasks = withContext(Dispatchers.IO) {
                                    db.noteDao().getAll()
                                }
                            }
                        },
                        onEdit = {
                            editingId = task.id
                            editingDone = task.isDone
                            title = task.title
                            description = task.description
                        },
                        onDelete = {
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    db.noteDao().delete(task)
                                }
                                tasks = withContext(Dispatchers.IO) {
                                    db.noteDao().getAll()
                                }
                                if (editingId == task.id) {
                                    clearEditor()
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun TaskItem(
    note: Note,
    onToggleDone: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val containerColor = if (note.isDone) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        MaterialTheme.colorScheme.surface
    }

    val textDecoration = if (note.isDone) {
        TextDecoration.LineThrough
    } else {
        TextDecoration.None
    }

    val fontStyle = if (note.isDone) {
        FontStyle.Italic
    } else {
        FontStyle.Normal
    }

    val textColor = if (note.isDone) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Checkbox(
                    checked = note.isDone,
                    onCheckedChange = onToggleDone
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp)
                ) {
                    Text(
                        text = note.title,
                        style = MaterialTheme.typography.titleMedium,
                        textDecoration = textDecoration,
                        fontStyle = fontStyle,
                        color = textColor
                    )

                    if (note.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = note.description,
                            style = MaterialTheme.typography.bodyMedium,
                            textDecoration = textDecoration,
                            fontStyle = fontStyle,
                            color = textColor
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onEdit) {
                    Text("Изменить")
                }

                TextButton(onClick = onDelete) {
                    Text("Удалить")
                }
            }
        }
    }
}