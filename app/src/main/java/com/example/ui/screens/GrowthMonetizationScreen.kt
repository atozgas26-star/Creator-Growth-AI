package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.core.MonetizationProgram
import com.example.core.SUPPORTED_COUNTRIES
import com.example.core.UiState
import com.example.data.model.ChannelMetrics
import com.example.data.model.UserProfile
import com.example.data.model.YouTubeVideoSummary
import com.example.ui.components.ProgressMilestoneBar
import com.example.ui.components.QrCodeCard
import com.example.ui.viewmodel.CreatorViewModel

@Composable
fun GrowthMonetizationScreen(
    viewModel: CreatorViewModel,
    profile: UserProfile?,
    metrics: ChannelMetrics?,
    topicDiscoveryState: UiState<List<YouTubeVideoSummary>>
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var sectionIndex by remember { mutableIntStateOf(0) } // 0 = Monetization, 1 = Organic Discovery

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = sectionIndex == 0,
                    onClick = { sectionIndex = 0 },
                    label = { Text("Monetization Center") }
                )
                FilterChip(
                    selected = sectionIndex == 1,
                    onClick = { sectionIndex = 1 },
                    label = { Text("Organic Discovery") }
                )
            }
        }

        if (sectionIndex == 0) {
            item {
                MonetizationCenterContent(
                    metrics = metrics,
                    onUpdateConfig = { country, prog, status ->
                        viewModel.updateMonetizationSettings(country, prog, status)
                    },
                    onOpenYouTubeStudio = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://studio.youtube.com/channel/UC/monetization"))
                        runCatching { context.startActivity(intent) }
                    }
                )
            }
        } else {
            item {
                OrganicDiscoveryContent(
                    profile = profile,
                    metrics = metrics,
                    topicDiscoveryState = topicDiscoveryState,
                    onSearchTopics = { q -> viewModel.searchPublicTopics(q) }
                )
            }
        }
    }
}

