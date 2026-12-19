package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val photoUrl: String? = null,
    val acceptedTerms: Boolean = false,
    val acceptedPrivacy: Boolean = false,
    val acceptedYouTubeTos: Boolean = false,
    val languageCode: String = "en",
    val darkModePreference: String = "SYSTEM",
    val planTier: String = "FREE",
    val suspended: Boolean = false,
    val aiCallsToday: Int = 0,
    val aiQuotaDailyLimit: Int = 50,
    val lastAiCallDate: String? = null,
    val connectedChannelId: String? = null,
    val connectedChannelTitle: String? = null,
    val connectedChannelHandle: String? = null,
    val connectedChannelAvatarUrl: String? = null,
    val youtubeConnectionStatus: String = "DISCONNECTED",
    val youtubeSyncError: String? = null,
    val notifyPublishReminders: Boolean = true,
    val notifyDailyIdeas: Boolean = true,
    val notifyWeeklyReport: Boolean = true,
    val notifyMilestones: Boolean = true,
    val notifyApiWarnings: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChannelMetrics(
    @DocumentId val id: String = "",
    val userId: String = "",
    val channelId: String = "",
    val channelTitle: String = "",
    val channelHandle: String? = null,
    val subscribers: Long = 0L,
    val subscriberDelta30d: Long? = null,
    val dailyViews: Long? = null,
    val weeklyViews: Long? = null,
    val monthlyViews: Long? = null,
    val totalViews: Long? = null,
    val watchHours365d: Double? = null,
    val shortsViews90d: Long? = null,
    val avgRetentionPercent: Double? = null,
    val longFormViews30d: Long? = null,
    val shortsPercent: Double? = null,
    val monetizationCountry: String = "US",
    val monetizationProgram: String = "FULL_ADS_YPP",
    val yppApplicationStatus: String = "TRACKING",
    val dataSource: String = "NOT AVAILABLE",
    val reportingPeriod: String = "NOT AVAILABLE",
    val syncedAtText: String? = null,
    val madeForKidsChecked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val toolType: String = "VIDEO_IDEAS",
    val category: String = "Education",
    val promptSummary: String = "",
    val resultContent: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CalendarItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val format: String = "LONG_FORM",
    val scheduledDate: String = "",
    val scheduledTime: String? = null,
    val status: String = "IDEA",
    val notes: String? = null,
    val completed: Boolean = false,
    val playlistName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedThumbnail(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val overlayText: String? = null,
    val conceptPrompt: String = "",
    val stylePreset: String = "Bold Contrast",
    val localImageUri: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "CALENDAR",
    val title: String = "",
    val body: String = "",
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String? = null,
    val subject: String = "",
    val message: String = "",
    val status: String = "OPEN",
    val adminReply: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val severity: String = "INFO",
    val activeFlag: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "",
    val maintenanceMode: Boolean = false,
    val minSupportedVersion: String = "1.0",
    val freeAiDailyLimit: Int = 50,
    val apiHealthStatus: String = "HEALTHY",
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
