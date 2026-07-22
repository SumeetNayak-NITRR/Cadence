package com.sumeet.cadence.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumeet.cadence.data.AppPreferences
import com.sumeet.cadence.data.FocusState
import com.sumeet.cadence.data.model.ActivityLog
import com.sumeet.cadence.data.model.RoutineBlock
import com.sumeet.cadence.data.model.Task
import com.sumeet.cadence.data.repository.RoutineRepository
import com.sumeet.cadence.data.repository.TaskRepository
import com.sumeet.cadence.data.repository.GoalRepository
import com.sumeet.cadence.data.model.Goal
import com.sumeet.cadence.util.todayDateKey
import com.sumeet.cadence.util.toMinutes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject

enum class TaskFilter {
    ALL, TODAY, UPCOMING, INBOX
}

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
    val activeGoals: List<Goal> = emptyList(),
    val streak: Int = 0,
    val dateKey: String = todayDateKey(),
    val dailyBriefInsight: String = "",       // JARVIS: the most actionable goal insight for today
    val dailyBriefGoalName: String = "",      // Which goal the brief is about
    val dailyBriefIsPositive: Boolean = true, // green vs orange tone
    val currentFilter: TaskFilter = TaskFilter.TODAY
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val routineRepo: RoutineRepository,
    private val taskRepo: TaskRepository,
    private val goalRepo: GoalRepository,
    private val prefs: AppPreferences
) : ViewModel() {

    val categories = prefs.categories

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    // Pomodoro state (singleton — survives nav)
    val pomoTimeLeft  = FocusState.pomoTimeLeft
    val isPomoRunning = FocusState.isFocusing

    // In-memory completed block IDs (fetched from Supabase on init, updated locally)
    private var completedBlockIds: MutableSet<String> = mutableSetOf()

    val allBlocksFlow = routineRepo.getAllBlocksFlow()

    init {
        // Observe Room Flow for today's blocks — reactive, no polling
        viewModelScope.launch {
            routineRepo.getTodayBlocksFlow().collect { blocks ->
                _uiState.update { it.copy(allBlocks = blocks, blocksTotal = blocks.size) }
                recalculateBlocks()
            }
        }

        // Load tasks (Room-first with rollover)
        loadTasks()

        // Load completed block IDs from remote
        loadCompletedBlocks()
        
        // Load active goals + compute daily brief
        viewModelScope.launch {
            goalRepo.getActiveGoalsFlow().collect { goals ->
                _uiState.update { it.copy(activeGoals = goals) }
                computeDailyBrief(goals)
            }
        }

        // Clock tick every 30s to refresh time-sensitive state
        startClockTick()

        // Observe pomoLength changes
        viewModelScope.launch {
            prefs.pomoLength.collect { length ->
                if (!FocusState.isFocusing.value) {
                    FocusState.setTimeLeft(length.toInt() * 60)
                }
            }
        }
    }

    private fun loadTasks() {
        viewModelScope.launch {
            val tasks = taskRepo.getTasksForDate(todayDateKey())
            _uiState.update {
                it.copy(
                    tasks      = tasks,
                    tasksDone  = tasks.count { t -> t.done },
                    tasksTotal = tasks.size,
                )
            }
            // After first load, observe the Flow for live updates
            taskRepo.getTasksFlow(todayDateKey()).collect { todayTasks ->
                _uiState.update { state ->
                    state.copy(
                        tasks      = todayTasks,
                        tasksDone  = todayTasks.count { t -> t.done },
                        tasksTotal = todayTasks.size,
                    )
                }
            }
        }
    }

    private fun loadCompletedBlocks() {
        viewModelScope.launch {
            val logs = routineRepo.getTodayActivityLogs(todayDateKey())
            completedBlockIds = logs.map { it.blockId }.toMutableSet()
            _uiState.update { it.copy(completedBlockIds = completedBlockIds.toSet()) }
            recalculateBlocks()
        }
    }

    private fun startClockTick() {
        viewModelScope.launch {
            while (true) {
                delay(30_000)
                recalculateBlocks()
            }
        }
    }

    private fun recalculateBlocks() {
        val nowMin = LocalTime.now().let { it.hour * 60 + it.minute }
        val blocks = _uiState.value.allBlocks
        val pending = blocks.filter { it.id !in completedBlockIds }
        val current  = pending.firstOrNull { toMinutes(it.startTime) <= nowMin && nowMin < toMinutes(it.endTime) }
        val upcoming = pending.filter { toMinutes(it.startTime) > nowMin }.take(3)

        if (_uiState.value.currentBlock?.id != current?.id) {
            if (!FocusState.isFocusing.value) {
                FocusState.setTimeLeft(prefs.pomoLength.value.toInt() * 60)
            }
        }
        _uiState.update { 
            it.copy(
                isLoading = false,
                currentBlock = current, 
                upcomingBlocks = upcoming,
                completedBlockIds = completedBlockIds.toSet(),
                blocksDone = completedBlockIds.size
            ) 
        }
    }

    private fun computeDailyBrief(goals: List<Goal>) {
        viewModelScope.launch {
            if (goals.isEmpty()) return@launch
            val today = todayDateKey()
            val todayLogs = routineRepo.getTodayActivityLogs(today)
            val todayMinByCategory = todayLogs
                .filter { it.status == "done" }
                .groupBy { it.category?.lowercase() ?: "" }
                .mapValues { it.value.sumOf { l -> l.durationMin ?: 0 } }

            // Find the goal with the biggest gap vs. expected daily progress
            var worstGoal: Goal? = null
            var worstGapMin = Int.MIN_VALUE
            var bestGoal: Goal? = null
            var bestProgressMin = 0

            goals.filter { it.active }.forEach { goal ->
                val cat = goal.category?.lowercase() ?: return@forEach
                val loggedMin = todayMinByCategory[cat] ?: 0

                // Estimate daily target: if targetValue in hours and targetDate set
                val dailyTargetMin = if (goal.targetDate != null && goal.targetValue != null) {
                    try {
                        val targetDate = java.time.LocalDate.parse(goal.targetDate)
                        val today2 = java.time.LocalDate.now()
                        val daysLeft = java.time.temporal.ChronoUnit.DAYS.between(today2, targetDate).coerceAtLeast(1)
                        val remaining = ((goal.targetValue - (goal.currentValue ?: 0.0)).coerceAtLeast(0.0) * 60).toInt()
                        (remaining / daysLeft).toInt()
                    } catch (e: Exception) { 30 }
                } else 30 // default 30 min/day

                val gap = dailyTargetMin - loggedMin
                if (gap > worstGapMin) {
                    worstGapMin = gap
                    worstGoal = goal
                }
                if (loggedMin > bestProgressMin) {
                    bestProgressMin = loggedMin
                    bestGoal = goal
                }
            }

            val (insight, goalName, positive) = when {
                worstGoal != null && worstGapMin > 0 -> {
                    val gapH = worstGapMin / 60
                    val gapM = worstGapMin % 60
                    val gapStr = if (gapH > 0) "${gapH}h ${gapM}m" else "${gapM}m"
                    Triple("You're $gapStr behind today", worstGoal!!.label, false)
                }
                bestGoal != null && bestProgressMin > 0 -> {
                    val bH = bestProgressMin / 60
                    val bM = bestProgressMin % 60
                    val bStr = if (bH > 0) "${bH}h ${bM}m" else "${bM}m"
                    Triple("$bStr logged \u2014 great momentum!", bestGoal!!.label, true)
                }
                goals.isNotEmpty() -> Triple("No focus sessions logged yet today", goals.first().label, false)
                else -> Triple("", "", true)
            }

            _uiState.update { it.copy(dailyBriefInsight = insight, dailyBriefGoalName = goalName, dailyBriefIsPositive = positive) }
        }
    }

    // ─── Task Actions ─────────────────────────────────────────────────────────

    fun setTaskFilter(filter: TaskFilter) {
        _uiState.update { it.copy(currentFilter = filter) }
    }

    fun addTask(text: String, linkedGoalId: String? = null, priority: Int = 0, dueDate: String? = null) {
        val task = Task(
            text    = text,
            dateKey = todayDateKey(),
            done    = false,
            linkedGoalId = linkedGoalId,
            priority = priority,
            dueDate = dueDate
        )
        _uiState.update { it.copy(tasks = it.tasks + task) }
        viewModelScope.launch { taskRepo.addTask(task) }
    }

    fun toggleTask(taskId: String) {
        val tasks   = _uiState.value.tasks.toMutableList()
        val idx     = tasks.indexOfFirst { it.id == taskId }
        if (idx == -1) return
        val updated = tasks[idx].copy(done = !tasks[idx].done)
        tasks[idx]  = updated
        _uiState.update { it.copy(tasks = tasks, tasksDone = tasks.count { t -> t.done }) }
        viewModelScope.launch { 
            taskRepo.toggleTask(taskId, updated.done) 
            // If checking off a task, increment the linked goal progress
            if (updated.done && updated.linkedGoalId != null) {
                goalRepo.updateGoalProgress(updated.linkedGoalId, 10.0) // Arbitrary 10% or fixed increment per task
            }
        }
    }

    fun updateTask(taskId: String, newText: String) {
        val tasks = _uiState.value.tasks.map { if (it.id == taskId) it.copy(text = newText) else it }
        _uiState.update { it.copy(tasks = tasks) }
        viewModelScope.launch { taskRepo.updateTaskText(taskId, newText) }
    }

    fun deleteTask(taskId: String) {
        val tasks = _uiState.value.tasks.filter { it.id != taskId }
        _uiState.update { it.copy(tasks = tasks, tasksTotal = tasks.size, tasksDone = tasks.count { t -> t.done }) }
        viewModelScope.launch { taskRepo.deleteTask(taskId) }
    }

    // ─── Block Actions ────────────────────────────────────────────────────────

    fun markBlockDone(block: RoutineBlock, linkedGoalId: String? = null) {
        logActivity(block, "done", linkedGoalId)
        if (linkedGoalId != null) {
            val increment = (toMinutes(block.endTime) - toMinutes(block.startTime)).toDouble() / 60.0 // say, hours or arbitrary
            viewModelScope.launch {
                goalRepo.updateGoalProgress(linkedGoalId, increment)
            }
        }
    }
    
    fun markBlockSkipped(block: RoutineBlock) = logActivity(block, "skipped", null)

    private fun logActivity(block: RoutineBlock, status: String, linkedGoalId: String?) {
        completedBlockIds.add(block.id)
        
        recalculateBlocks()
        
        if (!FocusState.isFocusing.value) {
            FocusState.setFocusing(false)
            FocusState.setTimeLeft(prefs.pomoLength.value.toInt() * 60)
        }

        viewModelScope.launch {
            val log = ActivityLog(
                blockId     = block.id,
                dateKey     = todayDateKey(),
                status      = status,
                category    = block.category,
                durationMin = toMinutes(block.endTime) - toMinutes(block.startTime),
                completedAt = LocalDateTime.now().toString(),
                linkedGoalId = linkedGoalId
            )
            routineRepo.logActivity(log)
        }
    }

    fun addBlock(block: RoutineBlock) {
        viewModelScope.launch { routineRepo.addBlock(block) }
    }

    fun updateBlock(block: RoutineBlock) {
        viewModelScope.launch { routineRepo.updateBlock(block) }
    }

    fun deleteBlock(blockId: String) {
        viewModelScope.launch { routineRepo.deleteBlock(blockId) }
    }

    fun startPomodoro()  { FocusState.setFocusing(true) }
    fun pausePomodoro()  { FocusState.setFocusing(false) }
    fun resetPomodoro()  {
        FocusState.setFocusing(false)
        FocusState.setTimeLeft(prefs.pomoLength.value.toInt() * 60)
    }

    // ─── Streak ───────────────────────────────────────────────────────────────

    fun loadStreak() {
        viewModelScope.launch {
            try {
                var streak    = 0
                var checkDate = java.time.LocalDate.now()
                repeat(60) {
                    val key  = checkDate.toString()
                    val logs = routineRepo.getTodayActivityLogs(key)
                    if (logs.any { it.status == "done" }) {
                        streak++
                        checkDate = checkDate.minusDays(1)
                    } else return@repeat
                }
                _uiState.update { it.copy(streak = streak) }
            } catch (_: Exception) {}
        }
    }

    // ─── Timetable Injection ──────────────────────────────────────────────────
    
    fun injectUserTimetable() {
        viewModelScope.launch {
            // First clear ALL existing blocks from the database
            try {
                val currentBlocks = allBlocksFlow.first()
                currentBlocks.forEach { block ->
                    routineRepo.deleteBlock(block.id)
                }
            } catch (e: Exception) {
                // flow might be empty, that's fine
            }

            val blocksToInsert = mutableListOf<RoutineBlock>()

            fun add(label: String, start: String, end: String, category: String, day: Int) {
                blocksToInsert.add(RoutineBlock(
                    label = label,
                    startTime = start,
                    endTime = end,
                    category = category,
                    days = listOf(day),
                    sortOrder = toMinutes(start)
                ))
            }

            // MONDAY (1)
            add("Wake Up + Sunlight", "06:45", "07:15", "health", 1)
            add("Breakfast", "07:15", "07:45", "health", 1)
            add("Journal + Plan the Day", "07:45", "08:00", "personal", 1)
            add("Travel / Revision", "08:00", "09:00", "learning", 1)
            add("College Classes", "09:00", "12:20", "work", 1)
            add("Lunch", "12:20", "13:00", "health", 1)
            add("College Classes", "13:00", "15:50", "work", 1)
            add("Travel + Snack", "15:50", "16:30", "rest", 1)
            add("Football", "17:00", "18:30", "health", 1)
            add("Dinner", "19:00", "19:30", "health", 1)
            add("SQL (Primary Focus)", "19:30", "21:00", "learning", 1)
            add("GATE Preparation", "21:00", "21:30", "learning", 1)
            add("Communication Skills", "21:30", "21:50", "learning", 1)
            add("Python Practice", "21:50", "22:10", "learning", 1)
            add("Journal + Planning", "22:10", "22:30", "personal", 1)

            // TUESDAY (2)
            add("Wake Up", "06:45", "07:15", "health", 2)
            add("Breakfast + Journal", "07:15", "08:00", "health", 2)
            add("Travel / Revision", "08:00", "09:30", "learning", 2)
            add("College", "09:50", "12:20", "work", 2)
            add("Lunch", "12:20", "13:00", "health", 2)
            add("College", "14:10", "16:40", "work", 2)
            add("Football", "17:00", "18:30", "health", 2)
            add("SQL", "19:30", "21:00", "learning", 2)
            add("GATE", "21:00", "21:30", "learning", 2)
            add("Communication", "21:30", "21:50", "learning", 2)
            add("Python Practice", "21:50", "22:10", "learning", 2)
            add("Journal", "22:10", "22:30", "personal", 2)

            // WEDNESDAY (3)
            add("Wake Up", "06:45", "07:15", "health", 3)
            add("Breakfast", "07:15", "08:00", "health", 3)
            add("Revision / Travel", "08:00", "10:20", "learning", 3)
            add("College", "10:40", "12:20", "work", 3)
            add("Lunch", "12:20", "13:00", "health", 3)
            add("College", "14:10", "17:30", "work", 3)
            add("Football", "17:45", "19:00", "health", 3)
            add("SQL", "19:30", "21:00", "learning", 3)
            add("GATE", "21:00", "21:30", "learning", 3)
            add("Communication", "21:30", "21:50", "learning", 3)
            add("Python", "21:50", "22:10", "learning", 3)
            add("Journal", "22:10", "22:30", "personal", 3)

            // THURSDAY (4)
            add("Wake Up", "06:45", "07:15", "health", 4)
            add("Morning Routine", "07:15", "08:00", "health", 4)
            add("Revision", "08:00", "09:30", "learning", 4)
            add("College", "09:50", "11:30", "work", 4)
            add("Lunch", "12:20", "13:00", "health", 4)
            add("College", "14:10", "16:40", "work", 4)
            add("Football", "17:00", "18:30", "health", 4)
            add("SQL", "19:30", "21:00", "learning", 4)
            add("GATE", "21:00", "21:30", "learning", 4)
            add("Communication", "21:30", "21:50", "learning", 4)
            add("Python", "21:50", "22:10", "learning", 4)
            add("Journal", "22:10", "22:30", "personal", 4)

            // FRIDAY (5)
            add("Wake Up", "06:45", "07:15", "health", 5)
            add("Morning Routine", "07:15", "08:00", "health", 5)
            add("Revision", "08:00", "10:20", "learning", 5)
            add("College", "10:40", "12:20", "work", 5)
            add("Lunch", "12:20", "13:00", "health", 5)
            add("College", "14:10", "17:30", "work", 5)
            add("Football / Match", "17:30", "19:00", "health", 5)
            add("SQL Revision", "19:30", "21:00", "learning", 5)
            add("GATE Revision", "21:00", "21:30", "learning", 5)
            add("Communication", "21:30", "21:50", "learning", 5)
            add("Python", "21:50", "22:10", "learning", 5)
            add("Weekly Reflection", "22:10", "22:30", "personal", 5)

            // SATURDAY (6)
            add("Morning Routine", "07:00", "08:00", "health", 6)
            add("SQL", "08:00", "10:00", "learning", 6)
            add("GATE", "10:15", "11:00", "learning", 6)
            add("Communication", "11:00", "11:30", "learning", 6)
            add("Free Block", "13:00", "17:00", "rest", 6)
            add("Football", "17:00", "19:00", "health", 6)
            add("Python Practice", "20:00", "21:00", "learning", 6)
            add("Journal", "21:00", "21:30", "personal", 6)

            // SUNDAY (7)
            add("Weekly Planning", "07:30", "08:30", "personal", 7)
            add("SQL Revision", "08:30", "10:30", "learning", 7)
            add("GATE Revision", "11:00", "12:00", "learning", 7)
            add("Football", "17:00", "19:00", "health", 7)
            add("Communication", "20:00", "20:30", "learning", 7)
            add("Weekly Journal", "20:30", "21:00", "personal", 7)
            add("Relax", "21:00", "22:00", "rest", 7)

            blocksToInsert.forEach { block ->
                routineRepo.addBlock(block)
            }
        }
    }
}
