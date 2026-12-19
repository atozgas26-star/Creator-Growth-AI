package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.OfflineDraftEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OfflineDraftDao {
    @Query("SELECT * FROM offline_drafts WHERE userId = :userId ORDER BY updatedAtMillis DESC")
    fun observeDraftsForUser(userId: String): Flow<List<OfflineDraftEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDraft(draft: OfflineDraftEntity): Long

    @Query("UPDATE offline_drafts SET syncedToCloud = 1 WHERE localId = :localId AND userId = :userId")
    suspend fun markSynced(localId: Long, userId: String)

    @Query("DELETE FROM offline_drafts WHERE localId = :localId AND userId = :userId")
    suspend fun deleteDraft(localId: Long, userId: String)

    @Query("DELETE FROM offline_drafts WHERE userId = :userId")
    suspend fun clearAllForUser(userId: String)
}

@Database(entities = [OfflineDraftEntity::class], version = 1, exportSchema = false)
abstract class CreatorDatabase : RoomDatabase() {
    abstract fun offlineDraftDao(): OfflineDraftDao

    companion object {
        @Volatile
        private var instance: CreatorDatabase? = null

        fun getInstance(context: Context): CreatorDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CreatorDatabase::class.java,
                    "creator_growth_offline.db"
                ).build().also { instance = it }
            }
    }
}
