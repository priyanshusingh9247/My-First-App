package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.local.NoteEntity
import com.example.data.local.TaskWithSubTasks
import com.example.ui.components.NoteEditorSheet
import com.example.ui.components.TaskEditorSheet
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.PlannerScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.viewmodel.AppViewModel
import com.example.ui.viewmodel.UiEvent

const val ROUTE_TASKS = "tasks"
const val ROUTE_CALENDAR = "calendar"
const val ROUTE_NOTES = "notes"
const val ROUTE_PLANNER = "planner"

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TopLevelDestinations = listOf(
    NavDestination(
        route = ROUTE_TASKS,
        labelRes = R.string.nav_tasks,
        selectedIcon = Icons.Filled.CheckCircle,
        unselectedIcon = Icons.Outlined.CheckCircle,
        testTag = "nav_tab_tasks"
    ),
    NavDestination(
        route = ROUTE_CALENDAR,
        labelRes = R.string.nav_calendar,
        selectedIcon = Icons.Filled.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "nav_tab_calendar"
    ),
    NavDestination(
        route = ROUTE_NOTES,
        labelRes = R.string.nav_notes,
        selectedIcon = Icons.Filled.Description,
        unselectedIcon = Icons.Outlined.Description,
        testTag = "nav_tab_notes"
    ),
    NavDestination(
        route = ROUTE_PLANNER,
        labelRes = R.string.nav_planner,
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_tab_planner"
    )
)

