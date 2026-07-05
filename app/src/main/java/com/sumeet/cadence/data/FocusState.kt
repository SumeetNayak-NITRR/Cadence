package com.sumeet.cadence.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object FocusState {
    private val _isFocusing = MutableStateFlow(false)
    val isFocusing = _isFocusing.asStateFlow()

    fun setFocusing(running: Boolean) {
        _isFocusing.value = running
    }
}
