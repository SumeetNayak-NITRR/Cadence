package com.sumeet.cadence.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumeet.cadence.data.model.ActivityLog
import com.sumeet.cadence.data.model.Goal
import com.sumeet.cadence.data.repository.GoalRepository
import com.sumeet.cadence.data.repository.RoutineRepository
import com.sumeet.cadence.util.todayDateKey
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject

data class FocusNode(val goal: Goal)
data class OutcomeNode(val goal: Goal, val focuses: List<FocusNode>)
data class NorthStarNode(val goal: Goal, val outcomes: List<OutcomeNode>)

data class GoalsUiState(
    val northStars: List<NorthStarNode> = emptyList(),
    val rawGoals: List<Goal> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class GoalsViewModel @Inject constructor(
    private val repository: GoalRepository,
    private val routineRepo: RoutineRepository,
    private val prefs: com.sumeet.cadence.data.AppPreferences
) : ViewModel() {

    val categories = prefs.categories

    private val _uiState = MutableStateFlow(GoalsUiState())
    val uiState: StateFlow<GoalsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.getActiveGoalsFlow().collect { goalsList ->
                val tree = buildTree(goalsList)
                _uiState.update { it.copy(northStars = tree, rawGoals = goalsList, isLoading = false) }
                
                // Sync any custom categories from goals to AppPreferences
                goalsList.mapNotNull { it.category }.distinct().forEach {
                    prefs.addCategory(it)
                }
            }
        }
    }

    private fun buildTree(goals: List<Goal>): List<NorthStarNode> {
        val focuses = goals.filter { it.type == "focus" }.map { FocusNode(it) }

        val outcomes = goals.filter { it.type == "outcome" }.map { outcomeGoal ->
            val childFocuses = focuses.filter { it.goal.parentId == outcomeGoal.id }
            val computedCurrent = if (childFocuses.isNotEmpty()) {
                val avg = childFocuses.map {
                    val c = it.goal.currentValue ?: 0.0
                    val t = it.goal.targetValue?.takeIf { tv -> tv > 0 } ?: 1.0
                    (c / t).coerceIn(0.0, 1.0)
                }.average()
                avg * (outcomeGoal.targetValue ?: 100.0)
            } else outcomeGoal.currentValue ?: 0.0
            OutcomeNode(goal = outcomeGoal.copy(currentValue = computedCurrent), focuses = childFocuses)
        }

        return goals.filter { it.type == "northstar" }.map { nsGoal ->
            val childOutcomes = outcomes.filter { it.goal.parentId == nsGoal.id }
            val computedCurrent = if (childOutcomes.isNotEmpty()) {
                val avg = childOutcomes.map {
                    val c = it.goal.currentValue ?: 0.0
                    val t = it.goal.targetValue?.takeIf { tv -> tv > 0 } ?: 1.0
                    (c / t).coerceIn(0.0, 1.0)
                }.average()
                avg * (nsGoal.targetValue ?: 100.0)
            } else nsGoal.currentValue ?: 0.0
            NorthStarNode(goal = nsGoal.copy(currentValue = computedCurrent), outcomes = childOutcomes)
        }
    }

    /**
     * Add a goal. valueType: "time" (hours), "count", "completion"
     */
    fun addGoal(
        title: String,
        type: String,
        parentId: String?,
        target: Double,
        category: String? = null,
        startDate: String? = null,
        targetDate: String? = null,
        valueType: String = "time",
        unit: String? = null
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val now = Instant.now().toString()
            val newGoal = Goal(
                id = UUID.randomUUID().toString(),
                label = title,
                type = type,
                parentId = parentId?.takeIf { it.isNotBlank() },
                currentValue = 0.0,
                targetValue = target,
                active = true,
                category = category?.takeIf { it.isNotBlank() },
                targetDate = targetDate?.takeIf { it.isNotBlank() },
                valueType = valueType,
                unit = unit?.takeIf { it.isNotBlank() },
                createdAt = now,
                updatedAt = now
            )
            repository.addGoal(newGoal)
        }
    }

    /**
     * Log progress against a goal. Creates an ActivityLog entry so the JARVIS
     * velocity engine picks it up automatically.
     */
    fun logProgress(goal: Goal, amount: Double) {
        viewModelScope.launch {
            val target = goal.targetValue ?: 100.0
            val current = goal.currentValue ?: 0.0
            val newValue = (current + amount).coerceAtMost(target)
            repository.updateGoalProgress(goal.id, newValue)

            // Also write an ActivityLog so JARVIS velocity picks it up
            val durationMin = when (goal.valueType) {
                "time" -> (amount * 60).toInt()  // amount is in hours
                else   -> amount.toInt()
            }
            val log = ActivityLog(
                blockId   = "goal_manual_${goal.id}_${System.currentTimeMillis()}",
                dateKey   = todayDateKey(),
                status    = "done",
                category  = goal.category,
                durationMin = durationMin,
                completedAt = LocalDateTime.now().toString(),
                linkedGoalId = goal.id
            )
            routineRepo.logActivity(log)
        }
    }

    fun incrementProgress(goal: Goal) {
        val incrementAmount = (goal.targetValue ?: 1.0) / 10.0
        logProgress(goal, incrementAmount)
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch { repository.markGoalInactive(goalId) }
    }
}




