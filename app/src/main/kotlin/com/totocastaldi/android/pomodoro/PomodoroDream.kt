package com.totocastaldi.android.pomodoro

import android.service.dreams.DreamService
import android.view.WindowManager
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
            val opened = TimerHost.openSession(this@PomodoroDream, store)
            session = opened
            repeatOnLifecycle(Lifecycle.State.STARTED) { TimerHost.runSession(opened, ::setFullBrightness) }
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
            ComposeView(this).apply { setContent { SessionScreen(session) } }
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
        session?.onClosed()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        super.onDreamingStopped()
    }

    override fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        viewModelStore.clear()
        super.onDestroy()
    }
}
