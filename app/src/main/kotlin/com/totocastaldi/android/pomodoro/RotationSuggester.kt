package com.totocastaldi.android.pomodoro

import android.content.pm.ActivityInfo
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.OrientationEventListener
import android.view.Surface
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The rotation of the screen of [activity] (REQ-APP-001, docs/design/app-activity.md): with the automatic rotation of
 * Android on, the screen follows the phone; with it off, turning the phone while the app is in the foreground makes
 * [suggesting] true for a few seconds ([RotationSuggestion]), and [accept] turns the screen to the orientation of the
 * phone. It follows the lifecycle of [activity], to which it adds itself.
 */
class RotationSuggester(private val activity: ComponentActivity) : DefaultLifecycleObserver {
    private val suggestion = RotationSuggestion()

    /** Whether the rotation icon is shown. */
    var suggesting by mutableStateOf(false)
        private set

    /** Hides the rotation icon when its time is over, if no reading of the tilt does it before. */
    private var hide: Job? = null

    /** Created at the first use, once the activity has its context. */
    private val tiltListener by lazy {
        object : OrientationEventListener(activity) {
            override fun onOrientationChanged(orientation: Int) {
                suggestion.onTilt(orientation, screenRotation(), autoRotate(), TimerHost.clock.now())
                update()
            }
        }
    }

    private val autoRotateObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = onAutoRotateChanged()
    }

    init {
        activity.lifecycle.addObserver(this)
    }

    override fun onCreate(owner: LifecycleOwner) {
        activity.contentResolver.registerContentObserver(
            Settings.System.getUriFor(Settings.System.ACCELEROMETER_ROTATION),
            false,
            autoRotateObserver
        )
        onAutoRotateChanged()
    }

    override fun onResume(owner: LifecycleOwner) = tiltListener.enable()

    override fun onPause(owner: LifecycleOwner) = tiltListener.disable()

    override fun onDestroy(owner: LifecycleOwner) =
        activity.contentResolver.unregisterContentObserver(autoRotateObserver)

    /** The tap on the rotation icon: the screen takes the orientation of the phone until another one is accepted. */
    fun accept() {
        when (suggestion.accept(screenRotation(), autoRotate(), TimerHost.clock.now())) {
            Surface.ROTATION_0 -> activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            Surface.ROTATION_90 -> activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            Surface.ROTATION_270 -> activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
        }
        update()
    }

    private fun autoRotate(): Boolean =
        Settings.System.getInt(activity.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1

    private fun screenRotation(): Int = activity.display?.rotation ?: Surface.ROTATION_0

    /**
     * With the automatic rotation on, the screen follows the phone again, even if a suggestion turned it; turned off,
     * the screen stays where it is.
     */
    private fun onAutoRotateChanged() {
        if (autoRotate()) activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        update()
    }

    /** Shows or hides the rotation icon, and hides it when its time is over. */
    private fun update() {
        val shown = suggestion.shown(screenRotation(), autoRotate(), TimerHost.clock.now()) != null
        if (shown && !suggesting) {
            hide?.cancel()
            hide = activity.lifecycleScope.launch {
                delay(RotationSuggestion.SUGGESTION_TIMEOUT)
                update()
            }
        }
        suggesting = shown
    }
}
