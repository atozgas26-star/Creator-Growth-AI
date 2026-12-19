package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.model.Announcement
import com.example.data.model.AppConfig
import com.example.data.model.SupportRequest
import com.example.data.model.UserNotification
import com.example.data.model.UserProfile
import com.example.ui.viewmodel.CreatorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    viewModel: CreatorViewModel,
    notifications: List<UserNotification>,
    announcements: List<Announcement>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Notification Center") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedButton(
                    onClick = { viewModel.createSampleMilestoneCheck() },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Generate Progress Snapshot Notification")
                }
            }

            if (announcements.isNotEmpty()) {
                item { Text("System Announcements", style = MaterialTheme.typography.titleMedium) }
                items(announcements) { ann ->
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp).fillMaxWidth()) {
                            Text("${ann.title} (${ann.severity})", style = MaterialTheme.typography.titleSmall)
                            Text(ann.body, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item { Text("Your Creator Alerts", style = MaterialTheme.typography.titleMedium) }
            if (notifications.isEmpty()) {
                item {
                    Text(
                        "No notifications yet. Publishing reminders, milestone alerts, and API warnings appear here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(notifications, key = { it.id }) { notif ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (notif.readFlag) MaterialTheme.colorScheme.surface
                            else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${notif.title} · ${notif.type}", style = MaterialTheme.typography.titleSmall)
                                Text(notif.body, style = MaterialTheme.typography.bodySmall)
                            }
                            if (!notif.readFlag) {
                                OutlinedButton(
                                    onClick = { viewModel.markNotificationRead(notif.id) },
                                    modifier = Modifier.height(48.dp)
                                ) { Text("Read") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminControlScreen(
    viewModel: CreatorViewModel,
    appConfig: AppConfig?,
    adminUsersState: UiState<List<UserProfile>>,
    adminTicketsState: UiState<List<SupportRequest>>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    LaunchedEffect(Unit) {
        viewModel.loadAdminData()
    }

    var annTitle by remember { mutableStateOf("") }
    var annBody by remember { mutableStateOf("") }
    var annSeverity by remember { mutableStateOf("INFO") }

    var maintenanceMode by remember(appConfig) { mutableStateOf(appConfig?.maintenanceMode ?: false) }
    var minVersion by remember(appConfig) { mutableStateOf(appConfig?.minSupportedVersion ?: "1.0") }
    var aiDailyLimit by remember(appConfig) { mutableStateOf((appConfig?.freeAiDailyLimit ?: 50).toString()) }
    var apiHealth by remember(appConfig) { mutableStateOf(appConfig?.apiHealthStatus ?: "HEALTHY") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin Control Center") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(14.dp)) {
                    Text(
                        "Protected by server-side Firestore admin rules. Private user YouTube OAuth tokens are never stored or accessible here.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Metrics Summary
            item {
                val users = (adminUsersState as? UiState.Success)?.data.orEmpty()
                val activeCount = users.count { !it.suspended }
                val totalAiToday = users.sumOf { it.aiCallsToday }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.weight(1f)) {
                        Column(Modifier.padding(12.dp)) {
                            Text("Registered Users", style = MaterialTheme.typography.labelSmall)
                            Text("${users.size}", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.weight(1f)) {
                        Column(Modifier.padding(12.dp)) {
                            Text("Active / AI Calls", style = MaterialTheme.typography.labelSmall)
                            Text("$activeCount / $totalAiToday", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }

            // App Config & Health
            item {
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("System Health & App Configuration", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Maintenance Mode", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = maintenanceMode, onCheckedChange = { maintenanceMode = it })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("HEALTHY", "DEGRADED", "MAINTENANCE").forEach { st ->
                                FilterChip(selected = apiHealth == st, onClick = { apiHealth = st }, label = { Text(st, style = MaterialTheme.typography.labelSmall) })
                            }
                        }
                        OutlinedTextField(value = minVersion, onValueChange = { minVersion = it }, label = { Text("Min Supported Version") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = aiDailyLimit, onValueChange = { aiDailyLimit = it }, label = { Text("Free AI Daily Limit") }, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = { viewModel.saveAppConfig(maintenanceMode, minVersion, aiDailyLimit.toIntOrNull() ?: 50, apiHealth) },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Save System Config") }
                    }
                }
            }

            // Publish Announcement
            item {
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Broadcast Announcement", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(value = annTitle, onValueChange = { annTitle = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = annBody, onValueChange = { annBody = it }, label = { Text("Message") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("INFO", "FEATURE", "MAINTENANCE").forEach { sev ->
                                FilterChip(selected = annSeverity == sev, onClick = { annSeverity = sev }, label = { Text(sev, style = MaterialTheme.typography.labelSmall) })
                            }
                        }
                        Button(
                            onClick = {
                                if (annTitle.isNotBlank() && annBody.isNotBlank()) {
                                    viewModel.publishAnnouncement(annTitle, annBody, annSeverity)
                                    annTitle = ""
                                    annBody = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Publish Announcement") }
                    }
                }
            }

            // Support Tickets Management
            item { Text("User Support Queue", style = MaterialTheme.typography.titleMedium) }
            when (adminTicketsState) {
                is UiState.Loading -> item { CircularProgressIndicator() }
                is UiState.Error -> item { Text(adminTicketsState.message, color = MaterialTheme.colorScheme.error) }
                is UiState.Success -> {
                    items(adminTicketsState.data, key = { it.id }) { ticket ->
                        var replyText by remember(ticket.id) { mutableStateOf(ticket.adminReply.orEmpty()) }
                        Card(shape = RoundedCornerShape(14.dp)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${ticket.subject} · ${ticket.status}", style = MaterialTheme.typography.titleSmall)
                                Text("${ticket.userEmail ?: ticket.userId}: ${ticket.message}", style = MaterialTheme.typography.bodySmall)
                                OutlinedTextField(value = replyText, onValueChange = { replyText = it }, label = { Text("Admin Reply") }, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { viewModel.replySupportTicket(ticket.id, "IN_PROGRESS", replyText) }, modifier = Modifier.height(48.dp)) { Text("In Progress") }
                                    Button(onClick = { viewModel.replySupportTicket(ticket.id, "RESOLVED", replyText) }, modifier = Modifier.height(48.dp)) { Text("Resolve") }
                                }
                            }
                        }
                    }
                }
                else -> {}
            }

            // User Account Moderation
            item { Text("Registered Creator Accounts", style = MaterialTheme.typography.titleMedium) }
            when (adminUsersState) {
                is UiState.Success -> {
                    items(adminUsersState.data, key = { it.userId }) { u ->
                        Card(shape = RoundedCornerShape(14.dp)) {
                            Row(
                                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(u.displayName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Status: ${if (u.suspended) "SUSPENDED" else "Active"} · AI Today: ${u.aiCallsToday} · YT: ${u.youtubeConnectionStatus}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = { viewModel.toggleUserSuspension(u.userId, !u.suspended) },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text(if (u.suspended) "Restore" else "Suspend")
                                }
                            }
                        }
                    }
                }
                else -> {}
            }
        }
    }
}
