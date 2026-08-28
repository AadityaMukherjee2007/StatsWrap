package com.statswrap.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.DismissDirection
import androidx.compose.material3.DismissValue
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismiss
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDismissState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.statswrap.data.Category
import com.statswrap.data.LogEntry
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogScreen(
    modifier: Modifier = Modifier,
    autoFocusToken: Int = 0
) {
    val context = LocalContext.current
    val application = context.applicationContext as android.app.Application
    val vm: LogViewModel = viewModel(factory = LogViewModel.factory(application))
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()

    var valueText by rememberSaveable { mutableStateOf("") }
    var noteText by rememberSaveable { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }
    val valueFocusRequester = remember { FocusRequester() }

    // Show errors in a snackbar
    LaunchedEffect(uiState.error) {
        if (uiState.error != null) {
            snackbarHostState.showSnackbar(uiState.error!!)
            vm.clearError()
        }
    }

    // Show success messages in a snackbar
    LaunchedEffect(uiState.successMessage) {
        val msg = uiState.successMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.clearSuccessMessage()
        }
    }

    // Auto-focus the value field when the parent bumps the token (e.g. Home FAB)
    LaunchedEffect(autoFocusToken) {
        if (autoFocusToken > 0) {
            // Tiny delay to ensure the field is composed
            kotlinx.coroutines.delay(150)
            try {
                valueFocusRequester.requestFocus()
            } catch (_: Exception) {
                // field may not be composed yet
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {

            // ── Category chips ────────────────────────────────────────────
            CategoryChipRow(
                categories = categories,
                selected = uiState.selectedCategory,
                onSelect = { vm.selectCategory(it) }
            )

            Divider()

            // ── Entry form (visible only when a category is selected) ─────
            uiState.selectedCategory?.let { cat ->
                EntryForm(
                    category = cat,
                    valueText = valueText,
                    onValueChange = { valueText = it },
                    noteText = noteText,
                    onNoteChange = { noteText = it },
                    valueFocusRequester = valueFocusRequester,
                    onLog = {
                        val parsed = valueText.toDoubleOrNull()
                        if (parsed != null) {
                            vm.logEntry(parsed, noteText)
                            valueText = ""
                            noteText = ""
                        }
                    }
                )
                Divider()
            }

            // ── Recent entries list ───────────────────────────────────────
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Loading…", style = MaterialTheme.typography.bodyMedium)
                }
            } else if (uiState.entries.isEmpty()) {
                EmptyState(modifier = Modifier.weight(1f))
            } else {
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(
                        items = uiState.entries,
                        key = { it.id }
                    ) { entry ->
                        val categoryName = categories
                            .find { it.id == entry.categoryId }?.name ?: entry.categoryId

                        SwipeToDeleteEntry(
                            entry = entry,
                            categoryName = categoryName,
                            onDelete = { vm.deleteEntry(entry.id) }
                        )
                        Divider(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

// ── Sub-composables ───────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryChipRow(
    categories: List<Category>,
    selected: Category?,
    onSelect: (Category) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (categories.isEmpty()) {
            Text(
                text = "No categories yet",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        categories.forEach { cat ->
            val isSelected = selected?.id == cat.id
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(cat) },
                label = { Text(cat.name) },
                leadingIcon = {
                    Text(
                        text = cat.icon.toEmojiOrInitial(),
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(cat.color).copy(alpha = 0.25f),
                    selectedLabelColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    }
}

@Composable
private fun EntryForm(
    category: Category,
    valueText: String,
    onValueChange: (String) -> Unit,
    noteText: String,
    onNoteChange: (String) -> Unit,
    valueFocusRequester: FocusRequester,
    onLog: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Log ${category.name}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        // Value input + unit label side by side
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val parsedValue = valueText.toDoubleOrNull()
            val isInvalid = valueText.isNotBlank() && parsedValue == null
            OutlinedTextField(
                value = valueText,
                onValueChange = onValueChange,
                label = { Text("Value") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(valueFocusRequester),
                isError = isInvalid,
                supportingText = {
                    if (isInvalid) {
                        Text("Enter a valid number")
                    }
                }
            )

            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = category.unit,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        // Optional note
        OutlinedTextField(
            value = noteText,
            onValueChange = onNoteChange,
            label = { Text("Note (optional)") },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    // Quick log: pressing IME Done submits the entry immediately
                    // when a valid number has been typed.
                    onLog()
                }
            ),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = onLog,
            enabled = valueText.toDoubleOrNull() != null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Log it")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDeleteEntry(
    entry: LogEntry,
    categoryName: String,
    onDelete: () -> Unit
) {
    val dismissState = rememberDismissState(
        confirmValueChange = { value ->
            if (value == DismissValue.DismissedToStart) {
                onDelete()
                true
            } else {
                false
            }
        }
    )

    val bgColor by animateColorAsState(
        targetValue = when (dismissState.currentValue) {
            DismissValue.DismissedToStart -> MaterialTheme.colorScheme.errorContainer
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        label = "swipe-bg"
    )

    SwipeToDismiss(
        state = dismissState,
        directions = setOf(DismissDirection.EndToStart),
        background = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bgColor)
                    .padding(end = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete entry",
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        },
        dismissContent = {
            LogEntryRow(entry = entry, categoryName = categoryName)
        }
    )
}

@Composable
private fun LogEntryRow(
    entry: LogEntry,
    categoryName: String
) {
    ListItem(
        headlineContent = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = categoryName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "·",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatValue(entry.value, entry.unit),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        },
        supportingContent = entry.note?.takeIf { it.isNotBlank() }?.let {
            { Text(it, style = MaterialTheme.typography.bodySmall) }
        },
        trailingContent = {
            Text(
                text = formatTimestamp(entry.timestamp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    )
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "No entries yet",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Enter a value below to log your first stat",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ── Helpers ───────────────────────────────────────────────────────────────────

private fun formatValue(value: Double, unit: String): String {
    val formatted = if (value == value.toLong().toDouble()) {
        value.toLong().toString()
    } else {
        "%.2f".format(value).trimEnd('0').trimEnd('.')
    }
    return if (unit.isBlank()) formatted else "$formatted $unit"
}

private fun formatTimestamp(epochMillis: Long): String {
    val now = Calendar.getInstance()
    val entryDay = Calendar.getInstance().also { it.timeInMillis = epochMillis }

    val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    val dateFormat = SimpleDateFormat("MMM d", Locale.getDefault())

    return when {
        isSameDay(now, entryDay) -> "Today ${timeFormat.format(Date(epochMillis))}"
        isYesterday(now, entryDay) -> "Yesterday ${timeFormat.format(Date(epochMillis))}"
        else -> "${dateFormat.format(Date(epochMillis))} ${timeFormat.format(Date(epochMillis))}"
    }
}

private fun isSameDay(a: Calendar, b: Calendar): Boolean =
    a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

private fun isYesterday(today: Calendar, other: Calendar): Boolean {
    val yesterday = Calendar.getInstance().also {
        it.timeInMillis = today.timeInMillis
        it.add(Calendar.DAY_OF_YEAR, -1)
    }
    return isSameDay(yesterday, other)
}

/**
 * Maps a Material icon name string to a single-char emoji fallback for display.
 * A full implementation would use actual Material icon vector assets; this gives
 * readable chip labels without requiring icon name→ImageVector mapping.
 */
private fun String.toEmojiOrInitial(): String = when (this) {
    "favorite" -> "❤️"
    "attach_money" -> "💰"
    "bedtime" -> "🌙"
    "screen_portrait" -> "📱"
    "sentiment_satisfied" -> "😊"
    "book" -> "📖"
    "local_drink" -> "💧"
    "directions_walk" -> "🚶"
    else -> this.firstOrNull()?.uppercaseChar()?.toString() ?: "•"
}
