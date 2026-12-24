package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CategoryTag
import com.example.data.local.FocusSession
import com.example.data.model.TimerMode
import com.example.ui.components.EmptyFocusIllustrationCard
import com.example.ui.components.ManualSessionDialog
import com.example.ui.theme.JetBrainsMono
import com.example.ui.viewmodel.AnalyticsSummary
import com.example.ui.viewmodel.DailyBarStat
import com.example.util.FormatUtils

@Composable
fun StatsScreen(
    analytics: AnalyticsSummary,
    sessions: List<FocusSession>,
    categories: List<CategoryTag>,
    dailyGoalMinutes: Int,
    onAddManualSession: (Int, CategoryTag, String) -> Unit,
    onDeleteSession: (FocusSession) -> Unit,
    onExportCsv: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    var showManualDialog by remember { mutableStateOf(false) }

    val filteredSessions = remember(sessions, searchQuery) {
        if (searchQuery.isBlank()) sessions
        else {
            val q = searchQuery.trim().lowercase()
            sessions.filter {
                it.categoryName.lowercase().contains(q) ||
                    (it.taskTitle?.lowercase()?.contains(q) == true) ||
                    it.note.lowercase().contains(q)
            }
        }
    }

    val todayMinutes = (analytics.todaySeconds / 60L).toInt()
    val goalRatio = (todayMinutes.toFloat() / dailyGoalMinutes.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "الإحصاءات والسجل",
                            style = MaterialTheme.typography.headlineLarge,
                        )
                        Text(
                            text = "بيانات حقيقية محسوبة من جلساتك المسجلة فقط.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row {
                        IconButton(
                            onClick = { showManualDialog = true },
                            modifier = Modifier.testTag("add_manual_session_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "إضافة جلسة يدوية")
                        }
                        IconButton(
                            onClick = onExportCsv,
                            modifier = Modifier.testTag("export_csv_button"),
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = "تصدير السجل بصيغة CSV")
                        }
                    }
                }
            }

            // Daily Goal Progress Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val primary = MaterialTheme.colorScheme.primary
                        val track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        Box(
                            modifier = Modifier.size(84.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 9.dp.toPx()
                                val inset = stroke / 2f
                                val arcSize = Size(size.width - stroke, size.height - stroke)
                                drawArc(
                                    color = track,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                                )
                                if (goalRatio > 0f) {
                                    drawArc(
                                        color = primary,
                                        startAngle = -90f,
                                        sweepAngle = 360f * goalRatio,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                                    )
                                }
                            }
                            Text(
                                text = FormatUtils.formatPercent((goalRatio * 100).toInt()),
                                fontFamily = JetBrainsMono,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = primary,
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "الهدف اليومي",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${todayMinutes} / ${dailyGoalMinutes} دقيقة",
                                fontFamily = JetBrainsMono,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = if (todayMinutes >= dailyGoalMinutes && dailyGoalMinutes > 0) {
                                    "رائع! حققت هدفك اليومي بالكامل."
                                } else {
                                    "المتبقي: ${(dailyGoalMinutes - todayMinutes).coerceAtLeast(0)} د"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // 2x2 KPI Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiTile(
                            title = "اليوم",
                            value = FormatUtils.formatCompactDuration(analytics.todaySeconds),
                            icon = Icons.Rounded.Today,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                        KpiTile(
                            title = "هذا الأسبوع",
                            value = FormatUtils.formatCompactDuration(analytics.weekSeconds),
                            icon = Icons.Rounded.Schedule,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiTile(
                            title = "السلسلة الحالية",
                            value = "${analytics.currentStreakDays} يوم",
                            icon = Icons.Rounded.LocalFireDepartment,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f),
                        )
                        KpiTile(
                            title = "إجمالي الجلسات",
                            value = "${analytics.totalSessions}",
                            icon = Icons.Rounded.TaskAlt,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 7-Day Bar Chart
            item {
                WeeklyBarsCard(bars = analytics.dailyBars)
            }

            // 10-Week Activity Heatmap
            item {
                HeatmapCard(days = analytics.heatmapDays)
            }

            // Category Distribution
            if (analytics.categoryStats.isNotEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "توزيع الوقت حسب التصنيف",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            analytics.categoryStats.forEach { cat ->
                                val c = Color(cat.colorHex)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(cat.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text(
                                            text = "${FormatUtils.formatCompactDuration(cat.totalSeconds)} • ${FormatUtils.formatPercent((cat.ratio * 100).toInt())}",
                                            fontFamily = JetBrainsMono,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { cat.ratio },
                                        color = c,
                                        trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(CircleShape),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // History Section Header + Search
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "سجل الجلسات (${filteredSessions.size})",
                    style = MaterialTheme.typography.titleLarge,
                )
                if (sessions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("ابحث بالتصنيف أو المهمة أو الملاحظة...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (filteredSessions.isEmpty()) {
                item {
                    EmptyFocusIllustrationCard(
                        title = if (sessions.isEmpty()) "لا توجد جلسات مسجلة بعد" else "لم يُعثر على جلسات مطابقة",
                        description = if (sessions.isEmpty()) {
                            "ابدأ أول جلسة تركيز من شاشة المؤقت أو سجّل جلسة سابقة يدوياً لتبدأ الإحصاءات في الظهور."
                        } else {
                            "جرّب البحث بكلمة مختلفة."
                        },
                        actionLabel = if (sessions.isEmpty()) "تسجيل جلسة يدوية" else null,
                        onAction = if (sessions.isEmpty()) ({ showManualDialog = true }) else null,
                    )
                }
            } else {
                items(filteredSessions, key = { it.id }) { session ->
                    SessionHistoryRow(
                        session = session,
                        onDelete = { onDeleteSession(session) },
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showManualDialog) {
        ManualSessionDialog(
            categories = categories,
            onDismiss = { showManualDialog = false },
            onAdd = onAddManualSession,
        )
    }
}

@Composable
private fun KpiTile(
    title: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                fontFamily = JetBrainsMono,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun WeeklyBarsCard(bars: List<DailyBarStat>) {
    val maxMin = (bars.maxOfOrNull { it.minutes } ?: 0).coerceAtLeast(30)
    val barColor = MaterialTheme.colorScheme.primary
    val emptyColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "نشاط آخر 7 أيام",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "بالدقائق",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom,
            ) {
                bars.forEach { day ->
                    val ratio = (day.minutes.toFloat() / maxMin.toFloat()).coerceIn(0f, 1f)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = "${day.minutes}",
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (day.minutes > 0) barColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Canvas(
                            modifier = Modifier
                                .width(20.dp)
                                .height(84.dp),
                        ) {
                            drawRoundRect(
                                color = emptyColor,
                                topLeft = Offset.Zero,
                                size = size,
                                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                            )
                            if (ratio > 0f) {
                                val h = (size.height * ratio).coerceAtLeast(8.dp.toPx())
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(0f, size.height - h),
                                    size = Size(size.width, h),
                                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = day.labelAr,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeatmapCard(days: List<Pair<Long, Int>>) {
    val primary = MaterialTheme.colorScheme.primary
    val base = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    val columns = 10
    val rows = 7

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "خريطة الالتزام (آخر 10 أسابيع)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp),
            ) {
                val gap = 4.dp.toPx()
                val cellW = ((size.width - gap * (columns - 1)) / columns).coerceAtLeast(6f)
                val cellH = ((size.height - gap * (rows - 1)) / rows).coerceAtLeast(6f)
                val cellSize = minOf(cellW, cellH)
                val totalW = cellSize * columns + gap * (columns - 1)
                val startX = (size.width - totalW) / 2f

                days.forEachIndexed { idx, (_, mins) ->
                    val col = idx / rows
                    val row = idx % rows
                    if (col < columns) {
                        val color = when {
                            mins <= 0 -> base
                            mins < 25 -> primary.copy(alpha = 0.28f)
                            mins < 60 -> primary.copy(alpha = 0.52f)
                            mins < 120 -> primary.copy(alpha = 0.78f)
                            else -> primary
                        }
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(startX + col * (cellSize + gap), row * (cellSize + gap)),
                            size = Size(cellSize, cellSize),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionHistoryRow(
    session: FocusSession,
    onDelete: () -> Unit,
) {
    val modeLabel = runCatching { TimerMode.valueOf(session.mode).labelAr }.getOrDefault(session.mode)
    val catColor = Color(session.categoryColorHex)

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(catColor),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = session.taskTitle ?: session.categoryName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = catColor.copy(alpha = 0.13f),
                    ) {
                        Text(
                            text = modeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = catColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${FormatUtils.formatDateShort(session.endedAt)} • ${FormatUtils.formatTimeOfDay(session.startedAt)} - ${FormatUtils.formatTimeOfDay(session.endedAt)}",
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (session.note.isNotBlank()) {
                    Text(
                        text = session.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                text = FormatUtils.formatCompactDuration(session.durationSeconds),
                fontFamily = JetBrainsMono,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "حذف الجلسة",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
