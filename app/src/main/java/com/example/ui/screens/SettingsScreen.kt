package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.data.local.AppSettings
import com.example.data.local.SettingsRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    settingsRepository: SettingsRepository,
    settings: AppSettings?
) {
    val coroutineScope = rememberCoroutineScope()
    
    var s1 by remember(settings) { mutableStateOf(settings?.quickSnooze1?.toString() ?: "1") }
    var s2 by remember(settings) { mutableStateOf(settings?.quickSnooze2?.toString() ?: "5") }
    var s3 by remember(settings) { mutableStateOf(settings?.quickSnooze3?.toString() ?: "10") }
    var nagInterval by remember(settings) { mutableStateOf(settings?.nagIntervalMinutes?.toString() ?: "2") }
    var googleAccount by remember(settings) { mutableStateOf(settings?.googleAccount ?: "") }

    fun saveSettings() {
        val updated = AppSettings(
            quickSnooze1 = s1.toIntOrNull() ?: 1,
            quickSnooze2 = s2.toIntOrNull() ?: 5,
            quickSnooze3 = s3.toIntOrNull() ?: 10,
            nagIntervalMinutes = nagInterval.toIntOrNull() ?: 2,
            googleAccount = googleAccount
        )
        coroutineScope.launch {
            settingsRepository.updateSettings(updated)
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Ayarlar", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Geri")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp)
        ) {
            Text(
                "Hızlı Erteleme (Dakika)", 
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 16.dp, top = 8.dp)
            )
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = s1,
                    onValueChange = { s1 = it; saveSettings() },
                    label = { Text("Seçenek 1") },
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.medium
                )
                OutlinedTextField(
                    value = s2,
                    onValueChange = { s2 = it; saveSettings() },
                    label = { Text("Seçenek 2") },
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.medium
                )
                OutlinedTextField(
                    value = s3,
                    onValueChange = { s3 = it; saveSettings() },
                    label = { Text("Seçenek 3") },
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.medium
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
            
            Text(
                "Dürtme Sıklığı", 
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            OutlinedTextField(
                value = nagInterval,
                onValueChange = { nagInterval = it; saveSettings() },
                label = { Text("Kaç dakikada bir tekrarlasın?") },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            )

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                "Google Tasks", 
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            OutlinedTextField(
                value = googleAccount,
                onValueChange = { googleAccount = it; saveSettings() },
                label = { Text("Google E-posta Adresi") },
                placeholder = { Text("example@gmail.com") },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            )
            
            Spacer(modifier = Modifier.weight(1f))
            
            Button(
                onClick = { navController.popBackStack() },
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp).height(56.dp),
                shape = MaterialTheme.shapes.large
            ) {
                Text("Kaydet ve Dön", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
