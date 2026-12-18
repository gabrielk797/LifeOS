package com.lifeos.app

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.InsertChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lifeos.app.data.*
import com.lifeos.app.notifications.ReminderScheduler
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val Bg = Color(0xFF101114)
private val Panel = Color(0xFF1B1D23)
private val Accent = Color(0xFF8B7CFF)
private val Muted = Color(0xFF9A9BA5)
private val Good = Color(0xFF35C98A)
private enum class Tab(val label: String) { TODAY("Hoje"), HABITS("Hábitos"), STUDY("Estudos"), WORKOUT("Treinos"), STATS("Dados"), SETTINGS("Ajustes") }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme(primary = Accent, secondary = Good, background = Bg, surface = Panel, onBackground = Color.White, onSurface = Color.White)) { LifeOsApp(LifeDatabase.get(this)) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LifeOsApp(db: LifeDatabase) {
    val dao = db.dao()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(Tab.TODAY) }
    var addOpen by remember { mutableStateOf(false) }
    var reminderOpen by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    val tasks by dao.tasks().collectAsState(initial = emptyList())
    val habits by dao.habits().collectAsState(initial = emptyList())
    val subjects by dao.subjects().collectAsState(initial = emptyList())
    val sessions by dao.studySessions().collectAsState(initial = emptyList())
    val workouts by dao.workouts().collectAsState(initial = emptyList())
    val reminders by dao.reminders().collectAsState(initial = emptyList())
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val dateLabel = remember { SimpleDateFormat("EEEE, d 'de' MMMM", Locale("pt", "BR")).format(Date()).replaceFirstChar { it.uppercase() } }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    Scaffold(
        containerColor = Bg,
        floatingActionButton = {
            if (tab != Tab.STATS) FloatingActionButton(
                onClick = { if (tab == Tab.SETTINGS) reminderOpen = true else addOpen = true },
                containerColor = Accent
            ) { Text("+", fontSize = 24.sp, color = Color.White) }
        },
        bottomBar = {
            NavigationBar(containerColor = Panel) {
                Tab.values().forEach { item ->
                    NavigationBarItem(
                        selected = tab == item, onClick = { tab = item },
                        icon = { Icon(imageVector = when (item) {
                            Tab.TODAY -> Icons.Filled.Home
                            Tab.HABITS -> Icons.Filled.CheckCircle
                            Tab.STUDY -> Icons.Filled.MenuBook
                            Tab.WORKOUT -> Icons.Filled.FitnessCenter
                            Tab.STATS -> Icons.Filled.InsertChart
                            Tab.SETTINGS -> Icons.Filled.Settings
                        }, contentDescription = item.label) },
                        label = { Text(item.label, fontSize = 9.sp) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Accent, selectedTextColor = Accent, indicatorColor = Accent.copy(alpha = .16f), unselectedIconColor = Muted, unselectedTextColor = Muted)
                    )
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().background(Bg).padding(padding).padding(horizontal = 18.dp)) {
            Spacer(Modifier.height(20.dp))
            Text("LIFE OS", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Spacer(Modifier.height(10.dp))
            Text(when (tab) {
                Tab.TODAY -> "Seu dia começa aqui."
                Tab.HABITS -> "Pequenos passos, sempre."
                Tab.STUDY -> "Aprender é evoluir."
                Tab.WORKOUT -> "Movimente seu progresso."
                Tab.STATS -> "Sua evolução."
                Tab.SETTINGS -> "Lembretes e preferências."
            }, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text(if (tab == Tab.TODAY) dateLabel else "Seus dados ficam no dispositivo", color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(18.dp))
            when (tab) {
                Tab.TODAY -> TaskList(tasks, { t -> scope.launch { dao.updateTask(t.copy(completed = !t.completed)) } }, { id -> scope.launch { dao.deleteTask(id) } })
                Tab.HABITS -> HabitList(habits, today, { h -> scope.launch { dao.updateHabit(h.copy(completedDate = if (h.completedDate == today) "" else today)) } }, { id -> scope.launch { dao.deleteHabit(id) } }, { editingHabit = it })
                Tab.STUDY -> StudyList(subjects, sessions, { id -> scope.launch { dao.deleteSubject(id) } }, { subject, minutes -> scope.launch { dao.addStudySession(StudySessionEntity(subject = subject, minutes = minutes)) } })
                Tab.WORKOUT -> WorkoutList(workouts)
                Tab.STATS -> Stats(tasks, habits, today, sessions, workouts)
                Tab.SETTINGS -> ReminderList(reminders, { r ->
                    ReminderScheduler.cancel(context, r.id)
                    scope.launch { dao.deleteReminder(r.id) }
                }, {
                    if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                })
            }
        }
    }

    if (addOpen) AddDialog(tab, { addOpen = false }) { title, extra ->
        scope.launch {
            when (tab) {
                Tab.TODAY -> dao.addTask(TaskEntity(title = title))
                Tab.HABITS -> { val parts = extra.split("|"); dao.addHabit(HabitEntity(title = title, frequency = parts.getOrElse(0) { "Diário" }, weeklyTarget = parts.getOrElse(1) { "7" }.toIntOrNull() ?: 7)) }
                Tab.STUDY -> if (extra == "subject") dao.addSubject(SubjectEntity(name = title))
                    else dao.addStudySession(StudySessionEntity(subject = title, minutes = extra.toIntOrNull()?.coerceAtLeast(1) ?: 25))
                Tab.WORKOUT -> dao.addWorkout(WorkoutEntity(description = title))
                else -> Unit
            }
        }
        addOpen = false
    }

    if (editingHabit != null) HabitSettingsDialog(editingHabit!!, { editingHabit = null }) { updated ->
        scope.launch { dao.updateHabit(updated) }
        editingHabit = null
    }

    if (reminderOpen) ReminderDialog({ reminderOpen = false }) { title, time ->
        scope.launch {
            val id = dao.addReminder(ReminderEntity(title = title, triggerAt = time))
            ReminderScheduler.schedule(context, ReminderEntity(id = id, title = title, triggerAt = time))
        }
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        reminderOpen = false
    }
}

@Composable
private fun TaskList(data: List<TaskEntity>, toggle: (TaskEntity) -> Unit, delete: (Long) -> Unit) {
    val done = data.count { it.completed }
    Column {
        Summary("Progresso das tarefas", done.toString() + " de " + data.size, if (data.isEmpty()) 0f else done.toFloat() / data.size)
        Spacer(Modifier.height(14.dp))
        if (data.isEmpty()) Empty("Nenhuma tarefa ainda", "Toque em + para planejar seu dia.")
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 85.dp)) {
            items(data, key = { it.id }) { item -> Entry(item.title, if (item.completed) "Concluída" else "Pendente", item.completed, { toggle(item) }, { delete(item.id) }) }
        }
    }
}

@Composable
private fun HabitList(data: List<HabitEntity>, today: String, toggle: (HabitEntity) -> Unit, delete: (Long) -> Unit, edit: (HabitEntity) -> Unit) {
    val done = data.count { it.completedDate == today }
    Column {
        Summary("Hábitos de hoje", done.toString() + " de " + data.size, if (data.isEmpty()) 0f else done.toFloat() / data.size)
        Spacer(Modifier.height(14.dp))
        if (data.isEmpty()) Empty("Crie seu primeiro hábito", "Defina frequência e meta para acompanhar sua consistência.")
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 85.dp)) {
            items(data, key = { it.id }) { item ->
                Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(15.dp)).padding(horizontal = 9.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = item.completedDate == today, onCheckedChange = { toggle(item) })
                    Column(Modifier.weight(1f)) {
                        Text(item.title, color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text(item.frequency + " · meta " + item.weeklyTarget + "x/semana" + if (item.reminderTime.isNotBlank()) " · " + item.reminderTime else "", color = Muted, fontSize = 11.sp)
                    }
                    IconButton(onClick = { edit(item) }) { Icon(Icons.Filled.Edit, contentDescription = "Configurar hábito", tint = Accent) }
                    IconButton(onClick = { delete(item.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Excluir hábito", tint = Muted) }
                }
            }
        }
    }
}

@Composable
private fun StudyList(subjects: List<SubjectEntity>, sessions: List<StudySessionEntity>, delete: (Long) -> Unit, onSessionComplete: (String, Int) -> Unit) {
    val minutes = sessions.sumOf { it.minutes }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 85.dp)) {
        item { PomodoroTimer(subjects.firstOrNull()?.name ?: "Estudo", onSessionComplete) }
        item { Summary("Tempo de estudo", (minutes / 60).toString() + "h " + (minutes % 60) + "min", 0f) }
        item { Text("Matérias", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp) }
        if (subjects.isEmpty()) item { Text("Adicione uma matéria pelo botão +.", color = Muted) }
        items(subjects, key = { "s" + it.id }) { subject ->
            Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(12.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(subject.name, color = Color.White, modifier = Modifier.weight(1f))
                TextButton(onClick = { delete(subject.id) }) { Text("Excluir", color = Muted) }
            }
        }
        item { Text("Sessões recentes", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp) }
        items(sessions, key = { "h" + it.id }) { item ->
            SimpleCard(item.subject, item.minutes.toString() + " min · " + SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).format(Date(item.createdAt)))
        }
    }
}


