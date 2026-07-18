package com.sumeet.cadence.data.sync

import android.util.Log
import com.sumeet.cadence.data.SupabaseClient
import com.sumeet.cadence.data.local.dao.ActivityLogDao
import com.sumeet.cadence.data.local.dao.GoalDao
import com.sumeet.cadence.data.local.dao.RoutineBlockDao
import com.sumeet.cadence.data.local.dao.TaskDao
import com.sumeet.cadence.data.local.entity.toEntity
import com.sumeet.cadence.data.model.ActivityLog
import com.sumeet.cadence.data.model.Goal
import com.sumeet.cadence.data.model.RoutineBlock
import com.sumeet.cadence.data.model.Task
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncManager @Inject constructor(
    private val blockDao: RoutineBlockDao,
    private val taskDao: TaskDao,
    private val goalDao: GoalDao,
    private val logDao: ActivityLogDao
) {
    private val TAG = "SyncManager"
    private val db get() = SupabaseClient.client
    private val bgScope = CoroutineScope(Dispatchers.IO)

    fun syncAll() {
        bgScope.launch {
            Log.d(TAG, "Starting 2-way sync...")
            // Pull from remote
            syncBlocks()
            syncTasks()
            syncGoals()
            syncActivityLogs()
            // Push local data
            pushLocalData()
            Log.d(TAG, "Sync complete!")
        }
    }

    private suspend fun syncBlocks() {
        try {
            // Pull from remote
            val remoteBlocks = db.from("routine_blocks").select().decodeList<RoutineBlock>()
            if (remoteBlocks.isNotEmpty()) {
                val entities = remoteBlocks.map { it.toEntity() }
                blockDao.upsertAll(entities)
                Log.d(TAG, "Pulled ${entities.size} blocks from remote")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to sync blocks: ${e.message}")
        }
    }

    private suspend fun syncTasks() {
        try {
            val remoteTasks = db.from("tasks").select().decodeList<Task>()
            if (remoteTasks.isNotEmpty()) {
                val entities = remoteTasks.map { it.toEntity() }
                taskDao.upsertAll(entities)
                Log.d(TAG, "Pulled ${entities.size} tasks from remote")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to sync tasks: ${e.message}")
        }
    }

    private suspend fun syncGoals() {
        try {
            val remoteGoals = db.from("goals").select().decodeList<Goal>()
            if (remoteGoals.isNotEmpty()) {
                val entities = remoteGoals.map { it.toEntity() }
                goalDao.upsertAll(entities)
                Log.d(TAG, "Pulled ${entities.size} goals from remote")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to sync goals: ${e.message}")
        }
    }

    private suspend fun syncActivityLogs() {
        try {
            val remoteLogs = db.from("activity_log").select().decodeList<ActivityLog>()
            if (remoteLogs.isNotEmpty()) {
                remoteLogs.forEach { log -> logDao.upsert(log.toEntity()) }
                Log.d(TAG, "Pulled ${remoteLogs.size} activity logs from remote")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to sync activity logs: ${e.message}")
        }
    }

    private suspend fun pushLocalData() {
        try {
            val blocks = blockDao.getAllBlocksOnce().map { it.toModel() }
            if (blocks.isNotEmpty()) {
                db.from("routine_blocks").upsert(blocks)
            }

            val tasks = taskDao.getAllTasksOnce().map { it.toModel() }
            if (tasks.isNotEmpty()) {
                db.from("tasks").upsert(tasks)
            }

            val goals = goalDao.getAllGoalsOnce().map { it.toModel() }
            if (goals.isNotEmpty()) {
                db.from("goals").upsert(goals)
            }

            val logs = logDao.getAllActivityLogsOnce().map { it.toModel() }
            if (logs.isNotEmpty()) {
                db.from("activity_log").upsert(logs)
            }

            Log.d(TAG, "Pushed local data to remote successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to push local data: ${e.message}")
        }
    }
}
