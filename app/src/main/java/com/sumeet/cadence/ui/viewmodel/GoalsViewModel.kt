package com.sumeet.cadence.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumeet.cadence.data.model.Goal
import com.sumeet.cadence.data.repository.GoalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

data class FocusNode(
    val goal: Goal
)

data class OutcomeNode(
    val goal: Goal,
    val focuses: List<FocusNode>
)

data class NorthStarNode(
    val goal: Goal,
    val outcomes: List<OutcomeNode>
)

data class GoalsUiState(
    val northStars: List<NorthStarNode> = emptyList(),
    val rawGoals: List<Goal> = emptyList(), // Keep flat list handy for dialog dropdowns
    val isLoading: Boolean = true
)

@HiltViewModel
class GoalsViewModel @Inject constructor(
    private val repository: GoalRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(GoalsUiState())
    val uiState: StateFlow<GoalsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.getActiveGoalsFlow().collect { goalsList ->
                val tree = buildTree(goalsList)
                _uiState.update { 
                    it.copy(northStars = tree, rawGoals = goalsList, isLoading = false) 
                }
            }
        }
    }

    private fun buildTree(goals: List<Goal>): List<NorthStarNode> {
        val focuses = goals.filter { it.type == "focus" }.map { FocusNode(it) }

        val outcomes = goals.filter { it.type == "outcome" }.map { outcomeGoal ->
            val childFocuses = focuses.filter { it.goal.parentId == outcomeGoal.id }
            val computedCurrent = if (childFocuses.isNotEmpty()) {
                val avgProgress = childFocuses.map { 
                    val c = it.goal.currentValue ?: 0.0
                    val t = it.goal.targetValue?.takeIf { tv -> tv > 0 } ?: 1.0
                    (c / t).coerceIn(0.0, 1.0)
                }.average()
                avgProgress * (outcomeGoal.targetValue ?: 100.0)
            } else {
                outcomeGoal.currentValue ?: 0.0
            }

            OutcomeNode(
                goal = outcomeGoal.copy(currentValue = computedCurrent),
                focuses = childFocuses
            )
        }

        val northStars = goals.filter { it.type == "northstar" }.map { nsGoal ->
            val childOutcomes = outcomes.filter { it.goal.parentId == nsGoal.id }
            val computedCurrent = if (childOutcomes.isNotEmpty()) {
                val avgProgress = childOutcomes.map {
                    val c = it.goal.currentValue ?: 0.0
                    val t = it.goal.targetValue?.takeIf { tv -> tv > 0 } ?: 1.0
                    (c / t).coerceIn(0.0, 1.0)
                }.average()
                avgProgress * (nsGoal.targetValue ?: 100.0)
            } else {
                nsGoal.currentValue ?: 0.0
            }

            NorthStarNode(
                goal = nsGoal.copy(currentValue = computedCurrent),
                outcomes = childOutcomes
            )
        }

        return northStars
    }

    fun addGoal(title: String, type: String, parentId: String?, target: Double) {
        if (title.isBlank()) return
        
        viewModelScope.launch {
            val now = Instant.now().toString()
            val newGoal = Goal(
                id = UUID.randomUUID().toString(),
                label = title,
                type = type, // northstar, outcome, focus
                parentId = parentId?.takeIf { it.isNotBlank() },
                currentValue = 0.0,
                targetValue = target,
                active = true,
                createdAt = now,
                updatedAt = now
            )
            repository.addGoal(newGoal)
        }
    }

    fun incrementProgress(goal: Goal) {
        viewModelScope.launch {
            val current = goal.currentValue ?: 0.0
            val target = goal.targetValue ?: 1.0
            val incrementAmount = target / 10.0 // 10% increment
            val newValue = (current + incrementAmount).coerceAtMost(target)
            
            repository.updateGoalProgress(goal.id, newValue)
        }
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch {
            repository.markGoalInactive(goalId)
        }
    }
}
