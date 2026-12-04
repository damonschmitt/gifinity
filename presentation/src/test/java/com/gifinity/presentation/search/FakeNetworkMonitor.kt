package com.gifinity.presentation.search

import com.gifinity.domain.repository.NetworkMonitor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeNetworkMonitor(online: Boolean = true) : NetworkMonitor {
    private val _isOnline = MutableStateFlow(online)
    override val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    fun setOnline(value: Boolean) {
        _isOnline.value = value
    }
}