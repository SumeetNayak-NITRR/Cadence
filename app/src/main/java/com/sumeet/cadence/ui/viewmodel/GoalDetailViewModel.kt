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
    val childGoals: List<Goal> = emptyList(),
    val totalHoursInvested: Double = 0.0,
    val hoursThisWeek: Double = 0.0,
    val hoursLastWeek: Double = 0.0,
    val consistency: Double = 0.0,
    val consistencyBlocks: Int = 0,
    val milestonesCompleted: Int = 0,
    val milestonesTotal: Int = 0,
    val weeklyHistory: List<WeeklyStats> = emptyList(),
    val distractionCostHours: Double = 0.0,
    // JARVIS Intelligence
    val todayFocusMin: Int = 0,       // minutes logged toward this goal today
    val dailyTargetMin: Int = 0,      // how many min/day are needed to hit target on time
    val etaString: String = "—",      // human-readable ETA e.g. "~23 days" or "On track"
    val paceStatus: PaceStatus = PaceStatus.UNKNOWN
)

enum class PaceStatus { ON_TRACK, BEHIND, AHEAD, UNKNOWN }

data class WeeklyStats(
    val weekLabel: String,
    val hours: Double
)

@HiltViewModel
class GoalDetailViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val goalRepo: GoalRepository,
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
            // Load Goal and Child Goals
            goalRepo.getActiveGoalsFlow().collect { allGoals ->
                val goal = allGoals.find { it.id == goalId }
                val childGoals = allGoals.filter { it.parentId == goalId }
                
                val completedChildren = childGoals.count { (it.currentValue ?: 0.0) >= (it.targetValue ?: 100.0) }
                
                _uiState.update { 
                    it.copy(
                        goal = goal,
                        childGoals = childGoals,
                        milestonesCompleted = completedChildren,
                        milestonesTotal = childGoals.size
                    ) 
                }
                if (goal != null) {
                    calculateMetrics(goal)
                }
            }
        }
    }

    private suspend fun calculateMetrics(goal: Goal) {
        val logs = routineRepo.getLogsForGoal(goal.id).firstOrNull() ?: emptyList()
        // Also pick up logs matched by category (auto-sync path)
        val categoryLogs = if (!goal.category.isNullOrBlank()) {
            routineRepo.getAllActivityLogs()
                .filter { it.status == "done" && it.category.equals(goal.category, ignoreCase = true) }
        } else emptyList()
        val allLogs = (logs + categoryLogs).distinctBy { it.blockId + it.dateKey }

        val today = LocalDate.now()
        val todayKey = today.toString()
        val startOfWeek = today.with(DayOfWeek.MONDAY)
        val startOfLastWeek = startOfWeek.minusWeeks(1)
        val endOfLastWeek = startOfWeek.minusDays(1)

        var totalHours = 0.0
        var hoursThisWeek = 0.0
        var hoursLastWeek = 0.0
        var todayFocusMin = 0
        val daysWithBlocksThisWeek = mutableSetOf<String>()
        val weeklyDataMap = mutableMapOf<Int, Double>()
        for (i in 0..7) weeklyDataMap[i] = 0.0

        // Daily focus map for velocity: dateKey -> minutes
        val dailyMinMap = mutableMapOf<String, Int>()

        allLogs.forEach { log ->
            val logHours = (log.durationMin ?: 0) / 60.0
            totalHours += logHours
            dailyMinMap[log.dateKey] = (dailyMinMap[log.dateKey] ?: 0) + (log.durationMin ?: 0)

            if (log.dateKey == todayKey) todayFocusMin += (log.durationMin ?: 0)

            try {
                val formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME
                val completedAt = LocalDateTime.parse(log.completedAt, formatter)
                val logDate = completedAt.toLocalDate()

                if (!logDate.isBefore(startOfWeek)) {
                    hoursThisWeek += logHours
                    daysWithBlocksThisWeek.add(logDate.toString())
                } else if (!logDate.isBefore(startOfLastWeek) && !logDate.isAfter(endOfLastWeek)) {
                    hoursLastWeek += logHours
                }

                val weeksAgo = ChronoUnit.WEEKS.between(startOfWeek, logDate.with(DayOfWeek.MONDAY)).toInt()
                val offset = -weeksAgo
                if (offset in 0..7) weeklyDataMap[offset] = (weeklyDataMap[offset] ?: 0.0) + logHours
            } catch (e: Exception) { /* ignore old format */ }
        }

        // Auto-sync progress to goal based on category logs if goal uses time-based tracking
        val totalCategoryMin = dailyMinMap.values.sum()
        if (!goal.category.isNullOrBlank() && goal.valueType == null || goal.valueType == "time") {
            val totalCategoryHours = totalCategoryMin / 60.0
            val target = goal.targetValue ?: 100.0
            if (totalCategoryHours > (goal.currentValue ?: 0.0)) {
                val updated = goal.copy(currentValue = totalCategoryHours.coerceAtMost(target))
                goalRepo.updateGoal(updated)
            }
        }

        // Velocity: avg daily minutes over last 14 active days
        val recentDays = (0..13).map { today.minusDays(it.toLong()).toString() }
        val activeDays = recentDays.count { dailyMinMap.containsKey(it) }
        val avgDailyMin = if (activeDays > 0) dailyMinMap.values.sum().toDouble() / activeDays else 0.0

        // ETA calculation
        val etaString: String
        val paceStatus: PaceStatus
        val targetValue = goal.targetValue ?: 100.0
        val currentValue = goal.currentValue ?: 0.0
        val remaining = (targetValue - currentValue).coerceAtLeast(0.0)

        if (avgDailyMin <= 0.0 || remaining <= 0.0) {
            etaString = if (remaining <= 0.0) "Complete ✅" else "Start logging to get ETA"
            paceStatus = if (remaining <= 0.0) PaceStatus.ON_TRACK else PaceStatus.UNKNOWN
        } else {
            // remaining is in the same unit as currentValue/targetValue
            // if time-based (hours): remaining / (avgDailyMin / 60)
            val remainingInDays = if (goal.valueType == "time" || goal.valueType == null) {
                val avgDailyHours = avgDailyMin / 60.0
                if (avgDailyHours > 0) remaining / avgDailyHours else Double.MAX_VALUE
            } else {
                remaining / avgDailyMin // generic units per day
            }

            etaString = when {
                remainingInDays < 1  -> "Today!"
                remainingInDays < 7  -> "~${remainingInDays.toInt()} days"
                remainingInDays < 30 -> "~${(remainingInDays / 7).toInt()} weeks"
                remainingInDays < 365 -> "~${(remainingInDays / 30).toInt()} months"
                else -> "> 1 year"
            }

            // Compare against target date if set
            paceStatus = if (goal.targetDate != null) {
                try {
                    val targetDate = LocalDate.parse(goal.targetDate)
                    val daysUntilTarget = ChronoUnit.DAYS.between(today, targetDate).toDouble()
                    when {
                        remainingInDays <= daysUntilTarget * 0.9 -> PaceStatus.AHEAD
                        remainingInDays <= daysUntilTarget * 1.1 -> PaceStatus.ON_TRACK
                        else -> PaceStatus.BEHIND
                    }
                } catch (e: Exception) { PaceStatus.ON_TRACK }
            } else PaceStatus.ON_TRACK
        }

        // Daily target: how many min/day needed to finish by target date
        val dailyTargetMin = if (goal.targetDate != null && remaining > 0.0) {
            try {
                val targetDate = LocalDate.parse(goal.targetDate)
                val daysLeft = ChronoUnit.DAYS.between(today, targetDate).coerceAtLeast(1)
                val remainingMin = if (goal.valueType == "time" || goal.valueType == null)
                    (remaining * 60).toInt() else remaining.toInt()
                (remainingMin / daysLeft).toInt()
            } catch (e: Exception) { 0 }
        } else 0

        val consistency = if (daysWithBlocksThisWeek.isNotEmpty()) (daysWithBlocksThisWeek.size / 7.0) * 100.0 else 0.0

        val weeklyHistory = (7 downTo 0).map { offset ->
            val date = startOfWeek.minusWeeks(offset.toLong())
            val weekNum = date.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)
            WeeklyStats(weekLabel = "W$weekNum", hours = weeklyDataMap[offset] ?: 0.0)
        }

        _uiState.update {
            it.copy(
                isLoading = false,
                totalHoursInvested = totalHours,
                hoursThisWeek = hoursThisWeek,
                hoursLastWeek = hoursLastWeek,
                consistency = consistency,
                consistencyBlocks = daysWithBlocksThisWeek.size,
                weeklyHistory = weeklyHistory,
                distractionCostHours = 0.0,
                todayFocusMin = todayFocusMin,
                dailyTargetMin = dailyTargetMin,
                etaString = etaString,
                paceStatus = paceStatus
            )
        }
    }

    private suspend fun calculateDistractionCost(logs: List<com.sumeet.cadence.data.model.ActivityLog>): Double {
        return 0.0
    }
    
    fun generateRawTestingData() {
        val currentGoal = _uiState.value.goal ?: return
        viewModelScope.launch {
            // Generate a fake child goal (Milestone or Habit depending on type)
            val newType = if (currentGoal.type == "northstar") "outcome" else "focus"
            val newChild = Goal(
                id = java.util.UUID.randomUUID().toString(),
                label = "Test $newType for ${currentGoal.label}",
                type = newType,
                parentId = currentGoal.id,
                targetValue = 100.0,
                currentValue = (0..99).random().toDouble(),
                active = true,
                createdAt = Instant.now().toString(),
                updatedAt = Instant.now().toString()
            )
            goalRepo.addGoal(newChild)

            // Generate some fake activity logs over the last 8 weeks
            val today = LocalDate.now()
            for (i in 0..50) {
                // Random day between today and 56 days ago (8 weeks)
                val daysAgo = (0..56).random().toLong()
                val logDate = today.minusDays(daysAgo)
                val formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME
                val completedAt = logDate.atTime(14, 0).format(formatter) // 2 PM
                
                val duration = (15..120).random() // 15 mins to 2 hours
                
                val log = com.sumeet.cadence.data.model.ActivityLog(
                    blockId = "fake_block_$i",
                    dateKey = logDate.toString(),
                    status = "done",
                    durationMin = duration,
                    completedAt = completedAt,
                    category = currentGoal.category ?: "Test",
                    linkedGoalId = currentGoal.id
                )
                routineRepo.logActivity(log)
            }
            // Trigger a reload
            loadData()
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
