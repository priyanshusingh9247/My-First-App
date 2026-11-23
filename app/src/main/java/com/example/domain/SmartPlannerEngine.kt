package com.example.domain

import com.example.data.local.TaskEntity
import java.util.Locale

data class ParsedQuickTask(
    val cleanTitle: String,
    val dueEpochDay: Long?,
    val priority: TaskPriority?,
    val category: String?,
    val timeBlock: TimeBlock?,
    val estimatedMinutes: Int?
) {
    val hasDetectedMetadata: Boolean
        get() = dueEpochDay != null ||
            priority != null ||
            category != null ||
            timeBlock != null ||
            estimatedMinutes != null
}

data class PlannedAssignment(
    val taskId: Long,
    val dueEpochDay: Long,
    val timeBlock: TimeBlock
)

/**
 * 100% on-device intelligent planning engine.
 * Provides natural-language quick task parsing, smart subtask breakdown,
 * automatic time-block day scheduling, and note-to-task extraction
 * with zero network calls, zero paid APIs, and instant offline latency.
 */
object SmartPlannerEngine {

    private val durationMinutesRegex = Regex("""\b(\d{1,3})\s*(?:min|mins|m)\b""", RegexOption.IGNORE_CASE)
    private val durationHoursRegex = Regex("""\b(\d(?:\.\d)?)\s*(?:hr|hrs|hour|hours|h)\b""", RegexOption.IGNORE_CASE)
    private val hashtagCategoryRegex = Regex("""#(work|personal|study|health|errands)\b""", RegexOption.IGNORE_CASE)

    fun parseQuickInput(rawInput: String, today: CalendarDate = CalendarDate.today()): ParsedQuickTask {
        var text = rawInput.trim()
        if (text.isEmpty()) {
            return ParsedQuickTask("", null, null, null, null, null)
        }

        var dueEpochDay: Long? = null
        var priority: TaskPriority? = null
        var category: String? = null
        var timeBlock: TimeBlock? = null
        var estimatedMinutes: Int? = null

        // 1. Parse #category tag
        hashtagCategoryRegex.find(text)?.let { match ->
            val rawCat = match.groupValues[1].lowercase(Locale.US)
            category = Categories.taskCategories.firstOrNull { it.lowercase(Locale.US) == rawCat }
            text = text.removeRange(match.range)
        }

        // 2. Parse duration (hours or minutes)
        durationHoursRegex.find(text)?.let { match ->
            val hrs = match.groupValues[1].toDoubleOrNull()
            if (hrs != null && hrs in 0.25..8.0) {
                estimatedMinutes = (hrs * 60).toInt().coerceIn(15, 480)
                text = text.removeRange(match.range)
            }
        }
        if (estimatedMinutes == null) {
            durationMinutesRegex.find(text)?.let { match ->
                val mins = match.groupValues[1].toIntOrNull()
                if (mins != null && mins in 5..480) {
                    estimatedMinutes = mins
                    text = text.removeRange(match.range)
                }
            }
        }

        // 3. Parse priority keywords
        val highRegex = Regex("""(?:\b(?:high|urgent|asap|p1)\b|!!!)""", RegexOption.IGNORE_CASE)
        val medRegex = Regex("""\b(?:medium|med|p2)\b""", RegexOption.IGNORE_CASE)
        val lowRegex = Regex("""\b(?:low|later|p3)\b""", RegexOption.IGNORE_CASE)

        when {
            highRegex.containsMatchIn(text) -> {
                priority = TaskPriority.HIGH
                text = highRegex.replace(text, "")
            }
            medRegex.containsMatchIn(text) -> {
                priority = TaskPriority.MEDIUM
                text = medRegex.replace(text, "")
            }
            lowRegex.containsMatchIn(text) -> {
                priority = TaskPriority.LOW
                text = lowRegex.replace(text, "")
            }
        }

        // 4. Parse time block keywords
        val morningRegex = Regex("""\b(?:morning|am)\b""", RegexOption.IGNORE_CASE)
        val afternoonRegex = Regex("""\b(?:afternoon|noon)\b""", RegexOption.IGNORE_CASE)
        val eveningRegex = Regex("""\b(?:evening|tonight|night)\b""", RegexOption.IGNORE_CASE)
        when {
            morningRegex.containsMatchIn(text) -> {
                timeBlock = TimeBlock.MORNING
                text = morningRegex.replace(text, "")
            }
            afternoonRegex.containsMatchIn(text) -> {
                timeBlock = TimeBlock.AFTERNOON
                text = afternoonRegex.replace(text, "")
            }
            eveningRegex.containsMatchIn(text) -> {
                timeBlock = TimeBlock.EVENING
                text = eveningRegex.replace(text, "")
            }
        }

        // 5. Parse relative date keywords
        val todayRegex = Regex("""\b(?:today|tonight)\b""", RegexOption.IGNORE_CASE)
        val tomorrowRegex = Regex("""\b(?:tomorrow|tmrw|tmr)\b""", RegexOption.IGNORE_CASE)
        val nextWeekRegex = Regex("""\bnext\s+week\b""", RegexOption.IGNORE_CASE)
        val weekdayRegex = Regex(
            """\b(?:on\s+)?(monday|mon|tuesday|tue|wednesday|wed|thursday|thu|friday|fri|saturday|sat|sunday|sun)\b""",
            RegexOption.IGNORE_CASE
        )

        when {
            nextWeekRegex.containsMatchIn(text) -> {
                dueEpochDay = today.plusDays(7).toEpochDay()
                text = nextWeekRegex.replace(text, "")
            }
            tomorrowRegex.containsMatchIn(text) -> {
                dueEpochDay = today.plusDays(1).toEpochDay()
                text = tomorrowRegex.replace(text, "")
            }
            todayRegex.containsMatchIn(text) -> {
                dueEpochDay = today.toEpochDay()
                text = todayRegex.replace(text, "")
            }
            else -> {
                weekdayRegex.find(text)?.let { match ->
                    val targetDow = weekdayToIndex(match.groupValues[1].lowercase(Locale.US))
                    if (targetDow != null) {
                        val currentDow = today.dayOfWeekIndex()
                        val delta = ((targetDow - currentDow + 7) % 7).let { if (it == 0) 7 else it }
                        dueEpochDay = today.plusDays(delta).toEpochDay()
                        text = text.removeRange(match.range)
                    }
                }
            }
        }

        // 6. Infer category from keywords if not explicitly tagged
        val cleanTitle = text.replace(Regex("""\s+"""), " ").trim().trimEnd(',', '-', ':')
        if (category == null && cleanTitle.isNotEmpty()) {
            category = inferCategory(cleanTitle)
        }

        return ParsedQuickTask(
            cleanTitle = cleanTitle.ifEmpty { rawInput.trim() },
            dueEpochDay = dueEpochDay,
            priority = priority,
            category = category,
            timeBlock = timeBlock,
            estimatedMinutes = estimatedMinutes
        )
    }

