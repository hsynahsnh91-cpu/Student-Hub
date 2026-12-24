package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.local.FocusSession
import java.io.File

object CsvExporter {
    fun exportAndShare(context: Context, sessions: List<FocusSession>): Boolean {
        return runCatching {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val fileName = "student_hub_sessions_${FormatUtils.formatDateShort(System.currentTimeMillis()).replace('/', '-')}.csv"
            val csvFile = File(dir, fileName)

            val sb = StringBuilder()
            // UTF-8 BOM for proper Arabic rendering in Excel/Sheets
            sb.append('\uFEFF')
            sb.appendLine("ID,Mode,Category,Task,DurationSeconds,DurationFormatted,CompletedFull,Date,StartTime,EndTime,Note")
            for (s in sessions) {
                sb.append(s.id).append(',')
                sb.append(escapeCsv(s.mode)).append(',')
                sb.append(escapeCsv(s.categoryName)).append(',')
                sb.append(escapeCsv(s.taskTitle ?: "")).append(',')
                sb.append(s.durationSeconds).append(',')
                sb.append(escapeCsv(FormatUtils.formatDuration(s.durationSeconds * 1000L, showHoursIfZero = true))).append(',')
                sb.append(if (s.completedFull) "YES" else "NO").append(',')
                sb.append(escapeCsv(FormatUtils.formatDateShort(s.endedAt))).append(',')
                sb.append(escapeCsv(FormatUtils.formatTimeOfDay(s.startedAt))).append(',')
                sb.append(escapeCsv(FormatUtils.formatTimeOfDay(s.endedAt))).append(',')
                sb.append(escapeCsv(s.note))
                sb.appendLine()
            }
            csvFile.writeText(sb.toString(), Charsets.UTF_8)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                csvFile,
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "سجل جلسات Student Hub")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "مشاركة سجل الجلسات (CSV)").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            true
        }.getOrDefault(false)
    }

    private fun escapeCsv(value: String): String {
        val cleaned = value.replace("\"", "\"\"")
        return "\"$cleaned\""
    }
}
