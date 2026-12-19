package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "offline_drafts")
data class OfflineDraftEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0L,
    val userId: String,
    val title: String,
    val format: String,
    val scheduledDate: String,
    val scheduledTime: String,
    val notes: String,
    val playlistName: String,
    val syncedToCloud: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)
