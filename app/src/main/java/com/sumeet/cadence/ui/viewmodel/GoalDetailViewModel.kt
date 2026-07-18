package com.sumeet.cadence.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumeet.cadence.data.AppPreferences
import com.sumeet.cadence.data.model.Goal
import com.sumeet.cadence.data.model.Task
import com.sumeet.cadence.data.repository.GoalRepository
import com.sumeet.cadence.data.repository.RoutineRepository
import com.sumeet.cadence.data.repository.TaskRepository
import com.sumeet.cadence.util.todayDateKey
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.DayOfWeek
import java.time.Instant
import javax.inject.Inject

data class GoalDetailUiState(
    val isLoading: Boolean = true,
    val goal: Goal? = null,
    val tasks: List<Task> = emptyList(),
    val totalHoursInvested: Double = 0.0,
    val hoursThisWeek: Double = 0.0,
    val hoursLastWeek: Double = 0.0,
    val consistency: Double = 0.0,
    val consistencyBlocks: Int = 0,
    val milestonesCompleted: Int = 0,
    val milestonesTotal: Int = 0,
    val weeklyHistory: List<WeeklyStats> = emptyList(),
    val distractionCostHours: Double = 0.0
)

data class WeeklyStats(
    val weekLabel: String,
    val hours: Double
)

@HiltViewModel
class GoalDetailViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val goalRepo: GoalRepository,
    private val taskRepo: TaskRepository,
    private val routineRepo: RoutineRepository,
    private val prefs: AppPreferences
) : ViewModel() {

    private val goalId: String = checkNotNull(savedStateHandle["goalId"])

    private val _uiState = MutableStateFlow(GoalDetailUiState())
    val uiState: StateFlow<GoalDetailUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            // Load Goal
            goalRepo.getActiveGoalsFlow().collect { goals ->
                val goal = goals.find { it.id == goalId }
                _uiState.update { it.copy(goal = goal) }
                if (goal != null) {
                    calculateMetrics(goal)
                }
            }
        }

        // Load Tasks (Milestones)
        viewModelScope.launch {
            taskRepo.getTasksForGoal(goalId).collect { tasks ->
                val completed = tasks.count { it.done }
                _uiState.update { 
                    it.copy(
                        tasks = tasks,
                        milestonesCompleted = completed,
                        milestonesTotal = tasks.size
                    )
                }
            }
        }
    }

    private suspend fun calculateMetrics(goal: Goal) {
        val logs = routineRepo.getLogsForGoal(goal.id).firstOrNull() ?: emptyList()
        
        var totalHours = 0.0
        logs.forEach { totalHours += (it.durationMin ?: 0) / 60.0 }

        val today = LocalDate.now()
        val startOfWeek = today.with(DayOfWeek.MONDAY)
        val startOfLastWeek = startOfWeek.minusWeeks(1)
        val endOfLastWeek = startOfWeek.minusDays(1)

        var hoursThisWeek = 0.0
        var hoursLastWeek = 0.0
        val daysWithBlocksThisWeek = mutableSetOf<String>()

        val formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME
        
        val weeklyDataMap = mutableMapOf<Int, Double>()
        // Initialize last 8 weeks
        for (i in 0..7) {
            weeklyDataMap[i] = 0.0
        }

        logs.forEach { log ->
            try {
                val completedAt = LocalDateTime.parse(log.completedAt, formatter)
                val logDate = completedAt.toLocalDate()
                val logHours = (log.durationMin ?: 0) / 60.0

                if (!logDate.isBefore(startOfWeek)) {
                    hoursThisWeek += logHours
                    daysWithBlocksThisWeek.add(logDate.toString())
                } else if (!logDate.isBefore(startOfLastWeek) && !logDate.isAfter(endOfLastWeek)) {
                    hoursLastWeek += logHours
                }

                // Calculate week offset
                val weeksAgo = ChronoUnit.WEEKS.between(startOfWeek, logDate.with(DayOfWeek.MONDAY)).toInt()
                val offset = -weeksAgo
                if (offset in 0..7) {
                    weeklyDataMap[offset] = (weeklyDataMap[offset] ?: 0.0) + logHours
                }
            } catch (e: Exception) {
                // Ignore parse errors for old data format
            }
        }

        val weeklyHistory = (7 downTo 0).map { offset ->
            val date = startOfWeek.minusWeeks(offset.toLong())
            val weekNum = date.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)
            WeeklyStats(
                weekLabel = "W$weekNum",
                hours = weeklyDataMap[offset] ?: 0.0
            )
        }

        val consistency = if (daysWithBlocksThisWeek.isNotEmpty()) (daysWithBlocksThisWeek.size / 7.0) * 100.0 else 0.0

        // For distraction cost, ideally we'd fetch AppUsageSession for these dates
        // For now, we will simulate a query by just making it 0 until we wire up AppUsage properly
        // Or we could fetch all app usage and intersect.
        val distractionCostHours = calculateDistractionCost(logs)

        _uiState.update {
            it.copy(
                isLoading = false,
                totalHoursInvested = totalHours,
                hoursThisWeek = hoursThisWeek,
                hoursLastWeek = hoursLastWeek,
                consistency = consistency,
                consistencyBlocks = daysWithBlocksThisWeek.size,
                weeklyHistory = weeklyHistory,
                distractionCostHours = distractionCostHours
            )
        }
    }

    private suspend fun calculateDistractionCost(logs: List<com.sumeet.cadence.data.model.ActivityLog>): Double {
        // Here you would fetch from AppUsageDao and check overlaps
        // This is a placeholder for the actual calculation which we'll add next
        return 0.0 
    }
    
    fun addTask(text: String) {
        val task = Task(
            text = text,
            dateKey = todayDateKey(),
            done = false,
            linkedGoalId = goalId
        )
        viewModelScope.launch { taskRepo.addTask(task) }
    }

    fun toggleTask(taskId: String) {
        val task = _uiState.value.tasks.find { it.id == taskId } ?: return
        viewModelScope.launch { 
            taskRepo.toggleTask(taskId, !task.done) 
        }
    }

    fun deleteGoal(onDeleted: () -> Unit) {
        viewModelScope.launch {
            goalRepo.deleteGoal(goalId)
            onDeleted()
        }
    }

    fun updateGoal(label: String, category: String, targetDate: String, targetValue: Double) {
        val currentGoal = _uiState.value.goal ?: return
        val updated = currentGoal.copy(
            label = label,
            category = category.takeIf { it.isNotBlank() },
            targetDate = targetDate.takeIf { it.isNotBlank() },
            targetValue = targetValue,
            updatedAt = Instant.now().toString()
        )
        viewModelScope.launch {
            goalRepo.updateGoal(updated)
        }
    }
}
