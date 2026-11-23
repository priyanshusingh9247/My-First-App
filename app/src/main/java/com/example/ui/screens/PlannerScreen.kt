package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.TaskEntity
import com.example.data.local.TaskWithSubTasks
import com.example.data.preferences.UserPreferences
import com.example.domain.CalendarDate
import com.example.domain.TaskPriority
import com.example.domain.ThemeMode
import com.example.domain.TimeBlock
import com.example.domain.formatMinutes
import com.example.ui.theme.LocalExtendedColors

@Composable
fun PlannerScreen(
    allTasks: List<TaskWithSubTasks>,
    preferences: UserPreferences,
    onAutoPlanToday: () -> Unit,
    onRescheduleOverdue: () -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onEditTask: (TaskWithSubTasks) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDailyGoalChange: (Int) -> Unit,
    onDefaultPriorityChange: (TaskPriority) -> Unit,
    onClearCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { CalendarDate.today() }
    val todayEpoch = today.toEpochDay()
    val extColors = LocalExtendedColors.current
    var showClearConfirm by remember { mutableStateOf(false) }

    val todayTasks = remember(allTasks, todayEpoch) {
        allTasks.filter { it.task.dueEpochDay == todayEpoch }
    }
    val overdueCount = remember(allTasks, todayEpoch) {
        allTasks.count { !it.task.isCompleted && it.task.dueEpochDay != null && it.task.dueEpochDay < todayEpoch }
    }
    val completedCount = remember(allTasks) { allTasks.count { it.task.isCompleted } }
    val totalCount = allTasks.size
    val completionRatio = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f

    val morningTasks = remember(todayTasks) { todayTasks.filter { it.task.timeBlock == TimeBlock.MORNING.key } }
    val afternoonTasks = remember(todayTasks) { todayTasks.filter { it.task.timeBlock == TimeBlock.AFTERNOON.key } }
    val eveningTasks = remember(todayTasks) { todayTasks.filter { it.task.timeBlock == TimeBlock.EVENING.key } }
    val anytimeTasks = remember(todayTasks) { todayTasks.filter { it.task.timeBlock == TimeBlock.NONE.key } }

    val categoryCounts = remember(allTasks) {
        allTasks.groupingBy { it.task.category }.eachCount()
            .entries.sortedByDescending { it.value }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(stringResource(R.string.planner_clear_completed)) },
            text = { Text(stringResource(R.string.planner_clear_completed_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        onClearCompleted()
                    }
                ) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item(key = "planner_header") {
            Column {
                Text(
                    text = "Offline Smart Scheduling",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.planner_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Smart Day Planner Controls Card
        item(key = "planner_actions_card") {
            val plannedMins = todayTasks.filter { !it.task.isCompleted }.sumOf { it.task.estimatedMinutes }
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Balance Your Day",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Automatically organizes overdue, today, and unscheduled tasks into focused Morning, Afternoon, and Evening blocks—100% locally on your device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Today's load: ${formatMinutes(plannedMins)} / ${formatMinutes(preferences.dailyFocusGoalMinutes)} goal",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = onAutoPlanToday,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("planner_auto_plan_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.planner_auto_plan))
                        }
                    }

                    if (overdueCount > 0) {
                        FilledTonalButton(
                            onClick = onRescheduleOverdue,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("planner_reschedule_overdue_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Update,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Move $overdueCount Overdue Task${if (overdueCount == 1) "" else "s"} to Today")
                        }
                    }
                }
            }
        }

        // Time-Blocked Today Section
        item(key = "time_blocks_section") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Today's Time Blocks",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                TimeBlockCard(
                    block = TimeBlock.MORNING,
                    icon = Icons.Outlined.WbSunny,
                    accent = extColors.morningAccent,
                    tasks = morningTasks,
                    onToggleTask = onToggleTask,
                    onEditTask = onEditTask
                )
                TimeBlockCard(
                    block = TimeBlock.AFTERNOON,
                    icon = Icons.Outlined.WbTwilight,
                    accent = extColors.afternoonAccent,
                    tasks = afternoonTasks,
                    onToggleTask = onToggleTask,
                    onEditTask = onEditTask
                )
                TimeBlockCard(
                    block = TimeBlock.EVENING,
                    icon = Icons.Outlined.NightsStay,
                    accent = extColors.eveningAccent,
                    tasks = eveningTasks,
                    onToggleTask = onToggleTask,
                    onEditTask = onEditTask
                )
                if (anytimeTasks.isNotEmpty()) {
                    TimeBlockCard(
                        block = TimeBlock.NONE,
                        icon = Icons.Filled.AutoAwesome,
                        accent = MaterialTheme.colorScheme.outline,
                        tasks = anytimeTasks,
                        onToggleTask = onToggleTask,
                        onEditTask = onEditTask
                    )
                }
            }
        }

        // Local Progress & Insights Card
        item(key = "insights_card") {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Productivity Insights",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val ringPrimary = MaterialTheme.colorScheme.primary
                        val ringTrack = MaterialTheme.colorScheme.surfaceContainerHighest
                        Box(
                            modifier = Modifier.size(84.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeWidth = 9.dp.toPx()
                                drawArc(
                                    color = ringTrack,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = ringPrimary,
                                    startAngle = -90f,
                                    sweepAngle = 360f * completionRatio,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                            }
                            Text(
                                text = "${(completionRatio * 100).toInt()}%",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "$completedCount of $totalCount tasks completed",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (totalCount == 0) {
                                    "Add tasks to track your momentum locally."
                                } else {
                                    "All progress is saved privately on your device."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (categoryCounts.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            categoryCounts.take(5).forEach { (cat, count) ->
                                val ratio = count.toFloat() / totalCount.coerceAtLeast(1).toFloat()
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = cat,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "$count",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(ratio.coerceIn(0.05f, 1f))
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Appearance (Dark Mode) & Local Preferences Card
        item(key = "preferences_card") {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.planner_theme_section),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val icon = when (mode) {
                                ThemeMode.DARK -> Icons.Outlined.DarkMode
                                ThemeMode.LIGHT -> Icons.Outlined.LightMode
                                ThemeMode.SYSTEM -> Icons.Outlined.SettingsBrightness
                            }
                            FilterChip(
                                selected = preferences.themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(mode.label) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_mode_${mode.name.lowercase()}")
                            )
                        }
                    }

                    // Daily Focus Goal Stepper
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Daily Focus Goal",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = formatMinutes(preferences.dailyFocusGoalMinutes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalIconButton(
                                onClick = { onDailyGoalChange(preferences.dailyFocusGoalMinutes - 30) },
                                enabled = preferences.dailyFocusGoalMinutes > 30,
                                modifier = Modifier.testTag("goal_decrease_button")
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "Decrease focus goal")
                            }
                            FilledTonalIconButton(
                                onClick = { onDailyGoalChange(preferences.dailyFocusGoalMinutes + 30) },
                                enabled = preferences.dailyFocusGoalMinutes < 600,
                                modifier = Modifier.testTag("goal_increase_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Increase focus goal")
                            }
                        }
                    }

                    // Default Priority
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Default New Task Priority",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TaskPriority.entries.forEach { priority ->
                                FilterChip(
                                    selected = preferences.defaultPriority == priority,
                                    onClick = { onDefaultPriorityChange(priority) },
                                    label = { Text(priority.label) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Clear completed button
                    if (completedCount > 0) {
                        OutlinedButton(
                            onClick = { showClearConfirm = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("clear_completed_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Clear $completedCount Completed Task${if (completedCount == 1) "" else "s"}",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeBlockCard(
    block: TimeBlock,
    icon: ImageVector,
    accent: Color,
    tasks: List<TaskWithSubTasks>,
    onToggleTask: (TaskEntity) -> Unit,
    onEditTask: (TaskWithSubTasks) -> Unit
) {
    val totalMins = tasks.filter { !it.task.isCompleted }.sumOf { it.task.estimatedMinutes }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = block.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = block.hoursLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = if (tasks.isEmpty()) "Open" else "${tasks.size} · ${formatMinutes(totalMins)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent
                )
            }

            if (tasks.isEmpty()) {
                Text(
                    text = "No tasks placed in ${block.label.lowercase()} yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                tasks.forEach { item ->
                    val task = item.task
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .clickable { onEditTask(item) }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (task.isCompleted) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable { onToggleTask(task) },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (task.isCompleted) MaterialTheme.colorScheme.primary else Color.Transparent,
                                border = BorderStroke(
                                    1.8.dp,
                                    if (task.isCompleted) MaterialTheme.colorScheme.primary else accent
                                ),
                                modifier = Modifier.size(20.dp)
                            ) {
                                if (task.isCompleted) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "Toggle complete",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        Text(
                            text = formatMinutes(task.estimatedMinutes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
