package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.domain.NoteColor
import com.example.domain.TaskPriority
import com.example.domain.ThemeMode

@Immutable
data class ExtendedAppColors(
    val isDark: Boolean,
    val priorityHigh: Color,
    val priorityHighBg: Color,
    val priorityMed: Color,
    val priorityMedBg: Color,
    val priorityLow: Color,
    val priorityLowBg: Color,
    val noteSlate: Color,
    val noteTeal: Color,
    val noteAmber: Color,
    val noteIndigo: Color,
    val noteRose: Color,
    val morningAccent: Color,
    val afternoonAccent: Color,
    val eveningAccent: Color
) {
    fun priorityColor(priority: TaskPriority): Color = when (priority) {
        TaskPriority.HIGH -> priorityHigh
        TaskPriority.MEDIUM -> priorityMed
        TaskPriority.LOW -> priorityLow
    }

    fun priorityBg(priority: TaskPriority): Color = when (priority) {
        TaskPriority.HIGH -> priorityHighBg
        TaskPriority.MEDIUM -> priorityMedBg
        TaskPriority.LOW -> priorityLowBg
    }

    fun noteSurface(noteColor: NoteColor): Color = when (noteColor) {
        NoteColor.SLATE -> noteSlate
        NoteColor.TEAL -> noteTeal
        NoteColor.AMBER -> noteAmber
        NoteColor.INDIGO -> noteIndigo
        NoteColor.ROSE -> noteRose
    }

    fun noteAccent(noteColor: NoteColor): Color = when (noteColor) {
        NoteColor.SLATE -> if (isDark) ObsidianOutline else AlabasterOutline
        NoteColor.TEAL -> if (isDark) TealPrimaryDark else TealPrimaryLight
        NoteColor.AMBER -> if (isDark) AmberSecondaryDark else AmberSecondaryLight
        NoteColor.INDIGO -> if (isDark) IndigoTertiaryDark else IndigoTertiaryLight
        NoteColor.ROSE -> if (isDark) RoseErrorDark else RoseErrorLight
    }
}

val LocalExtendedColors = staticCompositionLocalOf {
    DarkExtendedColors
}

private val DarkExtendedColors = ExtendedAppColors(
    isDark = true,
    priorityHigh = PriorityHighDark,
    priorityHighBg = PriorityHighBgDark,
    priorityMed = PriorityMedDark,
    priorityMedBg = PriorityMedBgDark,
    priorityLow = PriorityLowDark,
    priorityLowBg = PriorityLowBgDark,
    noteSlate = NoteSlateDark,
    noteTeal = NoteTealDark,
    noteAmber = NoteAmberDark,
    noteIndigo = NoteIndigoDark,
    noteRose = NoteRoseDark,
    morningAccent = AmberSecondaryDark,
    afternoonAccent = TealPrimaryDark,
    eveningAccent = IndigoTertiaryDark
)

private val LightExtendedColors = ExtendedAppColors(
    isDark = false,
    priorityHigh = PriorityHighLight,
    priorityHighBg = PriorityHighBgLight,
    priorityMed = PriorityMedLight,
    priorityMedBg = PriorityMedBgLight,
    priorityLow = PriorityLowLight,
    priorityLowBg = PriorityLowBgLight,
    noteSlate = NoteSlateLight,
    noteTeal = NoteTealLight,
    noteAmber = NoteAmberLight,
    noteIndigo = NoteIndigoLight,
    noteRose = NoteRoseLight,
    morningAccent = AmberSecondaryLight,
    afternoonAccent = TealPrimaryLight,
    eveningAccent = IndigoTertiaryLight
)

private val DarkColorScheme = darkColorScheme(
    primary = TealPrimaryDark,
    onPrimary = TealOnPrimaryDark,
    primaryContainer = TealContainerDark,
    onPrimaryContainer = TealOnContainerDark,
    secondary = AmberSecondaryDark,
    onSecondary = AmberOnSecondaryDark,
    secondaryContainer = AmberContainerDark,
    onSecondaryContainer = AmberOnContainerDark,
    tertiary = IndigoTertiaryDark,
    onTertiary = IndigoOnTertiaryDark,
    tertiaryContainer = IndigoContainerDark,
    onTertiaryContainer = IndigoOnContainerDark,
    error = RoseErrorDark,
    onError = RoseOnErrorDark,
    errorContainer = RoseContainerDark,
    onErrorContainer = RoseOnContainerDark,
    background = ObsidianBackground,
    onBackground = InkPrimaryDark,
    surface = ObsidianSurface,
    onSurface = InkPrimaryDark,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = InkSecondaryDark,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceContainer,
    surfaceContainerHigh = ObsidianSurfaceContainerHigh,
    surfaceContainerHighest = ObsidianSurfaceVariant,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant
)

private val LightColorScheme = lightColorScheme(
    primary = TealPrimaryLight,
    onPrimary = TealOnPrimaryLight,
    primaryContainer = TealContainerLight,
    onPrimaryContainer = TealOnContainerLight,
    secondary = AmberSecondaryLight,
    onSecondary = AmberOnSecondaryLight,
    secondaryContainer = AmberContainerLight,
    onSecondaryContainer = AmberOnContainerLight,
    tertiary = IndigoTertiaryLight,
    onTertiary = IndigoOnTertiaryLight,
    tertiaryContainer = IndigoContainerLight,
    onTertiaryContainer = IndigoOnContainerLight,
    error = RoseErrorLight,
    onError = RoseOnErrorLight,
    errorContainer = RoseContainerLight,
    onErrorContainer = RoseOnContainerLight,
    background = AlabasterBackground,
    onBackground = InkPrimaryLight,
    surface = AlabasterSurface,
    onSurface = InkPrimaryLight,
    surfaceVariant = AlabasterSurfaceVariant,
    onSurfaceVariant = InkSecondaryLight,
    surfaceContainerLowest = AlabasterSurface,
    surfaceContainerLow = AlabasterBackground,
    surfaceContainer = AlabasterSurfaceContainer,
    surfaceContainerHigh = AlabasterSurfaceContainerHigh,
    surfaceContainerHighest = AlabasterSurfaceVariant,
    outline = AlabasterOutline,
    outlineVariant = AlabasterOutlineVariant
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AiTodoTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDarkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }

    val colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (useDarkTheme) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !useDarkTheme
            insetsController.isAppearanceLightNavigationBars = !useDarkTheme
        }
    }

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
