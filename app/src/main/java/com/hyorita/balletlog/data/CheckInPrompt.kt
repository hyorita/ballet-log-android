package com.hyorita.balletlog.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Bridges "a Health Connect workout just synced" (the same foreground
 * auto-import `MainActivity.onStart` already runs) to a check-in nudge: an
 * [AlertDialog][com.hyorita.balletlog.ui.studiomap.CheckInPromptDialog]
 * hosted at the app root, letting the user pick a studio to log a quick
 * visit. Unlike iOS, Android's auto-import only ever runs in the foreground
 * (no Health Connect background-delivery equivalent), so an in-app dialog is
 * enough — no system notification needed.
 */
object CheckInPrompt {
    private val _isPending = MutableStateFlow(false)
    val isPending: StateFlow<Boolean> = _isPending.asStateFlow()

    fun trigger() {
        _isPending.value = true
    }

    fun dismiss() {
        _isPending.value = false
    }
}
