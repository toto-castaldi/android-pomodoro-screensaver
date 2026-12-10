package com.totocastaldi.android.pomodoro

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshotFlow
import com.totocastaldi.android.pomodoro.persistence.TimerStore
import com.totocastaldi.android.pomodoro.timer.Clock
import com.totocastaldi.android.pomodoro.timer.PomodoroTimer
import com.totocastaldi.android.pomodoro.ui.PomodoroScreen
import com.totocastaldi.android.pomodoro.ui.ScreenActions
import java.time.Instant
import java.time.ZoneId
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * What the screensaver and the app opened from the launcher share (REQ-APP-001, docs/design/app-activity.md): both
 * open a [TimerSession] on the same saved state and choices, run it with [runSession] while they are shown and show it
 * with [SessionScreen], so they are one timer with one interface.
 */
object TimerHost {
    /** The monotonic clock of the timer: the time of a running phase comes from it, not from the ticks. */
    val clock = Clock { SystemClock.elapsedRealtime().milliseconds }

    /** How often the screen reads the clock: the time comes from the clock, not from the ticks. */
    private val TICK_INTERVAL = 100.milliseconds

    /**
     * Reads the saved state (a running phase comes back paused; on a later day than the last activity, the first
     * pomodoro), the daily count and the choices of sound, animations
     * and duration of the flash from [store], and opens the session that saves to it.
     */
    suspend fun openSession(context: Context, store: TimerStore): TimerSession {
        val durations = phaseDurations()
        val restored = PomodoroTimer.restore(store.load(), durations)
        val notificationSound = NotificationSound(context)
        val sound = SoundSetting(store.loadSoundEnabled(), store::saveSoundEnabled, notificationSound::play)
        val count = DailyCountSetting(
            calendar = SystemCalendar,
            initial = store.loadDailyCount(),
            lastActiveDay = store.loadLastActiveDay(),
            saveLastActiveDay = store::saveLastActiveDay,
            save = store::saveDailyCount
        )
        val animation = AnimationChoice(
            selected = store.animations.first(),
            last = store.lastAnimation.first(),
            saveLast = store::saveLastAnimation
        )
        val alert = AlertSetting(sound, store.loadFlashDuration(), animation)
        return TimerSession(durations, clock, restored, alert, count, store::save)
    }

    /**
     * Runs [session] until cancelled: reads the clock every [TICK_INTERVAL] and tells [onFlashing] when the
     * end-of-phase flash starts and stops, for the brightness of the window (REQ-ALERT-001, REQ-DREAM-002).
     */
    suspend fun runSession(session: TimerSession, onFlashing: (Boolean) -> Unit) = coroutineScope {
        launch {
            snapshotFlow { session.ui.flashing }
                .distinctUntilChanged()
                .collect(onFlashing)
        }
        while (true) {
            session.tick()
            delay(TICK_INTERVAL)
        }
    }

    /**
     * The wall clock in the phone's current time zone, read at every call, so a change of time zone moves the
     * local midnight of the daily count.
     */
    private object SystemCalendar : java.time.Clock() {
        override fun getZone(): ZoneId = ZoneId.systemDefault()

        override fun withZone(zone: ZoneId): java.time.Clock = system(zone)

        override fun instant(): Instant = Instant.now()
    }
}

/**
 * The timer screen of [session], black while it is null (the saved state is being read), with the settings button
 * only if [onSettings] is not null (REQ-APP-001).
 */
@Composable
fun SessionScreen(session: TimerSession?, onSettings: (() -> Unit)? = null) {
    PomodoroScreen(
        ui = session?.ui,
        soundEnabled = session?.sound?.enabled ?: false,
        actions = ScreenActions(
            onToggle = { session?.toggle() },
            onToggleSound = { session?.sound?.toggle() },
            onConfirm = { session?.confirm() },
            onSkip = { session?.skip() },
            onSettings = onSettings
        ),
        animation = session?.animation ?: PomodoroAnimation.DEFAULT
    )
}
