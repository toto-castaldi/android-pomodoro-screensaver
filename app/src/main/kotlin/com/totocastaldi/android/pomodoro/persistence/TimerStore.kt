package com.totocastaldi.android.pomodoro.persistence

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.totocastaldi.android.pomodoro.FlashDuration
import com.totocastaldi.android.pomodoro.PomodoroAnimation
import com.totocastaldi.android.pomodoro.timer.DailyCount
import com.totocastaldi.android.pomodoro.timer.TimerState
import com.totocastaldi.android.pomodoro.toggled
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The DataStore Preferences file of the app's private storage (docs/design/data-model.md); one per process. */
private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "pomodoro")

/**
 * Reads and writes the timer state, the daily count and the choices of the end-of-phase sound, of the transition
 * animations and of the duration of the flash on disk. Writes run in a scope of their own, not in the screensaver's
 * one, so the last state is written even when the screensaver closes and is destroyed right after; they run one at a
 * time in the order of the calls, so the last one wins.
 */
@Suppress("TooManyFunctions") // One load and one save for each group of keys of the file.
class TimerStore(
    private val dataStore: DataStore<Preferences>,
    private val writeScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) {
    private val writeLock = Mutex()
    private var lastSaved: TimerState? = null
    private var lastSavedCount: DailyCount? = null
    private var lastSavedDay: LocalDate? = null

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

    /** The saved daily count, none without one. */
    suspend fun loadDailyCount(): DailyCount = dataStore.data.first().readDailyCount().also { lastSavedCount = it }

    /** Saves [count] unless it is the one saved last; call it from the main thread. */
    fun saveDailyCount(count: DailyCount) {
        if (count == lastSavedCount) return
        lastSavedCount = count
        writeScope.launch(start = CoroutineStart.UNDISPATCHED) {
            writeLock.withLock { dataStore.edit { it.writeDailyCount(count) } }
        }
    }

    /** The saved local date of the last activity of the timer, null without one (a state saved by v0.3.0). */
    suspend fun loadLastActiveDay(): LocalDate? = dataStore.data.first().readLastActiveDay().also { lastSavedDay = it }

    /** Saves the local date of the last activity unless it is the one saved last; call it from the main thread. */
    fun saveLastActiveDay(day: LocalDate) {
        if (day == lastSavedDay) return
        lastSavedDay = day
        writeScope.launch(start = CoroutineStart.UNDISPATCHED) {
            writeLock.withLock { dataStore.edit { it.writeLastActiveDay(day) } }
        }
    }

    /** The choice of the end-of-phase sound, off without one, now and at every change (REQ-DREAM-004). */
    val soundEnabled: Flow<Boolean> = dataStore.data.map { it.readSoundEnabled() }.distinctUntilChanged()

    /** The saved choice of the end-of-phase sound, off without one. */
    suspend fun loadSoundEnabled(): Boolean = soundEnabled.first()

    /** Saves the choice of the end-of-phase sound; call it from the main thread. */
    fun saveSoundEnabled(enabled: Boolean) {
        writeScope.launch(start = CoroutineStart.UNDISPATCHED) {
            writeLock.withLock { dataStore.edit { it.writeSoundEnabled(enabled) } }
        }
    }

    /** The selected transition animations, the default one without a valid choice, now and at every change. */
    val animations: Flow<Set<PomodoroAnimation>> = dataStore.data.map { it.readAnimations() }.distinctUntilChanged()

    /** Selects or deselects [animation], never the only one selected; call it from the main thread. */
    fun toggleAnimation(animation: PomodoroAnimation) {
        writeScope.launch(start = CoroutineStart.UNDISPATCHED) {
            writeLock.withLock { dataStore.edit { it.writeAnimations(it.readAnimations().toggled(animation)) } }
        }
    }

    /** The last transition animation shown, null without one, now and at every change. */
    val lastAnimation: Flow<PomodoroAnimation?> = dataStore.data.map { it.readLastAnimation() }.distinctUntilChanged()

    /** Saves the last transition animation shown; call it from the main thread. */
    fun saveLastAnimation(animation: PomodoroAnimation) {
        writeScope.launch(start = CoroutineStart.UNDISPATCHED) {
            writeLock.withLock { dataStore.edit { it.writeLastAnimation(animation) } }
        }
    }

    /** The choice of how long the alert flashes, until the tap without a valid one, now and at every change. */
    val flashDuration: Flow<FlashDuration> = dataStore.data.map { it.readFlashDuration() }.distinctUntilChanged()

    /** The saved choice of how long the alert flashes. */
    suspend fun loadFlashDuration(): FlashDuration = flashDuration.first()

    /** Saves the choice of how long the alert flashes; call it from the main thread. */
    fun saveFlashDuration(duration: FlashDuration) {
        writeScope.launch(start = CoroutineStart.UNDISPATCHED) {
            writeLock.withLock { dataStore.edit { it.writeFlashDuration(duration) } }
        }
    }

    companion object {
        /** The store of the app's DataStore file. */
        fun of(context: Context) = TimerStore(context.applicationContext.appDataStore)
    }
}
