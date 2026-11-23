package com.example.domain

enum class ThemeMode(val key: String, val label: String) {
    DARK("DARK", "Dark"),
    LIGHT("LIGHT", "Light"),
    SYSTEM("SYSTEM", "System");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: DARK
    }
}

enum class TaskPriority(val level: Int, val label: String) {
    LOW(1, "Low"),
    MEDIUM(2, "Medium"),
    HIGH(3, "High");

    companion object {
        fun fromLevel(level: Int): TaskPriority =
            entries.firstOrNull { it.level == level } ?: MEDIUM
    }
}

enum class TimeBlock(val key: String, val label: String, val hoursLabel: String) {
    NONE("NONE", "Anytime", "Flexible"),
    MORNING("MORNING", "Morning", "8:00 – 12:00"),
    AFTERNOON("AFTERNOON", "Afternoon", "12:00 – 17:00"),
    EVENING("EVENING", "Evening", "17:00 – 21:00");

    companion object {
        fun fromKey(key: String?): TimeBlock =
            entries.firstOrNull { it.key == key } ?: NONE
    }
}

enum class TaskFilter(val label: String) {
    ALL("All"),
    TODAY("Today"),
    UPCOMING("Upcoming"),
    HIGH("Priority"),
    COMPLETED("Done")
}

enum class NoteColor(val key: String, val label: String) {
    SLATE("SLATE", "Slate"),
    TEAL("TEAL", "Teal"),
    AMBER("AMBER", "Amber"),
    INDIGO("INDIGO", "Indigo"),
    ROSE("ROSE", "Rose");

    companion object {
        fun fromKey(key: String?): NoteColor =
            entries.firstOrNull { it.key == key } ?: SLATE
    }
}

object Categories {
    val taskCategories = listOf("Work", "Personal", "Study", "Health", "Errands")
    val noteCategories = listOf("General", "Work", "Ideas", "Meeting", "Personal")
}

fun formatMinutes(minutes: Int): String {
    if (minutes <= 0) return "0m"
    val hrs = minutes / 60
    val mins = minutes % 60
    return when {
        hrs > 0 && mins > 0 -> "${hrs}h ${mins}m"
        hrs > 0 -> "${hrs}h"
        else -> "${mins}m"
    }
}
