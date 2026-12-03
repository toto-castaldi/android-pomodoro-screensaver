package com.totocastaldi.android.pomodoro.persistence

import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/** Keys of the timer state in the DataStore file (docs/design/data-model.md). */
internal object TimerKeys {
    val PHASE_TYPE = stringPreferencesKey("timer_phase_type")
    val CYCLE_POSITION = intPreferencesKey("timer_cycle_position")
    val STATUS = stringPreferencesKey("timer_status")
    val REMAINING_MS = longPreferencesKey("timer_remaining_ms")
}
