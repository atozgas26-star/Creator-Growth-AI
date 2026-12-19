package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AiHistoryEntry
import com.example.data.model.Announcement
import com.example.data.model.AppConfig
import com.example.data.model.CalendarItem
import com.example.data.model.ChannelMetrics
import com.example.data.model.SavedThumbnail
import com.example.data.model.SupportRequest
import com.example.data.model.UserNotification
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CreatorFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.wrapFirestoreFlow(uid: String, operation: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, operation, path)
            }
            throw error
        }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .wrapFirestoreFlow(userId, OperationType.GET, path)
        )
    }

    suspend fun ensureUserProfileExists(
        userId: String,
        displayName: String,
        email: String?,
        photoUrl: String?,
        acceptedTerms: Boolean,
        acceptedPrivacy: Boolean,
        acceptedYouTubeTos: Boolean
    ): Result<Unit> = runMutation(OperationType.CREATE, "users/$userId") {
        val uid = requireUserId()
        check(uid == userId) { "User ID mismatch." }
        val docRef = db.collection("users").document(uid)
        val snap = docRef.get().await()
        val safeName = displayName.ifBlank { "Creator" }.take(100)
        if (!snap.exists()) {
            val payload = mapOf(
                "userId" to uid,
                "displayName" to safeName,
                "email" to email?.take(150)?.takeIf { it.isNotBlank() },
                "photoUrl" to photoUrl?.take(500)?.takeIf { it.isNotBlank() },
                "acceptedTerms" to acceptedTerms,
                "acceptedPrivacy" to acceptedPrivacy,
                "acceptedYouTubeTos" to acceptedYouTubeTos,
                "languageCode" to "en",
                "darkModePreference" to "SYSTEM",
                "planTier" to "FREE",
                "suspended" to false,
                "aiCallsToday" to 0,
                "aiQuotaDailyLimit" to 50,
                "youtubeConnectionStatus" to "DISCONNECTED",
                "notifyPublishReminders" to true,
                "notifyDailyIdeas" to true,
                "notifyWeeklyReport" to true,
                "notifyMilestones" to true,
                "notifyApiWarnings" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
        } else if (acceptedTerms && acceptedPrivacy && acceptedYouTubeTos) {
            docRef.update(
                mapOf(
                    "acceptedTerms" to true,
                    "acceptedPrivacy" to true,
                    "acceptedYouTubeTos" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun updateUserPreferences(
        userId: String,
        updates: Map<String, Any>
    ): Result<Unit> = runMutation(OperationType.UPDATE, "users/$userId") {
        val uid = requireUserId()
        check(uid == userId) { "Cross-user profile update denied." }
        val payload = updates.toMutableMap().apply {
            put("updatedAt", FieldValue.serverTimestamp())
        }
        db.collection("users").document(uid).update(payload).await()
    }

    suspend fun incrementAiUsage(userId: String, todayDate: String, currentCallsToday: Int, lastCallDate: String?): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/$userId") {
            val uid = requireUserId()
            check(uid == userId)
            val newCount = if (lastCallDate == todayDate) (currentCallsToday + 1).coerceAtMost(1000) else 1
            db.collection("users").document(uid).update(
                mapOf(
                    "aiCallsToday" to newCount,
                    "lastAiCallDate" to todayDate,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    fun observeChannelMetrics(userId: String): Flow<List<ChannelMetrics>> = flow {
        val path = "users/$userId/channelMetrics"
        emitAll(
            db.collection("users").document(userId).collection("channelMetrics")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(ChannelMetrics::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(userId, OperationType.LIST, path)
        )
    }

    suspend fun saveChannelMetrics(userId: String, metrics: ChannelMetrics): Result<Unit> =
        runMutation(OperationType.WRITE, "users/$userId/channelMetrics/${metrics.channelId}") {
            val uid = requireUserId()
            check(uid == userId)
            val cleanId = metrics.channelId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
            require(cleanId.isNotBlank()) { "Channel ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("channelMetrics").document(cleanId)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "channelId" to cleanId,
                    "channelTitle" to metrics.channelTitle.take(150).ifBlank { "Connected Channel" },
                    "channelHandle" to metrics.channelHandle?.take(100),
                    "subscribers" to metrics.subscribers.coerceAtLeast(0L),
                    "subscriberDelta30d" to metrics.subscriberDelta30d,
                    "dailyViews" to metrics.dailyViews?.coerceAtLeast(0L),
                    "weeklyViews" to metrics.weeklyViews?.coerceAtLeast(0L),
                    "monthlyViews" to metrics.monthlyViews?.coerceAtLeast(0L),
                    "totalViews" to metrics.totalViews?.coerceAtLeast(0L),
                    "watchHours365d" to metrics.watchHours365d?.coerceAtLeast(0.0),
                    "shortsViews90d" to metrics.shortsViews90d?.coerceAtLeast(0L),
                    "avgRetentionPercent" to metrics.avgRetentionPercent?.coerceIn(0.0, 100.0),
                    "longFormViews30d" to metrics.longFormViews30d?.coerceAtLeast(0L),
                    "shortsPercent" to metrics.shortsPercent?.coerceIn(0.0, 100.0),
                    "monetizationCountry" to metrics.monetizationCountry.ifBlank { "US" }.take(64),
                    "monetizationProgram" to metrics.monetizationProgram,
                    "yppApplicationStatus" to metrics.yppApplicationStatus.ifBlank { "TRACKING" }.take(64),
                    "dataSource" to metrics.dataSource.ifBlank { "YouTube API" }.take(120),
                    "reportingPeriod" to metrics.reportingPeriod.ifBlank { "Latest Sync" }.take(120),
                    "syncedAtText" to metrics.syncedAtText?.take(64),
                    "madeForKidsChecked" to metrics.madeForKidsChecked,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "channelId" to cleanId,
                    "channelTitle" to metrics.channelTitle.take(150).ifBlank { "Connected Channel" },
                    "subscribers" to metrics.subscribers.coerceAtLeast(0L),
                    "monetizationCountry" to metrics.monetizationCountry.ifBlank { "US" }.take(64),
                    "monetizationProgram" to metrics.monetizationProgram,
                    "yppApplicationStatus" to metrics.yppApplicationStatus.ifBlank { "TRACKING" }.take(64),
                    "dataSource" to metrics.dataSource.ifBlank { "YouTube API" }.take(120),
                    "reportingPeriod" to metrics.reportingPeriod.ifBlank { "Latest Sync" }.take(120),
                    "madeForKidsChecked" to metrics.madeForKidsChecked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                metrics.channelHandle?.let { updates["channelHandle"] = it.take(100) }
                metrics.subscriberDelta30d?.let { updates["subscriberDelta30d"] = it }
                metrics.dailyViews?.let { updates["dailyViews"] = it.coerceAtLeast(0L) }
                metrics.weeklyViews?.let { updates["weeklyViews"] = it.coerceAtLeast(0L) }
                metrics.monthlyViews?.let { updates["monthlyViews"] = it.coerceAtLeast(0L) }
                metrics.totalViews?.let { updates["totalViews"] = it.coerceAtLeast(0L) }
                metrics.watchHours365d?.let { updates["watchHours365d"] = it.coerceAtLeast(0.0) }
                metrics.shortsViews90d?.let { updates["shortsViews90d"] = it.coerceAtLeast(0L) }
                metrics.avgRetentionPercent?.let { updates["avgRetentionPercent"] = it.coerceIn(0.0, 100.0) }
                metrics.longFormViews30d?.let { updates["longFormViews30d"] = it.coerceAtLeast(0L) }
                metrics.shortsPercent?.let { updates["shortsPercent"] = it.coerceIn(0.0, 100.0) }
                metrics.syncedAtText?.let { updates["syncedAtText"] = it.take(64) }
                docRef.update(updates).await()
            }
        }

    fun observeAiHistory(userId: String): Flow<List<AiHistoryEntry>> = flow {
        val path = "users/$userId/aiHistory"
        emitAll(
            db.collection("users").document(userId).collection("aiHistory")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { it.toObjects(AiHistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(userId, OperationType.LIST, path)
        )
    }

    suspend fun saveAiHistory(
        userId: String,
        toolType: String,
        category: String,
        promptSummary: String,
        resultContent: String
    ): Result<Unit> = runMutation(OperationType.CREATE, "users/$userId/aiHistory") {
        val uid = requireUserId()
        check(uid == userId)
        val docRef = db.collection("users").document(uid).collection("aiHistory").document()
        docRef.set(
            mapOf(
                "userId" to uid,
                "toolType" to toolType,
                "category" to category.take(80).ifBlank { "General" },
                "promptSummary" to promptSummary.take(300).ifBlank { "Creator query" },
                "resultContent" to resultContent.take(20000).ifBlank { "Empty" },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    fun observeCalendarItems(userId: String): Flow<List<CalendarItem>> = flow {
        val path = "users/$userId/calendarItems"
        emitAll(
            db.collection("users").document(userId).collection("calendarItems")
                .orderBy("scheduledDate", Query.Direction.ASCENDING)
                .snapshots()
                .map { it.toObjects(CalendarItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(userId, OperationType.LIST, path)
        )
    }

    suspend fun addCalendarItem(userId: String, item: CalendarItem): Result<Unit> =
        runMutation(OperationType.CREATE, "users/$userId/calendarItems") {
            val uid = requireUserId()
            check(uid == userId)
            require(item.title.isNotBlank()) { "Title cannot be empty" }
            val docRef = db.collection("users").document(uid).collection("calendarItems").document()
            val payload = mapOf(
                "userId" to uid,
                "title" to item.title.take(160),
                "format" to item.format,
                "scheduledDate" to item.scheduledDate.take(32).ifBlank { "2026-12-20" },
                "scheduledTime" to item.scheduledTime?.take(16)?.takeIf { it.isNotBlank() },
                "status" to item.status,
                "notes" to item.notes?.take(2000)?.takeIf { it.isNotBlank() },
                "completed" to item.completed,
                "playlistName" to item.playlistName?.take(100)?.takeIf { it.isNotBlank() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
        }

    suspend fun updateCalendarItemStatus(
        userId: String,
        itemId: String,
        status: String,
        completed: Boolean
    ): Result<Unit> = runMutation(OperationType.UPDATE, "users/$userId/calendarItems/$itemId") {
        val uid = requireUserId()
        check(uid == userId)
        db.collection("users").document(uid).collection("calendarItems").document(itemId)
            .update(
                mapOf(
                    "status" to status,
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
    }

    suspend fun deleteCalendarItem(userId: String, itemId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "users/$userId/calendarItems/$itemId") {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("calendarItems").document(itemId)
                .delete().await()
        }

    fun observeSavedThumbnails(userId: String): Flow<List<SavedThumbnail>> = flow {
        val path = "users/$userId/savedThumbnails"
        emitAll(
            db.collection("users").document(userId).collection("savedThumbnails")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(SavedThumbnail::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(userId, OperationType.LIST, path)
        )
    }

    suspend fun saveThumbnailMeta(userId: String, thumbnail: SavedThumbnail): Result<Unit> =
        runMutation(OperationType.CREATE, "users/$userId/savedThumbnails") {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(uid).collection("savedThumbnails").document()
            val payload = mapOf(
                "userId" to uid,
                "title" to thumbnail.title.take(150).ifBlank { "Thumbnail" },
                "overlayText" to thumbnail.overlayText?.take(120)?.takeIf { it.isNotBlank() },
                "conceptPrompt" to thumbnail.conceptPrompt.take(1000).ifBlank { "YouTube Thumbnail" },
                "stylePreset" to thumbnail.stylePreset.take(60).ifBlank { "Bold" },
                "localImageUri" to thumbnail.localImageUri?.take(500)?.takeIf { it.isNotBlank() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
        }

    fun observeNotifications(userId: String): Flow<List<UserNotification>> = flow {
        val path = "users/$userId/notifications"
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { it.toObjects(UserNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(userId, OperationType.LIST, path)
        )
    }

    suspend fun addNotification(userId: String, type: String, title: String, body: String): Result<Unit> =
        runMutation(OperationType.CREATE, "users/$userId/notifications") {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("notifications").document()
                .set(
                    mapOf(
                        "userId" to uid,
                        "type" to type.take(40),
                        "title" to title.take(150),
                        "body" to body.take(600),
                        "readFlag" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }

    suspend fun markNotificationRead(userId: String, notifId: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/$userId/notifications/$notifId") {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("notifications").document(notifId)
                .update(mapOf("readFlag" to true, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
        }

    fun observeMySupportRequests(userId: String): Flow<List<SupportRequest>> = flow {
        val path = "supportRequests"
        emitAll(
            db.collection("supportRequests")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { it.toObjects(SupportRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(userId, OperationType.LIST, path)
        )
    }

    suspend fun submitSupportRequest(userId: String, email: String?, subject: String, message: String): Result<Unit> =
        runMutation(OperationType.CREATE, "supportRequests") {
            val uid = requireUserId()
            check(uid == userId)
            require(subject.isNotBlank() && message.isNotBlank()) { "Subject and message are required." }
            val docRef = db.collection("supportRequests").document()
            val payload = mapOf(
                "userId" to uid,
                "userEmail" to email?.take(150)?.takeIf { it.isNotBlank() },
                "subject" to subject.take(150),
                "message" to message.take(2000),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
        }

    fun observeAnnouncements(userId: String): Flow<List<Announcement>> = flow {
        val path = "announcements"
        emitAll(
            db.collection("announcements")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { it.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(userId, OperationType.LIST, path)
        )
    }

    fun observeAppConfig(userId: String): Flow<AppConfig?> = flow {
        val path = "appConfig/public"
        emitAll(
            db.collection("appConfig").document("public")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .wrapFirestoreFlow(userId, OperationType.GET, path)
        )
    }

    suspend fun deleteAllUserDataAndAccount(userId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "users/$userId") {
            val uid = requireUserId()
            check(uid == userId)
            val userDoc = db.collection("users").document(uid)
            val subcollections = listOf("channelMetrics", "aiHistory", "calendarItems", "savedThumbnails", "notifications")
            for (sub in subcollections) {
                val docs = userDoc.collection(sub).get().await()
                for (doc in docs.documents) {
                    doc.reference.delete().await()
                }
            }
            val tickets = db.collection("supportRequests").whereEqualTo("userId", uid).get().await()
            for (ticket in tickets.documents) {
                ticket.reference.delete().await()
            }
            userDoc.delete().await()
            auth.currentUser?.delete()?.await()
        }

    private suspend inline fun runMutation(
        operationType: OperationType,
        path: String,
        crossinline block: suspend () -> Unit
    ): Result<Unit> {
        return try {
            block()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, operationType, path)
            Result.failure(e)
        }
    }
}
