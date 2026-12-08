package com.totocastaldi.android.pomodoro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.totocastaldi.android.pomodoro.persistence.TimerStore
import com.totocastaldi.android.pomodoro.ui.SettingsScreen

/**
 * The options of the app, opened by "Customize" in the screensaver settings of Android (REQ-DREAM-004). It has no
 * timer: it reads and writes the same saved choice as the Sound on/off button of the screensaver (REQ-ALERT-002) and
 * the choice of the transition animation, which the screensaver reads when it opens (REQ-ALERT-004).
 */
class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = TimerStore.of(this)
        setContent {
            val soundEnabled by store.soundEnabled.collectAsStateWithLifecycle(initialValue = null)
            val animation by store.animation.collectAsStateWithLifecycle(initialValue = null)
            SettingsScreen(soundEnabled, store::saveSoundEnabled, animation, store::saveAnimation)
        }
    }
}