@Composable
private fun PomodoroTimer(subject: String, onComplete: (String, Int) -> Unit) {
    var focusMinutes by remember { mutableIntStateOf(25) }
    var breakMinutes by remember { mutableIntStateOf(5) }
    var remaining by remember { mutableIntStateOf(25 * 60) }
    var running by remember { mutableStateOf(false) }
    var onBreak by remember { mutableStateOf(false) }
    LaunchedEffect(running, remaining) {
        if (running && remaining > 0) {
            kotlinx.coroutines.delay(1000)
            remaining -= 1
        } else if (running && remaining == 0) {
            running = false
            if (!onBreak) onComplete(subject, focusMinutes)
            onBreak = !onBreak
            remaining = (if (onBreak) breakMinutes else focusMinutes) * 60
        }
    }
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("POMODORO", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Text(if (onBreak) "Pausa" else "Foco · $subject", color = Muted, fontSize = 13.sp)
            Text("%02d:%02d".format(remaining / 60, remaining % 60), color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { running = false; onBreak = false; remaining = focusMinutes * 60 }) { Icon(Icons.Filled.Refresh, contentDescription = "Reiniciar") }
                Button(onClick = { running = !running }, colors = ButtonDefaults.buttonColors(containerColor = Accent)) {
                    Icon(if (running) Icons.Filled.PauseCircle else Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(5.dp))
                    Text(if (running) "Pausar" else "Iniciar")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { focusMinutes = (focusMinutes - 5).coerceAtLeast(5); if (!running && !onBreak) remaining = focusMinutes * 60 }) { Text("−") }
                Text("$focusMinutes min foco", color = Muted, fontSize = 12.sp)
                TextButton(onClick = { focusMinutes = (focusMinutes + 5).coerceAtMost(90); if (!running && !onBreak) remaining = focusMinutes * 60 }) { Text("+") }
            }
            Text("Pausa: $breakMinutes min · sessões concluídas são salvas automaticamente.", color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun HabitSettingsDialog(habit: HabitEntity, dismiss: () -> Unit, save: (HabitEntity) -> Unit) {
    var frequency by remember(habit.id) { mutableStateOf(habit.frequency) }
    var target by remember(habit.id) { mutableStateOf(habit.weeklyTarget.toString()) }
    var reminder by remember(habit.id) { mutableStateOf(habit.reminderTime) }
    AlertDialog(
        onDismissRequest = dismiss, containerColor = Panel,
        title = { Text("Configurar hábito", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(habit.title, color = Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Diário", "Semanal").forEach { option ->
                        FilterChip(selected = frequency == option, onClick = { frequency = option }, label = { Text(option) })
                    }
                }
                if (frequency == "Semanal") OutlinedTextField(value = target, onValueChange = { target = it.filter(Char::isDigit).take(1) }, label = { Text("Meta por semana (1–7)") })
                OutlinedTextField(value = reminder, onValueChange = { reminder = it.take(5) }, singleLine = true, label = { Text("Horário preferido (HH:MM, opcional)") })
            }
        },
        confirmButton = { TextButton(onClick = { save(habit.copy(frequency = frequency, weeklyTarget = if (frequency == "Diário") 7 else target.toIntOrNull()?.coerceIn(1, 7) ?: 3, reminderTime = reminder)) }) { Text("Salvar", color = Accent) } },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancelar", color = Muted) } }
    )
}

@Composable
private fun WorkoutList(data: List<WorkoutEntity>) {
    if (data.isEmpty()) Empty("Nenhum treino registrado", "Use + para guardar uma atividade.")
    else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 85.dp)) {
        items(data, key = { it.id }) { SimpleCard(it.description, SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale("pt", "BR")).format(Date(it.createdAt))) }
    }
}

