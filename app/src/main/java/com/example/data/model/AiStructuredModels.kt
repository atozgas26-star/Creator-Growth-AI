package com.example.data.model

import kotlinx.serialization.Serializable

@Serializable
data class VideoIdeaItem(
    val title: String = "",
    val description: String = "",
    val targetAudience: String = "",
    val videoStructure: String = "",
    val introHook: String = "",
    val scriptOutline: String = "",
    val keywords: List<String> = emptyList(),
    val hashtags: List<String> = emptyList(),
    val thumbnailConcept: String = "",
    val suggestedPlaylist: String = ""
)

@Serializable
data class VideoIdeasResult(
    val category: String = "",
    val personalizationNote: String = "",
    val ideas: List<VideoIdeaItem> = emptyList()
)

@Serializable
data class SeoAssistantResult(
    val titleSuggestions: List<String> = emptyList(),
    val seoDescription: String = "",
    val keywords: List<String> = emptyList(),
    val hashtags: List<String> = emptyList(),
    val thumbnailText: String = "",
    val playlistSuggestions: List<String> = emptyList(),
    val chapterSuggestions: List<String> = emptyList(),
    val searchIntentAnalysis: String = ""
)

@Serializable
data class ShortsScene(
    val timeRange: String = "",
    val visual: String = "",
    val voiceOver: String = "",
    val onScreenCaption: String = ""
)

@Serializable
data class ShortsPlanResult(
    val durationLabel: String = "",
    val title: String = "",
    val hook: String = "",
    val scenes: List<ShortsScene> = emptyList(),
    val fullVoiceOver: String = "",
    val description: String = "",
    val hashtags: List<String> = emptyList(),
    val publishingChecklist: List<String> = emptyList()
)

@Serializable
data class LongFormChapter(
    val timestamp: String = "",
    val heading: String = "",
    val sceneSuggestion: String = "",
    val scriptSection: String = ""
)

@Serializable
data class LongFormPlanResult(
    val seoTitles: List<String> = emptyList(),
    val introduction: String = "",
    val chapters: List<LongFormChapter> = emptyList(),
    val educationalNotes: String = "",
    val voiceOverSummary: String = "",
    val videoDescription: String = "",
    val playlistPlan: String = ""
)

data class YouTubeVideoSummary(
    val videoId: String,
    val title: String,
    val thumbnailUrl: String?,
    val publishedAt: String,
    val viewCount: Long?,
    val likeCount: Long?,
    val commentCount: Long?,
    val durationIso: String?,
    val isShort: Boolean,
    val madeForKids: Boolean?,
    val source: String
)

data class LiveYouTubeChannelData(
    val channelId: String,
    val title: String,
    val handle: String?,
    val description: String?,
    val avatarUrl: String?,
    val subscriberCount: Long?,
    val totalViews: Long?,
    val videoCount: Long?,
    val dailyViews: Long?,
    val weeklyViews: Long?,
    val monthlyViews: Long?,
    val watchHours365d: Double?,
    val shortsViews90d: Long?,
    val subscriberDelta30d: Long?,
    val avgRetentionPercent: Double?,
    val longFormViews30d: Long?,
    val shortsPercent: Double?,
    val topTrafficSource: String?,
    val videos: List<YouTubeVideoSummary>,
    val madeForKidsChannel: Boolean,
    val dataSource: String,
    val reportingPeriod: String,
    val syncedAtText: String
)
