package com.sumeet.cadence.data.repository

import android.util.Log
import com.sumeet.cadence.data.SupabaseClient
import com.sumeet.cadence.data.model.RoutineBlock
import com.sumeet.cadence.data.model.ActivityLog
import io.github.jan.supabase.postgrest.from
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoutineRepository @Inject constructor() {

    private val TAG = "RoutineRepository"
    private val db get() = SupabaseClient.client

    suspend fun getTodaysBlocks(): List<RoutineBlock> {
        val todayDow = LocalDate.now().dayOfWeek.value % 7 // 0=Sun…6=Sat
        Log.d(TAG, "Fetching today's blocks. Day of week (0=Sun): $todayDow")
        return try {
            val all = db.from("routine_blocks")
                .select()
                .decodeList<RoutineBlock>()
            Log.d(TAG, "Total blocks from Supabase: ${all.size}")
            val filtered = all.filter { block -> todayDow in block.days }
                .sortedBy { it.sortOrder }
            Log.d(TAG, "Blocks after day filter: ${filtered.size}")
            filtered
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching today's blocks: ${e::class.simpleName}: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun getAllBlocks(): List<RoutineBlock> {
        Log.d(TAG, "Fetching all blocks")
        return try {
            val result = db.from("routine_blocks")
                .select()
                .decodeList<RoutineBlock>()
                .sortedBy { it.sortOrder }
            Log.d(TAG, "Fetched ${result.size} total blocks")
            result
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching all blocks: ${e::class.simpleName}: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun addBlock(block: RoutineBlock): Boolean {
        return try { db.from("routine_blocks").insert(block); true }
        catch (e: Exception) {
            Log.e(TAG, "Error adding block: ${e.message}", e)
            false
        }
    }

    suspend fun updateBlock(block: RoutineBlock): Boolean {
        return try {
            db.from("routine_blocks").update(block) { filter { eq("id", block.id) } }; true
        } catch (e: Exception) {
            Log.e(TAG, "Error updating block: ${e.message}", e)
            false
        }
    }

    suspend fun deleteBlock(blockId: String): Boolean {
        return try {
            db.from("routine_blocks").delete { filter { eq("id", blockId) } }; true
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting block: ${e.message}", e)
            false
        }
    }

    suspend fun logActivity(log: ActivityLog): Boolean {
        return try {
            // Delete existing log for this block today to avoid unique constraint requirement of upsert
            try {
                db.from("activity_log").delete { 
                    filter { 
                        eq("block_id", log.blockId)
                        eq("date_key", log.dateKey)
                    }
                }
            } catch (e: Exception) {
                // Ignore delete errors (might not exist)
            }
            
            // Insert the new log
            db.from("activity_log").insert(log)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error logging activity: ${e.message}", e)
            false
        }
    }

    suspend fun getTodayActivityLogs(dateKey: String): List<ActivityLog> {
        return try {
            db.from("activity_log")
                .select { filter { eq("date_key", dateKey) } }
                .decodeList<ActivityLog>()
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching activity logs: ${e.message}", e)
            emptyList()
        }
    }
}