    fun inferCategory(title: String): String? {
        val lower = title.lowercase(Locale.US)
        return when {
            listOf("meet", "report", "slide", "client", "deploy", "code", "email", "review", "sprint", "project")
                .any { lower.contains(it) } -> "Work"
            listOf("study", "exam", "read", "chapter", "lecture", "homework", "assignment", "course", "learn", "quiz")
                .any { lower.contains(it) } -> "Study"
            listOf("gym", "run", "workout", "yoga", "doctor", "walk", "meditate", "water", "dentist", "sleep")
                .any { lower.contains(it) } -> "Health"
            listOf("buy", "grocer", "shop", "pay", "bill", "bank", "pickup", "clean", "laundry", "mail")
                .any { lower.contains(it) } -> "Errands"
            else -> null
        }
    }

    fun suggestEstimatedMinutes(title: String, priority: TaskPriority): Int {
        val lower = title.lowercase(Locale.US)
        return when {
            listOf("call", "email", "reply", "pay", "book", "confirm").any { lower.contains(it) } -> 15
            listOf("meeting", "review", "sync", "workout", "grocer").any { lower.contains(it) } -> 45
            listOf("build", "write", "study", "prepare", "design", "plan", "report").any { lower.contains(it) } -> 60
            priority == TaskPriority.HIGH -> 45
            else -> 30
        }
    }

    /**
     * Generates domain-tailored actionable subtasks completely offline.
     */
    fun suggestSubtasks(title: String, category: String): List<String> {
        val lower = title.lowercase(Locale.US)
        return when {
            listOf("slide", "presentation", "pitch", "deck").any { lower.contains(it) } -> listOf(
                "Outline key talking points and storyline",
                "Gather supporting metrics and visuals",
                "Draft slides with clear headlines",
                "Run a quick timing rehearsal and polish"
            )
            listOf("code", "app", "bug", "feature", "build", "api", "fix").any { lower.contains(it) } -> listOf(
                "Define acceptance criteria and edge cases",
                "Implement core logic cleanly",
                "Verify error states and run tests",
                "Clean up and review final changes"
            )
            listOf("study", "exam", "test", "quiz", "chapter", "course").any { lower.contains(it) } -> listOf(
                "Skim headings and highlight core concepts",
                "Write concise summary notes",
                "Practice active recall questions",
                "Review weak spots for 10 minutes"
            )
            listOf("meet", "call", "sync", "interview", "1:1").any { lower.contains(it) } -> listOf(
                "Write a 3-point agenda before starting",
                "Gather open questions or status updates",
                "Capture decisions and follow-up actions"
            )
            listOf("write", "report", "essay", "blog", "doc", "proposal").any { lower.contains(it) } -> listOf(
                "List main sections and target audience",
                "Write a fast first draft without over-editing",
                "Proofread for clarity and tighten wording",
                "Final formatting and submission check"
            )
            listOf("trip", "travel", "flight", "vacation", "pack").any { lower.contains(it) } -> listOf(
                "Confirm bookings, timings, and documents",
                "Prepare clothing and essentials checklist",
                "Charge devices and download offline maps"
            )
            listOf("gym", "workout", "run", "fitness", "yoga").any { lower.contains(it) } -> listOf(
                "5-minute mobility warm-up",
                "Complete main training session",
                "Cool down, stretch, and hydrate"
            )
            listOf("grocer", "shop", "buy", "errand", "clean").any { lower.contains(it) } -> listOf(
                "Check what is already available at home",
                "Group items into a quick checklist",
                "Complete pickup and put everything away"
            )
            category == "Work" -> listOf(
                "Clarify desired outcome for \"$title\"",
                "Complete primary deep-work milestone",
                "Review quality and share final update"
            )
            else -> listOf(
                "Gather everything needed to start",
                "Focus for a dedicated 25-minute sprint",
                "Review progress and wrap up loose ends"
            )
        }
    }

