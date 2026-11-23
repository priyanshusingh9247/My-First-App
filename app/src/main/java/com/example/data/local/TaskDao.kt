package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    @Transaction
    @Query(
        """
        SELECT * FROM tasks
        ORDER BY isCompleted ASC,
                 CASE WHEN dueEpochDay IS NULL THEN 1 ELSE 0 END ASC,
                 dueEpochDay ASC,
                 priority DESC,
                 createdAt DESC
        """
    )
    fun observeAllTasksWithSubTasks(): Flow<List<TaskWithSubTasks>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: Long)

    @Query(
        """
        UPDATE tasks
        SET isCompleted = :isCompleted,
            completedAt = :completedAt,
            updatedAt = :updatedAt
        WHERE id = :taskId
        """
    )
    suspend fun setTaskCompleted(
        taskId: Long,
        isCompleted: Boolean,
        completedAt: Long?,
        updatedAt: Long
    )

    @Query(
        """
        UPDATE tasks
        SET dueEpochDay = :dueEpochDay,
            timeBlock = :timeBlock,
            updatedAt = :updatedAt
        WHERE id = :taskId
        """
    )
    suspend fun updateSchedule(
        taskId: Long,
        dueEpochDay: Long?,
        timeBlock: String,
        updatedAt: Long
    )

    @Query(
        """
        UPDATE tasks
        SET dueEpochDay = :todayEpochDay,
            updatedAt = :updatedAt
        WHERE isCompleted = 0 AND dueEpochDay IS NOT NULL AND dueEpochDay < :todayEpochDay
        """
    )
    suspend fun rescheduleOverdueToToday(todayEpochDay: Long, updatedAt: Long): Int

    @Query("DELETE FROM tasks WHERE isCompleted = 1")
    suspend fun clearCompletedTasks(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubTasks(subTasks: List<SubTaskEntity>)

    @Query("DELETE FROM subtasks WHERE taskId = :taskId")
    suspend fun deleteSubTasksForTask(taskId: Long)

    @Query("UPDATE subtasks SET isCompleted = :isCompleted WHERE id = :subTaskId")
    suspend fun setSubTaskCompleted(subTaskId: Long, isCompleted: Boolean)

    @Transaction
    suspend fun replaceSubTasksForTask(taskId: Long, titles: List<String>, existingStates: Map<String, Boolean>) {
        deleteSubTasksForTask(taskId)
        if (titles.isNotEmpty()) {
            val entities = titles.mapIndexed { idx, title ->
                SubTaskEntity(
                    taskId = taskId,
                    title = title,
                    isCompleted = existingStates[title] ?: false,
                    sortOrder = idx
                )
            }
            insertSubTasks(entities)
        }
    }

    @Transaction
    suspend fun restoreTaskWithSubTasks(task: TaskEntity, subTasks: List<SubTaskEntity>) {
        val newId = insertTask(task.copy(id = 0L))
        if (subTasks.isNotEmpty()) {
            insertSubTasks(subTasks.mapIndexed { index, sub ->
                sub.copy(id = 0L, taskId = newId, sortOrder = index)
            })
        }
    }
}
