package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class RepeatMode {
    NONE, DAILY, WEEKLY, MONTHLY
}

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val targetTime: Long,
    val isCompleted: Boolean = false,
    val nagIntervalSeconds: Int,
    val lastNaggedAt: Long = 0,
    val repeatMode: RepeatMode = RepeatMode.NONE,
    val isActive: Boolean = true
)
