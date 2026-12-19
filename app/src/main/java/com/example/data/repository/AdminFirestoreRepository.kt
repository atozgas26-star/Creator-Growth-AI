package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.Announcement
import com.example.data.model.AppConfig
import com.example.data.model.SupportRequest
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

class AdminFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    suspend fun checkServerAdminAccess(): Boolean {
        val user = auth.currentUser ?: return false
        return try {
            val adminDoc = db.collection("admins").document(user.uid).get().await()
            if (adminDoc.exists()) return true
            // Verified admin email matches server rule check (email_verified == true)
            if (user.email.equals("atozgas26@gmail.com", ignoreCase = true) && user.isEmailVerified) {
                // Probe admin-protected list query to confirm server authorization
                db.collection("users").limit(1).get().await()
                true
            } else {
                false
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }

    suspend fun fetchAllUsers(): Result<List<UserProfile>> = runAdminQuery(OperationType.LIST, "users") {
        db.collection("users").limit(100).get().await()
            .toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }

    suspend fun fetchAllSupportTickets(): Result<List<SupportRequest>> =
        runAdminQuery(OperationType.LIST, "supportRequests") {
            db.collection("supportRequests")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .get().await()
                .toObjects(SupportRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    suspend fun updateUserSuspension(targetUserId: String, suspended: Boolean): Result<Unit> =
        runAdminQuery(OperationType.UPDATE, "users/$targetUserId") {
            db.collection("users").document(targetUserId)
                .update(
                    mapOf(
                        "suspended" to suspended,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }

    suspend fun updateSupportTicket(ticketId: String, status: String, reply: String): Result<Unit> =
        runAdminQuery(OperationType.UPDATE, "supportRequests/$ticketId") {
            val updates = mutableMapOf<String, Any>(
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (reply.isNotBlank()) {
                updates["adminReply"] = reply.take(2000)
            }
            db.collection("supportRequests").document(ticketId).update(updates).await()
        }

    suspend fun publishAnnouncement(title: String, body: String, severity: String): Result<Unit> =
        runAdminQuery(OperationType.CREATE, "announcements") {
            val uid = auth.currentUser?.uid ?: error("Not authenticated")
            db.collection("announcements").document()
                .set(
                    mapOf(
                        "title" to title.take(150),
                        "body" to body.take(2000),
                        "severity" to severity,
                        "activeFlag" to true,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }

    suspend fun updateAppConfig(
        maintenanceMode: Boolean,
        minSupportedVersion: String,
        freeAiDailyLimit: Int,
        apiHealthStatus: String
    ): Result<Unit> = runAdminQuery(OperationType.WRITE, "appConfig/public") {
        val uid = auth.currentUser?.uid ?: error("Not authenticated")
        val docRef = db.collection("appConfig").document("public")
        val exists = docRef.get().await().exists()
        if (!exists) {
            docRef.set(
                mapOf(
                    "maintenanceMode" to maintenanceMode,
                    "minSupportedVersion" to minSupportedVersion.take(20),
                    "freeAiDailyLimit" to freeAiDailyLimit.coerceIn(1, 500),
                    "apiHealthStatus" to apiHealthStatus,
                    "updatedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            docRef.update(
                mapOf(
                    "maintenanceMode" to maintenanceMode,
                    "minSupportedVersion" to minSupportedVersion.take(20),
                    "freeAiDailyLimit" to freeAiDailyLimit.coerceIn(1, 500),
                    "apiHealthStatus" to apiHealthStatus,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    private suspend inline fun <T> runAdminQuery(
        op: OperationType,
        path: String,
        crossinline block: suspend () -> T
    ): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, op, path)
            Result.failure(e)
        }
    }
}
