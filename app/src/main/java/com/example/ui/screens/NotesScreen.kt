package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.NoteEntity
import com.example.domain.CalendarDate
import com.example.domain.Categories
import com.example.domain.NoteColor
import com.example.ui.components.ErrorBanner
import com.example.ui.components.IllustratedEmptyState
import com.example.ui.components.MetaPill
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.viewmodel.NotesUiState

@Composable
fun NotesScreen(
    state: NotesUiState,
    onCategoryChange: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onCreateNote: () -> Unit,
    onEditNote: (NoteEntity) -> Unit,
    onTogglePin: (NoteEntity) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val filterTabs = listOf("All", "Pinned") + Categories.noteCategories

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columnCount = when {
            maxWidth >= 720.dp -> 3
            maxWidth >= 340.dp -> 2
            else -> 1
        }
        val rows = state.filteredNotes.chunked(columnCount)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item(key = "notes_header") {
                Column {
                    Text(
                        text = "${state.allNotes.size} saved locally",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.notes_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            state.errorMessage?.let { err ->
                item(key = "notes_error") {
                    ErrorBanner(message = err, onDismiss = onDismissError)
                }
            }

            // Search bar
            item(key = "notes_search") {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text(stringResource(R.string.notes_search_placeholder)) },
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
                        .testTag("notes_search_input")
                )
            }

            // Category Filter Chips
            item(key = "notes_filters") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    filterTabs.forEach { cat ->
                        FilterChip(
                            selected = state.selectedCategory == cat,
                            onClick = { onCategoryChange(cat) },
                            label = { Text(cat) },
                            modifier = Modifier.testTag("note_filter_${cat.lowercase()}")
                        )
                    }
                }
            }

            // Notes Grid or Empty State
            if (!state.isLoading && state.filteredNotes.isEmpty()) {
                item(key = "notes_empty") {
                    val hasAny = state.allNotes.isNotEmpty()
                    IllustratedEmptyState(
                        imageRes = R.drawable.img_empty_notes_1795423358935,
                        imageContentDescription = stringResource(R.string.cd_empty_notes_art),
                        title = if (hasAny) "No notes match" else stringResource(R.string.notes_empty_title),
                        subtitle = if (hasAny) {
                            "Try another tag or clear your search."
                        } else {
                            stringResource(R.string.notes_empty_subtitle)
                        },
                        actionLabel = if (hasAny) "Show All Notes" else stringResource(R.string.notes_create_first),
                        onAction = {
                            if (hasAny) {
                                onCategoryChange("All")
                                onSearchChange("")
                            } else {
                                onCreateNote()
                            }
                        },
                        actionTestTag = "notes_empty_cta"
                    )
                }
            } else {
                items(
                    items = rows,
                    key = { row -> row.joinToString("_") { it.id.toString() } }
                ) { rowNotes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowNotes.forEach { note ->
                            NoteGridCard(
                                note = note,
                                onClick = { onEditNote(note) },
                                onTogglePin = { onTogglePin(note) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(columnCount - rowNotes.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteGridCard(
    note: NoteEntity,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extColors = LocalExtendedColors.current
    val noteColor = NoteColor.fromKey(note.colorKey)
    val surfaceColor = extColors.noteSurface(noteColor)
    val accentColor = extColors.noteAccent(noteColor)

    Card(
        modifier = modifier
            .testTag("note_card_${note.id}")
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Subtle top color accent bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(accentColor)
            )

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = note.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("note_pin_${note.id}")
                    ) {
                        Icon(
                            imageVector = if (note.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = stringResource(R.string.cd_pin_note),
                            tint = if (note.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (note.content.isNotBlank()) {
                    Text(
                        text = note.content,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MetaPill(
                        text = note.category,
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = CalendarDate.formatTimestampShort(note.updatedAt).substringBefore(","),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
