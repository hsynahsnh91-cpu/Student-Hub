package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CategoryTag
import com.example.data.local.FocusTask
import com.example.data.model.TaskPriority
import com.example.ui.components.EmptyFocusIllustrationCard
import com.example.ui.theme.JetBrainsMono

private enum class TaskFilter(val labelAr: String) {
    ALL("الكل"),
    ACTIVE("النشطة"),
    COMPLETED("المكتملة"),
}

@Composable
fun TasksScreen(
    tasks: List<FocusTask>,
    categories: List<CategoryTag>,
    activeTaskId: Long?,
    onAddTask: (title: String, notes: String, category: CategoryTag, priority: TaskPriority, targetSessions: Int) -> Unit,
    onToggleTask: (FocusTask) -> Unit,
    onDeleteTask: (FocusTask) -> Unit,
    onStartTaskFocus: (FocusTask) -> Unit,
    modifier: Modifier = Modifier,
) {
    var filter by remember { mutableStateOf(TaskFilter.ALL) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filteredTasks = remember(tasks, filter) {
        when (filter) {
            TaskFilter.ALL -> tasks
            TaskFilter.ACTIVE -> tasks.filter { !it.isCompleted }
            TaskFilter.COMPLETED -> tasks.filter { it.isCompleted }
        }
    }

    val activeCount = tasks.count { !it.isCompleted }
    val doneCount = tasks.count { it.isCompleted }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("مهمة جديدة") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_task_fab"),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp),
            ) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "المهام والأهداف",
                    style = MaterialTheme.typography.headlineLarge,
                )
                Text(
                    text = "نشطة: $activeCount • مكتملة: $doneCount",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskFilter.entries.forEach { item ->
                        FilterChip(
                            selected = filter == item,
                            onClick = { filter = item },
                            label = { Text(item.labelAr) },
                            modifier = Modifier.testTag("task_filter_${item.name.lowercase()}"),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (filteredTasks.isEmpty()) {
                    EmptyFocusIllustrationCard(
                        title = if (tasks.isEmpty()) "قائمتك جاهزة ونظيفة" else "لا توجد مهام في هذا التصنيف",
                        description = if (tasks.isEmpty()) {
                            "أضف أول مهمة واربطها بمؤقت التركيز لقياس إنجازك الفعلي بدقة."
                        } else {
                            "جرّب تغيير عامل التصفية أو إضافة مهمة جديدة."
                        },
                        actionLabel = if (tasks.isEmpty()) "إضافة أول مهمة" else null,
                        onAction = if (tasks.isEmpty()) ({ showAddDialog = true }) else null,
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 96.dp),
                    ) {
                        items(filteredTasks, key = { it.id }) { task ->
                            TaskCard(
                                task = task,
                                isActiveInTimer = task.id == activeTaskId,
                                onToggle = { onToggleTask(task) },
                                onDelete = { onDeleteTask(task) },
                                onFocus = { onStartTaskFocus(task) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddTaskDialog(
            categories = categories,
            onDismiss = { showAddDialog = false },
            onAdd = { title, notes, cat, prio, sessions ->
                onAddTask(title, notes, cat, prio, sessions)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun TaskCard(
    task: FocusTask,
    isActiveInTimer: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onFocus: () -> Unit,
) {
    val catColor = Color(task.categoryColorHex)
    val priority = runCatching { TaskPriority.valueOf(task.priority) }.getOrDefault(TaskPriority.NORMAL)
    val progress = (task.completedSessions.toFloat() / task.targetSessions.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (isActiveInTimer) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isActiveInTimer) 1.5.dp else 1.dp,
            color = if (isActiveInTimer) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_item_${task.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggle) {
                    Icon(
                        imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (task.isCompleted) "مكتملة" else "غير مكتملة",
                        tint = if (task.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (task.notes.isNotBlank()) {
                        Text(
                            text = task.notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (!task.isCompleted) {
                    IconButton(onClick = onFocus) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "بدء جلسة تركيز لهذه المهمة",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "حذف المهمة",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = catColor.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = task.categoryName,
                            style = MaterialTheme.typography.labelSmall,
                            color = catColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    if (priority != TaskPriority.NORMAL) {
                        val pColor = if (priority == TaskPriority.HIGH) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = pColor.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = "أولوية ${priority.labelAr}",
                                style = MaterialTheme.typography.labelSmall,
                                color = pColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
                Text(
                    text = "${task.completedSessions} / ${task.targetSessions} جلسات",
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AnimatedVisibility(visible = task.targetSessions > 0) {
                LinearProgressIndicator(
                    progress = { progress },
                    color = catColor,
                    trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .height(6.dp)
                        .clip(CircleShape),
                )
            }
        }
    }
}

@Composable
private fun AddTaskDialog(
    categories: List<CategoryTag>,
    onDismiss: () -> Unit,
    onAdd: (String, String, CategoryTag, TaskPriority, Int) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedCatIdx by remember { mutableIntStateOf(0) }
    var selectedPriority by remember { mutableStateOf(TaskPriority.NORMAL) }
    var targetSessions by remember { mutableIntStateOf(2) }

    val safeCat = categories.getOrNull(selectedCatIdx) ?: CategoryTag(name = "عام", colorHex = 0xFF0F6B5B)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة مهمة جديدة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان المهمة") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input"),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات (اختياري)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("التصنيف", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    categories.forEachIndexed { idx, cat ->
                        FilterChip(
                            selected = idx == selectedCatIdx,
                            onClick = { selectedCatIdx = idx },
                            label = { Text(cat.name) },
                        )
                    }
                }
                Text("الأولوية", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskPriority.entries.forEach { prio ->
                        FilterChip(
                            selected = selectedPriority == prio,
                            onClick = { selectedPriority = prio },
                            label = { Text(prio.labelAr) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("عدد الجلسات المستهدفة", style = MaterialTheme.typography.labelLarge)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { targetSessions = (targetSessions - 1).coerceAtLeast(1) }) {
                            Text("-", fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "$targetSessions",
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        TextButton(onClick = { targetSessions = (targetSessions + 1).coerceAtMost(20) }) {
                            Text("+", fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(title, notes, safeCat, selectedPriority, targetSessions) },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("confirm_add_task_button"),
            ) {
                Text("إضافة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        },
    )
}
