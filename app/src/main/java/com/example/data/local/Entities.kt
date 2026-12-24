package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryTag(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: Long,
    val isBuiltIn: Boolean = false,
)

@Entity(tableName = "timer_presets")
data class TimerPreset(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val mode: String, // POMODORO | INTERVAL | COUNTDOWN
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val cyclesBeforeLongBreak: Int = 4,
    val prepareSeconds: Int = 5,
    val workSeconds: Int = 45,
    val restSeconds: Int = 15,
    val intervalRounds: Int = 8,
    val countdownSeconds: Int = 900,
    val isBuiltIn: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "focus_tasks")
data class FocusTask(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val categoryName: String = "عام",
    val categoryColorHex: Long = 0xFF0F6B5B,
    val priority: String = "NORMAL", // HIGH | MEDIUM | NORMAL
    val targetSessions: Int = 1,
    val completedSessions: Int = 0,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
)

@Entity(tableName = "focus_sessions")
data class FocusSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: String,
    val durationSeconds: Long,
    val targetSeconds: Long = 0L,
    val categoryName: String = "عام",
    val categoryColorHex: Long = 0xFF0F6B5B,
    val taskId: Long? = null,
    val taskTitle: String? = null,
    val note: String = "",
    val completedFull: Boolean = true,
    val startedAt: Long,
    val endedAt: Long,
)
