package com.totocastaldi.android.pomodoro

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.totocastaldi.android.pomodoro.persistence.TimerStore
import com.totocastaldi.android.pomodoro.ui.RotationButton
import kotlinx.coroutines.launch

/**
 * The timer as an app opened from the launcher (REQ-APP-001, docs/design/app-activity.md): the same timer and the same
 * interface as the screensaver, in immersive full screen, with the screen kept on while it is shown. At every resume
 * it reads the saved state, which the screensaver may have changed meanwhile; when it is no longer in the foreground
 * (Back, Home, another app, screen off, the screensaver starting) the running phase pauses and is saved
 * (REQ-TIMER-002). Rotating does not recreate it, so the phase goes on (REQ-DREAM-003). Its button with three dots
 * opens the settings of «Personalizza» (REQ-DREAM-004). With the automatic rotation of Android off, turning the phone
 * shows for a few seconds an icon that turns the screen ([RotationSuggester]).
 */
class TimerActivity : ComponentActivity() {
    private lateinit var store: TimerStore

    /** Null until the saved state is first read; then the session of the last resume. */
    private var session: TimerSession? by mutableStateOf(null)

    private val rotation = RotationSuggester(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.enableEdgeToEdge(window)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setFullBrightness(false)
        store = TimerStore.of(this)
        // Opening the settings hides the app: onPause pauses the running phase and saves it, and the next resume
        // reads the choices made there.
        setContent {
            Box {
                SessionScreen(session, onSettings = ::openSettings)
                RotationButton(rotation.suggesting, rotation::accept)
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                val opened = TimerHost.openSession(this@TimerActivity, store)
                session = opened
                TimerHost.runSession(opened, ::setFullBrightness)
            }
        }
    }

    private fun openSettings() {
        startActivity(Intent(this, SettingsActivity::class.java))
    }

    override fun onPause() {
        session?.onClosed()
        setFullBrightness(false)
        super.onPause()
    }

    /**
     * Full brightness while the alert flashes (REQ-ALERT-001), the dim brightness of the display otherwise
     * (REQ-DREAM-002), as the screensaver does.
     */
    private fun setFullBrightness(full: Boolean) {
        window.attributes = window.attributes.apply {
            screenBrightness = if (full) WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL else DIMMED_BRIGHTNESS
        }
    }

    private companion object {
        /** The dim brightness of the display of the reference Pixel (brightnessDim in dumpsys display). */
        const val DIMMED_BRIGHTNESS = 0.05f
    }
}
