package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.example.alarm.AlarmScheduler
import com.example.data.local.AppDatabase
import com.example.data.local.AlarmRepository
import com.example.data.local.SettingsRepository
import com.example.data.model.AlarmEntity
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.*

import androidx.lifecycle.lifecycleScope

class QuickAddActivity : ComponentActivity() {
    private val VOICE_REQUEST_CODE = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val startVoice = intent.getBooleanExtra("START_VOICE", false) || intent.getStringExtra("START_VOICE") == "true" || intent.action == "com.example.action.QUICK_ADD_VOICE"
        
        if (startVoice) {
            startVoiceRecognition()
        }

        setContent {
            MyApplicationTheme {
                QuickAddDialog(
                    onDismiss = { finish() },
                    onProcessText = { text ->
                        processTextInput(text)
                    },
                    initialStartVoice = startVoice
                )
            }
        }
    }

    private fun startVoiceRecognition() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Ne hatırlatmamı istersiniz? (Örn: 10 dakika sonra ilaç hatırlat)")
        }
        try {
            startActivityForResult(intent, VOICE_REQUEST_CODE)
        } catch (e: Exception) {
            Toast.makeText(this, "Ses tanıma desteklenmiyor.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == VOICE_REQUEST_CODE && resultCode == Activity.RESULT_OK) {
            val results = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spokenText = results?.firstOrNull() ?: ""
            if (spokenText.isNotEmpty()) {
                processTextInput(spokenText)
            }
        }
    }

    private fun processTextInput(input: String) {
        val (title, timeInMillis) = parseReminderText(input)
        if (timeInMillis == null) {
            Toast.makeText(this, "Zaman anlaşılamadı. Lütfen 'X dakika sonra Y' şeklinde deneyin.", Toast.LENGTH_LONG).show()
            return
        }
        
        val db = AppDatabase.getDatabase(this)
        val repo = AlarmRepository(db.alarmDao())
        val settingsRepo = SettingsRepository(this)
        val scheduler = AlarmScheduler(this)
        
        lifecycleScope.launch(Dispatchers.IO) {
            val settings = settingsRepo.settingsFlow.firstOrNull()
            val alarm = AlarmEntity(
                title = title.ifBlank { "Hatırlatıcı" },
                targetTime = timeInMillis,
                nagIntervalSeconds = (settings?.nagIntervalMinutes ?: 2) * 60
            )
            val id = repo.insertAlarm(alarm)
            scheduler.scheduleAlarm(alarm.copy(id = id.toInt()))
            
            withContext(Dispatchers.Main) {
                Toast.makeText(this@QuickAddActivity, "'$title' için hatırlatıcı kuruldu.", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }
}

fun parseReminderText(input: String): Pair<String, Long?> {
    val lowerInput = input.lowercase(Locale("tr", "TR"))
    
    var timeToAddMillis: Long? = null
    var title = input
    
    val regexDakika = Regex("(\\d+)\\s*dakika\\s*sonra")
    val regexSaat = Regex("(\\d+)\\s*saat\\s*sonra")
    
    val matchDakika = regexDakika.find(lowerInput)
    if (matchDakika != null) {
        val minutes = matchDakika.groupValues[1].toLong()
        timeToAddMillis = minutes * 60 * 1000
        title = lowerInput.replace(matchDakika.value, "").replace("hatırlat", "").replace("hatirlat", "").trim()
    } else {
        val matchSaat = regexSaat.find(lowerInput)
        if (matchSaat != null) {
            val hours = matchSaat.groupValues[1].toLong()
            timeToAddMillis = hours * 60 * 60 * 1000
            title = lowerInput.replace(matchSaat.value, "").replace("hatırlat", "").replace("hatirlat", "").trim()
        }
    }
    
    val finalTime = if (timeToAddMillis != null) System.currentTimeMillis() + timeToAddMillis else null
    return Pair(title.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("tr", "TR")) else it.toString() }, finalTime)
}

@Composable
fun QuickAddDialog(
    onDismiss: () -> Unit,
    onProcessText: (String) -> Unit,
    initialStartVoice: Boolean
) {
    var text by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hızlı Hatırlatıcı") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Örn: 10 dakika sonra ilaç") },
                modifier = Modifier.focusRequester(focusRequester)
            )
            LaunchedEffect(Unit) {
                if (!initialStartVoice) {
                    focusRequester.requestFocus()
                }
            }
        },
        confirmButton = {
            Button(onClick = { onProcessText(text) }) {
                Text("Kur")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}
