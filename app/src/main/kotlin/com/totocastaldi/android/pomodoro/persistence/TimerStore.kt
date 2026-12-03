package com.totocastaldi.android.pomodoro.persistence

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.totocastaldi.android.pomodoro.timer.TimerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The DataStore Preferences file of the app's private storage (docs/design/data-model.md); one per process. */
private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "pomodoro")

/**
 * Reads and writes the timer state on disk. Writes run in a scope of their own, not in the screensaver's one, so
 * the last state is written even when the screensaver closes and is destroyed right after; they run one at a
 * time in the order of [save], so the last one wins.
 */
class TimerStore(
    private val dataStore: DataStore<Preferences>,
    private val writeScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) {
    private val writeLock = Mutex()
    private var lastSaved: TimerState? = null

    /** The saved state, or null without a valid one. */
    suspend fun load(): TimerState? = dataStore.data.first().readTimerState().also { lastSaved = it }

    /** Saves [state] unless it is the one saved last; call it from the main thread. */
    fun save(state: TimerState) {
        if (state == lastSaved) return
        lastSaved = state
        writeScope.launch(start = CoroutineStart.UNDISPATCHED) {
            writeLock.withLock { dataStore.edit { it.writeTimerState(state) } }
        }
    }

    companion object {
        /** The store of the app's DataStore file. */
        fun of(context: Context) = TimerStore(context.applicationContext.appDataStore)
    }
}
