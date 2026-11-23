package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.NoteEntity
import com.example.data.local.SubTaskEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskWithSubTasks
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.TodoRepository
import com.example.domain.CalendarDate
import com.example.domain.NoteColor
import com.example.domain.SmartPlannerEngine
import com.example.domain.TaskFilter
import com.example.domain.TaskPriority
import com.example.domain.ThemeMode
import com.example.domain.TimeBlock
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiEvent {
    data class ShowMessage(
        val message: String,
        val actionLabel: String? = null,
        val undoAction: (() -> Unit)? = null
    ) : UiEvent
}

data class TasksUiState(
    val allTasks: List<TaskWithSubTasks> = emptyList(),
    val filteredTasks: List<TaskWithSubTasks> = emptyList(),
    val filter: TaskFilter = TaskFilter.ALL,
    val searchQuery: String = "",
    val todayEpochDay: Long = CalendarDate.today().toEpochDay(),
    val completedTodayCount: Int = 0,
    val pendingTodayCount: Int = 0,
    val overdueCount: Int = 0,
    val plannedTodayMinutes: Int = 0,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

data class NotesUiState(
    val allNotes: List<NoteEntity> = emptyList(),
    val filteredNotes: List<NoteEntity> = emptyList(),
    val selectedCategory: String = "All",
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val repository = TodoRepository(database.taskDao(), database.noteDao())
    private val prefsRepository = UserPreferencesRepository(application)

    private val _taskFilter = MutableStateFlow(TaskFilter.ALL)
    private val _taskSearch = MutableStateFlow("")
    private val _noteCategory = MutableStateFlow("All")
    private val _noteSearch = MutableStateFlow("")
    private val _selectedCalendarDate = MutableStateFlow(CalendarDate.today())
    private val _visibleCalendarMonth = MutableStateFlow(CalendarDate.today().firstOfMonth())
    private val _errorBanner = MutableStateFlow<String?>(null)

    val selectedCalendarDate: StateFlow<CalendarDate> = _selectedCalendarDate.asStateFlow()
    val visibleCalendarMonth: StateFlow<CalendarDate> = _visibleCalendarMonth.asStateFlow()

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val userPreferences: StateFlow<UserPreferences> = prefsRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    private val rawTasksFlow = repository.allTasks
        .catch { e ->
            _errorBanner.value = "Could not load saved tasks: ${e.localizedMessage ?: "Storage error"}"
            emit(emptyList())
        }

    private val rawNotesFlow = repository.allNotes
        .catch { e ->
            _errorBanner.value = "Could not load saved notes: ${e.localizedMessage ?: "Storage error"}"
            emit(emptyList())
        }

    val tasksUiState: StateFlow<TasksUiState> = combine(
        rawTasksFlow,
        _taskFilter,
        _taskSearch,
        _errorBanner
    ) { tasks, filter, query, err ->
        val todayEpoch = CalendarDate.today().toEpochDay()
        val trimmedQuery = query.trim()

        val filtered = tasks.filter { item ->
            val task = item.task
            val matchesFilter = when (filter) {
                TaskFilter.ALL -> true
                TaskFilter.TODAY -> !task.isCompleted && (task.dueEpochDay == todayEpoch || (task.dueEpochDay != null && task.dueEpochDay < todayEpoch))
                TaskFilter.UPCOMING -> !task.isCompleted && task.dueEpochDay != null && task.dueEpochDay > todayEpoch
                TaskFilter.HIGH -> !task.isCompleted && task.priority == TaskPriority.HIGH.level
                TaskFilter.COMPLETED -> task.isCompleted
            }
            val matchesQuery = trimmedQuery.isEmpty() ||
                task.title.contains(trimmedQuery, ignoreCase = true) ||
                task.description.contains(trimmedQuery, ignoreCase = true) ||
                task.category.contains(trimmedQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }

        val todayTasks = tasks.filter { it.task.dueEpochDay == todayEpoch }
        val completedToday = todayTasks.count { it.task.isCompleted }
        val pendingToday = todayTasks.count { !it.task.isCompleted }
        val overdue = tasks.count { !it.task.isCompleted && it.task.dueEpochDay != null && it.task.dueEpochDay < todayEpoch }
        val plannedMins = todayTasks.filter { !it.task.isCompleted }.sumOf { it.task.estimatedMinutes }

        TasksUiState(
            allTasks = tasks,
            filteredTasks = filtered,
            filter = filter,
            searchQuery = query,
            todayEpochDay = todayEpoch,
            completedTodayCount = completedToday,
            pendingTodayCount = pendingToday,
            overdueCount = overdue,
            plannedTodayMinutes = plannedMins,
            isLoading = false,
            errorMessage = err
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TasksUiState()
    )

    val notesUiState: StateFlow<NotesUiState> = combine(
        rawNotesFlow,
        _noteCategory,
        _noteSearch,
        _errorBanner
    ) { notes, category, query, err ->
        val trimmed = query.trim()
        val filtered = notes.filter { note ->
            val matchesCategory = when (category) {
                "All" -> true
                "Pinned" -> note.isPinned
                else -> note.category.equals(category, ignoreCase = true)
            }
            val matchesQuery = trimmed.isEmpty() ||
                note.title.contains(trimmed, ignoreCase = true) ||
                note.content.contains(trimmed, ignoreCase = true) ||
                note.category.contains(trimmed, ignoreCase = true)
            matchesCategory && matchesQuery
        }
        NotesUiState(
            allNotes = notes,
            filteredNotes = filtered,
            selectedCategory = category,
            searchQuery = query,
            isLoading = false,
            errorMessage = err
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NotesUiState()
    )

    fun setTaskFilter(filter: TaskFilter) {
        _taskFilter.value = filter
    }

    fun setTaskSearch(query: String) {
        _taskSearch.value = query
    }

    fun setNoteCategory(category: String) {
        _noteCategory.value = category
    }

    fun setNoteSearch(query: String) {
        _noteSearch.value = query
    }

    fun selectCalendarDate(date: CalendarDate) {
        _selectedCalendarDate.value = date
        if (date.year != _visibleCalendarMonth.value.year || date.month != _visibleCalendarMonth.value.month) {
            _visibleCalendarMonth.value = date.firstOfMonth()
        }
    }

    fun changeCalendarMonth(deltaMonths: Int) {
        _visibleCalendarMonth.value = _visibleCalendarMonth.value.plusMonths(deltaMonths).firstOfMonth()
    }

    fun jumpToTodayOnCalendar() {
        val today = CalendarDate.today()
        _selectedCalendarDate.value = today
        _visibleCalendarMonth.value = today.firstOfMonth()
    }

    fun clearErrorBanner() {
        _errorBanner.value = null
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            runSafely("Unable to save theme setting") {
                prefsRepository.setThemeMode(mode)
            }
        }
    }

    fun cycleQuickDarkLight(currentlyDark: Boolean) {
        val next = if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
        setThemeMode(next)
    }

    fun setDailyFocusGoal(minutes: Int) {
        viewModelScope.launch {
            runSafely("Unable to save focus goal") {
                prefsRepository.setDailyFocusGoalMinutes(minutes)
            }
        }
    }

    fun setDefaultPriority(priority: TaskPriority) {
        viewModelScope.launch {
            runSafely("Unable to save default priority") {
                prefsRepository.setDefaultPriority(priority)
            }
        }
    }

    fun quickAddTask(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return "Please enter a task title."
        if (trimmed.length > 120) return "Task text must be 120 characters or fewer."

        val today = CalendarDate.today()
        val parsed = SmartPlannerEngine.parseQuickInput(trimmed, today)
        val priority = parsed.priority ?: userPreferences.value.defaultPriority
        val estimated = parsed.estimatedMinutes ?: SmartPlannerEngine.suggestEstimatedMinutes(parsed.cleanTitle, priority)

        val entity = TaskEntity(
            title = parsed.cleanTitle.take(120),
            priority = priority.level,
            category = parsed.category ?: "Personal",
            dueEpochDay = parsed.dueEpochDay ?: today.toEpochDay(),
            timeBlock = (parsed.timeBlock ?: TimeBlock.NONE).key,
            estimatedMinutes = estimated
        )

        viewModelScope.launch {
            runSafely("Failed to save task") {
                repository.saveTask(entity, emptyList())
                emitMessage("Added \"${entity.title}\"")
            }
        }
        return null
    }

    fun saveTask(
        existingTask: TaskWithSubTasks?,
        title: String,
        description: String,
        priority: TaskPriority,
        category: String,
        dueEpochDay: Long?,
        timeBlock: TimeBlock,
        estimatedMinutes: Int,
        subTasks: List<String>
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return

        viewModelScope.launch {
            runSafely("Could not save task") {
                val base = existingTask?.task ?: TaskEntity(title = cleanTitle)
                val updated = base.copy(
                    title = cleanTitle,
                    description = description.trim(),
                    priority = priority.level,
                    category = category,
                    dueEpochDay = dueEpochDay,
                    timeBlock = timeBlock.key,
                    estimatedMinutes = estimatedMinutes.coerceIn(5, 480)
                )
                val existingStates = existingTask?.subTasks
                    ?.associate { it.title to it.isCompleted }
                    .orEmpty()
                repository.saveTask(updated, subTasks, existingStates)
                emitMessage(if (existingTask == null) "Task created" else "Task updated")
            }
        }
    }

    fun toggleTaskCompleted(task: TaskEntity) {
        viewModelScope.launch {
            runSafely("Could not update task") {
                repository.toggleTaskCompleted(task)
            }
        }
    }

    fun toggleSubTaskCompleted(subTask: SubTaskEntity) {
        viewModelScope.launch {
            runSafely("Could not update subtask") {
                repository.toggleSubTaskCompleted(subTask)
            }
        }
    }

    fun deleteTask(taskWithSubTasks: TaskWithSubTasks) {
        viewModelScope.launch {
            runSafely("Could not delete task") {
                repository.deleteTask(taskWithSubTasks.task.id)
                emitMessage(
                    message = "Deleted \"${taskWithSubTasks.task.title}\"",
                    actionLabel = "Undo",
                    undoAction = {
                        viewModelScope.launch {
                            runSafely("Could not restore task") {
                                repository.restoreTask(taskWithSubTasks)
                            }
                        }
                    }
                )
            }
        }
    }

    fun runAutoPlanToday() {
        viewModelScope.launch {
            runSafely("Could not build day plan") {
                val todayEpoch = CalendarDate.today().toEpochDay()
                val allEntities = tasksUiState.value.allTasks.map { it.task }
                val goal = userPreferences.value.dailyFocusGoalMinutes
                val plan = SmartPlannerEngine.autoPlanTasksForToday(allEntities, todayEpoch, goal)
                if (plan.isEmpty()) {
                    emitMessage("All caught up! Add tasks first to auto-plan your day.")
                } else {
                    repository.applyAutoPlan(plan)
                    emitMessage("Smart Plan scheduled ${plan.size} task${if (plan.size == 1) "" else "s"} into Morning, Afternoon & Evening blocks.")
                }
            }
        }
    }

    fun rescheduleOverdueToToday() {
        viewModelScope.launch {
            runSafely("Could not reschedule overdue tasks") {
                val count = repository.rescheduleOverdueToToday(CalendarDate.today().toEpochDay())
                if (count > 0) {
                    emitMessage("Moved $count overdue task${if (count == 1) "" else "s"} to today.")
                } else {
                    emitMessage("No overdue tasks to move.")
                }
            }
        }
    }

    fun clearCompletedTasks() {
        viewModelScope.launch {
            runSafely("Could not clear completed tasks") {
                val removed = repository.clearCompletedTasks()
                if (removed > 0) {
                    emitMessage("Cleared $removed completed task${if (removed == 1) "" else "s"}.")
                } else {
                    emitMessage("No completed tasks to clear.")
                }
            }
        }
    }

    fun saveNote(
        existingNote: NoteEntity?,
        title: String,
        content: String,
        category: String,
        color: NoteColor,
        isPinned: Boolean,
        linkedEpochDay: Long?
    ) {
        val cleanTitle = title.trim()
        val cleanContent = content.trim()
        if (cleanTitle.isEmpty() && cleanContent.isEmpty()) return

        val finalTitle = cleanTitle.ifEmpty {
            cleanContent.lines().firstOrNull { it.isNotBlank() }?.take(42) ?: "Untitled Note"
        }

        viewModelScope.launch {
            runSafely("Could not save note") {
                val base = existingNote ?: NoteEntity(title = finalTitle, content = cleanContent)
                val updated = base.copy(
                    title = finalTitle,
                    content = cleanContent,
                    category = category,
                    colorKey = color.key,
                    isPinned = isPinned,
                    linkedEpochDay = linkedEpochDay ?: existingNote?.linkedEpochDay ?: CalendarDate.today().toEpochDay()
                )
                repository.saveNote(updated)
                emitMessage(if (existingNote == null) "Note saved" else "Note updated")
            }
        }
    }

    fun toggleNotePinned(note: NoteEntity) {
        viewModelScope.launch {
            runSafely("Could not update note") {
                repository.toggleNotePinned(note)
            }
        }
    }

    fun deleteNote(note: NoteEntity) {
        viewModelScope.launch {
            runSafely("Could not delete note") {
                repository.deleteNote(note.id)
                emitMessage(
                    message = "Deleted note \"${note.title}\"",
                    actionLabel = "Undo",
                    undoAction = {
                        viewModelScope.launch {
                            runSafely("Could not restore note") {
                                repository.restoreNote(note)
                            }
                        }
                    }
                )
            }
        }
    }

    fun convertNoteLinesToTasks(noteContent: String, defaultCategory: String) {
        val extracted = SmartPlannerEngine.extractTasksFromNote(noteContent)
        if (extracted.isEmpty()) {
            emitMessage("No actionable lines found. Add bullet items like \"- Call Alex\" first.")
            return
        }
        val today = CalendarDate.today()
        viewModelScope.launch {
            runSafely("Could not create tasks from note") {
                val validCategory = if (defaultCategory in com.example.domain.Categories.taskCategories) {
                    defaultCategory
                } else {
                    "Personal"
                }
                for (line in extracted) {
                    val parsed = SmartPlannerEngine.parseQuickInput(line, today)
                    val priority = parsed.priority ?: userPreferences.value.defaultPriority
                    val entity = TaskEntity(
                        title = parsed.cleanTitle.take(120),
                        priority = priority.level,
                        category = parsed.category ?: validCategory,
                        dueEpochDay = parsed.dueEpochDay ?: today.toEpochDay(),
                        timeBlock = (parsed.timeBlock ?: TimeBlock.NONE).key,
                        estimatedMinutes = parsed.estimatedMinutes ?: 30
                    )
                    repository.saveTask(entity, emptyList())
                }
                emitMessage("Created ${extracted.size} task${if (extracted.size == 1) "" else "s"} from your note!")
            }
        }
    }

    private suspend fun runSafely(fallbackError: String, block: suspend () -> Unit) {
        try {
            block()
        } catch (e: Exception) {
            emitMessage("$fallbackError: ${e.localizedMessage ?: "Unexpected error"}")
        }
    }

    private fun emitMessage(
        message: String,
        actionLabel: String? = null,
        undoAction: (() -> Unit)? = null
    ) {
        _events.trySend(UiEvent.ShowMessage(message, actionLabel, undoAction))
    }
}
