package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.NoteEntity
import com.example.domain.Categories
import com.example.domain.NoteColor
import com.example.ui.theme.LocalExtendedColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorSheet(
    existingNote: NoteEntity?,
    initialLinkedEpochDay: Long?,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        content: String,
        category: String,
        color: NoteColor,
        isPinned: Boolean,
        linkedEpochDay: Long?
    ) -> Unit,
    onDelete: (() -> Unit)? = null,
    onConvertLinesToTasks: (content: String, category: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(existingNote) { mutableStateOf(existingNote?.title.orEmpty()) }
    var content by remember(existingNote) { mutableStateOf(existingNote?.content.orEmpty()) }
    var category by remember(existingNote) {
        mutableStateOf(existingNote?.category ?: Categories.noteCategories.first())
    }
    var selectedColor by remember(existingNote) {
        mutableStateOf(NoteColor.fromKey(existingNote?.colorKey))
    }
    var isPinned by remember(existingNote) { mutableStateOf(existingNote?.isPinned ?: false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val extColors = LocalExtendedColors.current
    val wordCount = remember(content) {
        content.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existingNote == null) "New Note" else "Edit Note",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { isPinned = !isPinned },
                        modifier = Modifier.testTag("note_editor_pin_button")
                    ) {
                        Icon(
                            imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = "Pin note",
                            tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (existingNote != null && onDelete != null) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("note_editor_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete note",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close note editor"
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    validationError = null
                },
                label = { Text("Note title") },
                placeholder = { Text("e.g., Weekly Goals & Takeaways") },
                isError = validationError != null && title.length > 100,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_title_input")
            )

            OutlinedTextField(
                value = content,
                onValueChange = {
                    content = it
                    validationError = null
                },
                label = { Text("Write freely…") },
                placeholder = { Text("Tip: Add lines starting with \"- \" to convert them into tasks!") },
                minLines = 6,
                maxLines = 12,
                isError = validationError != null,
                supportingText = {
                    val err = validationError
                    if (err != null) {
                        Text(err)
                    } else {
                        Text("$wordCount words")
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_content_input")
            )

            // Smart Convert bullet lines to tasks
            if (content.isNotBlank()) {
                FilledTonalButton(
                    onClick = { onConvertLinesToTasks(content, category) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("convert_note_to_tasks_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Convert Note Lines into Tasks")
                }
            }

            // Category chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Notebook Tag",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    Categories.noteCategories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            // Color accent swatches
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Card Accent",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NoteColor.entries.forEach { noteColor ->
                        val selected = selectedColor == noteColor
                        val accent = extColors.noteAccent(noteColor)
                        val fill = extColors.noteSurface(noteColor)
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(fill)
                                .border(
                                    width = if (selected) 2.5.dp else 1.5.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else accent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = noteColor },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = noteColor.label,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val cleanTitle = title.trim()
                        val cleanContent = content.trim()
                        when {
                            cleanTitle.isEmpty() && cleanContent.isEmpty() -> {
                                validationError = "Add a title or some content before saving."
                            }
                            cleanTitle.length > 100 -> {
                                validationError = "Title must be 100 characters or fewer."
                            }
                            else -> {
                                onSave(
                                    cleanTitle,
                                    cleanContent,
                                    category,
                                    selectedColor,
                                    isPinned,
                                    initialLinkedEpochDay
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_note_button")
                ) {
                    Text(if (existingNote == null) "Save Note" else "Update Note")
                }
            }
        }
    }
}
