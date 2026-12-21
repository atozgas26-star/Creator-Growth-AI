package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.core.AppLanguage
import com.example.core.LocalAppStrings
import com.example.data.model.SupportRequest
import com.example.data.model.UserProfile
import com.example.ui.auth.signOutUser
import com.example.ui.components.YouTubeConnectionBottomSheet
import com.example.ui.viewmodel.CreatorViewModel
import com.example.worker.CreatorReminderWorker

@Composable
fun SettingsScreen(
    viewModel: CreatorViewModel,
    profile: UserProfile?,
    supportRequests: List<SupportRequest>,
    availableChannels: List<Pair<String, String>>,
    isAdminVerified: Boolean,
    onOpenNotifications: () -> Unit,
    onOpenAdminCenter: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }

    var showConnectSheet by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) CreatorReminderWorker.scheduleDailyReminder(context)
        }
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Account Profile Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(profile?.displayName ?: "Creator Account", style = MaterialTheme.typography.titleLarge)
                    Text(profile?.email ?: "Signed in with Google", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "Plan: ${profile?.planTier ?: "FREE"} · Fair-Use AI Calls: ${profile?.aiCallsToday ?: 0}/${profile?.aiQuotaDailyLimit ?: 50} today",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Subscription & Business Model Transparency
        item {
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Plan & Fair-Use Policy", style = MaterialTheme.typography.titleMedium)
                    Text("• Active Plan: Free (No ads, no forced subscription, full core analytics & planning).", style = MaterialTheme.typography.bodySmall)
                    Text("• Future Optional Tiers: Creator Pro & Creator Premium (payments disabled in public APK until authorized).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // YouTube Connection Card
        item {
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("YouTube OAuth Connection", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Status: ${profile?.youtubeConnectionStatus ?: "DISCONNECTED"} ${profile?.connectedChannelTitle?.let { "($it)" } ?: ""}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = { showConnectSheet = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Manage YouTube Connection")
                    }
                }
            }
        }

        // Language Switcher (All 10 Languages)
        item {
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.language, style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AppLanguage.entries) { lang ->
                            FilterChip(
                                selected = (profile?.languageCode ?: "en").equals(lang.code, ignoreCase = true),
                                onClick = { viewModel.setLanguage(lang.code) },
                                label = { Text(lang.nativeName, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }

        // Appearance (Light / Dark / System)
        item {
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.theme, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("SYSTEM" to "System", "LIGHT" to "Light", "DARK" to "Dark").forEach { (key, label) ->
                            FilterChip(
                                selected = (profile?.darkModePreference ?: "SYSTEM") == key,
                                onClick = { viewModel.setThemeMode(key) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        // Notifications Config
        item {
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.notifications, style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(onClick = onOpenNotifications, modifier = Modifier.height(48.dp)) {
                            Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Inbox")
                        }
                    }
                    NotifToggle("Publishing Reminders", profile?.notifyPublishReminders ?: true) {
                        viewModel.updateNotificationPref("notifyPublishReminders", it)
                    }
                    NotifToggle("Daily Content Ideas", profile?.notifyDailyIdeas ?: true) {
                        viewModel.updateNotificationPref("notifyDailyIdeas", it)
                    }
                    NotifToggle("Weekly Performance Reports", profile?.notifyWeeklyReport ?: true) {
                        viewModel.updateNotificationPref("notifyWeeklyReport", it)
                    }
                    NotifToggle("Subscriber & Watch-Hour Milestones", profile?.notifyMilestones ?: true) {
                        viewModel.updateNotificationPref("notifyMilestones", it)
                    }
                    NotifToggle("API Connection Warnings", profile?.notifyApiWarnings ?: true) {
                        viewModel.updateNotificationPref("notifyApiWarnings", it)
                    }
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                CreatorReminderWorker.scheduleDailyReminder(context)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Enable Device Push Reminders")
                    }
                }
            }
        }

        // Support & Legal Disclosures
        item {
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${strings.support} & Privacy", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(
                        onClick = { showSupportDialog = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Contact Support (${supportRequests.size} tickets)")
                    }
                    OutlinedButton(
                        onClick = { showPrivacyDialog = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Privacy Policy, Terms & Data Retention")
                    }
                    supportRequests.take(3).forEach { ticket ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp).fillMaxWidth()) {
                                Text("${ticket.subject} · ${ticket.status}", style = MaterialTheme.typography.labelMedium)
                                if (!ticket.adminReply.isNullOrBlank()) {
                                    Text("Reply: ${ticket.adminReply}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Server-Authorized Admin Control Center Entry (ONLY visible when server verifies admin role)
        if (isAdminVerified) {
            item {
                Button(
                    onClick = onOpenAdminCenter,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_center_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.adminCenter)
                }
            }
        }

        // Sign Out & Account Deletion
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { signOutUser(credentialManager, scope) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.signOut)
                }
                TextButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delete_account_button")
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.deleteAccount, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (showConnectSheet) {
        YouTubeConnectionBottomSheet(
            currentStatus = profile?.youtubeConnectionStatus ?: "DISCONNECTED",
            connectedTitle = profile?.connectedChannelTitle,
            availableChannels = availableChannels,
            onDismiss = { showConnectSheet = false },
            onConnectOAuth = { viewModel.connectYouTubeOAuth(context) },
            onConnectTestChannel = { viewModel.connectDesignatedTestChannel() },
            onDisconnectRevoke = { viewModel.disconnectAndRevokeYouTube() },
            onSwitchChannel = { viewModel.switchConnectedChannel(it) },
            connectedChannelId = profile?.connectedChannelId
        )
    }

    if (showSupportDialog) {
        var subject by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSupportDialog = false },
            title = { Text("Submit Support Request") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") })
                    OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Message") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (subject.isNotBlank() && message.isNotBlank()) {
                        viewModel.submitSupportRequest(subject, message)
                        showSupportDialog = false
                    }
                }) { Text("Submit") }
            },
            dismissButton = {
                TextButton(onClick = { showSupportDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Account & All Data?") },
            text = {
                Text("This permanently revokes YouTube tokens and deletes your profile, channel metrics, AI history, calendar, thumbnails, and notifications from Firestore and local Room storage.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteAccountAndAllData {}
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Permanently") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy & Compliance Summary") },
            text = {
                Text(
                    "• Read-only YouTube scopes only (youtube.readonly, yt-analytics.readonly).\n" +
                        "• Tenant isolation enforced by Firestore security rules.\n" +
                        "• YouTube data is never used to train external AI models.\n" +
                        "• Contact support anytime via Settings > Contact Support."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun NotifToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
