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
import java.time.LocalDateTime
import javax.inject.Inject
import com.sumeet.cadence.data.model.ActivityLog
import com.sumeet.cadence.data.AppPreferences
import com.sumeet.cadence.data.FocusState

data class HomeUiState(
    val isLoading: Boolean = true,
    val currentBlock: RoutineBlock? = null,
    val upcomingBlocks: List<RoutineBlock> = emptyList(),
    val allBlocks: List<RoutineBlock> = emptyList(),
    val completedBlockIds: Set<String> = emptySet(),
    val tasks: List<Task> = emptyList(),
    val tasksDone: Int = 0,
    val tasksTotal: Int = 0,
    val blocksDone: Int = 0,
    val blocksTotal: Int = 0,
    val streak: Int = 0,
    val dateKey: String = todayDateKey()
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val routineRepo: RoutineRepository,
    private val taskRepo: TaskRepository,
    private val prefs: AppPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    // Pomodoro State
    private val _pomoTimeLeft = MutableStateFlow(prefs.pomoLength.value.toInt() * 60)
    val pomoTimeLeft = _pomoTimeLeft.asStateFlow()

    private val _isPomoRunning = MutableStateFlow(false)
    val isPomoRunning = _isPomoRunning.asStateFlow()

    private var allBlocks: List<RoutineBlock> = emptyList()
    private var allTasks: MutableList<Task> = mutableListOf()
    private var completedBlockIds: MutableSet<String> = mutableSetOf()

    init {
        loadData()
        startClockTick()
        startPomoTick()
    }

    private fun loadData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            // Fetch blocks and tasks concurrently or sequentially
            allBlocks = routineRepo.getTodaysBlocks()
            allTasks = taskRepo.getTasksForDate(todayDateKey()).toMutableList()
            
            // Fetch today's activity logs to know what's already done/skipped
            val logs = routineRepo.getTodayActivityLogs(todayDateKey())
            completedBlockIds = logs.map { it.blockId }.toMutableSet()
            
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

    private fun startPomoTick() {
        viewModelScope.launch {
            while (true) {
                if (_isPomoRunning.value && _pomoTimeLeft.value > 0) {
                    _pomoTimeLeft.value -= 1
                    if (_pomoTimeLeft.value == 0) {
                        _isPomoRunning.value = false
                        FocusState.setFocusing(false)
                        // Play sound or notification logic would go here if enabled
                    }
                }
                delay(1000)
            }
        }
    }

    fun startPomodoro() {
        _isPomoRunning.value = true
        FocusState.setFocusing(true)
    }

    fun pausePomodoro() {
        _isPomoRunning.value = false
        FocusState.setFocusing(false)
    }

    fun resetPomodoro() {
        _isPomoRunning.value = false
        FocusState.setFocusing(false)
        _pomoTimeLeft.value = prefs.pomoLength.value.toInt() * 60
    }

    private fun refresh() {
        val nowMin = LocalTime.now().let { it.hour * 60 + it.minute }
        
        // Exclude blocks that are already completed/skipped
        val pendingBlocks = allBlocks.filter { it.id !in completedBlockIds }
        
        val current = pendingBlocks.firstOrNull { toMinutes(it.startTime) <= nowMin && nowMin < toMinutes(it.endTime) }
        val upcoming = pendingBlocks.filter { toMinutes(it.startTime) > nowMin }.take(3)
        
        // Reset pomo if block changed
        if (_uiState.value.currentBlock?.id != current?.id) {
            resetPomodoro()
        }
        
        _uiState.update {
            it.copy(
                isLoading = false,
                currentBlock = current,
                upcomingBlocks = upcoming,
                allBlocks = allBlocks.toList(),
                completedBlockIds = completedBlockIds.toSet(),
                tasks = allTasks.toList(),
                tasksDone = allTasks.count { t -> t.done },
                tasksTotal = allTasks.size,
                blocksDone = completedBlockIds.size,
                blocksTotal = allBlocks.size,
                streak = calculateStreak()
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

    fun updateTask(taskId: String, newText: String) {
        val idx = allTasks.indexOfFirst { it.id == taskId }
        if (idx != -1) {
            allTasks[idx] = allTasks[idx].copy(text = newText)
            refresh()
            viewModelScope.launch {
                taskRepo.updateTaskText(taskId, newText)
            }
        }
    }

    fun deleteTask(taskId: String) {
        val idx = allTasks.indexOfFirst { it.id == taskId }
        if (idx != -1) {
            allTasks.removeAt(idx)
            refresh()
            viewModelScope.launch {
                taskRepo.deleteTask(taskId)
            }
        }
    }

    fun updateBlock(block: RoutineBlock) {
        val idx = allBlocks.indexOfFirst { it.id == block.id }
        if (idx != -1) {
            val updatedList = allBlocks.toMutableList()
            updatedList[idx] = block
            allBlocks = updatedList.toList()
            refresh()
            viewModelScope.launch {
                routineRepo.updateBlock(block)
            }
        }
    }

    fun deleteBlock(blockId: String) {
        val idx = allBlocks.indexOfFirst { it.id == blockId }
        if (idx != -1) {
            val updatedList = allBlocks.toMutableList()
            updatedList.removeAt(idx)
            allBlocks = updatedList.toList()
            refresh()
            viewModelScope.launch {
                routineRepo.deleteBlock(blockId)
            }
        }
    }

    fun markBlockDone(block: RoutineBlock) {
        logActivity(block, "done")
    }

    fun markBlockSkipped(block: RoutineBlock) {
        logActivity(block, "skipped")
    }

    private fun logActivity(block: RoutineBlock, status: String) {
        completedBlockIds.add(block.id)
        refresh()
        
        viewModelScope.launch {
            val log = ActivityLog(
                blockId = block.id,
                dateKey = todayDateKey(),
                status = status,
                category = block.category,
                durationMin = toMinutes(block.endTime) - toMinutes(block.startTime),
                completedAt = LocalDateTime.now().toString()
            )
            routineRepo.logActivity(log)
        }
    }

    private fun calculateStreak(): Int {
        // Simple streak: count consecutive days with at least one 'done' entry in activity_log.
        // We'll compute this from the in-memory snapshot each refresh cycle.
        // For now, return 0 and let a separate load populate it.
        return _uiState.value.streak
    }

    fun loadStreak() {
        viewModelScope.launch {
            try {
                var streak = 0
                var checkDate = java.time.LocalDate.now()
                repeat(60) { // check up to 60 past days
                    val key = checkDate.toString()
                    val logs = routineRepo.getTodayActivityLogs(key)
                    if (logs.any { it.status == "done" }) {
                        streak++
                        checkDate = checkDate.minusDays(1)
                    } else {
                        return@repeat
                    }
                }
                _uiState.update { it.copy(streak = streak) }
            } catch (e: Exception) { /* ignore */ }
        }
    }
}
