package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.NoteEntity
import com.example.data.local.SubTaskEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskWithSubTasks
import com.example.domain.CalendarDate
import com.example.domain.TaskPriority
import com.example.domain.TimeBlock
import com.example.ui.components.TaskItemCard
import com.example.ui.theme.LocalExtendedColors

@Composable
fun CalendarScreen(
    selectedDate: CalendarDate,
    visibleMonth: CalendarDate,
    allTasks: List<TaskWithSubTasks>,
    allNotes: List<NoteEntity>,
    onSelectDate: (CalendarDate) -> Unit,
    onChangeMonth: (Int) -> Unit,
    onJumpToday: () -> Unit,
    onAddTaskForDate: (Long) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onToggleSubTask: (SubTaskEntity) -> Unit,
    onEditTask: (TaskWithSubTasks) -> Unit,
    onDeleteTask: (TaskWithSubTasks) -> Unit,
    onEditNote: (NoteEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { CalendarDate.today() }
    val selectedEpoch = selectedDate.toEpochDay()
    val extColors = LocalExtendedColors.current

    val tasksByEpoch = remember(allTasks) {
        allTasks.filter { it.task.dueEpochDay != null }
            .groupBy { it.task.dueEpochDay!! }
    }

    val selectedDayTasks = remember(tasksByEpoch, selectedEpoch) {
        tasksByEpoch[selectedEpoch].orEmpty().sortedWith(
            compareBy<TaskWithSubTasks> { it.task.isCompleted }
                .thenBy { timeBlockSortOrder(TimeBlock.fromKey(it.task.timeBlock)) }
                .thenByDescending { it.task.priority }
        )
    }

    val selectedDayNotes = remember(allNotes, selectedEpoch) {
        allNotes.filter { it.linkedEpochDay == selectedEpoch }
    }

    val monthCells = remember(visibleMonth) {
        val firstDay = visibleMonth.firstOfMonth()
        val leadingEmpty = firstDay.dayOfWeekIndex()
        val totalDays = visibleMonth.daysInCurrentMonth()
        val cells = mutableListOf<CalendarDate?>()
        repeat(leadingEmpty) { cells.add(null) }
        for (d in 1..totalDays) {
            cells.add(CalendarDate(visibleMonth.year, visibleMonth.month, d))
        }
        while (cells.size % 7 != 0) {
            cells.add(null)
        }
        cells.chunked(7)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Screen Header
        item(key = "calendar_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Schedule Overview",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.calendar_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                TextButton(
                    onClick = onJumpToday,
                    modifier = Modifier.testTag("calendar_today_button")
                ) {
                    Text(text = stringResource(R.string.action_today))
                }
            }
        }

        // Interactive Monthly Calendar Card
        item(key = "calendar_grid_card") {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Month navigation row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onChangeMonth(-1) },
                            modifier = Modifier.testTag("calendar_prev_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = stringResource(R.string.cd_previous_month)
                            )
                        }

                        Text(
                            text = visibleMonth.formatMonthYear(),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        IconButton(
                            onClick = { onChangeMonth(1) },
                            modifier = Modifier.testTag("calendar_next_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = stringResource(R.string.cd_next_month)
                            )
                        }
                    }

                    // Weekday headers
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("S", "M", "T", "W", "T", "F", "S").forEach { dayLabel ->
                            Text(
                                text = dayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Month weeks
                    monthCells.forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            week.forEach { dateCell ->
                                if (dateCell == null) {
                                    Box(modifier = Modifier.weight(1f).height(46.dp))
                                } else {
                                    val epoch = dateCell.toEpochDay()
                                    val isSelected = epoch == selectedEpoch
                                    val isToday = epoch == today.toEpochDay()
                                    val dayTasks = tasksByEpoch[epoch].orEmpty()

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                when {
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                                    else -> androidx.compose.ui.graphics.Color.Transparent
                                                }
                                            )
                                            .border(
                                                width = if (isToday && !isSelected) 1.5.dp else 0.dp,
                                                color = if (isToday && !isSelected) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable { onSelectDate(dateCell) }
                                            .testTag("calendar_day_${dateCell.year}_${dateCell.month}_${dateCell.day}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = dateCell.day.toString(),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                                color = when {
                                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                                    isToday -> MaterialTheme.colorScheme.primary
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                }
                                            )

                                            if (dayTasks.isNotEmpty()) {
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    dayTasks.take(3).forEach { t ->
                                                        val dotColor = if (isSelected) {
                                                            MaterialTheme.colorScheme.onPrimary
                                                        } else if (t.task.isCompleted) {
                                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                                        } else {
                                                            extColors.priorityColor(TaskPriority.fromLevel(t.task.priority))
                                                        }
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .clip(CircleShape)
                                                                .background(dotColor)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Selected Day Agenda Header
        item(key = "selected_day_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = selectedDate.formatRelative(today),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${selectedDate.formatWithWeekday()} · ${selectedDayTasks.size} task${if (selectedDayTasks.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                FilledTonalButton(
                    onClick = { onAddTaskForDate(selectedEpoch) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("calendar_schedule_task_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.calendar_add_for_day))
                }
            }
        }

        // Selected Day Tasks or Empty State
        if (selectedDayTasks.isEmpty()) {
            item(key = "calendar_empty_day") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EventAvailable,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = stringResource(R.string.calendar_empty_day_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.calendar_empty_day_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(
                items = selectedDayTasks,
                key = { "cal_task_${it.task.id}" }
            ) { item ->
                TaskItemCard(
                    item = item,
                    today = today,
                    onToggleCompleted = { onToggleTask(item.task) },
                    onToggleSubTask = onToggleSubTask,
                    onEdit = { onEditTask(item) },
                    onDelete = { onDeleteTask(item) },
                    modifier = Modifier.animateItem()
                )
            }
        }

        // Notes linked to selected date
        if (selectedDayNotes.isNotEmpty()) {
            item(key = "calendar_notes_header") {
                Text(
                    text = "Notes from ${selectedDate.formatShort()}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(
                items = selectedDayNotes,
                key = { "cal_note_${it.id}" }
            ) { note ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEditNote(note) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = note.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (note.content.isNotBlank()) {
                                Text(
                                    text = note.content,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun timeBlockSortOrder(block: TimeBlock): Int = when (block) {
    TimeBlock.MORNING -> 0
    TimeBlock.AFTERNOON -> 1
    TimeBlock.EVENING -> 2
    TimeBlock.NONE -> 3
}
