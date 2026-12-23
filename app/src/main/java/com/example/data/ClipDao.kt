package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ClipDao {
    @Query("SELECT * FROM clips ORDER BY createdAt DESC")
    fun observeAllClips(): Flow<List<ClipEntity>>

    @Query("SELECT COUNT(*) FROM clips")
    suspend fun countClips(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClip(clip: ClipEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClips(clips: List<ClipEntity>)

    @Update
    suspend fun updateClip(clip: ClipEntity)

    @Query("DELETE FROM clips WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM clips WHERE status = :postedLabel")
    suspend fun deleteAllByStatus(postedLabel: String = ClipStatus.POSTED.label): Int

    @Query("DELETE FROM clips")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAllClips(clips: List<ClipEntity>) {
        deleteAll()
        if (clips.isNotEmpty()) {
            upsertClips(clips)
        }
    }
}