    /**
     * Intelligently prioritizes incomplete tasks and balances them across
     * Morning (deep high-priority work), Afternoon (medium/collaborative work),
     * and Evening (lighter wrap-up tasks) without exceeding realistic block budgets.
     */
    fun autoPlanTasksForToday(
        tasks: List<TaskEntity>,
        todayEpochDay: Long,
        dailyGoalMinutes: Int = 240
    ): List<PlannedAssignment> {
        val candidates = tasks.filter { task ->
            !task.isCompleted && (
                task.dueEpochDay == null ||
                    task.dueEpochDay <= todayEpochDay
                )
        }.sortedWith(
            compareByDescending<TaskEntity> { urgencyScore(it, todayEpochDay) }
                .thenByDescending { it.priority }
                .thenBy { it.estimatedMinutes }
        )

        if (candidates.isEmpty()) return emptyList()

        val morningCap = (dailyGoalMinutes * 0.45).toInt().coerceAtLeast(60)
        val afternoonCap = (dailyGoalMinutes * 0.35).toInt().coerceAtLeast(60)
        val eveningCap = (dailyGoalMinutes * 0.25).toInt().coerceAtLeast(45)

        var morningUsed = 0
        var afternoonUsed = 0
        var eveningUsed = 0

        val assignments = mutableListOf<PlannedAssignment>()

        for (task in candidates) {
            val mins = task.estimatedMinutes.coerceIn(15, 180)
            val chosenBlock = when {
                // High priority goes to Morning first while capacity remains
                task.priority == TaskPriority.HIGH.level && morningUsed + mins <= morningCap + 30 -> {
                    morningUsed += mins
                    TimeBlock.MORNING
                }
                // Medium priority or overflow goes to Afternoon
                afternoonUsed + mins <= afternoonCap + 30 -> {
                    afternoonUsed += mins
                    TimeBlock.AFTERNOON
                }
                // Still room in morning?
                morningUsed + mins <= morningCap + 30 -> {
                    morningUsed += mins
                    TimeBlock.MORNING
                }
                // Lighter / remaining items to Evening
                eveningUsed + mins <= eveningCap + 45 -> {
                    eveningUsed += mins
                    TimeBlock.EVENING
                }
                // If everything is full, place in whichever bucket is lightest
                else -> {
                    when {
                        morningUsed <= afternoonUsed && morningUsed <= eveningUsed -> {
                            morningUsed += mins
                            TimeBlock.MORNING
                        }
                        afternoonUsed <= eveningUsed -> {
                            afternoonUsed += mins
                            TimeBlock.AFTERNOON
                        }
                        else -> {
                            eveningUsed += mins
                            TimeBlock.EVENING
                        }
                    }
                }
            }

            assignments.add(
                PlannedAssignment(
                    taskId = task.id,
                    dueEpochDay = todayEpochDay,
                    timeBlock = chosenBlock
                )
            )
        }

        return assignments
    }

    /**
     * Extracts actionable lines (bullets, checklists, numbered lines) from a note
     * so users can turn meeting notes or brainstorms directly into scheduled tasks.
     */
    fun extractTasksFromNote(noteContent: String): List<String> {
        val bulletPrefixRegex = Regex("""^\s*(?:[-*•]|\[\s?\]|\d+[.)])\s+""")
        val lines = noteContent.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val bulleted = lines
            .filter { bulletPrefixRegex.containsMatchIn(it) }
            .map { bulletPrefixRegex.replace(it, "").trim() }
            .filter { it.length >= 2 }

        if (bulleted.isNotEmpty()) return bulleted.take(15)

        // Fallback: use non-empty short lines as tasks
        return lines
            .filter { it.length in 3..120 }
            .take(10)
    }

    private fun urgencyScore(task: TaskEntity, todayEpochDay: Long): Int {
        var score = task.priority * 30
        val due = task.dueEpochDay
        if (due != null) {
            when {
                due < todayEpochDay -> score += 60 // Overdue!
                due == todayEpochDay -> score += 40 // Due today
            }
        }
        return score
    }

    private fun weekdayToIndex(token: String): Int? = when (token) {
        "sun", "sunday" -> 0
        "mon", "monday" -> 1
        "tue", "tuesday" -> 2
        "wed", "wednesday" -> 3
        "thu", "thursday" -> 4
        "fri", "friday" -> 5
        "sat", "saturday" -> 6
        else -> null
    }
}
