package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.TaskWithSubTasks
import com.example.domain.CalendarDate
import com.example.domain.Categories
import com.example.domain.SmartPlannerEngine
import com.example.domain.TaskPriority
import com.example.domain.TimeBlock
import com.example.ui.theme.LocalExtendedColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorSheet(
    existingTask: TaskWithSubTasks?,
    initialDueEpochDay: Long?,
    defaultPriority: TaskPriority,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String,
        priority: TaskPriority,
        category: String,
        dueEpochDay: Long?,
        timeBlock: TimeBlock,
        estimatedMinutes: Int,
        subTasks: List<String>
    ) -> Unit
) {
    val today = remember { CalendarDate.today() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(existingTask) { mutableStateOf(existingTask?.task?.title.orEmpty()) }
    var description by remember(existingTask) { mutableStateOf(existingTask?.task?.description.orEmpty()) }
    var priority by remember(existingTask) {
        mutableStateOf(
            existingTask?.let { TaskPriority.fromLevel(it.task.priority) } ?: defaultPriority
        )
    }
    var category by remember(existingTask) {
        mutableStateOf(existingTask?.task?.category ?: Categories.taskCategories.first())
    }
    var dueEpochDay by remember(existingTask, initialDueEpochDay) {
        mutableStateOf<Long?>(existingTask?.task?.dueEpochDay ?: initialDueEpochDay ?: today.toEpochDay())
    }
    var timeBlock by remember(existingTask) {
        mutableStateOf(existingTask?.let { TimeBlock.fromKey(it.task.timeBlock) } ?: TimeBlock.NONE)
    }
    var durationText by remember(existingTask) {
        mutableStateOf((existingTask?.task?.estimatedMinutes ?: 30).toString())
    }
    val subTasks = remember(existingTask) {
        mutableStateListOf<String>().apply {
            existingTask?.orderedSubTasks?.forEach { add(it.title) }
        }
    }
    var newSubTaskText by remember { mutableStateOf("") }
    var titleError by remember { mutableStateOf<String?>(null) }
    var durationError by remember { mutableStateOf<String?>(null) }
    var subTaskError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val extColors = LocalExtendedColors.current

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = (dueEpochDay ?: today.toEpochDay()) * 86_400_000L
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            dueEpochDay = CalendarDate.fromUtcMillis(millis).toEpochDay()
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Set Date")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existingTask == null) "Plan New Task" else "Edit Task",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close editor"
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    titleError = null
                },
                label = { Text("Task title *") },
                placeholder = { Text("e.g., Prepare sprint presentation") },
                isError = titleError != null,
                supportingText = {
                    val err = titleError
                    if (err != null) {
                        Text(err)
                    } else {
                        Text("${title.length}/120")
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_title_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Details & context (optional)") },
                placeholder = { Text("Key notes, links, or outcome") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_description_input")
            )

            // Priority selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Priority",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TaskPriority.entries.forEach { level ->
                        val selected = priority == level
                        val accent = extColors.priorityColor(level)
                        FilterChip(
                            selected = selected,
                            onClick = { priority = level },
                            label = { Text(level.label) },
                            border = if (selected) BorderStroke(1.dp, accent) else null,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("priority_chip_${level.name.lowercase()}")
                        )
                    }
                }
            }

            // Due date quick presets + date picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Schedule Date",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    val todayEpoch = today.toEpochDay()
                    val tomorrowEpoch = today.plusDays(1).toEpochDay()
                    val nextWeekEpoch = today.plusDays(7).toEpochDay()

                    FilterChip(
                        selected = dueEpochDay == todayEpoch,
                        onClick = { dueEpochDay = todayEpoch },
                        label = { Text("Today") }
                    )
                    FilterChip(
                        selected = dueEpochDay == tomorrowEpoch,
                        onClick = { dueEpochDay = tomorrowEpoch },
                        label = { Text("Tomorrow") }
                    )
                    FilterChip(
                        selected = dueEpochDay == nextWeekEpoch,
                        onClick = { dueEpochDay = nextWeekEpoch },
                        label = { Text("Next Week") }
                    )
                    FilterChip(
                        selected = dueEpochDay == null,
                        onClick = { dueEpochDay = null },
                        label = { Text("No Date") }
                    )
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = dueEpochDay?.let { CalendarDate.fromEpochDay(it).formatShort() } ?: "Pick Date"
                        )
                    }
                }
            }

            // Time block selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Time Block",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    TimeBlock.entries.forEach { block ->
                        FilterChip(
                            selected = timeBlock == block,
                            onClick = { timeBlock = block },
                            label = { Text(block.label) }
                        )
                    }
                }
            }

            // Category selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    Categories.taskCategories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            // Estimated focus duration
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Estimated Focus Time (minutes)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(15, 30, 45, 60, 90).forEach { mins ->
                        FilterChip(
                            selected = durationText == mins.toString(),
                            onClick = {
                                durationText = mins.toString()
                                durationError = null
                            },
                            label = { Text("${mins}m") }
                        )
                    }
                }
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { input ->
                        durationText = input.filter { it.isDigit() }.take(3)
                        durationError = null
                    },
                    label = { Text("Custom minutes (5–480)") },
                    isError = durationError != null,
                    supportingText = durationError?.let { err -> { Text(err) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Subtasks + Smart Breakdown
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Action Steps (${subTasks.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FilledTonalButton(
                            onClick = {
                                if (title.trim().isEmpty()) {
                                    titleError = "Enter a task title first to generate smart steps."
                                } else {
                                    val generated = SmartPlannerEngine.suggestSubtasks(title.trim(), category)
                                    generated.forEach { step ->
                                        if (step !in subTasks) subTasks.add(step)
                                    }
                                    val suggestedMins = SmartPlannerEngine.suggestEstimatedMinutes(title.trim(), priority)
                                    if (durationText == "30") {
                                        durationText = suggestedMins.toString()
                                    }
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("smart_breakdown_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Smart Break Down")
                        }
                    }

                    subTasks.forEachIndexed { idx, step ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${idx + 1}. $step",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { subTasks.removeAt(idx) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Remove step",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = newSubTaskText,
                            onValueChange = {
                                newSubTaskText = it
                                subTaskError = null
                            },
                            placeholder = { Text("Add a step…") },
                            isError = subTaskError != null,
                            supportingText = subTaskError?.let { err -> { Text(err) } },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = {
                                val clean = newSubTaskText.trim()
                                if (clean.isEmpty()) {
                                    subTaskError = "Enter a step first."
                                } else {
                                    subTasks.add(clean)
                                    newSubTaskText = ""
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Add step")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val trimmedTitle = title.trim()
                        val parsedDuration = durationText.toIntOrNull()
                        var hasError = false

                        if (trimmedTitle.isEmpty()) {
                            titleError = "Please enter a task title."
                            hasError = true
                        } else if (trimmedTitle.length > 120) {
                            titleError = "Title must be 120 characters or fewer."
                            hasError = true
                        }

                        if (parsedDuration == null || parsedDuration !in 5..480) {
                            durationError = "Duration must be between 5 and 480 minutes."
                            hasError = true
                        }

                        if (!hasError && parsedDuration != null) {
                            onSave(
                                trimmedTitle,
                                description,
                                priority,
                                category,
                                dueEpochDay,
                                timeBlock,
                                parsedDuration,
                                subTasks.toList()
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_task_button")
                ) {
                    Text(if (existingTask == null) "Save Task" else "Update Task")
                }
            }
        }
    }
}
