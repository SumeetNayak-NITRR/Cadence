package com.sumeet.cadence.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object FocusState {
    private val _isFocusing = MutableStateFlow(false)
    val isFocusing = _isFocusing.asStateFlow()

    private val _pomoTimeLeft = MutableStateFlow(25 * 60)
    val pomoTimeLeft = _pomoTimeLeft.asStateFlow()

    private val _linkedGoalId = MutableStateFlow<String?>(null)
    val linkedGoalId = _linkedGoalId.asStateFlow()

    private val _isFullscreenOpen = MutableStateFlow(false)
    val isFullscreenOpen = _isFullscreenOpen.asStateFlow()

    fun setFullscreenOpen(open: Boolean) {
        _isFullscreenOpen.value = open
    }

    fun setLinkedGoalId(goalId: String?) {
        _linkedGoalId.value = goalId
    }

    fun setFocusing(running: Boolean) {
        _isFocusing.value = running
    }

    fun setTimeLeft(seconds: Int) {
        _pomoTimeLeft.value = seconds
    }

    fun tick() {
        if (_pomoTimeLeft.value > 0) {
            _pomoTimeLeft.value -= 1
        }
    }
}