@Composable
fun AiTodoApp(viewModel: AppViewModel) {
    val tasksState by viewModel.tasksUiState.collectAsStateWithLifecycle()
    val notesState by viewModel.notesUiState.collectAsStateWithLifecycle()
    val preferences by viewModel.userPreferences.collectAsStateWithLifecycle()
    val selectedCalendarDate by viewModel.selectedCalendarDate.collectAsStateWithLifecycle()
    val visibleCalendarMonth by viewModel.visibleCalendarMonth.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_TASKS
    val snackbarHostState = remember { SnackbarHostState() }
    val extColors = LocalExtendedColors.current

    // Modal sheet states
    var showTaskEditor by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskWithSubTasks?>(null) }
    var editorInitialDueEpoch by remember { mutableStateOf<Long?>(null) }

    var showNoteEditor by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var editorInitialNoteEpoch by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = event.actionLabel,
                        duration = if (event.actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        event.undoAction?.invoke()
                    }
                }
            }
        }
    }

    val navigateToTab: (String) -> Unit = { route ->
        if (route != currentRoute) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val openNewTask: (Long?) -> Unit = { dueEpoch ->
        editingTask = null
        editorInitialDueEpoch = dueEpoch
        showTaskEditor = true
    }

    val openEditTask: (TaskWithSubTasks) -> Unit = { task ->
        editingTask = task
        editorInitialDueEpoch = task.task.dueEpochDay
        showTaskEditor = true
    }

    val openNewNote: (Long?) -> Unit = { linkedEpoch ->
        editingNote = null
        editorInitialNoteEpoch = linkedEpoch
        showNoteEditor = true
    }

    val openEditNote: (NoteEntity) -> Unit = { note ->
        editingNote = note
        editorInitialNoteEpoch = note.linkedEpochDay
        showNoteEditor = true
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        TopLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                val isNotesTab = currentRoute == ROUTE_NOTES
                ExtendedFloatingActionButton(
                    onClick = {
                        if (isNotesTab) {
                            openNewNote(null)
                        } else if (currentRoute == ROUTE_CALENDAR) {
                            openNewTask(selectedCalendarDate.toEpochDay())
                        } else {
                            openNewTask(null)
                        }
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = if (isNotesTab) {
                                stringResource(R.string.cd_add_note)
                            } else {
                                stringResource(R.string.cd_add_task)
                            }
                        )
                    },
                    text = {
                        Text(
                            text = if (isNotesTab) {
                                stringResource(R.string.notes_new_note)
                            } else {
                                stringResource(R.string.tasks_new_task)
                            }
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag(if (isNotesTab) "fab_new_note" else "fab_new_task")
                )
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        TopLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_TASKS,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)
                    ) {
                        composable(ROUTE_TASKS) {
                            TasksScreen(
                                state = tasksState,
                                dailyFocusGoalMinutes = preferences.dailyFocusGoalMinutes,
                                onQuickAdd = viewModel::quickAddTask,
                                onFilterChange = viewModel::setTaskFilter,
                                onSearchChange = viewModel::setTaskSearch,
                                onToggleTask = viewModel::toggleTaskCompleted,
                                onToggleSubTask = viewModel::toggleSubTaskCompleted,
                                onEditTask = openEditTask,
                                onDeleteTask = viewModel::deleteTask,
                                onOpenNewTask = { openNewTask(null) },
                                onAutoPlan = viewModel::runAutoPlanToday,
                                onToggleDarkLight = { viewModel.cycleQuickDarkLight(extColors.isDark) },
                                onDismissError = viewModel::clearErrorBanner
                            )
                        }

                        composable(ROUTE_CALENDAR) {
                            CalendarScreen(
                                selectedDate = selectedCalendarDate,
                                visibleMonth = visibleCalendarMonth,
                                allTasks = tasksState.allTasks,
                                allNotes = notesState.allNotes,
                                onSelectDate = viewModel::selectCalendarDate,
                                onChangeMonth = viewModel::changeCalendarMonth,
                                onJumpToday = viewModel::jumpToTodayOnCalendar,
                                onAddTaskForDate = { epoch -> openNewTask(epoch) },
                                onToggleTask = viewModel::toggleTaskCompleted,
                                onToggleSubTask = viewModel::toggleSubTaskCompleted,
                                onEditTask = openEditTask,
                                onDeleteTask = viewModel::deleteTask,
                                onEditNote = openEditNote
                            )
                        }

                        composable(ROUTE_NOTES) {
                            NotesScreen(
                                state = notesState,
                                onCategoryChange = viewModel::setNoteCategory,
                                onSearchChange = viewModel::setNoteSearch,
                                onCreateNote = { openNewNote(null) },
                                onEditNote = openEditNote,
                                onTogglePin = viewModel::toggleNotePinned,
                                onDismissError = viewModel::clearErrorBanner
                            )
                        }

                        composable(ROUTE_PLANNER) {
                            PlannerScreen(
                                allTasks = tasksState.allTasks,
                                preferences = preferences,
                                onAutoPlanToday = viewModel::runAutoPlanToday,
                                onRescheduleOverdue = viewModel::rescheduleOverdueToToday,
                                onToggleTask = viewModel::toggleTaskCompleted,
                                onEditTask = openEditTask,
                                onThemeModeChange = viewModel::setThemeMode,
                                onDailyGoalChange = viewModel::setDailyFocusGoal,
                                onDefaultPriorityChange = viewModel::setDefaultPriority,
                                onClearCompleted = viewModel::clearCompletedTasks
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTaskEditor) {
        TaskEditorSheet(
            existingTask = editingTask,
            initialDueEpochDay = editorInitialDueEpoch,
            defaultPriority = preferences.defaultPriority,
            onDismiss = { showTaskEditor = false },
            onSave = { title, desc, priority, category, dueEpoch, timeBlock, mins, subTasks ->
                viewModel.saveTask(
                    existingTask = editingTask,
                    title = title,
                    description = desc,
                    priority = priority,
                    category = category,
                    dueEpochDay = dueEpoch,
                    timeBlock = timeBlock,
                    estimatedMinutes = mins,
                    subTasks = subTasks
                )
                showTaskEditor = false
            }
        )
    }

    if (showNoteEditor) {
        NoteEditorSheet(
            existingNote = editingNote,
            initialLinkedEpochDay = editorInitialNoteEpoch,
            onDismiss = { showNoteEditor = false },
            onSave = { title, content, category, color, isPinned, linkedEpoch ->
                viewModel.saveNote(
                    existingNote = editingNote,
                    title = title,
                    content = content,
                    category = category,
                    color = color,
                    isPinned = isPinned,
                    linkedEpochDay = linkedEpoch
                )
                showNoteEditor = false
            },
            onDelete = editingNote?.let { note ->
                {
                    viewModel.deleteNote(note)
                    showNoteEditor = false
                }
            },
            onConvertLinesToTasks = { content, category ->
                viewModel.convertNoteLinesToTasks(content, category)
            }
        )
    }
}