@Composable
private fun MonetizationCenterContent(
    metrics: ChannelMetrics?,
    onUpdateConfig: (String, String, String) -> Unit,
    onOpenYouTubeStudio: () -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedCountry by remember(metrics?.monetizationCountry) {
        mutableStateOf(metrics?.monetizationCountry ?: "US")
    }
    var selectedProgram by remember(metrics?.monetizationProgram) {
        mutableStateOf(
            MonetizationProgram.entries.firstOrNull { it.code == metrics?.monetizationProgram }
                ?: MonetizationProgram.FULL_ADS_YPP
        )
    }
    var selectedYppStatus by remember(metrics?.yppApplicationStatus) {
        mutableStateOf(metrics?.yppApplicationStatus ?: "TRACKING")
    }

    val subs = metrics?.subscribers ?: 0L
    val watchHrs = metrics?.watchHours365d
    val shortsViews = metrics?.shortsViews90d
    val sourceInfo = if (metrics != null) "${metrics.dataSource} · ${metrics.reportingPeriod}" else "No channel connected"

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("YouTube Monetization Center", style = MaterialTheme.typography.titleLarge)

        // Mandatory Legal Disclaimer Banner
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(strings.monetizationDisclaimer, style = MaterialTheme.typography.titleSmall)
                Text(
                    "Requirements vary by country and YPP tier. Numerical progress here is an estimate; YouTube Studio Earn is the authoritative eligibility screen.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        // Country & Program Selector
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Country / Region Threshold", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SUPPORTED_COUNTRIES) { country ->
                        FilterChip(
                            selected = selectedCountry == country.code,
                            onClick = {
                                selectedCountry = country.code
                                onUpdateConfig(country.code, selectedProgram.code, selectedYppStatus)
                            },
                            label = { Text(country.displayName, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                val countryNote = SUPPORTED_COUNTRIES.firstOrNull { it.code == selectedCountry }?.notes.orEmpty()
                Text(countryNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Text("Program Tier", style = MaterialTheme.typography.titleSmall)
                MonetizationProgram.entries.forEach { prog ->
                    FilterChip(
                        selected = selectedProgram == prog,
                        onClick = {
                            selectedProgram = prog
                            onUpdateConfig(selectedCountry, prog.code, selectedYppStatus)
                        },
                        label = { Text(prog.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
                Text(
                    text = "Rolling Eligibility Criteria: ${selectedProgram.rollingDescription}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Progress Bars
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ProgressMilestoneBar(
                    title = "Subscribers Target",
                    currentLabel = if (metrics != null) subs.toString() else strings.notAvailable,
                    targetLabel = selectedProgram.subscriberTarget.toString(),
                    progress = subs.toFloat() / selectedProgram.subscriberTarget,
                    sourceLabel = sourceInfo
                )
                ProgressMilestoneBar(
                    title = "Qualified Public Watch Hours (365-day rolling)",
                    currentLabel = watchHrs?.let { String.format("%.0f hrs", it) } ?: strings.notAvailable,
                    targetLabel = "${selectedProgram.watchHoursTarget.toInt()} hrs",
                    progress = ((watchHrs ?: 0.0) / selectedProgram.watchHoursTarget).toFloat(),
                    sourceLabel = sourceInfo
                )
                ProgressMilestoneBar(
                    title = "Qualified Public Shorts Views (90-day rolling)",
                    currentLabel = shortsViews?.toString() ?: strings.notAvailable,
                    targetLabel = selectedProgram.shortsViewsTarget.toString(),
                    progress = ((shortsViews ?: 0L).toFloat() / selectedProgram.shortsViewsTarget),
                    sourceLabel = sourceInfo
                )
            }
        }

        // YPP Application Status & Checklist
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("YPP Application Status & Checklist", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("NOT_STARTED", "TRACKING", "APPLIED", "APPROVED")) { st ->
                        FilterChip(
                            selected = selectedYppStatus == st,
                            onClick = {
                                selectedYppStatus = st
                                onUpdateConfig(selectedCountry, selectedProgram.code, st)
                            },
                            label = { Text(st.replace('_', ' '), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                listOf(
                    "Follow YouTube Channel Monetization Policies & Community Guidelines",
                    "Enable 2-Step Verification on your Google Account",
                    "Ensure no active Community Guidelines strikes",
                    "Verify final eligibility inside YouTube Studio > Earn",
                    "Set up an active Google AdSense account when invited"
                ).forEach { step ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Text(step, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Button(
                    onClick = onOpenYouTubeStudio,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open YouTube Studio Earn")
                }
            }
        }
    }
}

@Composable
private fun OrganicDiscoveryContent(
    profile: UserProfile?,
    metrics: ChannelMetrics?,
    topicDiscoveryState: UiState<List<YouTubeVideoSummary>>,
    onSearchTopics: (String) -> Unit
) {
    val context = LocalContext.current
    val handleOrId = metrics?.channelHandle?.takeIf { it.isNotBlank() }
        ?: profile?.connectedChannelHandle?.takeIf { it.isNotBlank() }
        ?: metrics?.channelId
    val channelUrl = if (!handleOrId.isNullOrBlank()) {
        if (handleOrId.startsWith("@")) "https://youtube.com/$handleOrId"
        else "https://youtube.com/channel/$handleOrId"
    } else {
        "https://youtube.com/"
    }

    var videoLinkInput by remember { mutableStateOf("") }
    var promoText by remember { mutableStateOf("Check out my latest creative tutorial on YouTube! Watch & share feedback:") }
    var topicQuery by remember { mutableStateOf("") }

    fun shareText(targetPackage: String?, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            if (targetPackage != null) setPackage(targetPackage)
        }
        val launched = runCatching { context.startActivity(intent) }.isSuccess
        if (!launched) {
            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }, "Share via"))
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Organic Audience Discovery", style = MaterialTheme.typography.titleLarge)
        Text(
            "Compliant sharing, QR discovery, collaboration & playlist promotion. No subscriber exchanges, forced subscriptions, or paid engagement.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // QR Code Generator
        QrCodeCard(
            url = if (videoLinkInput.isNotBlank()) videoLinkInput else channelUrl,
            caption = "Scan to visit ${metrics?.channelTitle ?: "YouTube Channel"}"
        )

        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Share Channel, Video & Playlist", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = videoLinkInput,
                    onValueChange = { videoLinkInput = it },
                    label = { Text("Video or Playlist Link (Optional)") },
                    placeholder = { Text(channelUrl) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = promoText,
                    onValueChange = { promoText = it },
                    label = { Text("Custom Promotional Message") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                val fullShareMessage = "$promoText\n${if (videoLinkInput.isNotBlank()) videoLinkInput else channelUrl}"
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { shareText("com.whatsapp", fullShareMessage) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("WhatsApp") }
                    OutlinedButton(
                        onClick = { shareText("com.instagram.android", fullShareMessage) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Instagram") }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { shareText("com.facebook.katana", fullShareMessage) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Facebook") }
                    OutlinedButton(
                        onClick = { shareText(null, fullShareMessage) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("More")
                    }
                }
            }
        }

        // Community & Collaboration Ideas
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Community & Collaboration Ideas", style = MaterialTheme.typography.titleSmall)
                Text("• Group related videos into bingeable Playlists with clear step-by-step titles.", style = MaterialTheme.typography.bodySmall)
                Text("• Pin a thoughtful question in your comments to spark genuine viewer replies.", style = MaterialTheme.typography.bodySmall)
                Text("• Partner with peer creators of similar size for a dual-part tutorial or shout-out series.", style = MaterialTheme.typography.bodySmall)
            }
        }

        // Official Public YouTube Topic Discovery
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Discover Public Topics (YouTube Data API v3)", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = topicQuery,
                        onValueChange = { topicQuery = it },
                        label = { Text("Search niche keywords") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Button(
                        onClick = { onSearchTopics(topicQuery) },
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Search YouTube Topics")
                    }
                }
                when (topicDiscoveryState) {
                    is UiState.Loading -> CircularProgressIndicator(Modifier.size(22.dp))
                    is UiState.Error -> Text(topicDiscoveryState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    is UiState.Success -> {
                        topicDiscoveryState.data.take(6).forEach { item ->
                            Text("• ${item.title} (${item.source})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    else -> {}
                }
            }
        }
    }
}