@Composable
private fun Stats(tasks: List<TaskEntity>, habits: List<HabitEntity>, today: String, sessions: List<StudySessionEntity>, workouts: List<WorkoutEntity>) {
    val minutes = sessions.sumOf { it.minutes }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Stat("Tarefas", tasks.count { it.completed }.toString() + " / " + tasks.size, "Concluídas") }
        item { Stat("Hábitos", habits.count { it.completedDate == today }.toString() + " / " + habits.size, "Concluídos hoje") }
        item { Stat("Estudos", (minutes / 60).toString() + "h " + (minutes % 60) + "min", sessions.size.toString() + " sessões") }
        item { Stat("Treinos", workouts.size.toString(), "Registros salvos") }
    }
}

@Composable
private fun ReminderList(data: List<ReminderEntity>, delete: (ReminderEntity) -> Unit, permission: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Stat("Execução econômica", "Sem serviço permanente", "O Android agenda os lembretes sem manter o app aberto.")
        Button(onClick = permission, colors = ButtonDefaults.buttonColors(containerColor = Accent)) { Text("Permitir notificações") }
        if (data.isEmpty()) Empty("Nenhum lembrete", "Toque em + para criar um lembrete.")
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 85.dp)) {
            items(data, key = { it.id }) { item ->
                SimpleCard(item.title, SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale("pt", "BR")).format(Date(item.triggerAt)))
                TextButton(onClick = { delete(item) }) { Text("Cancelar lembrete", color = Muted) }
            }
        }
    }
}

