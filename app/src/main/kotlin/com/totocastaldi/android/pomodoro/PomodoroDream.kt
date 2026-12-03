package com.totocastaldi.android.pomodoro

import android.os.SystemClock
import android.service.dreams.DreamService
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The interactive screensaver hosting the Compose interface (docs/design/dream-service.md). DreamService provides
 * no lifecycle, saved state or ViewModel store, which ComposeView requires: the service owns them. The timer state
 * is read from disk when the service is created and saved at every change and when the screensaver closes
 * (REQ-TIMER-002).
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
            session = TimerSession(durations, clock, restored, store::save)
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    session?.tick()
                    delay(TICK_INTERVAL)
                }
            }
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = true
        isFullscreen = true
        window.decorView.setViewTreeLifecycleOwner(this)
        window.decorView.setViewTreeSavedStateRegistryOwner(this)
        window.decorView.setViewTreeViewModelStoreOwner(this)
        setContentView(
            ComposeView(this).apply {
                setContent {
                    val current = session
                    PomodoroScreen(
                        ui = current?.ui,
                        onToggle = { current?.toggle() },
                        onConfirm = { current?.confirm() }
                    )
                }
            }
        )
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

    private companion object {
        /** How often the screen reads the clock: the time comes from the clock, not from the ticks. */
        val TICK_INTERVAL = 100.milliseconds
    }
}
