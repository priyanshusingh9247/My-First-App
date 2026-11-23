package com.example

import com.example.data.local.TaskEntity
import com.example.domain.CalendarDate
import com.example.domain.SmartPlannerEngine
import com.example.domain.TaskPriority
import com.example.domain.TimeBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `smart quick parser extracts date priority duration and category`() {
        val today = CalendarDate(2026, 11, 23)
        val parsed = SmartPlannerEngine.parseQuickInput(
            "Submit quarterly report tomorrow high #work 45m morning",
            today
        )
        assertEquals("Submit quarterly report", parsed.cleanTitle)
        assertEquals(today.plusDays(1).toEpochDay(), parsed.dueEpochDay)
        assertEquals(TaskPriority.HIGH, parsed.priority)
        assertEquals("Work", parsed.category)
        assertEquals(45, parsed.estimatedMinutes)
        assertEquals(TimeBlock.MORNING, parsed.timeBlock)
    }

    @Test
    fun `calendar date round trips epoch day accurately`() {
        val date = CalendarDate(2026, 11, 23)
        val roundTrip = CalendarDate.fromEpochDay(date.toEpochDay())
        assertEquals(date, roundTrip)
        assertEquals(30, date.daysInCurrentMonth())
        assertEquals("November 2026", date.formatMonthYear())
    }

    @Test
    fun `auto planner assigns time blocks for incomplete tasks`() {
        val todayEpoch = CalendarDate(2026, 11, 23).toEpochDay()
        val tasks = listOf(
            TaskEntity(id = 1L, title = "Critical launch prep", priority = TaskPriority.HIGH.level, dueEpochDay = todayEpoch, estimatedMinutes = 60),
            TaskEntity(id = 2L, title = "Review notes", priority = TaskPriority.MEDIUM.level, dueEpochDay = null, estimatedMinutes = 30),
            TaskEntity(id = 3L, title = "Already done", priority = TaskPriority.HIGH.level, dueEpochDay = todayEpoch, isCompleted = true)
        )
        val assignments = SmartPlannerEngine.autoPlanTasksForToday(tasks, todayEpoch, 180)
        assertEquals(2, assignments.size)
        assertEquals(TimeBlock.MORNING, assignments.first { it.taskId == 1L }.timeBlock)
    }

    @Test
    fun `note extractor turns bullet lines into tasks`() {
        val extracted = SmartPlannerEngine.extractTasksFromNote(
            """
            Meeting Notes
            - Finalize design tokens
            * Send recap email tomorrow
            1. Prepare demo script
            """.trimIndent()
        )
        assertEquals(3, extracted.size)
        assertTrue(extracted[0].contains("Finalize design tokens"))
    }
}