@Composable
private fun AddDialog(tab: Tab, dismiss: () -> Unit, save: (String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var extra by remember { mutableStateOf("25") }
    var subjectMode by remember { mutableStateOf(false) }
    var frequency by remember { mutableStateOf("Diário") }
    var weeklyTarget by remember { mutableStateOf("3") }
    AlertDialog(
        onDismissRequest = dismiss, containerColor = Panel,
        title = { Text(when (tab) { Tab.TODAY -> "Nova tarefa"; Tab.HABITS -> "Novo hábito"; Tab.STUDY -> "Registro de estudo"; Tab.WORKOUT -> "Registrar treino"; else -> "Adicionar" }, color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (tab == Tab.STUDY) Row {
                    TextButton(onClick = { subjectMode = false }) { Text("Sessão", color = if (!subjectMode) Accent else Muted) }
                    TextButton(onClick = { subjectMode = true }) { Text("Matéria", color = if (subjectMode) Accent else Muted) }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, singleLine = true, label = {
                    Text(when (tab) { Tab.TODAY -> "Descrição"; Tab.HABITS -> "Nome do hábito"; Tab.STUDY -> if (subjectMode) "Nome da matéria" else "Matéria / assunto"; Tab.WORKOUT -> "O que você treinou?"; else -> "Nome" })
                })
                if (tab == Tab.STUDY && !subjectMode) OutlinedTextField(value = extra, onValueChange = { extra = it.filter(Char::isDigit).take(4) }, singleLine = true, label = { Text("Duração em minutos") })
                if (tab == Tab.HABITS) {
                    Text("Frequência", color = Muted, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Diário", "Semanal").forEach { option ->
                            FilterChip(selected = frequency == option, onClick = { frequency = option }, label = { Text(option) })
                        }
                    }
                    if (frequency == "Semanal") OutlinedTextField(value = weeklyTarget, onValueChange = { weeklyTarget = it.filter(Char::isDigit).take(1) }, singleLine = true, label = { Text("Meta por semana (1–7)") })
                    else Text("Meta: todos os dias", color = Muted, fontSize = 11.sp)
                }
            }
        },
        confirmButton = { TextButton(onClick = { if (title.isNotBlank()) save(title.trim(), if (tab == Tab.HABITS) "$frequency|${if (frequency == "Diário") 7 else weeklyTarget.toIntOrNull()?.coerceIn(1, 7) ?: 3}" else if (subjectMode) "subject" else extra) }) { Text("Salvar", color = Accent) } },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancelar", color = Muted) } }
    )
}

