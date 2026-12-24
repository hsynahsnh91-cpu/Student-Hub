package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        CategoryTag::class,
        TimerPreset::class,
        FocusTask::class,
        FocusSession::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class StudentHubDatabase : RoomDatabase() {
    abstract fun dao(): StudentHubDao

    companion object {
        @Volatile
        private var INSTANCE: StudentHubDatabase? = null

        fun getInstance(context: Context): StudentHubDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): StudentHubDatabase {
            return Room.databaseBuilder(
                context,
                StudentHubDatabase::class.java,
                "student_hub.db",
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedUtilityDefaults(getInstance(context).dao())
                        }
                    }
                })
                .build()
        }

        /**
         * Seeds ONLY real reusable timer protocols and blank utility category tags.
         * Zero fake user sessions, zero fake tasks, and zero fabricated statistics.
         */
        suspend fun seedUtilityDefaults(dao: StudentHubDao) {
            if (dao.getCategoryCount() == 0) {
                dao.insertCategories(defaultCategories())
            }
            if (dao.getPresetCount() == 0) {
                dao.insertPresets(defaultPresets())
            }
        }

        fun defaultCategories(): List<CategoryTag> = listOf(
            CategoryTag(name = "الدراسة", colorHex = 0xFF0F6B5B, isBuiltIn = true),
            CategoryTag(name = "العمل", colorHex = 0xFF285F8A, isBuiltIn = true),
            CategoryTag(name = "القراءة", colorHex = 0xFFC47A22, isBuiltIn = true),
            CategoryTag(name = "البرمجة", colorHex = 0xFF6D5499, isBuiltIn = true),
            CategoryTag(name = "الرياضة", colorHex = 0xFFB84A39, isBuiltIn = true),
            CategoryTag(name = "عام", colorHex = 0xFF3F7D4C, isBuiltIn = true),
        )

        fun defaultPresets(): List<TimerPreset> = listOf(
            TimerPreset(
                name = "بومودورو الكلاسيكي (25/5)",
                mode = "POMODORO",
                focusMinutes = 25,
                shortBreakMinutes = 5,
                longBreakMinutes = 15,
                cyclesBeforeLongBreak = 4,
                isBuiltIn = true,
            ),
            TimerPreset(
                name = "التركيز العميق (52/17)",
                mode = "POMODORO",
                focusMinutes = 52,
                shortBreakMinutes = 17,
                longBreakMinutes = 25,
                cyclesBeforeLongBreak = 2,
                isBuiltIn = true,
            ),
            TimerPreset(
                name = "جلسة دراسية مركزة (50/10)",
                mode = "POMODORO",
                focusMinutes = 50,
                shortBreakMinutes = 10,
                longBreakMinutes = 20,
                cyclesBeforeLongBreak = 3,
                isBuiltIn = true,
            ),
            TimerPreset(
                name = "دورة العمل العميق (90/20)",
                mode = "POMODORO",
                focusMinutes = 90,
                shortBreakMinutes = 20,
                longBreakMinutes = 30,
                cyclesBeforeLongBreak = 2,
                isBuiltIn = true,
            ),
            TimerPreset(
                name = "انطلاقة سريعة (15/3)",
                mode = "POMODORO",
                focusMinutes = 15,
                shortBreakMinutes = 3,
                longBreakMinutes = 10,
                cyclesBeforeLongBreak = 4,
                isBuiltIn = true,
            ),
            TimerPreset(
                name = "تدريب متقطع (45ث / 15ث × 8)",
                mode = "INTERVAL",
                prepareSeconds = 5,
                workSeconds = 45,
                restSeconds = 15,
                intervalRounds = 8,
                isBuiltIn = true,
            ),
            TimerPreset(
                name = "مراجعة سريعة (40ث / 20ث × 6)",
                mode = "INTERVAL",
                prepareSeconds = 5,
                workSeconds = 40,
                restSeconds = 20,
                intervalRounds = 6,
                isBuiltIn = true,
            ),
        )
    }
}
