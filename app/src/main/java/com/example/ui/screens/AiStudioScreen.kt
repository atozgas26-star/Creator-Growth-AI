package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.ChannelCategory
import com.example.core.LocalAppStrings
import com.example.core.UiState
import com.example.data.model.AiHistoryEntry
import com.example.data.model.LongFormPlanResult
import com.example.data.model.SavedThumbnail
import com.example.data.model.SeoAssistantResult
import com.example.data.model.ShortsPlanResult
import com.example.data.model.UserProfile
import com.example.data.model.VideoIdeasResult
import com.example.ui.components.CopyableBlock
import com.example.ui.components.TagChipsRow
import com.example.ui.viewmodel.CreatorViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiStudioScreen(
    viewModel: CreatorViewModel,
    profile: UserProfile?,
    ideasState: UiState<VideoIdeasResult>,
    seoState: UiState<SeoAssistantResult>,
    shortsState: UiState<ShortsPlanResult>,
    longFormState: UiState<LongFormPlanResult>,
    analystState: UiState<String>,
    thumbnailBitmapState: UiState<Bitmap>,
    savedThumbnails: List<SavedThumbnail>,
    aiHistory: List<AiHistoryEntry>
) {
    val strings = LocalAppStrings.current
    val tabs = listOf(
        strings.aiVideoIdeas,
        strings.aiSeoAssistant,
        strings.aiThumbnailStudio,
        strings.shortsAssistant,
        strings.longFormPlanner,
        strings.aiChannelAnalyst,
        strings.aiHistory
    )
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf(ChannelCategory.DRAWING_PAINTING) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Creator AI Studio", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Fair-use AI quota: ${profile?.aiCallsToday ?: 0}/${profile?.aiQuotaDailyLimit ?: 50} today (${profile?.planTier ?: "FREE"})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Studio Sub-navigation Tabs
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tabs.indices.toList()) { idx ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(tabs[idx]) },
                        modifier = Modifier.testTag("ai_tab_$idx")
                    )
                }
            }
        }

        // Category Selector (shared for Ideas, SEO, Shorts, Long-Form, Analyst)
        if (selectedTab in listOf(0, 1, 3, 4, 5)) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Channel Category (15 Supported Niches)", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ChannelCategory.entries) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> item { VideoIdeasTab(viewModel, selectedCategory, ideasState) }
            1 -> item { SeoAssistantTab(viewModel, selectedCategory, seoState) }
            2 -> item { AiThumbnailStudioTab(viewModel, thumbnailBitmapState, savedThumbnails) }
            3 -> item { ShortsAssistantTab(viewModel, selectedCategory, shortsState) }
            4 -> item { LongFormPlannerTab(viewModel, selectedCategory, longFormState) }
            5 -> item { ChannelAnalystTab(viewModel, selectedCategory, analystState) }
            6 -> {
                if (aiHistory.isEmpty()) {
                    item {
                        Text(
                            "No saved AI history yet. Generate video ideas, SEO packs, or scripts to store them privately in your account.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(aiHistory) { entry ->
                        CopyableBlock(
                            title = "${entry.toolType} · ${entry.category} (${entry.promptSummary})",
                            content = entry.resultContent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoIdeasTab(
    viewModel: CreatorViewModel,
    category: ChannelCategory,
    state: UiState<VideoIdeasResult>
) {
    var nicheFocus by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = nicheFocus,
            onValueChange = { nicheFocus = it },
            label = { Text("Focus Topic or Audience Goal (Optional)") },
            placeholder = { Text("e.g., Easy animal step-by-step drawings for toddlers") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = { viewModel.generateVideoIdeas(category, nicheFocus) },
            enabled = state !is UiState.Loading,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_ideas_button")
        ) {
            if (state is UiState.Loading) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
            else Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Generate 10 Tailored Video Ideas")
        }

        when (state) {
            is UiState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            is UiState.Success -> {
                Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), shape = RoundedCornerShape(14.dp)) {
                    Text(
                        text = state.data.personalizationNote,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                state.data.ideas.forEachIndexed { idx, idea ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${idx + 1}. ${idea.title}", style = MaterialTheme.typography.titleMedium)
                            Text(idea.description, style = MaterialTheme.typography.bodySmall)
                            Text("Audience: ${idea.targetAudience}", style = MaterialTheme.typography.labelMedium)
                            Text("Structure: ${idea.videoStructure}", style = MaterialTheme.typography.bodySmall)
                            Text("Intro Hook: ${idea.introHook}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            Text("Script Outline: ${idea.scriptOutline}", style = MaterialTheme.typography.bodySmall)
                            Text("Thumbnail Concept: ${idea.thumbnailConcept}", style = MaterialTheme.typography.bodySmall)
                            Text("Suggested Playlist: ${idea.suggestedPlaylist}", style = MaterialTheme.typography.labelSmall)
                            TagChipsRow(idea.keywords.take(5) + idea.hashtags.take(4))
                            OutlinedButton(
                                onClick = {
                                    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                                    viewModel.addCalendarItem(
                                        title = idea.title,
                                        format = "LONG_FORM",
                                        date = today,
                                        time = "18:00",
                                        notes = "Hook: ${idea.introHook}\nOutline: ${idea.scriptOutline}",
                                        playlist = idea.suggestedPlaylist
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Add to Content Calendar")
                            }
                        }
                    }
                }
            }
            else -> {}
        }
    }
}

@Composable
private fun SeoAssistantTab(
    viewModel: CreatorViewModel,
    category: ChannelCategory,
    state: UiState<SeoAssistantResult>
) {
    var topic by remember { mutableStateOf("") }
    var existingTitle by remember { mutableStateOf("") }
    var audience by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Video Topic *") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = existingTitle, onValueChange = { existingTitle = it }, label = { Text("Existing Title (Optional)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = audience, onValueChange = { audience = it }, label = { Text("Target Audience") }, modifier = Modifier.fillMaxWidth())
        Text(
            "Ethical SEO Note: Suggestions optimize clarity and search intent without guaranteeing rankings or viral outcomes.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(
            onClick = { viewModel.generateSeoPack(topic, existingTitle, category, audience) },
            enabled = state !is UiState.Loading,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_seo_button")
        ) {
            if (state is UiState.Loading) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
            Text("Generate SEO Pack")
        }

        when (state) {
            is UiState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            is UiState.Success -> {
                val d = state.data
                CopyableBlock("5 Title Suggestions", d.titleSuggestions.mapIndexed { i, t -> "${i + 1}. $t" }.joinToString("\n"))
                CopyableBlock("SEO-Friendly Description", d.seoDescription)
                CopyableBlock("Thumbnail Text", d.thumbnailText)
                CopyableBlock("Keywords", d.keywords.joinToString(", "))
                CopyableBlock("Hashtags", d.hashtags.joinToString(" "))
                CopyableBlock("Chapters", d.chapterSuggestions.joinToString("\n"))
                CopyableBlock("Playlists", d.playlistSuggestions.joinToString("\n"))
                CopyableBlock("Search Intent Analysis", d.searchIntentAnalysis)
            }
            else -> {}
        }
    }
}

@Composable
private fun ShortsAssistantTab(
    viewModel: CreatorViewModel,
    category: ChannelCategory,
    state: UiState<ShortsPlanResult>
) {
    var topic by remember { mutableStateOf("") }
    var durationSec by remember { mutableIntStateOf(30) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Shorts Topic *") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(15, 30, 60).forEach { sec ->
                FilterChip(
                    selected = durationSec == sec,
                    onClick = { durationSec = sec },
                    label = { Text("${sec}s Short") }
                )
            }
        }
        Button(
            onClick = { viewModel.generateShortsPlan(topic, category, durationSec) },
            enabled = state !is UiState.Loading,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            if (state is UiState.Loading) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
            Text("Create ${durationSec}s Shorts Script")
        }

        when (state) {
            is UiState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            is UiState.Success -> {
                val s = state.data
                CopyableBlock("Title & 3s Hook", "${s.title}\n\nHook: ${s.hook}")
                s.scenes.forEach { scene ->
                    CopyableBlock(
                        "Scene ${scene.timeRange}",
                        "Visual: ${scene.visual}\nVO: ${scene.voiceOver}\nCaption: ${scene.onScreenCaption}"
                    )
                }
                CopyableBlock("Full Voice-Over", s.fullVoiceOver)
                CopyableBlock("Description & Hashtags", "${s.description}\n\n${s.hashtags.joinToString(" ")}")
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Publishing Checklist", style = MaterialTheme.typography.titleSmall)
                        s.publishingChecklist.forEach { item ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text(item, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            else -> {}
        }
    }
}

@Composable
private fun LongFormPlannerTab(
    viewModel: CreatorViewModel,
    category: ChannelCategory,
    state: UiState<LongFormPlanResult>
) {
    var topic by remember { mutableStateOf("") }
    var minutes by remember { mutableIntStateOf(8) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Long-Form Video Topic *") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(5, 8, 12, 20).forEach { m ->
                FilterChip(
                    selected = minutes == m,
                    onClick = { minutes = m },
                    label = { Text("$m min") }
                )
            }
        }
        Button(
            onClick = { viewModel.generateLongFormPlan(topic, category, minutes) },
            enabled = state !is UiState.Loading,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            if (state is UiState.Loading) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
            Text("Plan Full Long-Form Video")
        }

        when (state) {
            is UiState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            is UiState.Success -> {
                val p = state.data
                CopyableBlock("SEO Title Options", p.seoTitles.joinToString("\n"))
                CopyableBlock("Introduction Script", p.introduction)
                p.chapters.forEach { ch ->
                    CopyableBlock("${ch.timestamp} · ${ch.heading}", "Scene: ${ch.sceneSuggestion}\n\n${ch.scriptSection}")
                }
                CopyableBlock("Educational Explanations & Voice-Over", "${p.educationalNotes}\n\n${p.voiceOverSummary}")
                CopyableBlock("Video Description & Playlist Plan", "${p.videoDescription}\n\nPlaylist: ${p.playlistPlan}")
            }
            else -> {}
        }
    }
}

@Composable
private fun ChannelAnalystTab(
    viewModel: CreatorViewModel,
    category: ChannelCategory,
    state: UiState<String>
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Analyzes your real connected channel metrics, top/low videos, consistency, and traffic sources without inventing statistics.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(
            onClick = { viewModel.runChannelAnalysis(category) },
            enabled = state !is UiState.Loading,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            if (state is UiState.Loading) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
            Text("Run AI Channel Analysis")
        }
        when (state) {
            is UiState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            is UiState.Success -> CopyableBlock("AI Channel Analyst Report", state.data)
            else -> {}
        }
    }
}
