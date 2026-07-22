package com.sumeet.cadence.data.repository

import android.util.Log
import com.sumeet.cadence.data.SupabaseClient
import com.sumeet.cadence.data.local.dao.TaskDao
import com.sumeet.cadence.data.local.entity.TaskEntity
import com.sumeet.cadence.data.local.entity.toEntity
import com.sumeet.cadence.data.model.Task
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepository @Inject constructor(
    private val dao: TaskDao,
    private val authRepository: AuthRepository
) {
    private val TAG = "TaskRepository"
    private val db get() = SupabaseClient.client
    private val bgScope = CoroutineScope(Dispatchers.IO)

    // ─── Read (always Room) ───────────────────────────────────────────────────

    /**
     * Reactive Flow: today's tasks + incomplete rolled-over tasks from prior days.
     * Combined into a single observable list — UI updates automatically.
     */
    fun getTasksFlow(dateKey: String): Flow<List<Task>> =
        dao.getTasksForDate(dateKey).map { todayEntities ->
            todayEntities.map { it.toModel() }
        }

    fun getTasksForGoal(goalId: String): Flow<List<Task>> =
        dao.getTasksForGoal(goalId).map { entities ->
            entities.map { it.toModel() }
        }

    fun getAllTasksFlow(): Flow<List<Task>> =
        dao.getAllTasksFlow().map { entities ->
            entities.map { it.toModel() }
        }

    /**
     * One-shot: today's tasks PLUS rollover tasks from previous days.
     * Used on app startup to populate the ViewModel.
     */
    suspend fun getTasksForDate(dateKey: String): List<Task> {
        return dao.getTasksForDateOnce(dateKey).map { it.toModel() }
    }

    // ─── Write (Room first, Supabase in background) ───────────────────────────

    suspend fun addTask(task: Task): Boolean {
        val userId = authRepository.getUserId()
        val taskWithUser = if (userId != null) task.copy(userId = userId) else task
        return try {
            dao.upsert(taskWithUser.toEntity())
            bgScope.launch {
                try { db.from("tasks").upsert(taskWithUser) }
                catch (e: Exception) { Log.w(TAG, "Supabase sync failed for addTask: ${e.message}") }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error adding task to Room: ${e.message}", e)
            false
        }
    }

    suspend fun toggleTask(taskId: String, done: Boolean): Boolean {
        return try {
            val completedAt = if (done) LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE) else null
            dao.setDone(taskId, done, completedAt)
            val newStatus = if (done) "done" else "todo"
            dao.setStatus(taskId, newStatus, done)
            bgScope.launch {
                try { db.from("tasks").update({ 
                    set("done", done)
                    set("status", newStatus)
                }) { filter { eq("id", taskId) } } }
                catch (e: Exception) { Log.w(TAG, "Supabase sync failed for toggleTask: ${e.message}") }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error toggling task in Room: ${e.message}", e)
            false
        }
    }

    suspend fun updateTaskStatus(taskId: String, status: String): Boolean {
        val done = status == "done"
        return try {
            dao.setStatus(taskId, status, done)
            bgScope.launch {
                try { db.from("tasks").update({
                    set("status", status)
                    set("done", done)
                }) { filter { eq("id", taskId) } } }
                catch (e: Exception) { Log.w(TAG, "Supabase sync failed for updateTaskStatus: ${e.message}") }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error updating task status in Room: ${e.message}", e)
            false
        }
    }

    suspend fun updateTask(task: Task): Boolean {
        return try {
            dao.upsert(task.toEntity())
            bgScope.launch {
                try { db.from("tasks").upsert(task) }
                catch (e: Exception) { Log.w(TAG, "Supabase sync failed for updateTask: ${e.message}") }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error updating task in Room: ${e.message}", e)
            false
        }
    }

    suspend fun updateTaskText(taskId: String, text: String): Boolean {
        return try {
            dao.updateText(taskId, text)
            bgScope.launch {
                try { db.from("tasks").update({ set("text", text) }) { filter { eq("id", taskId) } } }
                catch (e: Exception) { Log.w(TAG, "Supabase sync failed for updateText: ${e.message}") }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error updating task text in Room: ${e.message}", e)
            false
        }
    }

    suspend fun deleteTask(taskId: String): Boolean {
        return try {
            dao.deleteById(taskId)
            bgScope.launch {
                try { db.from("tasks").delete { filter { eq("id", taskId) } } }
                catch (e: Exception) { Log.w(TAG, "Supabase sync failed for deleteTask: ${e.message}") }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting task from Room: ${e.message}", e)
            false
        }
    }

    // ─── Remote Sync ─────────────────────────────────────────────────────────

    suspend fun syncFromSupabase(dateKey: String) {
        val userId = authRepository.getUserId() ?: return
        try {
            val remoteTasks = db.from("tasks")
                .select { filter {
                    eq("user_id", userId)
                    gte("date_key", sevenDaysAgo())
                }}
                .decodeList<Task>()
            val entities = remoteTasks.map { it.toEntity() }
            dao.upsertAll(entities)
            Log.d(TAG, "Synced ${entities.size} tasks from Supabase → Room")
        } catch (e: Exception) {
            Log.w(TAG, "Supabase pull sync failed: ${e.message}")
        }
    }

    private fun sevenDaysAgo(): String =
        LocalDate.now().minusDays(7).format(DateTimeFormatter.ISO_LOCAL_DATE)
}
