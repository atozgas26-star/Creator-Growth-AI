package com.example.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.ChannelCategory
import com.example.core.UiState
import com.example.data.local.LocalPreferencesRepository
import com.example.data.local.OfflineDraftDao
import com.example.data.model.AiHistoryEntry
import com.example.data.model.Announcement
import com.example.data.model.AppConfig
import com.example.data.model.CalendarItem
import com.example.data.model.ChannelMetrics
import com.example.data.model.LiveYouTubeChannelData
import com.example.data.model.LongFormPlanResult
import com.example.data.model.OfflineDraftEntity
import com.example.data.model.SavedThumbnail
import com.example.data.model.SeoAssistantResult
import com.example.data.model.ShortsPlanResult
import com.example.data.model.SupportRequest
import com.example.data.model.UserNotification
import com.example.data.model.UserProfile
import com.example.data.model.VideoIdeasResult
import com.example.data.model.YouTubeVideoSummary
import com.example.data.remote.ServiceLocator
import com.example.data.remote.YouTubeAuthOutcome
import com.example.data.remote.YouTubeOAuthManager
import com.example.data.repository.AdminFirestoreRepository
import com.example.data.repository.AiCreatorRepository
import com.example.data.repository.CreatorFirestoreRepository
import com.example.data.repository.YouTubeRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class CreatorViewModel(
    val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String?,
    private val userPhotoUrl: String?,
    private val firestoreRepo: CreatorFirestoreRepository,
    private val adminRepo: AdminFirestoreRepository,
    private val youTubeRepo: YouTubeRepository,
    private val youTubeOAuth: YouTubeOAuthManager,
    private val aiRepo: AiCreatorRepository,
    private val offlineDraftDao: OfflineDraftDao,
    private val localPrefs: LocalPreferencesRepository
) : ViewModel() {

    companion object {
        private const val TAG = "CreatorViewModel"
        private const val STOP_TIMEOUT = 5000L

        fun resolveActiveChannelMetrics(
            profile: UserProfile?,
            metricsList: List<ChannelMetrics>
        ): ChannelMetrics? {
            if (profile?.youtubeConnectionStatus == "DISCONNECTED") return null
            val connectedId = profile?.connectedChannelId?.takeIf { it.isNotBlank() }
            if (connectedId != null) {
                return metricsList.firstOrNull { it.channelId == connectedId }
            }
            return metricsList.firstOrNull()
        }

        fun provideFactory(
            context: Context,
            currentUserId: String,
            displayName: String,
            email: String?,
            photoUrl: String?
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                CreatorViewModel(
                    currentUserId = currentUserId,
                    userDisplayName = displayName,
                    userEmail = email,
                    userPhotoUrl = photoUrl,
                    firestoreRepo = ServiceLocator.firestoreRepository(context),
                    adminRepo = ServiceLocator.adminRepository(context),
                    youTubeRepo = ServiceLocator.youTubeRepository,
                    youTubeOAuth = ServiceLocator.youTubeOAuthManager,
                    aiRepo = ServiceLocator.aiCreatorRepository,
                    offlineDraftDao = ServiceLocator.database(context).offlineDraftDao(),
                    localPrefs = ServiceLocator.localPrefs(context)
                )
            }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(errorLabel: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, errorLabel, root)
                emit(UiState.Error(root.message ?: errorLabel))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), UiState.Loading)

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        firestoreRepo.observeUserProfile(currentUserId).toUiStateFlow("Failed to load profile")

    val channelMetricsListState: StateFlow<UiState<List<ChannelMetrics>>> =
        firestoreRepo.observeChannelMetrics(currentUserId).toUiStateFlow("Failed to load channel metrics")

    val aiHistoryState: StateFlow<UiState<List<AiHistoryEntry>>> =
        firestoreRepo.observeAiHistory(currentUserId).toUiStateFlow("Failed to load AI history")

    val calendarItemsState: StateFlow<UiState<List<CalendarItem>>> =
        firestoreRepo.observeCalendarItems(currentUserId).toUiStateFlow("Failed to load calendar")

    val savedThumbnailsState: StateFlow<UiState<List<SavedThumbnail>>> =
        firestoreRepo.observeSavedThumbnails(currentUserId).toUiStateFlow("Failed to load thumbnails")

    val notificationsState: StateFlow<UiState<List<UserNotification>>> =
        firestoreRepo.observeNotifications(currentUserId).toUiStateFlow("Failed to load notifications")

    val supportRequestsState: StateFlow<UiState<List<SupportRequest>>> =
        firestoreRepo.observeMySupportRequests(currentUserId).toUiStateFlow("Failed to load support requests")

    val announcementsState: StateFlow<UiState<List<Announcement>>> =
        firestoreRepo.observeAnnouncements(currentUserId).toUiStateFlow("Failed to load announcements")

    val appConfigState: StateFlow<UiState<AppConfig?>> =
        firestoreRepo.observeAppConfig(currentUserId).toUiStateFlow("Failed to load app config")

    val offlineDrafts: StateFlow<List<OfflineDraftEntity>> =
        offlineDraftDao.observeDraftsForUser(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    // Live YouTube data fetched in current session (videos, traffic sources, etc.)
    private val _liveChannelData = MutableStateFlow<LiveYouTubeChannelData?>(null)
    val liveChannelData: StateFlow<LiveYouTubeChannelData?> = _liveChannelData.asStateFlow()

    private val _youTubeSyncState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val youTubeSyncState: StateFlow<UiState<String>> = _youTubeSyncState.asStateFlow()

    private val _pendingOAuthConsent = MutableStateFlow<IntentSender?>(null)
    val pendingOAuthConsent: StateFlow<IntentSender?> = _pendingOAuthConsent.asStateFlow()

    private val _availableChannels = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val availableChannels: StateFlow<List<Pair<String, String>>> = _availableChannels.asStateFlow()

    // AI Feature States
    private val _ideasState = MutableStateFlow<UiState<VideoIdeasResult>>(UiState.Idle)
    val ideasState: StateFlow<UiState<VideoIdeasResult>> = _ideasState.asStateFlow()

    private val _seoState = MutableStateFlow<UiState<SeoAssistantResult>>(UiState.Idle)
    val seoState: StateFlow<UiState<SeoAssistantResult>> = _seoState.asStateFlow()

    private val _shortsState = MutableStateFlow<UiState<ShortsPlanResult>>(UiState.Idle)
    val shortsState: StateFlow<UiState<ShortsPlanResult>> = _shortsState.asStateFlow()

    private val _longFormState = MutableStateFlow<UiState<LongFormPlanResult>>(UiState.Idle)
    val longFormState: StateFlow<UiState<LongFormPlanResult>> = _longFormState.asStateFlow()

    private val _analystState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val analystState: StateFlow<UiState<String>> = _analystState.asStateFlow()

    private val _thumbnailBitmapState = MutableStateFlow<UiState<Bitmap>>(UiState.Idle)
    val thumbnailBitmapState: StateFlow<UiState<Bitmap>> = _thumbnailBitmapState.asStateFlow()

    private val _topicDiscoveryState = MutableStateFlow<UiState<List<YouTubeVideoSummary>>>(UiState.Idle)
    val topicDiscoveryState: StateFlow<UiState<List<YouTubeVideoSummary>>> = _topicDiscoveryState.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    // Admin state (only populated if server rules authorize admin read)
    private val _isAdminVerified = MutableStateFlow(false)
    val isAdminVerified: StateFlow<Boolean> = _isAdminVerified.asStateFlow()

    private val _adminUsers = MutableStateFlow<UiState<List<UserProfile>>>(UiState.Idle)
    val adminUsers: StateFlow<UiState<List<UserProfile>>> = _adminUsers.asStateFlow()

    private val _adminTickets = MutableStateFlow<UiState<List<SupportRequest>>>(UiState.Idle)
    val adminTickets: StateFlow<UiState<List<SupportRequest>>> = _adminTickets.asStateFlow()

    init {
        viewModelScope.launch {
            firestoreRepo.ensureUserProfileExists(
                userId = currentUserId,
                displayName = userDisplayName,
                email = userEmail,
                photoUrl = userPhotoUrl,
                acceptedTerms = true,
                acceptedPrivacy = true,
                acceptedYouTubeTos = true
            )
            _isAdminVerified.value = adminRepo.checkServerAdminAccess()
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun clearPendingOAuthConsent() {
        _pendingOAuthConsent.value = null
    }

    // --- YouTube OAuth 2.0 & Channel Connection ---
    fun connectYouTubeOAuth(context: Context) {
        viewModelScope.launch {
            _youTubeSyncState.value = UiState.Loading
            when (val outcome = youTubeOAuth.requestYouTubeAuthorization(context)) {
                is YouTubeAuthOutcome.Authorized -> {
                    syncLiveYouTubeChannel(outcome.accessToken)
                }
                is YouTubeAuthOutcome.NeedsConsentResolution -> {
                    _pendingOAuthConsent.value = outcome.pendingIntentSender
                    _youTubeSyncState.value = UiState.Idle
                }
                is YouTubeAuthOutcome.Failed -> {
                    _youTubeSyncState.value = UiState.Error(outcome.message)
                    firestoreRepo.updateUserPreferences(
                        currentUserId,
                        mapOf("youtubeSyncError" to outcome.message.take(500))
                    )
                }
            }
        }
    }

    fun onYouTubeConsentResult(context: Context, data: Intent?) {
        _pendingOAuthConsent.value = null
        viewModelScope.launch {
            _youTubeSyncState.value = UiState.Loading
            when (val outcome = youTubeOAuth.handleAuthorizationResultIntent(context, data)) {
                is YouTubeAuthOutcome.Authorized -> syncLiveYouTubeChannel(outcome.accessToken)
                is YouTubeAuthOutcome.Failed -> _youTubeSyncState.value = UiState.Error(outcome.message)
                is YouTubeAuthOutcome.NeedsConsentResolution -> _youTubeSyncState.value = UiState.Error("Additional consent required.")
            }
        }
    }

    private fun currentActiveMetrics(): ChannelMetrics? {
        val profile = (userProfileState.value as? UiState.Success)?.data
        val list = (channelMetricsListState.value as? UiState.Success)?.data.orEmpty()
        return resolveActiveChannelMetrics(profile, list)
    }

    fun refreshYouTubeAnalytics(context: Context) {
        val currentProfile = (userProfileState.value as? UiState.Success)?.data
        if (currentProfile?.youtubeConnectionStatus == "TEST_SNAPSHOT" &&
            currentProfile.connectedChannelHandle == YouTubeRepository.TEST_CHANNEL_HANDLE
        ) {
            connectDesignatedTestChannel()
            return
        }
        val token = youTubeOAuth.currentAccessToken
        if (!token.isNullOrBlank()) {
            val activeChannelId = currentProfile?.connectedChannelId?.takeIf { it.isNotBlank() }
            viewModelScope.launch { syncLiveYouTubeChannel(token, preferredChannelId = activeChannelId) }
        } else {
            connectYouTubeOAuth(context)
        }
    }

    fun switchConnectedChannel(channelId: String) {
        val token = youTubeOAuth.currentAccessToken
        if (token.isNullOrBlank()) {
            _actionMessage.value = "Reconnect YouTube OAuth 2.0 to switch channels."
            return
        }
        // Clear previous channel's in-memory live videos/traffic before loading the new channel
        _liveChannelData.value = null
        viewModelScope.launch {
            syncLiveYouTubeChannel(token, preferredChannelId = channelId)
        }
    }

    private suspend fun syncLiveYouTubeChannel(
        accessToken: String,
        preferredChannelId: String? = null
    ) {
        _youTubeSyncState.value = UiState.Loading
        youTubeRepo.fetchAuthorizedChannelData(accessToken, preferredChannelId)
            .onSuccess { live ->
                _liveChannelData.value = live
                youTubeRepo.listAuthorizedChannels(accessToken).onSuccess {
                    _availableChannels.value = it
                }
                val existingMetrics = (channelMetricsListState.value as? UiState.Success)?.data
                    ?.firstOrNull { it.channelId == live.channelId }
                val metrics = ChannelMetrics(
                    userId = currentUserId,
                    channelId = live.channelId,
                    channelTitle = live.title,
                    channelHandle = live.handle,
                    subscribers = live.subscriberCount ?: 0L,
                    subscriberDelta30d = live.subscriberDelta30d,
                    dailyViews = live.dailyViews,
                    weeklyViews = live.weeklyViews,
                    monthlyViews = live.monthlyViews,
                    totalViews = live.totalViews,
                    watchHours365d = live.watchHours365d,
                    shortsViews90d = live.shortsViews90d,
                    avgRetentionPercent = live.avgRetentionPercent,
                    longFormViews30d = live.longFormViews30d,
                    shortsPercent = live.shortsPercent,
                    monetizationCountry = existingMetrics?.monetizationCountry ?: "US",
                    monetizationProgram = existingMetrics?.monetizationProgram ?: "FULL_ADS_YPP",
                    yppApplicationStatus = existingMetrics?.yppApplicationStatus ?: "TRACKING",
                    dataSource = live.dataSource,
                    reportingPeriod = live.reportingPeriod,
                    syncedAtText = live.syncedAtText,
                    madeForKidsChecked = live.madeForKidsChannel
                )
                firestoreRepo.saveChannelMetrics(currentUserId, metrics)
                val profileUpdates = mutableMapOf<String, Any>(
                    "connectedChannelId" to live.channelId,
                    "connectedChannelTitle" to live.title,
                    "youtubeConnectionStatus" to "OAUTH_CONNECTED",
                    "youtubeSyncError" to ""
                )
                live.handle?.let { profileUpdates["connectedChannelHandle"] = it }
                live.avatarUrl?.let { profileUpdates["connectedChannelAvatarUrl"] = it }
                firestoreRepo.updateUserPreferences(currentUserId, profileUpdates)
                _youTubeSyncState.value = UiState.Success("Synced ${live.title} at ${live.syncedAtText}")
            }
            .onFailure { err ->
                val msg = err.localizedMessage ?: "Failed to sync YouTube API data."
                _youTubeSyncState.value = UiState.Error(msg)
                firestoreRepo.updateUserPreferences(currentUserId, mapOf("youtubeSyncError" to msg.take(500)))
            }
    }

    /**
     * Connects ONLY the designated testing channel:
     * Easy Drawing for Kids – Toddler (@easydrawingforkids-toddler), 14 Dec 2026 baseline.
     */
    fun connectDesignatedTestChannel() {
        viewModelScope.launch {
            _youTubeSyncState.value = UiState.Loading
            val live = youTubeRepo.getDesignatedTestChannelSnapshot()
            _liveChannelData.value = live
            val existingMetrics = (channelMetricsListState.value as? UiState.Success)?.data
                ?.firstOrNull { it.channelId == live.channelId }
            val metrics = ChannelMetrics(
                userId = currentUserId,
                channelId = live.channelId,
                channelTitle = live.title,
                channelHandle = live.handle,
                subscribers = live.subscriberCount ?: 232L,
                watchHours365d = live.watchHours365d,
                shortsViews90d = live.shortsViews90d,
                monetizationCountry = existingMetrics?.monetizationCountry ?: "US",
                monetizationProgram = existingMetrics?.monetizationProgram ?: "FULL_ADS_YPP",
                yppApplicationStatus = existingMetrics?.yppApplicationStatus ?: "TRACKING",
                dataSource = live.dataSource,
                reportingPeriod = live.reportingPeriod,
                syncedAtText = live.syncedAtText,
                madeForKidsChecked = true
            )
            firestoreRepo.saveChannelMetrics(currentUserId, metrics)
            firestoreRepo.updateUserPreferences(
                currentUserId,
                mapOf(
                    "connectedChannelId" to live.channelId,
                    "connectedChannelTitle" to live.title,
                    "connectedChannelHandle" to YouTubeRepository.TEST_CHANNEL_HANDLE,
                    "youtubeConnectionStatus" to "TEST_SNAPSHOT",
                    "youtubeSyncError" to ""
                )
            )
            _youTubeSyncState.value = UiState.Success("Loaded test baseline: ${live.title}")
        }
    }

    fun disconnectAndRevokeYouTube() {
        viewModelScope.launch {
            youTubeOAuth.revokeAndClearToken()
            _liveChannelData.value = null
            _availableChannels.value = emptyList()
            _youTubeSyncState.value = UiState.Idle
            firestoreRepo.updateUserPreferences(
                currentUserId,
                mapOf(
                    "connectedChannelId" to "",
                    "connectedChannelTitle" to "",
                    "connectedChannelHandle" to "",
                    "connectedChannelAvatarUrl" to "",
                    "youtubeConnectionStatus" to "DISCONNECTED",
                    "youtubeSyncError" to ""
                )
            )
            _actionMessage.value = "YouTube channel disconnected and OAuth token revoked."
        }
    }

    // --- AI Quota Guard ---
    private suspend fun checkAndRecordAiQuota(): Boolean {
        val profile = (userProfileState.value as? UiState.Success)?.data ?: return true
        if (profile.suspended) {
            _actionMessage.value = "Your account is currently suspended. Contact support."
            return false
        }
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val callsToday = if (profile.lastAiCallDate == today) profile.aiCallsToday else 0
        val appLimit = (appConfigState.value as? UiState.Success)?.data?.freeAiDailyLimit ?: profile.aiQuotaDailyLimit
        if (callsToday >= appLimit) {
            _actionMessage.value = "Daily fair-use AI limit ($callsToday/$appLimit) reached. Resets tomorrow."
            return false
        }
        firestoreRepo.incrementAiUsage(currentUserId, today, callsToday, profile.lastAiCallDate)
        return true
    }

    fun generateVideoIdeas(category: ChannelCategory, nicheFocus: String) {
        viewModelScope.launch {
            if (!checkAndRecordAiQuota()) return@launch
            _ideasState.value = UiState.Loading
            try {
                val metrics = currentActiveMetrics()
                val res = aiRepo.generateVideoIdeas(category, nicheFocus, metrics)
                _ideasState.value = UiState.Success(res)
                val summaryText = res.ideas.joinToString("\n\n") { "• ${it.title}\nHook: ${it.introHook}\n${it.description}" }
                firestoreRepo.saveAiHistory(
                    currentUserId,
                    "VIDEO_IDEAS",
                    category.label,
                    nicheFocus.ifBlank { category.label },
                    summaryText
                )
            } catch (e: TimeoutCancellationException) {
                _ideasState.value = UiState.Error("AI Idea generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Video ideas error", e)
                _ideasState.value = UiState.Error(e.localizedMessage ?: "Failed to generate video ideas.")
            }
        }
    }

    fun generateSeoPack(topic: String, existingTitle: String, category: ChannelCategory, audience: String) {
        if (topic.isBlank()) {
            _seoState.value = UiState.Error("Enter a video topic first.")
            return
        }
        viewModelScope.launch {
            if (!checkAndRecordAiQuota()) return@launch
            _seoState.value = UiState.Loading
            try {
                val res = aiRepo.generateSeoAssistant(topic, existingTitle, category, audience)
                _seoState.value = UiState.Success(res)
                firestoreRepo.saveAiHistory(
                    currentUserId,
                    "SEO_ASSISTANT",
                    category.label,
                    topic,
                    "Titles:\n${res.titleSuggestions.joinToString("\n")}\n\nDescription:\n${res.seoDescription}"
                )
            } catch (e: TimeoutCancellationException) {
                _seoState.value = UiState.Error("SEO analysis timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "SEO error", e)
                _seoState.value = UiState.Error(e.localizedMessage ?: "SEO assistant failed.")
            }
        }
    }

    fun generateShortsPlan(topic: String, category: ChannelCategory, durationSeconds: Int) {
        if (topic.isBlank()) {
            _shortsState.value = UiState.Error("Enter a Shorts topic first.")
            return
        }
        viewModelScope.launch {
            if (!checkAndRecordAiQuota()) return@launch
            _shortsState.value = UiState.Loading
            try {
                val res = aiRepo.generateShortsPlan(topic, category, durationSeconds)
                _shortsState.value = UiState.Success(res)
                firestoreRepo.saveAiHistory(
                    currentUserId,
                    "SHORTS_SCRIPT",
                    category.label,
                    "${durationSeconds}s Short: $topic",
                    "${res.title}\nHook: ${res.hook}\n\nVoiceover:\n${res.fullVoiceOver}"
                )
            } catch (e: TimeoutCancellationException) {
                _shortsState.value = UiState.Error("Shorts script generation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Shorts error", e)
                _shortsState.value = UiState.Error(e.localizedMessage ?: "Failed to generate Shorts script.")
            }
        }
    }

    fun generateLongFormPlan(topic: String, category: ChannelCategory, minutes: Int) {
        if (topic.isBlank()) {
            _longFormState.value = UiState.Error("Enter a long-form video topic first.")
            return
        }
        viewModelScope.launch {
            if (!checkAndRecordAiQuota()) return@launch
            _longFormState.value = UiState.Loading
            try {
                val res = aiRepo.generateLongFormPlan(topic, category, minutes)
                _longFormState.value = UiState.Success(res)
                firestoreRepo.saveAiHistory(
                    currentUserId,
                    "LONG_FORM_PLAN",
                    category.label,
                    "$minutes min: $topic",
                    "${res.seoTitles.firstOrNull().orEmpty()}\n\n${res.introduction}\n\n${res.videoDescription}"
                )
            } catch (e: TimeoutCancellationException) {
                _longFormState.value = UiState.Error("Long-form planner timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Long-form error", e)
                _longFormState.value = UiState.Error(e.localizedMessage ?: "Failed to generate long-form plan.")
            }
        }
    }

    fun runChannelAnalysis(category: ChannelCategory) {
        viewModelScope.launch {
            if (!checkAndRecordAiQuota()) return@launch
            _analystState.value = UiState.Loading
            try {
                val metrics = currentActiveMetrics()
                val activeLive = _liveChannelData.value?.takeIf { it.channelId == metrics?.channelId }
                val videos = activeLive?.videos.orEmpty()
                    .joinToString("\n") { "- ${it.title} (${if (it.isShort) "Short" else "Long"}, views=${it.viewCount ?: "N/A"}, madeForKids=${it.madeForKids})" }
                aiRepo.streamChannelAnalysis(metrics, videos, category).collect { report ->
                    _analystState.value = UiState.Success(report)
                    firestoreRepo.saveAiHistory(
                        currentUserId,
                        "CHANNEL_ANALYST",
                        category.label,
                        "Channel Analysis (${metrics?.channelTitle ?: "No Channel"})",
                        report
                    )
                }
            } catch (e: TimeoutCancellationException) {
                _analystState.value = UiState.Error("Channel analysis timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Analyst error", e)
                _analystState.value = UiState.Error(e.localizedMessage ?: "Channel analysis failed.")
            }
        }
    }

    fun generateThumbnail(conceptPrompt: String, stylePreset: String, referenceBitmap: Bitmap? = null) {
        if (conceptPrompt.isBlank()) {
            _thumbnailBitmapState.value = UiState.Error("Describe your thumbnail concept first.")
            return
        }
        viewModelScope.launch {
            if (!checkAndRecordAiQuota()) return@launch
            _thumbnailBitmapState.value = UiState.Loading
            try {
                val bitmap = aiRepo.generateThumbnailImage(conceptPrompt, stylePreset, referenceBitmap)
                _thumbnailBitmapState.value = UiState.Success(bitmap)
            } catch (e: TimeoutCancellationException) {
                _thumbnailBitmapState.value = UiState.Error("Thumbnail generation timed out after 60s.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Thumbnail generation error", e)
                _thumbnailBitmapState.value = UiState.Error(e.localizedMessage ?: "Thumbnail generation failed.")
            }
        }
    }

    fun saveThumbnailMetadata(title: String, overlayText: String, prompt: String, stylePreset: String, localUri: String?) {
        viewModelScope.launch {
            firestoreRepo.saveThumbnailMeta(
                currentUserId,
                SavedThumbnail(
                    userId = currentUserId,
                    title = title,
                    overlayText = overlayText.ifBlank { null },
                    conceptPrompt = prompt,
                    stylePreset = stylePreset,
                    localImageUri = localUri
                )
            ).onSuccess {
                _actionMessage.value = "Thumbnail project saved to your account."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not save thumbnail."
            }
        }
    }

    // --- Content Calendar & Offline Room Drafts ---
    fun addCalendarItem(title: String, format: String, date: String, time: String, notes: String, playlist: String) {
        viewModelScope.launch {
            firestoreRepo.addCalendarItem(
                currentUserId,
                CalendarItem(
                    userId = currentUserId,
                    title = title,
                    format = format,
                    scheduledDate = date,
                    scheduledTime = time.ifBlank { null },
                    status = "IDEA",
                    notes = notes.ifBlank { null },
                    completed = false,
                    playlistName = playlist.ifBlank { null }
                )
            ).onSuccess {
                _actionMessage.value = "Added to Content Calendar."
            }.onFailure {
                // Fallback automatically to offline Room draft if offline
                offlineDraftDao.insertDraft(
                    OfflineDraftEntity(
                        userId = currentUserId,
                        title = title,
                        format = format,
                        scheduledDate = date,
                        scheduledTime = time,
                        notes = notes,
                        playlistName = playlist
                    )
                )
                _actionMessage.value = "Saved as offline Room draft."
            }
        }
    }

    fun saveOfflineDraft(title: String, format: String, date: String, time: String, notes: String, playlist: String) {
        viewModelScope.launch {
            offlineDraftDao.insertDraft(
                OfflineDraftEntity(
                    userId = currentUserId,
                    title = title,
                    format = format,
                    scheduledDate = date,
                    scheduledTime = time,
                    notes = notes,
                    playlistName = playlist
                )
            )
            _actionMessage.value = "Draft saved locally (Room offline storage)."
        }
    }

    fun syncOfflineDraftToCloud(draft: OfflineDraftEntity) {
        viewModelScope.launch {
            firestoreRepo.addCalendarItem(
                currentUserId,
                CalendarItem(
                    userId = currentUserId,
                    title = draft.title,
                    format = draft.format,
                    scheduledDate = draft.scheduledDate,
                    scheduledTime = draft.scheduledTime.ifBlank { null },
                    status = "DRAFT",
                    notes = draft.notes.ifBlank { null },
                    completed = false,
                    playlistName = draft.playlistName.ifBlank { null }
                )
            ).onSuccess {
                offlineDraftDao.markSynced(draft.localId, currentUserId)
                _actionMessage.value = "Synced draft '${draft.title}' to cloud calendar."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Sync failed."
            }
        }
    }

    fun deleteOfflineDraft(draft: OfflineDraftEntity) {
        viewModelScope.launch {
            offlineDraftDao.deleteDraft(draft.localId, currentUserId)
        }
    }

    fun generate30DayPlan(videosPerWeek: Int, shortsPerWeek: Int, preferredTime: String, category: ChannelCategory) {
        viewModelScope.launch {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val cal = Calendar.getInstance()
            val totalDays = 30
            var created = 0
            for (dayOffset in 0 until totalDays) {
                cal.time = Date()
                cal.add(Calendar.DAY_OF_YEAR, dayOffset)
                val dateStr = fmt.format(cal.time)
                val dayOfWeek = dayOffset % 7
                if (dayOfWeek < videosPerWeek) {
                    firestoreRepo.addCalendarItem(
                        currentUserId,
                        CalendarItem(
                            userId = currentUserId,
                            title = "${category.label} Long-Form Episode #${created + 1}",
                            format = "LONG_FORM",
                            scheduledDate = dateStr,
                            scheduledTime = preferredTime,
                            status = "IDEA",
                            notes = "30-day organic consistency slot",
                            completed = false
                        )
                    )
                    created++
                } else if (dayOfWeek < videosPerWeek + shortsPerWeek) {
                    firestoreRepo.addCalendarItem(
                        currentUserId,
                        CalendarItem(
                            userId = currentUserId,
                            title = "${category.label} Quick Short #${created + 1}",
                            format = "SHORTS",
                            scheduledDate = dateStr,
                            scheduledTime = preferredTime,
                            status = "IDEA",
                            notes = "Shorts discovery hook slot",
                            completed = false
                        )
                    )
                    created++
                }
            }
            _actionMessage.value = "Generated $created calendar items across 30 days."
        }
    }

    fun toggleCalendarCompleted(item: CalendarItem) {
        viewModelScope.launch {
            val newCompleted = !item.completed
            val newStatus = if (newCompleted) "PUBLISHED" else "DRAFT"
            firestoreRepo.updateCalendarItemStatus(currentUserId, item.id, newStatus, newCompleted)
        }
    }

    fun deleteCalendarItem(itemId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteCalendarItem(currentUserId, itemId)
        }
    }

    // --- Organic Topic Discovery ---
    fun searchPublicTopics(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _topicDiscoveryState.value = UiState.Loading
            youTubeRepo.discoverPublicTopics(query, youTubeOAuth.currentAccessToken)
                .onSuccess { _topicDiscoveryState.value = UiState.Success(it) }
                .onFailure { _topicDiscoveryState.value = UiState.Error(it.localizedMessage ?: "Search unavailable") }
        }
    }

    // --- Monetization Settings ---
    fun updateMonetizationSettings(countryCode: String, programCode: String, yppStatus: String) {
        viewModelScope.launch {
            val current = currentActiveMetrics()
                ?: ChannelMetrics(
                    userId = currentUserId,
                    channelId = "unconnected_tracker",
                    channelTitle = "Monetization Planner",
                    subscribers = 0L,
                    dataSource = "User Configuration",
                    reportingPeriod = "Configured Target"
                )
            firestoreRepo.saveChannelMetrics(
                currentUserId,
                current.copy(
                    monetizationCountry = countryCode,
                    monetizationProgram = programCode,
                    yppApplicationStatus = yppStatus
                )
            ).onSuccess {
                _actionMessage.value = "Monetization criteria updated."
            }
        }
    }

    // --- Preferences & Notifications ---
    fun setLanguage(code: String) {
        viewModelScope.launch {
            localPrefs.setLanguageCode(code)
            firestoreRepo.updateUserPreferences(currentUserId, mapOf("languageCode" to code))
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            localPrefs.setThemeMode(mode)
            firestoreRepo.updateUserPreferences(currentUserId, mapOf("darkModePreference" to mode))
        }
    }

    fun updateNotificationPref(key: String, enabled: Boolean) {
        viewModelScope.launch {
            firestoreRepo.updateUserPreferences(currentUserId, mapOf(key to enabled))
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            firestoreRepo.markNotificationRead(currentUserId, notifId)
        }
    }

    fun createSampleMilestoneCheck() {
        viewModelScope.launch {
            val metrics = currentActiveMetrics()
            val body = if (metrics != null) {
                "${metrics.channelTitle}: ${metrics.subscribers} subscribers, ${metrics.watchHours365d ?: "N/A"} watch hours."
            } else {
                "Connect your YouTube channel to receive real milestone & watch-hour updates."
            }
            firestoreRepo.addNotification(
                currentUserId,
                "WEEKLY_REPORT",
                "Creator Progress Snapshot",
                body
            )
        }
    }

    // --- Support & Account Deletion ---
    fun submitSupportRequest(subject: String, message: String) {
        viewModelScope.launch {
            firestoreRepo.submitSupportRequest(currentUserId, userEmail, subject, message)
                .onSuccess { _actionMessage.value = "Support request submitted." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to submit support ticket." }
        }
    }

    fun deleteAccountAndAllData(onComplete: () -> Unit) {
        viewModelScope.launch {
            youTubeOAuth.revokeAndClearToken()
            offlineDraftDao.clearAllForUser(currentUserId)
            firestoreRepo.deleteAllUserDataAndAccount(currentUserId)
                .onSuccess { onComplete() }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Account deletion requires recent sign-in." }
        }
    }

    // --- Admin Actions (Server-Authorized) ---
    fun loadAdminData() {
        viewModelScope.launch {
            _adminUsers.value = UiState.Loading
            _adminTickets.value = UiState.Loading
            adminRepo.fetchAllUsers()
                .onSuccess { _adminUsers.value = UiState.Success(it) }
                .onFailure { _adminUsers.value = UiState.Error(it.localizedMessage ?: "Admin access denied.") }
            adminRepo.fetchAllSupportTickets()
                .onSuccess { _adminTickets.value = UiState.Success(it) }
                .onFailure { _adminTickets.value = UiState.Error(it.localizedMessage ?: "Admin access denied.") }
        }
    }

    fun toggleUserSuspension(targetUserId: String, suspend: Boolean) {
        viewModelScope.launch {
            adminRepo.updateUserSuspension(targetUserId, suspend)
                .onSuccess {
                    _actionMessage.value = if (suspend) "Account suspended." else "Account restored."
                    loadAdminData()
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to update user." }
        }
    }

    fun replySupportTicket(ticketId: String, status: String, reply: String) {
        viewModelScope.launch {
            adminRepo.updateSupportTicket(ticketId, status, reply)
                .onSuccess {
                    _actionMessage.value = "Ticket updated."
                    loadAdminData()
                }
        }
    }

    fun publishAnnouncement(title: String, body: String, severity: String) {
        viewModelScope.launch {
            adminRepo.publishAnnouncement(title, body, severity)
                .onSuccess { _actionMessage.value = "Announcement published." }
        }
    }

    fun saveAppConfig(maintenance: Boolean, minVersion: String, dailyLimit: Int, apiHealth: String) {
        viewModelScope.launch {
            adminRepo.updateAppConfig(maintenance, minVersion, dailyLimit, apiHealth)
                .onSuccess { _actionMessage.value = "App configuration updated." }
        }
    }
}
