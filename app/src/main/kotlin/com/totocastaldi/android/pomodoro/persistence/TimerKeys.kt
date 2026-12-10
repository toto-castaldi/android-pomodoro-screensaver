package com.totocastaldi.android.pomodoro.persistence

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/** Keys of the timer state, of the daily count and of the preferences in the DataStore file (design/data-model). */
internal object TimerKeys {
    val PHASE_TYPE = stringPreferencesKey("timer_phase_type")
    val CYCLE_POSITION = intPreferencesKey("timer_cycle_position")
    val STATUS = stringPreferencesKey("timer_status")
    val REMAINING_MS = longPreferencesKey("timer_remaining_ms")
    val LAST_ACTIVE_DATE = stringPreferencesKey("timer_last_active_date")
    val COUNT_DATE = stringPreferencesKey("count_date")
    val COUNT_VALUE = intPreferencesKey("count_value")
    val SOUND_ENABLED = booleanPreferencesKey("pref_sound_enabled")
    val FLASH_DURATION = stringPreferencesKey("pref_flash_duration")

    /** The ids of the selected animations, separated by commas; the single choice of US-011 was one id. */
    val ANIMATIONS = stringPreferencesKey("pref_pomodoro_animation")
    val LAST_ANIMATION = stringPreferencesKey("last_pomodoro_animation")
}
