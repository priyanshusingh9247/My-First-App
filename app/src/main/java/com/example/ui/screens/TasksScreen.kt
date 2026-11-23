package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SubTaskEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskWithSubTasks
import com.example.domain.CalendarDate
import com.example.domain.SmartPlannerEngine
import com.example.domain.TaskFilter
import com.example.domain.formatMinutes
import com.example.ui.components.ErrorBanner
import com.example.ui.components.IllustratedEmptyState
import com.example.ui.components.MetaPill
import com.example.ui.components.TaskItemCard
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.viewmodel.TasksUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasksScreen(
    state: TasksUiState,
    dailyFocusGoalMinutes: Int,
    onQuickAdd: (String) -> String?,
    onFilterChange: (TaskFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onToggleSubTask: (SubTaskEntity) -> Unit,
    onEditTask: (TaskWithSubTasks) -> Unit,
    onDeleteTask: (TaskWithSubTasks) -> Unit,
    onOpenNewTask: () -> Unit,
    onAutoPlan: () -> Unit,
    onToggleDarkLight: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember(state.todayEpochDay) { CalendarDate.fromEpochDay(state.todayEpochDay) }
    val extColors = LocalExtendedColors.current
    var quickInput by rememberSaveable { mutableStateOf("") }
    var quickError by remember { mutableStateOf<String?>(null) }
    var searchVisible by rememberSaveable { mutableStateOf(false) }

    val parsedPreview = remember(quickInput, today) {
        if (quickInput.isBlank()) null else SmartPlannerEngine.parseQuickInput(quickInput, today)
    }

    val submitQuickAdd = {
        val err = onQuickAdd(quickInput)
        if (err == null) {
            quickInput = ""
            quickError = null
        } else {
            quickError = err
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Editorial Top Header
        item(key = "tasks_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${CalendarDate.greetingForCurrentHour()} · ${today.formatWithWeekday()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.tasks_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = {
                            searchVisible = !searchVisible
                            if (!searchVisible) onSearchChange("")
                        },
                        modifier = Modifier.testTag("tasks_search_toggle")
                    ) {
                        Icon(
                            imageVector = if (searchVisible) Icons.Outlined.Close else Icons.Outlined.Search,
                            contentDescription = stringResource(R.string.action_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onToggleDarkLight,
                        modifier = Modifier.testTag("theme_quick_toggle")
                    ) {
                        Icon(
                            imageVector = if (extColors.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = stringResource(R.string.cd_toggle_theme),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Error Banner (if any)
        state.errorMessage?.let { err ->
            item(key = "tasks_error") {
                ErrorBanner(message = err, onDismiss = onDismissError)
            }
        }

        // Collapsible Search Bar
        if (searchVisible) {
            item(key = "tasks_search_field") {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search tasks, tags, or notes…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tasks_search_input")
                )
            }
        }

        // Daily Focus & Smart Plan Card
        item(key = "focus_hero_card") {
            val totalToday = state.completedTodayCount + state.pendingTodayCount
            val progress = if (totalToday > 0) {
                state.completedTodayCount.toFloat() / totalToday.toFloat()
            } else {
                0f
            }
            val heroBrush = Brush.linearGradient(
                colors = listOf(
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                    MaterialTheme.colorScheme.surfaceContainerHigh
                )
            )

            Surface(
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(heroBrush)
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (totalToday == 0) {
                                        "Ready to plan today"
                                    } else if (state.pendingTodayCount == 0) {
                                        "Today's plan complete!"
                                    } else {
                                        "${state.pendingTodayCount} remaining today"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${formatMinutes(state.plannedTodayMinutes)} planned · Goal ${formatMinutes(dailyFocusGoalMinutes)}" +
                                        if (state.overdueCount > 0) " · ${state.overdueCount} overdue" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            FilledTonalButton(
                                onClick = onAutoPlan,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("tasks_smart_plan_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.tasks_smart_plan),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            strokeCap = StrokeCap.Round,
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        }

        // Smart Quick-Add Bar with live offline NLP preview
        item(key = "quick_add_bar") {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = quickInput,
                            onValueChange = {
                                quickInput = it
                                quickError = null
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.tasks_quick_add_placeholder),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            isError = quickError != null,
                            supportingText = quickError?.let { err -> { Text(err) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { submitQuickAdd() }),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_add_input")
                        )

                        FilledIconButton(
                            onClick = submitQuickAdd,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .size(48.dp)
                                .testTag("quick_add_submit")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = stringResource(R.string.cd_add_task)
                            )
                        }
                    }

                    AnimatedVisibility(visible = parsedPreview?.hasDetectedMetadata == true) {
                        parsedPreview?.let { parsed ->
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 8.dp)
                            ) {
                                Text(
                                    text = "Smart detected:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                                parsed.dueEpochDay?.let { epoch ->
                                    MetaPill(
                                        text = CalendarDate.fromEpochDay(epoch).formatRelative(today),
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                parsed.priority?.let { prio ->
                                    MetaPill(
                                        text = prio.label,
                                        containerColor = extColors.priorityBg(prio),
                                        contentColor = extColors.priorityColor(prio)
                                    )
                                }
                                parsed.category?.let { cat ->
                                    MetaPill(
                                        text = cat,
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                parsed.timeBlock?.let { block ->
                                    MetaPill(
                                        text = block.label,
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                                parsed.estimatedMinutes?.let { mins ->
                                    MetaPill(
                                        text = formatMinutes(mins),
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Filter Chips Row
        item(key = "task_filter_chips") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                TaskFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = state.filter == filter,
                        onClick = { onFilterChange(filter) },
                        label = { Text(filter.label) },
                        modifier = Modifier.testTag("task_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        // Task List or Helpful Empty State
        if (!state.isLoading && state.filteredTasks.isEmpty()) {
            item(key = "tasks_empty_state") {
                val hasAnyTasks = state.allTasks.isNotEmpty()
                IllustratedEmptyState(
                    imageRes = R.drawable.img_empty_tasks_1795423359125,
                    imageContentDescription = stringResource(R.string.cd_empty_tasks_art),
                    title = if (hasAnyTasks) {
                        stringResource(R.string.tasks_empty_filter_title)
                    } else {
                        stringResource(R.string.tasks_empty_title)
                    },
                    subtitle = if (hasAnyTasks) {
                        stringResource(R.string.tasks_empty_filter_subtitle)
                    } else {
                        stringResource(R.string.tasks_empty_subtitle)
                    },
                    actionLabel = if (hasAnyTasks) "Show All Tasks" else stringResource(R.string.tasks_create_first),
                    onAction = {
                        if (hasAnyTasks) {
                            onFilterChange(TaskFilter.ALL)
                            onSearchChange("")
                        } else {
                            onOpenNewTask()
                        }
                    },
                    actionTestTag = "tasks_empty_cta"
                )
            }
        } else {
            items(
                items = state.filteredTasks,
                key = { it.task.id }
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
    }
}
