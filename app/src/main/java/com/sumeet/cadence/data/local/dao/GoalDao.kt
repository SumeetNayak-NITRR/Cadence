package com.sumeet.cadence.data.local.dao

import androidx.room.*
import com.sumeet.cadence.data.local.entity.GoalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals WHERE active = 1 ORDER BY updated_at DESC")
    fun getActiveGoalsFlow(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals")
    suspend fun getAllGoalsOnce(): List<GoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goal: GoalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(goals: List<GoalEntity>)

    @Query("UPDATE goals SET current_value = :newValue, updated_at = :updatedAt WHERE id = :goalId")
    suspend fun updateProgress(goalId: String, newValue: Double, updatedAt: String)

    @Query("UPDATE goals SET current_value = current_value + :increment, updated_at = :updatedAt WHERE id = :goalId")
    suspend fun incrementProgress(goalId: String, increment: Double, updatedAt: String)

    @Query("UPDATE goals SET active = 0, updated_at = :updatedAt WHERE id = :goalId")
    suspend fun markInactive(goalId: String, updatedAt: String)

    @Query("DELETE FROM goals WHERE id = :goalId")
    suspend fun deleteById(goalId: String)
}
