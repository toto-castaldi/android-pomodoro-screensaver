package com.totocastaldi.android.pomodoro

import android.content.pm.ActivityInfo
import android.database.ContentObserver
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.OrientationEventListener
import android.view.Surface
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The timer as an app opened from the launcher (REQ-APP-001, docs/design/app-activity.md): the same timer and the same
 * interface as the screensaver, in immersive full screen, with the screen kept on while it is shown. At every resume
 * it reads the saved state, which the screensaver may have changed meanwhile; when it is no longer in the foreground
 * (Back, Home, another app, screen off, the screensaver starting) the running phase pauses and is saved
 * (REQ-TIMER-002). Rotating does not recreate it, so the phase goes on (REQ-DREAM-003). With the automatic rotation
 * of Android off, turning the phone shows for a few seconds an icon that turns the screen ([RotationSuggestion]).
 */
class TimerActivity : ComponentActivity() {
    private lateinit var store: TimerStore

    /** Null until the saved state is first read; then the session of the last resume. */
    private var session: TimerSession? by mutableStateOf(null)

    private val suggestion = RotationSuggestion()

    /** Whether the rotation icon is shown. */
    private var suggesting by mutableStateOf(false)

    /** Hides the rotation icon when its time is over, if no reading of the tilt does it before. */
    private var hideSuggestion: Job? = null

    private lateinit var tiltListener: OrientationEventListener

    private val autoRotateObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = onAutoRotateChanged()
    }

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
        setContent {
            Box {
                SessionScreen(session)
                RotationButton(suggesting, ::acceptSuggestion)
            }
        }
        tiltListener = object : OrientationEventListener(this) {
            override fun onOrientationChanged(orientation: Int) {
                suggestion.onTilt(orientation, screenRotation(), autoRotate(), TimerHost.clock.now())
                updateSuggestion()
            }
        }
        contentResolver.registerContentObserver(
            Settings.System.getUriFor(Settings.System.ACCELEROMETER_ROTATION),
            false,
            autoRotateObserver
        )
        onAutoRotateChanged()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                val opened = TimerHost.openSession(this@TimerActivity, store)
                session = opened
                TimerHost.runSession(opened, ::setFullBrightness)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        tiltListener.enable()
    }

    override fun onPause() {
        tiltListener.disable()
        session?.onClosed()
        setFullBrightness(false)
        super.onPause()
    }

    override fun onDestroy() {
        contentResolver.unregisterContentObserver(autoRotateObserver)
        super.onDestroy()
    }

    private fun autoRotate(): Boolean =
        Settings.System.getInt(contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1

    private fun screenRotation(): Int = display?.rotation ?: Surface.ROTATION_0

    /**
     * With the automatic rotation on, the screen follows the phone again, even if a suggestion turned it; turned off,
     * the screen stays where it is.
     */
    private fun onAutoRotateChanged() {
        if (autoRotate()) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        updateSuggestion()
    }

    /** Shows or hides the rotation icon, and hides it when its time is over. */
    private fun updateSuggestion() {
        val shown = suggestion.shown(screenRotation(), autoRotate(), TimerHost.clock.now()) != null
        if (shown && !suggesting) {
            hideSuggestion?.cancel()
            hideSuggestion = lifecycleScope.launch {
                delay(RotationSuggestion.SUGGESTION_TIMEOUT)
                updateSuggestion()
            }
        }
        suggesting = shown
    }

    /** The tap on the rotation icon: the screen takes the orientation of the phone until another one is accepted. */
    private fun acceptSuggestion() {
        when (suggestion.accept(screenRotation(), autoRotate(), TimerHost.clock.now())) {
            Surface.ROTATION_0 -> requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            Surface.ROTATION_90 -> requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            Surface.ROTATION_270 -> requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
        }
        updateSuggestion()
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
