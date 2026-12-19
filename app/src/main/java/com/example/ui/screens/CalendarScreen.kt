package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.ChannelCategory
import com.example.data.model.CalendarItem
import com.example.data.model.OfflineDraftEntity
import com.example.ui.viewmodel.CreatorViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CalendarScreen(
    viewModel: CreatorViewModel,
    calendarItems: List<CalendarItem>,
    offlineDrafts: List<OfflineDraftEntity>
) {
    var viewMode by remember { mutableStateOf("ALL") } // ALL, DAILY, WEEKLY, MONTHLY, OFFLINE
    var showAddDialog by remember { mutableStateOf(false) }
    var show30DayDialog by remember { mutableStateOf(false) }

    val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val filteredItems = remember(calendarItems, viewMode, todayStr) {
        when (viewMode) {
            "DAILY" -> calendarItems.filter { it.scheduledDate == todayStr }
            "WEEKLY" -> calendarItems.take(7)
            "MONTHLY" -> calendarItems.take(30)
            else -> calendarItems
        }
    }

    val publishedCount = calendarItems.count { it.status == "PUBLISHED" || it.completed }
    val draftCount = calendarItems.count { !it.completed && it.status != "PUBLISHED" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Content Calendar & Planner", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Plan drafts, track published uploads, and manage offline Room drafts. Videos are never published without explicit authorization.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Performance Review Summary
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Published / Done", style = MaterialTheme.typography.labelMedium)
                        Text("$publishedCount", style = MaterialTheme.typography.titleLarge)
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Drafts / Planned", style = MaterialTheme.typography.labelMedium)
                        Text("$draftCount", style = MaterialTheme.typography.titleLarge)
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Offline Drafts", style = MaterialTheme.typography.labelMedium)
                        Text("${offlineDrafts.size}", style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }

        // Action Buttons
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("add_calendar_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("New Plan")
                }
                OutlinedButton(
                    onClick = { show30DayDialog = true },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("30-Day Strategy")
                }
            }
        }

        // Filter Chips
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ALL" to "All", "DAILY" to "Daily", "WEEKLY" to "Weekly", "MONTHLY" to "Monthly", "OFFLINE" to "Offline (${offlineDrafts.size})").forEach { (key, label) ->
                    FilterChip(
                        selected = viewMode == key,
                        onClick = { viewMode = key },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        if (viewMode == "OFFLINE") {
            if (offlineDrafts.isEmpty()) {
                item {
                    Text("No local Room offline drafts saved.", style = MaterialTheme.typography.bodySmall)
                }
            } else {
                items(offlineDrafts, key = { it.localId }) { draft ->
                    Card(shape = RoundedCornerShape(16.dp)) {
                        Row(
                            modifier = Modifier.padding(14.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(draft.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${draft.format} · ${draft.scheduledDate} ${draft.scheduledTime} · ${if (draft.syncedToCloud) "Synced" else "Local Only"}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (!draft.syncedToCloud) {
                                IconButton(onClick = { viewModel.syncOfflineDraftToCloud(draft) }) {
                                    Icon(Icons.Default.CloudUpload, contentDescription = "Sync to Cloud")
                                }
                            }
                            IconButton(onClick = { viewModel.deleteOfflineDraft(draft) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Draft")
                            }
                        }
                    }
                }
            }
        } else {
            if (filteredItems.isEmpty()) {
                item {
                    Text(
                        "Your content calendar is ready. Tap 'New Plan' or '30-Day Strategy' to schedule videos and Shorts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(filteredItems, key = { it.id }) { item ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = item.completed,
                                onCheckedChange = { viewModel.toggleCalendarCompleted(item) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${item.scheduledDate} ${item.scheduledTime ?: ""} · ${item.format} · ${item.status}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!item.notes.isNullOrBlank()) {
                                    Text(item.notes, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            IconButton(onClick = { viewModel.deleteCalendarItem(item.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove Item")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var format by remember { mutableStateOf("LONG_FORM") }
        var date by remember { mutableStateOf(todayStr) }
        var time by remember { mutableStateOf("17:00") }
        var notes by remember { mutableStateOf("") }
        var playlist by remember { mutableStateOf("") }
        var saveOfflineOnly by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Schedule Content Item") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Video Title *") })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("LONG_FORM", "SHORTS", "COMMUNITY").forEach { fmt ->
                            FilterChip(
                                selected = format == fmt,
                                onClick = { format = fmt },
                                label = { Text(fmt, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date (YYYY-MM-DD)") })
                    OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Preferred Time") })
                    OutlinedTextField(value = playlist, onValueChange = { playlist = it }, label = { Text("Playlist (Optional)") })
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Script / Notes") })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = saveOfflineOnly, onCheckedChange = { saveOfflineOnly = it })
                        Text("Save as Offline Room Draft", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            if (saveOfflineOnly) {
                                viewModel.saveOfflineDraft(title, format, date, time, notes, playlist)
                            } else {
                                viewModel.addCalendarItem(title, format, date, time, notes, playlist)
                            }
                            showAddDialog = false
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (show30DayDialog) {
        var videosPerWeek by remember { mutableIntStateOf(2) }
        var shortsPerWeek by remember { mutableIntStateOf(3) }
        var preferredTime by remember { mutableStateOf("18:00") }
        var category by remember { mutableStateOf(ChannelCategory.DRAWING_PAINTING) }

        AlertDialog(
            onDismissRequest = { show30DayDialog = false },
            title = { Text("30-Day Strategy Generator") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Long-Form Videos / Week: $videosPerWeek", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1, 2, 3).forEach { n ->
                            FilterChip(selected = videosPerWeek == n, onClick = { videosPerWeek = n }, label = { Text("$n") })
                        }
                    }
                    Text("Shorts / Week: $shortsPerWeek", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1, 3, 5).forEach { n ->
                            FilterChip(selected = shortsPerWeek == n, onClick = { shortsPerWeek = n }, label = { Text("$n") })
                        }
                    }
                    OutlinedTextField(value = preferredTime, onValueChange = { preferredTime = it }, label = { Text("Preferred Publishing Time") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.generate30DayPlan(videosPerWeek, shortsPerWeek, preferredTime, category)
                        show30DayDialog = false
                    }
                ) { Text("Generate 30 Days") }
            },
            dismissButton = {
                TextButton(onClick = { show30DayDialog = false }) { Text("Cancel") }
            }
        )
    }
}
