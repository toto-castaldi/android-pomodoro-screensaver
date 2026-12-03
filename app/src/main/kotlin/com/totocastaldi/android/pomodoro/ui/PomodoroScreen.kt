package com.totocastaldi.android.pomodoro.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.totocastaldi.android.pomodoro.R
import com.totocastaldi.android.pomodoro.timer.PhaseDurations
import java.util.Locale
import kotlin.time.Duration

/** Placeholder screen of the scaffold: the title and the duration of the work phase. */
@Composable
fun PomodoroScreen(durations: PhaseDurations) {
    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(stringResource(R.string.placeholder_title), style = MaterialTheme.typography.titleLarge)
                Text(formatMinutesSeconds(durations.work), style = MaterialTheme.typography.displayLarge)
            }
        }
    }
}

/** A duration as mm:ss. */
fun formatMinutesSeconds(duration: Duration): String = duration.toComponents { minutes, seconds, _ ->
    String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
}

@Preview
@Composable
private fun PomodoroScreenPreview() {
    PomodoroScreen(PhaseDurations.STANDARD)
}
