package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StudentHubDao {

    // Categories
    @Query("SELECT * FROM categories ORDER BY id ASC")
    fun observeCategories(): Flow<List<CategoryTag>>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun getCategoryCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryTag): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategories(categories: List<CategoryTag>)

    @Delete
    suspend fun deleteCategory(category: CategoryTag)

    // Presets
    @Query("SELECT * FROM timer_presets ORDER BY isBuiltIn DESC, createdAt DESC")
    fun observePresets(): Flow<List<TimerPreset>>

    @Query("SELECT COUNT(*) FROM timer_presets")
    suspend fun getPresetCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: TimerPreset): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPresets(presets: List<TimerPreset>)

    @Update
    suspend fun updatePreset(preset: TimerPreset)

    @Delete
    suspend fun deletePreset(preset: TimerPreset)

    // Tasks
    @Query("SELECT * FROM focus_tasks ORDER BY isCompleted ASC, createdAt DESC")
    fun observeTasks(): Flow<List<FocusTask>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: FocusTask): Long

    @Update
    suspend fun updateTask(task: FocusTask)

    @Delete
    suspend fun deleteTask(task: FocusTask)

    @Query("UPDATE focus_tasks SET completedSessions = completedSessions + 1 WHERE id = :taskId")
    suspend fun incrementTaskCompletedSessions(taskId: Long)

    @Query("DELETE FROM focus_tasks")
    suspend fun deleteAllTasks()

    // Sessions
    @Query("SELECT * FROM focus_sessions ORDER BY endedAt DESC")
    fun observeSessions(): Flow<List<FocusSession>>

    @Query("SELECT * FROM focus_sessions ORDER BY endedAt DESC")
    suspend fun getAllSessionsOnce(): List<FocusSession>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: FocusSession): Long

    @Delete
    suspend fun deleteSession(session: FocusSession)

    @Query("DELETE FROM focus_sessions")
    suspend fun deleteAllSessions()
}
