package com.example.abhayhealth.feature.visualhealth.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VisualHealthDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertSession(session: VisualHealthEntity): Long

    @Query("SELECT * FROM visual_health_sessions WHERE accountUid = :accountUid ORDER BY timestamp DESC")
    fun getSessionsByAccount(accountUid: String): Flow<List<VisualHealthEntity>>

    @Query("SELECT * FROM visual_health_sessions WHERE id = :id AND accountUid = :accountUid")
    fun getSessionById(id: String, accountUid: String): VisualHealthEntity?

    @Query("DELETE FROM visual_health_sessions WHERE accountUid = :accountUid")
    fun deleteAllByAccount(accountUid: String): Int
}
