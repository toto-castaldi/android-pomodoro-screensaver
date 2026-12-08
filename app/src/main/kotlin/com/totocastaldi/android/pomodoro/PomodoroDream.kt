package com.totocastaldi.android.pomodoro

import android.os.SystemClock
import android.service.dreams.DreamService
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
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
 * The interactive screensaver hosting the Compose interface (docs/design/dream-service.md). DreamService provides
 * no lifecycle, saved state or ViewModel store, which ComposeView requires: the service owns them. The timer state
 * is read from disk when the service is created and saved at every change and when the screensaver closes
 * (REQ-TIMER-002), with the daily count (REQ-TIMER-004) and the choice of the end-of-phase sound (REQ-ALERT-002).
 * While a finished phase flashes, the window is at full brightness (REQ-ALERT-001); the transition animation after a
 * pomodoro is not (REQ-ALERT-003). Outside the alert the screen is dimmed (REQ-DREAM-002).
 */
class PomodoroDream :
    DreamService(),
    LifecycleOwner,
    SavedStateRegistryOwner,
    ViewModelStoreOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry
    override val viewModelStore = ViewModelStore()

    private val durations = phaseDurations()
    private val clock = Clock { SystemClock.elapsedRealtime().milliseconds }
    private lateinit var store: TimerStore

    /** Null until the saved state is read. */
    private var session: TimerSession? by mutableStateOf(null)

    override fun onCreate() {
        super.onCreate()
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        store = TimerStore.of(this)
        lifecycleScope.launch {
            val restored = PomodoroTimer.restore(store.load(), durations)
            val notificationSound = NotificationSound(this@PomodoroDream)
            val sound = SoundSetting(store.loadSoundEnabled(), store::saveSoundEnabled, notificationSound::play)
            val count = DailyCountSetting(SystemCalendar, store.loadDailyCount(), store::saveDailyCount)
            val animation = AnimationChoice(
                selected = store.animations.first(),
                last = store.lastAnimation.first(),
                saveLast = store::saveLastAnimation
            )
            val alert = AlertSetting(sound, store.loadFlashDuration(), animation)
            session = TimerSession(durations, clock, restored, alert, count, store::save)
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                coroutineScope {
                    launch {
                        snapshotFlow { session?.ui?.flashing == true }
                            .distinctUntilChanged()
                            .collect(::setFullBrightness)
                    }
                    while (true) {
                        session?.tick()
                        delay(TICK_INTERVAL)
                    }
                }
            }
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = true
        isFullscreen = true
        isScreenBright = false
        window.decorView.setViewTreeLifecycleOwner(this)
        window.decorView.setViewTreeSavedStateRegistryOwner(this)
        window.decorView.setViewTreeViewModelStoreOwner(this)
        setContentView(
            ComposeView(this).apply {
                setContent {
                    val current = session
                    PomodoroScreen(
                        ui = current?.ui,
                        soundEnabled = current?.sound?.enabled ?: false,
                        actions = ScreenActions(
                            onToggle = { current?.toggle() },
                            onToggleSound = { current?.sound?.toggle() },
                            onConfirm = { current?.confirm() },
                            onSkip = { current?.skip() }
                        ),
                        animation = current?.animation ?: PomodoroAnimation.DEFAULT
                    )
                }
            }
        )
    }

    /**
     * Full brightness while the alert flashes, a dimmed screen otherwise (REQ-DREAM-002). Only the laid out window
     * gets it, not its attributes: the overlay of the system copies them when the screensaver opens and would keep the
     * brightness for the whole opening, if a finished phase were already flashing (docs/design/dream-service.md).
     */
    private fun setFullBrightness(full: Boolean) {
        val decorView = window?.decorView?.takeIf { it.isAttachedToWindow } ?: return
        val layout = WindowManager.LayoutParams().apply { copyFrom(window.attributes) }
        if (full) {
            layout.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
            layout.flags = layout.flags or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        }
        window.windowManager.updateViewLayout(decorView, layout)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onDreamingStopped() {
        session?.onDreamStopped()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        super.onDreamingStopped()
    }

    override fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        viewModelStore.clear()
        super.onDestroy()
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

    private companion object {
        /** How often the screen reads the clock: the time comes from the clock, not from the ticks. */
        val TICK_INTERVAL = 100.milliseconds
    }
}
