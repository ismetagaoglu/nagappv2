package com.example.tasks

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.AppDatabase
import com.example.data.local.AlarmRepository
import com.example.data.local.SettingsRepository
import com.example.alarm.AlarmScheduler
import com.example.data.model.AlarmEntity
import kotlinx.coroutines.flow.firstOrNull
import kotlin.math.abs

class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val settingsRepo = SettingsRepository(applicationContext)
        val settings = settingsRepo.settingsFlow.firstOrNull()
        val email = settings?.googleAccount ?: ""
        if (email.isBlank()) return Result.success()

        try {
            val tasksManager = GoogleTasksManager(applicationContext)
            tasksManager.setAccount(email)
            val tasks = tasksManager.fetchSimpleTasks()
            
            val db = AppDatabase.getDatabase(applicationContext)
            val repo = AlarmRepository(db.alarmDao())
            val scheduler = AlarmScheduler(applicationContext)
            
            val activeAlarms = repo.activeAlarms.firstOrNull() ?: emptyList()

            tasks.forEach { task ->
                // Avoid duplicating tasks that are already scheduled
                val exists = activeAlarms.any { it.title == task.title && abs(it.targetTime - task.dueTime) < 60000 }
                if (!exists) {
                    val alarm = AlarmEntity(
                        title = task.title,
                        targetTime = task.dueTime,
                        nagIntervalSeconds = (settings?.nagIntervalMinutes ?: 2) * 60
                    )
                    val id = repo.insertAlarm(alarm)
                    scheduler.scheduleAlarm(alarm.copy(id = id.toInt()))
                }
            }
            return Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            return Result.retry()
        }
    }
}
