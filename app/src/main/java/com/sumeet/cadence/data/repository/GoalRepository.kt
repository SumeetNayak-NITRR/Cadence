package com.sumeet.cadence.data.repository

import android.util.Log
import com.sumeet.cadence.data.SupabaseClient
import com.sumeet.cadence.data.local.dao.GoalDao
import com.sumeet.cadence.data.local.entity.toEntity
import com.sumeet.cadence.data.model.Goal
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GoalRepository @Inject constructor(
    private val dao: GoalDao,
    private val authRepository: AuthRepository
) {
    private val TAG = "GoalRepository"
    private val db get() = SupabaseClient.client
    private val bgScope = CoroutineScope(Dispatchers.IO)
    
    fun getActiveGoalsFlow(): Flow<List<Goal>> =
        dao.getActiveGoalsFlow().map { entities ->
            entities.map { it.toModel() }
        }
        
    suspend fun addGoal(goal: Goal): Boolean {
        val userId = authRepository.getUserId()
        val goalWithUser = if (userId != null) goal.copy(userId = userId) else goal
        return try {
            dao.upsert(goalWithUser.toEntity())
            bgScope.launch {
                try { db.from("goals").upsert(goalWithUser) }
                catch (e: Exception) { Log.w(TAG, "Supabase sync failed for addGoal: ${e.message}") }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error adding goal to Room: ${e.message}", e)
            false
        }
    }
    
    suspend fun updateGoalProgress(goalId: String, incrementValue: Double): Boolean {
        return try {
            val now = Instant.now().toString()
            dao.updateProgress(goalId, incrementValue, now)
            bgScope.launch {
                try { db.from("goals").update({ set("current_value", incrementValue) }) { filter { eq("id", goalId) } } }
                catch (e: Exception) { Log.w(TAG, "Supabase sync failed for updateProgress: ${e.message}") }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error updating goal in Room: ${e.message}", e)
            false
        }
    }
    
    suspend fun incrementGoalProgress(goalId: String, incrementValue: Double): Boolean {
        return try {
            val now = Instant.now().toString()
            dao.incrementProgress(goalId, incrementValue, now)
            bgScope.launch {
                // Relying on Room as source of truth until next full sync 
                // or we could fetch and update. 
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error incrementing goal in Room: ${e.message}", e)
            false
        }
    }
    
    suspend fun markGoalInactive(goalId: String): Boolean {
        return try {
            val now = Instant.now().toString()
            dao.markInactive(goalId, now)
            bgScope.launch {
                try { db.from("goals").update({ set("active", false) }) { filter { eq("id", goalId) } } }
                catch (e: Exception) { Log.w(TAG, "Supabase sync failed for markInactive: ${e.message}") }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error marking goal inactive in Room: ${e.message}", e)
            false
        }
    }
    
    suspend fun deleteGoal(goalId: String): Boolean {
        return try {
            dao.deleteById(goalId)
            bgScope.launch {
                try { db.from("goals").delete { filter { eq("id", goalId) } } }
                catch (e: Exception) { Log.w(TAG, "Supabase sync failed for deleteGoal: ${e.message}") }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting goal in Room: ${e.message}", e)
            false
        }
    }
    
    suspend fun updateGoal(goal: Goal): Boolean {
        return try {
            dao.upsert(goal.toEntity())
            bgScope.launch {
                try { db.from("goals").update(goal) { filter { eq("id", goal.id) } } }
                catch (e: Exception) { Log.w(TAG, "Supabase sync failed for updateGoal: ${e.message}") }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error updating goal in Room: ${e.message}", e)
            false
        }
    }
}
