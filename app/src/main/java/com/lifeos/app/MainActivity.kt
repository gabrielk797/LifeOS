package com.lifeos.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class Task(val id: Int, val title: String, val done: Boolean = false)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { LifeOSApp() }
    }
}

@Composable
private fun LifeOSApp() {
    val bg = Color(0xFF0B0F14)
    val panel = Color(0xFF151C24)
    val accent = Color(0xFF8BD3C7)
    var input by remember { mutableStateOf("") }
    var nextId by remember { mutableIntStateOf(1) }
    var tasks by remember { mutableStateOf(listOf<Task>()) }

    MaterialTheme(colorScheme = darkColorScheme(
        background = bg, surface = panel, primary = accent,
        onBackground = Color(0xFFEAF0F5), onSurface = Color(0xFFEAF0F5)
    )) {
        Surface(Modifier.fillMaxSize(), color = bg) {
            Column(Modifier.fillMaxSize().padding(20.dp)) {
                Text("LIFE OS", color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                Spacer(Modifier.height(12.dp))
                Text("Seu dia, sob controle.", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Um passo de cada vez.", color = Color(0xFF9BA8B5), fontSize = 14.sp)
                Spacer(Modifier.height(22.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("TAREFAS", tasks.size.toString(), Modifier.weight(1f))
                    StatCard("CONCLUÍDAS", tasks.count { it.done }.toString(), Modifier.weight(1f))
                }
                Spacer(Modifier.height(24.dp))
                Text("LISTA DE HOJE", color = Color(0xFFB9C5D0), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = input, onValueChange = { input = it },
                        modifier = Modifier.weight(1f), singleLine = true,
                        placeholder = { Text("Adicionar tarefa") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent, unfocusedBorderColor = Color(0xFF35414D),
                            focusedTextColor = Color.White, unfocusedTextColor = Color.White
                        )
                    )
                    Button(onClick = {
                        val title = input.trim()
                        if (title.isNotEmpty()) {
                            tasks = tasks + Task(nextId++, title)
                            input = ""
                        }
                    }, colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF0B1716))) {
                        Text("＋")
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (tasks.isEmpty()) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("Nenhuma tarefa ainda. Adicione a primeira acima.", color = Color(0xFF8794A1))
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        items(tasks, key = { it.id }) { task ->
                            Row(
                                Modifier.fillMaxWidth().background(panel, RoundedCornerShape(14.dp)).padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = task.done, onCheckedChange = { checked ->
                                    tasks = tasks.map { if (it.id == task.id) it.copy(done = checked) else it }
                                })
                                Text(task.title, Modifier.weight(1f), color = if (task.done) Color(0xFF71808D) else Color.White)
                                TextButton(onClick = { tasks = tasks.filterNot { it.id == task.id } }) { Text("Excluir", color = Color(0xFFE69A9A)) }
                            }
                        }
                    }
                }
                Text("Life OS • versão inicial", color = Color(0xFF64717E), fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.background(Color(0xFF151C24), RoundedCornerShape(16.dp)).padding(16.dp)) {
        Text(label, color = Color(0xFF8F9EAB), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(6.dp))
        Text(value, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    }
}