@Composable
private fun ReminderDialog(dismiss: () -> Unit, save: (String, Long) -> Unit) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var hour by remember { mutableIntStateOf(9) }
    var minute by remember { mutableIntStateOf(0) }
    AlertDialog(
        onDismissRequest = dismiss, containerColor = Panel,
        title = { Text("Novo lembrete", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, singleLine = true, label = { Text("O que lembrar?") })
                OutlinedButton(onClick = { TimePickerDialog(context, { _, h, m -> hour = h; minute = m }, hour, minute, true).show() }) {
                    Text("Horário: " + "%02d:%02d".format(hour, minute), color = Accent)
                }
                Text("Será agendado para a próxima ocorrência desse horário.", color = Muted, fontSize = 11.sp)
            }
        },
        confirmButton = { TextButton(onClick = {
            if (title.isNotBlank()) {
                val now = Calendar.getInstance()
                val target = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                    if (timeInMillis <= now.timeInMillis) add(Calendar.DAY_OF_YEAR, 1)
                }
                save(title.trim(), target.timeInMillis)
            }
        }) { Text("Salvar", color = Accent) } },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancelar", color = Muted) } }
    )
}

@Composable
private fun Entry(title: String, subtitle: String, checked: Boolean, toggle: () -> Unit, delete: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(14.dp)).padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = { toggle() })
        Column(Modifier.weight(1f)) {
            Text(title, color = if (checked) Muted else Color.White, fontWeight = FontWeight.Medium)
            Text(subtitle, color = Muted, fontSize = 11.sp)
        }
        TextButton(onClick = delete) { Text("Excluir", color = Muted) }
    }
}

@Composable
private fun Summary(title: String, value: String, progress: Float) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(15.dp)) {
            Text(title, color = Muted, fontSize = 12.sp)
            Text(value, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            if (progress > 0f) { Spacer(Modifier.height(8.dp)); LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(), color = Good) }
        }
    }
}

@Composable
private fun Stat(title: String, value: String, subtitle: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(15.dp)) {
            Text(title, color = Muted, fontSize = 12.sp)
            Text(value, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun SimpleCard(title: String, subtitle: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(13.dp)) { Text(title, color = Color.White, fontWeight = FontWeight.Medium); Text(subtitle, color = Muted, fontSize = 11.sp) }
    }
}

@Composable
private fun Empty(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth().padding(top = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(5.dp))
        Text(subtitle, color = Muted, fontSize = 12.sp)
    }
}
