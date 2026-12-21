package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.ChannelCategory
import com.example.core.LocalAppStrings
import com.example.core.MonetizationProgram
import com.example.core.UiState
import com.example.data.model.Announcement
import com.example.data.model.ChannelMetrics
import com.example.data.model.LiveYouTubeChannelData
import com.example.data.model.UserProfile
import com.example.ui.components.MetricCard
import com.example.ui.components.ProgressMilestoneBar
import com.example.ui.components.YouTubeConnectionBottomSheet
import com.example.ui.viewmodel.CreatorViewModel

@Composable
fun DashboardScreen(
    viewModel: CreatorViewModel,
    profile: UserProfile?,
    metricsList: List<ChannelMetrics>,
    liveData: LiveYouTubeChannelData?,
    youTubeSyncState: UiState<String>,
    analystState: UiState<String>,
    announcements: List<Announcement>,
    availableChannels: List<Pair<String, String>>,
    onNavigateToAi: () -> Unit,
    onNavigateToMonetization: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var showConnectSheet by remember { mutableStateOf(false) }

    val primaryMetrics = remember(profile, metricsList) {
        CreatorViewModel.resolveActiveChannelMetrics(profile, metricsList)
    }
    val activeLiveData = remember(liveData, primaryMetrics) {
        liveData?.takeIf { it.channelId == primaryMetrics?.channelId }
    }
    val isConnected = profile?.youtubeConnectionStatus != null && profile.youtubeConnectionStatus != "DISCONNECTED"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Active Announcements Banner
        val topAnnouncement = announcements.firstOrNull { it.activeFlag }
        if (topAnnouncement != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp).fillMaxWidth()) {
                        Text(topAnnouncement.title, style = MaterialTheme.typography.titleSmall)
                        Text(topAnnouncement.body, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Connected Channel Header / Empty State
        item {
            if (!isConnected || primaryMetrics == null) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_connect_youtube),
                            contentDescription = "Connect YouTube Channel",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Text(
                            text = "Connect Your YouTube Channel",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Authorize read-only YouTube Data & Analytics APIs to view authentic subscribers, watch hours, Shorts performance, and AI recommendations. No fake metrics are ever generated.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { showConnectSheet = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("connect_youtube_button")
                        ) {
                            Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.connectYouTube)
                        }
                    }
                }
            } else {
                // Connected Channel Gradient Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val avatar = profile.connectedChannelAvatarUrl
                            if (!avatar.isNullOrBlank()) {
                                AsyncImage(
                                    model = avatar,
                                    contentDescription = primaryMetrics.channelTitle,
                                    modifier = Modifier.size(52.dp).clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Surface(
                                    color = Color.White.copy(alpha = 0.2f),
                                    shape = CircleShape,
                                    modifier = Modifier.size(52.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = primaryMetrics.channelTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${primaryMetrics.channelHandle ?: primaryMetrics.channelId} · ${profile.youtubeConnectionStatus}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }

                        if (primaryMetrics.madeForKidsChecked) {
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.ChildCare, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Text(
                                        "Made for Kids channel flag active (COPPA restrictions respected)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { viewModel.refreshYouTubeAnalytics(context) },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("refresh_analytics_button")
                            ) {
                                if (youTubeSyncState is UiState.Loading) {
                                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(strings.refreshAnalytics)
                            }
                            OutlinedButton(
                                onClick = { showConnectSheet = true },
                                modifier = Modifier.height(48.dp),
                                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                            ) {
                                Text("Manage")
                            }
                        }

                        Text(
                            text = "${strings.lastSynced}: ${primaryMetrics.syncedAtText ?: strings.notAvailable} · Source: ${primaryMetrics.dataSource}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // API Error & Retry State
        if (youTubeSyncState is UiState.Error || !profile?.youtubeSyncError.isNullOrBlank()) {
            val errMsg = (youTubeSyncState as? UiState.Error)?.message ?: profile?.youtubeSyncError.orEmpty()
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Text(
                            text = errMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                        TextButtonRetry(onClick = { viewModel.refreshYouTubeAnalytics(context) })
                    }
                }
            }
        }

        // Core Analytics Grid
        if (primaryMetrics != null) {
            val src = primaryMetrics.dataSource
            val period = primaryMetrics.reportingPeriod

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricCard(
                        label = strings.subscribers,
                        value = primaryMetrics.subscribers.toString(),
                        source = src,
                        period = period,
                        icon = Icons.Default.People,
                        accentSubtext = primaryMetrics.subscriberDelta30d?.let { delta ->
                            if (delta >= 0) "+$delta (30d)" else "$delta (30d)"
                        },
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        label = strings.watchHours,
                        value = primaryMetrics.watchHours365d?.let { "${it.toInt()} hrs" },
                        source = src,
                        period = "365d rolling",
                        icon = Icons.Default.Schedule,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricCard(
                        label = strings.shortsViews,
                        value = primaryMetrics.shortsViews90d?.toString(),
                        source = src,
                        period = "90d rolling",
                        icon = Icons.Default.Movie,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        label = strings.dailyViews,
                        value = primaryMetrics.dailyViews?.toString(),
                        source = src,
                        period = "24h window",
                        icon = Icons.Default.Visibility,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricCard(
                        label = strings.weeklyViews,
                        value = primaryMetrics.weeklyViews?.toString(),
                        source = src,
                        period = "7d rolling",
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        label = strings.monthlyViews,
                        value = primaryMetrics.monthlyViews?.toString(),
                        source = src,
                        period = "30d rolling",
                        icon = Icons.Default.CalendarMonth,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Shorts vs Long-Form & Retention
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricCard(
                        label = "Avg Retention",
                        value = primaryMetrics.avgRetentionPercent?.let { String.format("%.1f%%", it) },
                        source = src,
                        period = period,
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        label = "Shorts Share / Traffic",
                        value = primaryMetrics.shortsPercent?.let { String.format("%.0f%% Shorts", it) }
                            ?: activeLiveData?.topTrafficSource,
                        source = src,
                        period = period,
                        icon = Icons.Default.Movie,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Monetization Progress Snapshot
            item {
                val program = MonetizationProgram.entries.firstOrNull { it.code == primaryMetrics.monetizationProgram }
                    ?: MonetizationProgram.FULL_ADS_YPP
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.monetizationProgress, style = MaterialTheme.typography.titleMedium)
                            OutlinedButton(onClick = onNavigateToMonetization, modifier = Modifier.height(48.dp)) {
                                Text("Details")
                            }
                        }
                        ProgressMilestoneBar(
                            title = strings.subscribers,
                            currentLabel = primaryMetrics.subscribers.toString(),
                            targetLabel = program.subscriberTarget.toString(),
                            progress = primaryMetrics.subscribers.toFloat() / program.subscriberTarget,
                            sourceLabel = "${primaryMetrics.dataSource} · ${primaryMetrics.reportingPeriod}"
                        )
                        ProgressMilestoneBar(
                            title = strings.watchHours,
                            currentLabel = primaryMetrics.watchHours365d?.toInt()?.toString() ?: strings.notAvailable,
                            targetLabel = "${program.watchHoursTarget.toInt()} hrs",
                            progress = ((primaryMetrics.watchHours365d ?: 0.0) / program.watchHoursTarget).toFloat(),
                            sourceLabel = "365-day rolling public watch hours"
                        )
                        Text(
                            text = strings.monetizationDisclaimer,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // AI Channel Analyst Quick Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("AI Channel Analyst", style = MaterialTheme.typography.titleMedium)
                    }
                    when (analystState) {
                        is UiState.Loading -> {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Analyzing real channel performance...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is UiState.Success -> {
                            Text(
                                text = analystState.data.take(450) + if (analystState.data.length > 450) "..." else "",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        is UiState.Error -> {
                            Text(analystState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        else -> {
                            Text(
                                "Run AI Channel Analyst on your real channel metrics to receive grounded content series & retention recommendations.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { viewModel.runChannelAnalysis(ChannelCategory.DRAWING_PAINTING) },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Analyze Channel")
                        }
                        OutlinedButton(
                            onClick = onNavigateToAi,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Open AI Studio")
                        }
                    }
                }
            }
        }

        // Top-Performing Videos (when live OAuth videos are available for the active channel)
        val videos = activeLiveData?.videos.orEmpty()
        if (videos.isNotEmpty()) {
            item {
                Text(strings.topVideos, style = MaterialTheme.typography.titleMedium)
            }
            items(videos.sortedByDescending { it.viewCount ?: 0L }.take(6)) { video ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!video.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = video.thumbnailUrl,
                                contentDescription = video.title,
                                modifier = Modifier.size(width = 96.dp, height = 54.dp).clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(video.title, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                            Text(
                                text = "Views: ${video.viewCount ?: strings.notAvailable} · ${if (video.isShort) "Short" else "Long-Form"} · ${video.publishedAt}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (video.madeForKids == true) {
                                Text(
                                    text = "Made for Kids · Restricted comments/ads",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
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
}

@Composable
private fun TextButtonRetry(onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.height(48.dp)) {
        Text("Retry")
    }
}
