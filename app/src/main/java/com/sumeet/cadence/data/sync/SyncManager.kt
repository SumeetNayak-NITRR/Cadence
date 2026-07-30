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
import com.sumeet.cadence.data.repository.AuthRepository
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

enum class SyncState { IDLE, SYNCING, SUCCESS, ERROR }

@Singleton
class SyncManager @Inject constructor(
    private val blockDao: RoutineBlockDao,
    private val taskDao: TaskDao,
    private val goalDao: GoalDao,
    private val logDao: ActivityLogDao,
    private val authRepository: AuthRepository
) {
    private val TAG = "SyncManager"
    private val db get() = SupabaseClient.client
    private val bgScope = CoroutineScope(Dispatchers.IO)

    private val _syncState = MutableStateFlow(SyncState.IDLE)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    private val _lastSyncedAt = MutableStateFlow<Long?>(null)
    val lastSyncedAt: StateFlow<Long?> = _lastSyncedAt.asStateFlow()

    private val _syncErrorMessage = MutableStateFlow<String?>(null)
    val syncErrorMessage: StateFlow<String?> = _syncErrorMessage.asStateFlow()

    /**
     * Ensures a valid auth session exists, then pulls remote data into Room
     * and pushes local data to Supabase. Safe to call multiple times.
     */
    fun syncAll() {
        bgScope.launch {
            if (_syncState.value == SyncState.SYNCING) {
                Log.d(TAG, "Sync already in progress, skipping.")
                return@launch
            }

            _syncState.value = SyncState.SYNCING
            Log.d(TAG, "Starting 2-way sync...")

            // Gate: ensure a valid session before touching Supabase
            val sessionOk = authRepository.ensureSession()
            if (!sessionOk) {
                Log.w(TAG, "No valid auth session — skipping remote sync.")
                _syncState.value = SyncState.ERROR
                return@launch
            }

            var success = true

            // Pull from remote (with per-operation retry)
            success = success and retryOp("syncBlocks") { syncBlocks() }
            success = success and retryOp("syncTasks") { syncTasks() }
            success = success and retryOp("syncGoals") { syncGoals() }
            success = success and retryOp("syncActivityLogs") { syncActivityLogs() }

            // Push local data to remote
            success = success and retryOp("pushLocalData") { pushLocalData() }

            if (success) {
                _lastSyncedAt.value = System.currentTimeMillis()
                _syncState.value = SyncState.SUCCESS
                Log.d(TAG, "Sync complete!")
            } else {
                _syncState.value = SyncState.ERROR
                Log.w(TAG, "Sync completed with errors.")
            }
        }
    }

    /**
     * Retries a suspend operation up to [maxAttempts] times with exponential backoff.
     * Returns true if the operation succeeded at least once.
     */
    private suspend fun retryOp(
        name: String,
        maxAttempts: Int = 3,
        op: suspend () -> Unit
    ): Boolean {
        repeat(maxAttempts) { attempt ->
            try {
                op()
                return true
            } catch (e: Exception) {
                val delayMs = (500L * (attempt + 1))
                val errorMsg = e.message ?: "Unknown error"
                Log.w(TAG, "[$name] attempt ${attempt + 1} failed: $errorMsg. Retrying in ${delayMs}ms...")
                _syncErrorMessage.value = "[$name] failed: $errorMsg"
                delay(delayMs)
            }
        }
        Log.e(TAG, "[$name] all $maxAttempts attempts failed.")
        return false
    }

    // ─── Pull operations ──────────────────────────────────────────────────────

    private suspend fun syncBlocks() {
        val userId = authRepository.getUserId() ?: return
        val remoteBlocks = db.from("routine_blocks")
            .select { filter { eq("user_id", userId) } }
            .decodeList<RoutineBlock>()
        if (remoteBlocks.isNotEmpty()) {
            blockDao.upsertAll(remoteBlocks.map { it.toEntity() })
            Log.d(TAG, "Pulled ${remoteBlocks.size} blocks from remote")
        }
    }

    private suspend fun syncTasks() {
        val userId = authRepository.getUserId() ?: return
        val remoteTasks = db.from("tasks")
            .select { filter { eq("user_id", userId) } }
            .decodeList<Task>()
        if (remoteTasks.isNotEmpty()) {
            taskDao.upsertAll(remoteTasks.map { it.toEntity() })
            Log.d(TAG, "Pulled ${remoteTasks.size} tasks from remote")
        }
    }

    private suspend fun syncGoals() {
        val userId = authRepository.getUserId() ?: return
        val remoteGoals = db.from("goals")
            .select { filter { eq("user_id", userId) } }
            .decodeList<Goal>()
        if (remoteGoals.isNotEmpty()) {
            goalDao.upsertAll(remoteGoals.map { it.toEntity() })
            Log.d(TAG, "Pulled ${remoteGoals.size} goals from remote")
        }
    }

    private suspend fun syncActivityLogs() {
        val userId = authRepository.getUserId() ?: return
        val remoteLogs = db.from("activity_log")
            .select { filter { eq("user_id", userId) } }
            .decodeList<ActivityLog>()
        if (remoteLogs.isNotEmpty()) {
            remoteLogs.forEach { logDao.upsert(it.copy(userId = userId).toEntity()) }
            Log.d(TAG, "Pulled ${remoteLogs.size} activity logs from remote")
        }
    }

    // ─── Push operation ───────────────────────────────────────────────────────

    private suspend fun pushLocalData() {
        val userId = authRepository.getUserId() ?: return

        // Clean up any legacy mock data with invalid UUIDs that would crash Supabase
        logDao.clearMockLogs()
        taskDao.clearMockTasks()
        
        // Clean up any orphaned foreign keys locally BEFORE pushing
        logDao.clearOrphanLogs()
        logDao.clearOrphanLogsByGoal()
        taskDao.clearOrphanTasksByBlock()
        taskDao.clearOrphanTasksByGoal()

        val blocks = blockDao.getAllBlocksOnce().map { it.toModel().copy(userId = userId) }
        if (blocks.isNotEmpty()) db.from("routine_blocks").upsert(blocks)

        val tasks = taskDao.getAllTasksOnce().map { it.toModel().copy(userId = userId) }
        if (tasks.isNotEmpty()) db.from("tasks").upsert(tasks)

        val goals = goalDao.getAllGoalsOnce().map { it.toModel().copy(userId = userId) }
        if (goals.isNotEmpty()) db.from("goals").upsert(goals)

        val logs = logDao.getAllActivityLogsOnce().map { it.toModel().copy(userId = userId) }
        if (logs.isNotEmpty()) db.from("activity_log").upsert(logs)

        Log.d(TAG, "Pushed local data to remote successfully")
    }
}
