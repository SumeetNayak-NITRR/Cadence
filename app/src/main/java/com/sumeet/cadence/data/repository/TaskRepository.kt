package com.sumeet.cadence.data.repository

import android.util.Log
import com.sumeet.cadence.data.SupabaseClient
import com.sumeet.cadence.data.model.Task
import io.github.jan.supabase.postgrest.from
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepository @Inject constructor() {

    private val TAG = "TaskRepository"
    private val db get() = SupabaseClient.client

    suspend fun getTasksForDate(dateKey: String): List<Task> {
        Log.d(TAG, "Fetching tasks for date: $dateKey")
        return try {
            val result = db.from("tasks")
                .select { filter { eq("date_key", dateKey) } }
                .decodeList<Task>()
                .sortedBy { it.createdAt }
            Log.d(TAG, "Fetched ${result.size} tasks for $dateKey")
            result
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching tasks for $dateKey: ${e::class.simpleName}: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun addTask(task: Task): Boolean {
        Log.d(TAG, "Adding task: ${task.text}")
        return try {
            db.from("tasks").insert(task)
            Log.d(TAG, "Task added successfully: ${task.id}")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error adding task '${task.text}': ${e::class.simpleName}: ${e.message}", e)
            false
        }
    }

    suspend fun toggleTask(taskId: String, done: Boolean): Boolean {
        Log.d(TAG, "Toggling task $taskId to done=$done")
        return try {
            db.from("tasks")
                .update({ set("done", done) }) { filter { eq("id", taskId) } }
            Log.d(TAG, "Task $taskId toggled to done=$done")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error toggling task $taskId: ${e::class.simpleName}: ${e.message}", e)
            false
        }
    }

    suspend fun updateTaskText(taskId: String, text: String): Boolean {
        return try {
            db.from("tasks")
                .update({ set("text", text) }) { filter { eq("id", taskId) } }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error updating task text: ${e.message}", e)
            false
        }
    }

    suspend fun deleteTask(taskId: String): Boolean {
        return try {
            db.from("tasks").delete { filter { eq("id", taskId) } }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting task $taskId: ${e.message}", e)
            false
        }
    }
}
