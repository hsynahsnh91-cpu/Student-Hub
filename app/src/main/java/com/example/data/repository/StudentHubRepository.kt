package com.example.data.repository

import com.example.data.local.CategoryTag
import com.example.data.local.FocusSession
import com.example.data.local.FocusTask
import com.example.data.local.StudentHubDao
import com.example.data.local.StudentHubDatabase
import com.example.data.local.TimerPreset
import kotlinx.coroutines.flow.Flow

class StudentHubRepository(private val dao: StudentHubDao) {
    val categories: Flow<List<CategoryTag>> = dao.observeCategories()
    val presets: Flow<List<TimerPreset>> = dao.observePresets()
    val tasks: Flow<List<FocusTask>> = dao.observeTasks()
    val sessions: Flow<List<FocusSession>> = dao.observeSessions()

    suspend fun ensureDefaultsSeeded() {
        StudentHubDatabase.seedUtilityDefaults(dao)
    }

    suspend fun addCategory(name: String, colorHex: Long) {
        dao.insertCategory(CategoryTag(name = name.trim(), colorHex = colorHex, isBuiltIn = false))
    }

    suspend fun deleteCategory(category: CategoryTag) {
        dao.deleteCategory(category)
    }

    suspend fun savePreset(preset: TimerPreset) {
        dao.insertPreset(preset)
    }

    suspend fun deletePreset(preset: TimerPreset) {
        dao.deletePreset(preset)
    }

    suspend fun addTask(task: FocusTask): Long = dao.insertTask(task)

    suspend fun updateTask(task: FocusTask) = dao.updateTask(task)

    suspend fun deleteTask(task: FocusTask) = dao.deleteTask(task)

    suspend fun incrementTaskSession(taskId: Long) = dao.incrementTaskCompletedSessions(taskId)

    suspend fun recordSession(session: FocusSession): Long = dao.insertSession(session)

    suspend fun deleteSession(session: FocusSession) = dao.deleteSession(session)

    suspend fun getAllSessionsOnce(): List<FocusSession> = dao.getAllSessionsOnce()

    suspend fun clearSessions() = dao.deleteAllSessions()

    suspend fun clearAllUserData() {
        dao.deleteAllSessions()
        dao.deleteAllTasks()
    }
}
