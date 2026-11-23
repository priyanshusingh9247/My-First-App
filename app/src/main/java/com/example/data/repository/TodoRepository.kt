package com.example.data.repository

import com.example.data.local.NoteDao
import com.example.data.local.NoteEntity
import com.example.data.local.SubTaskEntity
import com.example.data.local.TaskDao
import com.example.data.local.TaskEntity
import com.example.data.local.TaskWithSubTasks
import com.example.domain.PlannedAssignment
import kotlinx.coroutines.flow.Flow

class TodoRepository(
    private val taskDao: TaskDao,
    private val noteDao: NoteDao
) {
    val allTasks: Flow<List<TaskWithSubTasks>> = taskDao.observeAllTasksWithSubTasks()
    val allNotes: Flow<List<NoteEntity>> = noteDao.observeAllNotes()

    suspend fun saveTask(
        task: TaskEntity,
        subTaskTitles: List<String>,
        existingSubTaskStates: Map<String, Boolean> = emptyMap()
    ): Long {
        val now = System.currentTimeMillis()
        val taskId = if (task.id == 0L) {
            taskDao.insertTask(task.copy(createdAt = now, updatedAt = now))
        } else {
            taskDao.updateTask(task.copy(updatedAt = now))
            task.id
        }
        taskDao.replaceSubTasksForTask(
            taskId = taskId,
            titles = subTaskTitles.map { it.trim() }.filter { it.isNotEmpty() },
            existingStates = existingSubTaskStates
        )
        return taskId
    }

    suspend fun toggleTaskCompleted(task: TaskEntity) {
        val now = System.currentTimeMillis()
        val nextCompleted = !task.isCompleted
        taskDao.setTaskCompleted(
            taskId = task.id,
            isCompleted = nextCompleted,
            completedAt = if (nextCompleted) now else null,
            updatedAt = now
        )
    }

    suspend fun toggleSubTaskCompleted(subTask: SubTaskEntity) {
        taskDao.setSubTaskCompleted(subTask.id, !subTask.isCompleted)
    }

    suspend fun deleteTask(taskId: Long) {
        taskDao.deleteTaskById(taskId)
    }

    suspend fun restoreTask(taskWithSubTasks: TaskWithSubTasks) {
        taskDao.restoreTaskWithSubTasks(taskWithSubTasks.task, taskWithSubTasks.orderedSubTasks)
    }

    suspend fun applyAutoPlan(assignments: List<PlannedAssignment>) {
        val now = System.currentTimeMillis()
        for (assignment in assignments) {
            taskDao.updateSchedule(
                taskId = assignment.taskId,
                dueEpochDay = assignment.dueEpochDay,
                timeBlock = assignment.timeBlock.key,
                updatedAt = now
            )
        }
    }

    suspend fun rescheduleOverdueToToday(todayEpochDay: Long): Int {
        return taskDao.rescheduleOverdueToToday(todayEpochDay, System.currentTimeMillis())
    }

    suspend fun clearCompletedTasks(): Int {
        return taskDao.clearCompletedTasks()
    }

    suspend fun saveNote(note: NoteEntity): Long {
        val now = System.currentTimeMillis()
        return if (note.id == 0L) {
            noteDao.insertNote(note.copy(createdAt = now, updatedAt = now))
        } else {
            noteDao.updateNote(note.copy(updatedAt = now))
            note.id
        }
    }

    suspend fun toggleNotePinned(note: NoteEntity) {
        noteDao.setPinned(note.id, !note.isPinned, System.currentTimeMillis())
    }

    suspend fun deleteNote(noteId: Long) {
        noteDao.deleteNoteById(noteId)
    }

    suspend fun restoreNote(note: NoteEntity) {
        noteDao.insertNote(note.copy(id = 0L))
    }
}
