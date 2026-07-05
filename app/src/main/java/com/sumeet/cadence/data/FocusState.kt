package com.sumeet.cadence.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object FocusState {
    private val _isFocusing = MutableStateFlow(false)
    val isFocusing = _isFocusing.asStateFlow()

    private val _pomoTimeLeft = MutableStateFlow(25 * 60)
    val pomoTimeLeft = _pomoTimeLeft.asStateFlow()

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
