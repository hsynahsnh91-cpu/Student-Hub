package com.example.data.model

enum class TimerMode(val labelAr: String, val subtitleAr: String) {
    POMODORO("بومودورو", "جلسات تركيز واستراحات منظمة"),
    FLOWMODORO("التدفق", "تركيز حر مع استراحة تناسبية تلقائية"),
    COUNTDOWN("تنازلي", "مؤقت عام لأي نشاط أو مهمة"),
    STOPWATCH("إيقاف", "ساعة إيقاف دقيقة مع تسجيل اللفات"),
    INTERVAL("فترات", "جولات متكررة للتمارين والمراجعة"),
}

enum class TimerPhase(val labelAr: String) {
    FOCUS("تركيز"),
    SHORT_BREAK("استراحة قصيرة"),
    LONG_BREAK("استراحة طويلة"),
    FLOW("تدفق عميق"),
    COUNTDOWN("عد تنازلي"),
    STOPWATCH("إيقاف"),
    PREPARE("استعد"),
    WORK("عمل"),
    REST("راحة"),
}

enum class TaskPriority(val labelAr: String, val sortOrder: Int) {
    HIGH("عالية", 0),
    MEDIUM("متوسطة", 1),
    NORMAL("عادية", 2),
}

enum class AmbientSoundType(val labelAr: String, val descAr: String) {
    OFF("صامت", "إيقاف الأصوات المحيطية"),
    RAIN("مطر هادئ", "ضوضاء ناعمة تحاكي هطول المطر"),
    BROWN_NOISE("ضوضاء بنية", "تردد عميق يساعد على عزل الضجيج"),
    WHITE_NOISE("ضوضاء بيضاء", "صوت متوازن للتركيز المستمر"),
    OCEAN("أمواج البحر", "تدرج هادئ يحاكي تردد الأمواج"),
    FOCUS_HUM("نغمة تركيز", "تردد صوتي خافت للاسترخاء الذهني"),
}

data class LapRecord(
    val number: Int,
    val splitMillis: Long,
    val totalMillis: Long,
)
