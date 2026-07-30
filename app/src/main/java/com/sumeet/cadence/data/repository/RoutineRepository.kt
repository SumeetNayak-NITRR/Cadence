package com.sumeet.cadence.data.repository

import android.util.Log
import com.sumeet.cadence.data.SupabaseClient
import com.sumeet.cadence.data.local.dao.RoutineBlockDao
import com.sumeet.cadence.data.local.entity.RoutineBlockEntity
import com.sumeet.cadence.data.local.entity.toEntity
import com.sumeet.cadence.data.model.ActivityLog
import com.sumeet.cadence.data.model.RoutineBlock
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoutineRepository @Inject constructor(
    private val dao: RoutineBlockDao,
    private val logDao: com.sumeet.cadence.data.local.dao.ActivityLogDao,
    private val authRepository: AuthRepository
) {
    private val TAG = "RoutineRepository"
    private val db get() = SupabaseClient.client
    private val bgScope = CoroutineScope(Dispatchers.IO)

    // ─── Read (always Room — fast + offline) ─────────────────────────────────

    /** Reactive Flow — UI updates automatically when Room changes */
    fun getTodayBlocksFlow(): Flow<List<RoutineBlock>> {
        val dayOfWeek = LocalDate.now().dayOfWeek.value // 1=Mon…7=Sun
        return dao.getBlocksForDay(dayOfWeek).map { entities ->
            entities.map { it.toModel() }
        }
    }

    /** One-shot for cases that don't need reactivity */
    suspend fun getTodaysBlocks(): List<RoutineBlock> {
        val dayOfWeek = LocalDate.now().dayOfWeek.value
        return dao.getAllBlocksOnce()
            .filter { dayOfWeek in it.days.split(",").mapNotNull { d -> d.trim().toIntOrNull() } }
            .map { it.toModel() }
            .sortedBy { it.sortOrder }
    }

    fun getAllBlocksFlow(): Flow<List<RoutineBlock>> =
        dao.getAllBlocks().map { entities -> entities.map { it.toModel() } }

    suspend fun getAllBlocksOnce(): List<RoutineBlock> =
        dao.getAllBlocksOnce().map { it.toModel() }

    // ─── Write (Room first, Supabase in background) ───────────────────────────

    suspend fun addBlock(block: RoutineBlock): Boolean {
        val userId = authRepository.getUserId()
        val blockWithUser = if (userId != null) block.copy(userId = userId) else block
        return try {
            dao.upsert(blockWithUser.toEntity())
            bgScope.launch {
                try { db.from("routine_blocks").upsert(blockWithUser) }
                catch (e: Exception) { Log.w(TAG, "Supabase sync failed for addBlock: ${e.message}") }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error adding block to Room: ${e.message}", e)
            false
        }
    }

    suspend fun updateBlock(block: RoutineBlock): Boolean {
        return try {
            dao.upsert(block.toEntity())
            bgScope.launch {
                try { db.from("routine_blocks").update(block) { filter { eq("id", block.id) } } }
                catch (e: Exception) { Log.w(TAG, "Supabase sync failed for updateBlock: ${e.message}") }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error updating block in Room: ${e.message}", e)
            false
        }
    }

    suspend fun deleteBlock(blockId: String): Boolean {
        return try {
            dao.deleteById(blockId)
            bgScope.launch {
                try { db.from("routine_blocks").delete { filter { eq("id", blockId) } } }
                catch (e: Exception) { Log.w(TAG, "Supabase sync failed for deleteBlock: ${e.message}") }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting block from Room: ${e.message}", e)
            false
        }
    }

    suspend fun deleteAllBlocks(): Boolean {
        val userId = authRepository.getUserId()
        return try {
            dao.deleteAll()
            bgScope.launch {
                try { 
                    if (userId != null) {
                        db.from("routine_blocks").delete { filter { eq("user_id", userId) } } 
                    }
                } 
                catch (e: Exception) { Log.w(TAG, "Supabase sync failed for deleteAllBlocks: ${e.message}") }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting all blocks from Room: ${e.message}", e)
            false
        }
    }

    // ─── Activity Logs ────────────────────────────────────────────────────────

    suspend fun getTodayActivityLogs(dateKey: String): List<ActivityLog> {
        return try {
            logDao.getLogsForDateOnce(dateKey).map { it.toModel() }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching activity logs from Room: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun getAllActivityLogs(): List<ActivityLog> {
        return try {
            logDao.getAllActivityLogsOnce().map { it.toModel() }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching all activity logs: ${e.message}", e)
            emptyList()
        }
    }

    fun getLogsForGoal(goalId: String): Flow<List<ActivityLog>> {
        return logDao.getLogsForGoal(goalId).map { list -> list.map { it.toModel() } }
    }

    suspend fun logActivity(log: ActivityLog): Boolean {
        return try {
            // Room: Upsert local
            logDao.upsert(log.toEntity())
            
            // Background Supabase sync
            bgScope.launch {
                try {
                    // Delete + re-insert to avoid duplicate constraint remote side
                    try {
                        db.from("activity_log").delete {
                            filter {
                                eq("block_id", log.blockId)
                                eq("date_key", log.dateKey)
                            }
                        }
                    } catch (_: Exception) {}
                    db.from("activity_log").insert(log)
                } catch (e: Exception) {
                    Log.w(TAG, "Supabase sync failed for logActivity: ${e.message}")
                }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error logging activity to Room: ${e.message}", e)
            false
        }
    }

    // ─── Remote Sync (pull Supabase → Room) ──────────────────────────────────

    suspend fun syncFromSupabase() {
        val userId = authRepository.getUserId() ?: return
        try {
            val remoteBlocks = db.from("routine_blocks")
                .select { filter { eq("user_id", userId) } }
                .decodeList<RoutineBlock>()
            val entities = remoteBlocks.map { it.toEntity() }
            dao.upsertAll(entities)
            Log.d(TAG, "Synced ${entities.size} blocks from Supabase → Room")
        } catch (e: Exception) {
            Log.w(TAG, "Supabase pull sync failed: ${e.message}")
        }
    }
}
