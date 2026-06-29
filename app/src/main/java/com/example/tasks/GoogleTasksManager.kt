package com.example.tasks

import android.accounts.Account
import android.content.Context
import android.util.Log
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.tasks.Tasks
import com.google.api.services.tasks.TasksScopes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GoogleTasksManager(private val context: Context) {

    private var credential: GoogleAccountCredential? = null
    private var tasksService: Tasks? = null

    fun setAccount(accountName: String) {
        credential = GoogleAccountCredential.usingOAuth2(
            context, listOf(TasksScopes.TASKS_READONLY)
        ).apply {
            selectedAccountName = accountName
        }

        tasksService = Tasks.Builder(
            NetHttpTransport(),
            GsonFactory.getDefaultInstance(),
            credential
        ).setApplicationName("Durt/1.0").build()
    }

    suspend fun fetchTasks(): List<com.google.api.services.tasks.model.Task> = withContext(Dispatchers.IO) {
        try {
            val service = tasksService ?: return@withContext emptyList()
            
            // First get the @default tasklist
            val taskLists = service.tasklists().list().execute()
            val defaultListId = taskLists.items?.firstOrNull()?.id ?: "@default"
            
            val tasks = service.tasks().list(defaultListId)
                .setShowCompleted(false)
                .setShowHidden(false)
                .execute()
                
            return@withContext tasks.items ?: emptyList()
        } catch (e: Exception) {
            Log.e("GoogleTasksManager", "Failed to fetch tasks", e)
            emptyList()
        }
    }

    suspend fun fetchSimpleTasks(): List<SimpleTask> = withContext(Dispatchers.IO) {
        val raw = fetchTasks()
        raw.map { task ->
            val dueStr = task.due
            val dueTime = if (dueStr != null) {
                try {
                    com.google.api.client.util.DateTime.parseRfc3339(dueStr).value
                } catch (e: Exception) {
                    System.currentTimeMillis() + 5 * 60 * 1000
                }
            } else {
                System.currentTimeMillis() + 5 * 60 * 1000
            }
            SimpleTask(
                title = task.title ?: "Google Görevi",
                dueTime = dueTime
            )
        }
    }
}

data class SimpleTask(
    val title: String,
    val dueTime: Long
)
