package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.alarm.AlarmScheduler
import com.example.data.local.AlarmRepository
import com.example.data.local.AppSettings
import com.example.data.model.AlarmEntity
import com.example.data.model.RepeatMode
import com.example.tasks.GoogleTasksManager
import com.example.tasks.SimpleTask
import com.example.ui.components.AddAlarmDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavController,
    alarmRepository: AlarmRepository,
    settings: AppSettings?
) {
    val activeAlarms by alarmRepository.activeAlarms.collectAsState(initial = emptyList())
    var showAddDialog by remember { mutableStateOf(false) }
    
    val context = LocalContext.current
    val scheduler = remember { AlarmScheduler(context) }
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Dürt", fontWeight = FontWeight.ExtraBold, fontSize = 28.sp) },
                actions = {
                    IconButton(onClick = { navController.navigate("settings") }) {
                        Icon(Icons.Default.Settings, contentDescription = "Ayarlar", tint = MaterialTheme.colorScheme.primary)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = { Icon(Icons.Default.Add, contentDescription = "Alarm Ekle") },
                text = { Text("Yeni Dürtme", fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "Yaklaşan Görevler", 
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(vertical = 16.dp)
            )
            
            if (activeAlarms.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(bottom = 80.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Henüz bir dürtme eklenmedi.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(activeAlarms) { alarm ->
                        AlarmItem(alarm = alarm, onToggle = { isActive ->
                            coroutineScope.launch(Dispatchers.IO) {
                                val updated = alarm.copy(isActive = isActive)
                                alarmRepository.updateAlarm(updated)
                                if (isActive) {
                                    scheduler.scheduleAlarm(updated)
                                } else {
                                    scheduler.cancelAlarm(updated)
                                }
                            }
                        })
                    }
                }
            }
        }
        
        if (showAddDialog) {
            AddAlarmDialog(
                onDismiss = { showAddDialog = false },
                onSave = { title, timeInMillis, repeatMode ->
                    coroutineScope.launch(Dispatchers.IO) {
                        val newAlarm = AlarmEntity(
                            title = title,
                            targetTime = timeInMillis,
                            nagIntervalSeconds = (settings?.nagIntervalMinutes ?: 2) * 60,
                            repeatMode = repeatMode
                        )
                        val id = alarmRepository.insertAlarm(newAlarm)
                        scheduler.scheduleAlarm(newAlarm.copy(id = id.toInt()))
                        showAddDialog = false
                    }
                }
            )
        }
    }
}

@Composable
fun AlarmItem(alarm: AlarmEntity, onToggle: (Boolean) -> Unit) {
    val formatter = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }
    val timeString = formatter.format(Date(alarm.targetTime))
    val isPast = alarm.targetTime < System.currentTimeMillis() && alarm.isActive

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (alarm.isActive) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
            contentColor = if (alarm.isActive) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (alarm.isActive) 4.dp else 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = alarm.title, 
                    fontWeight = FontWeight.Bold, 
                    fontSize = 18.sp,
                    color = if (alarm.isActive) MaterialTheme.colorScheme.onSurfaceVariant else Color.Gray
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = timeString, 
                        color = if (isPast) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    if (alarm.repeatMode != RepeatMode.NONE) {
                        Text(
                            text = " • ${alarm.repeatMode.name}", 
                            fontSize = 12.sp, 
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
            Switch(
                checked = alarm.isActive,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                )
            )
        }
    }
}
