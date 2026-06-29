package com.example.ui.screens

import android.app.KeyguardManager
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alarm.AlarmScheduler
import com.example.data.local.AlarmRepository
import com.example.data.local.AppDatabase
import com.example.data.local.SettingsRepository
import com.example.data.model.AlarmEntity
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class NagAlarmActivity : ComponentActivity() {
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        turnScreenOnAndKeyguardOff()

        val alarmId = intent.getIntExtra("ALARM_ID", -1)

        setContent {
            MyApplicationTheme {
                NagScreenContent(alarmId, ::finishActivity)
            }
        }
        
        startAlarmSoundAndVibration()
    }
    
    private fun turnScreenOnAndKeyguardOff() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            keyguardManager.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
    }

    private fun startAlarmSoundAndVibration() {
        try {
            val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            mediaPlayer = MediaPlayer().apply {
                setDataSource(this@NagAlarmActivity, alarmSound)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                isLooping = true
                prepare()
                start()
            }
            
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vibratorManager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 1000, 1000), 1))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 1000, 1000), 1)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    private fun stopAlarmSoundAndVibration() {
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null
        vibrator?.cancel()
    }

    private fun finishActivity() {
        stopAlarmSoundAndVibration()
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAlarmSoundAndVibration()
    }
}

@Composable
fun NagScreenContent(alarmId: Int, onDismiss: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    
    val database = remember { AppDatabase.getDatabase(context) }
    val alarmRepository = remember { AlarmRepository(database.alarmDao()) }
    val settingsRepository = remember { SettingsRepository(context) }
    val alarmScheduler = remember { AlarmScheduler(context) }

    var alarm by remember { mutableStateOf<AlarmEntity?>(null) }
    val settings by settingsRepository.settingsFlow.collectAsState(initial = null)

    LaunchedEffect(alarmId) {
        if (alarmId != -1) {
            alarm = alarmRepository.getAlarmById(alarmId)
        }
    }

    // Nagging logic: if they don't do anything, it will trigger again
    // But since this activity is already up and looping music, maybe we don't need to re-trigger
    // unless they close the activity via home button. 
    // We should probably re-schedule the next nag if they just background it.

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1E1E2C)), // Dark background
        contentAlignment = Alignment.Center
    ) {
        if (alarm == null) {
            CircularProgressIndicator(color = Color(0xFFFF9800))
        } else {
            val currentAlarm = alarm!!
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = currentAlarm.title,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Dürtme zamanı!",
                    fontSize = 20.sp,
                    color = Color.LightGray
                )
                
                Spacer(modifier = Modifier.height(64.dp))
                
                // Done Button
                Button(
                    onClick = {
                        coroutineScope.launch(Dispatchers.IO) {
                            // Mark completed or schedule next repeat
                            alarmRepository.updateAlarm(currentAlarm.copy(isCompleted = true))
                            withContext(Dispatchers.Main) { onDismiss() }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Tamamla")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Tamamlandı", fontSize = 18.sp)
                }
                
                Spacer(modifier = Modifier.height(32.dp))
                
                // Snooze options
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val s1 = settings?.quickSnooze1 ?: 1
                    val s2 = settings?.quickSnooze2 ?: 5
                    val s3 = settings?.quickSnooze3 ?: 10
                    
                    SnoozeButton(s1) { mins ->
                        snoozeAlarm(mins, currentAlarm, alarmRepository, alarmScheduler, coroutineScope, onDismiss)
                    }
                    SnoozeButton(s2) { mins ->
                        snoozeAlarm(mins, currentAlarm, alarmRepository, alarmScheduler, coroutineScope, onDismiss)
                    }
                    SnoozeButton(s3) { mins ->
                        snoozeAlarm(mins, currentAlarm, alarmRepository, alarmScheduler, coroutineScope, onDismiss)
                    }
                }
            }
        }
    }
}

@Composable
fun SnoozeButton(minutes: Int, onClick: (Int) -> Unit) {
    OutlinedButton(
        onClick = { onClick(minutes) },
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF9800))
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.Snooze, contentDescription = "Ertele $minutes dk")
            Text("+$minutes dk")
        }
    }
}

private fun snoozeAlarm(
    minutes: Int,
    alarm: AlarmEntity,
    repo: AlarmRepository,
    scheduler: AlarmScheduler,
    scope: CoroutineScope,
    onDismiss: () -> Unit
) {
    scope.launch(Dispatchers.IO) {
        val newTime = System.currentTimeMillis() + (minutes * 60 * 1000)
        val updatedAlarm = alarm.copy(targetTime = newTime)
        repo.updateAlarm(updatedAlarm)
        scheduler.scheduleAlarm(updatedAlarm)
        withContext(Dispatchers.Main) { onDismiss() }
    }
}
