package com.sumeet.cadence.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumeet.cadence.data.model.RoutineBlock
import com.sumeet.cadence.data.model.Task
import com.sumeet.cadence.data.repository.RoutineRepository
import com.sumeet.cadence.data.repository.TaskRepository
import com.sumeet.cadence.util.todayDateKey
import com.sumeet.cadence.util.toMinutes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime
import javax.inject.Inject

data class HomeUiState(
    val isLoading: Boolean = true,
    val currentBlock: RoutineBlock? = null,
    val upcomingBlocks: List<RoutineBlock> = emptyList(),
    val tasks: List<Task> = emptyList(),
    val tasksDone: Int = 0,
    val tasksTotal: Int = 0,
    val dateKey: String = todayDateKey()
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val routineRepo: RoutineRepository,
    private val taskRepo: TaskRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var allBlocks: List<RoutineBlock> = emptyList()
    private var allTasks: MutableList<Task> = mutableListOf()

    init {
        loadData()
        startClockTick()
    }

    private fun loadData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            // Fetch blocks and tasks concurrently or sequentially
            allBlocks = routineRepo.getTodaysBlocks()
            allTasks = taskRepo.getTasksForDate(todayDateKey()).toMutableList()
            refresh()
        }
    }

    private fun startClockTick() {
        viewModelScope.launch {
            while (true) {
                if (!uiState.value.isLoading) {
                    refresh()
                }
                delay(30_000)
            }
        }
    }

    private fun refresh() {
        val nowMin = LocalTime.now().let { it.hour * 60 + it.minute }
        val current = allBlocks.firstOrNull { toMinutes(it.startTime) <= nowMin && nowMin < toMinutes(it.endTime) }
        val upcoming = allBlocks.filter { toMinutes(it.startTime) > nowMin }.take(3)
        _uiState.update {
            it.copy(
                isLoading = false,
                currentBlock = current,
                upcomingBlocks = upcoming,
                tasks = allTasks.toList(),
                tasksDone = allTasks.count { t -> t.done },
                tasksTotal = allTasks.size
            )
        }
    }

    fun toggleTask(taskId: String) {
        val idx = allTasks.indexOfFirst { it.id == taskId }
        if (idx != -1) {
            val task = allTasks[idx]
            val newDone = !task.done
            // Optimistic update locally
            allTasks[idx] = task.copy(done = newDone)
            refresh()
            // Sync to Supabase
            viewModelScope.launch {
                taskRepo.toggleTask(taskId, newDone)
            }
        }
    }

    fun addTask(text: String) {
        val newTask = Task(text = text, dateKey = todayDateKey(), done = false)
        // Optimistic update locally
        allTasks.add(newTask)
        refresh()
        // Sync to Supabase
        viewModelScope.launch {
            taskRepo.addTask(newTask)
        }
    }

    fun markBlockDone(block: RoutineBlock) { /* TODO Phase 3: write to activity_log */ }
    fun markBlockSkipped(block: RoutineBlock) { /* TODO Phase 3: write to activity_log */ }
}
