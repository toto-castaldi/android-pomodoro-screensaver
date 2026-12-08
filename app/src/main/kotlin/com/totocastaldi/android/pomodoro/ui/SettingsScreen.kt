package com.totocastaldi.android.pomodoro.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.totocastaldi.android.pomodoro.PomodoroAnimation
import com.totocastaldi.android.pomodoro.R

/**
 * The settings screen (REQ-DREAM-004), in the colors of the system: the end-of-phase sound, whose whole row is the
 * switch and passes the new choice to [onSoundChange], and the single choice of the transition animation among all
 * the [PomodoroAnimation] entries, passed to [onAnimationChange]. Before the saved choices are read, [soundEnabled]
 * and [animation] are null and their rows are not there.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    soundEnabled: Boolean?,
    onSoundChange: (Boolean) -> Unit,
    animation: PomodoroAnimation?,
    onAnimationChange: (PomodoroAnimation) -> Unit
) {
    val context = LocalContext.current
    val colors = if (isSystemInDarkTheme()) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    MaterialTheme(colorScheme = colors) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) }
        ) { insets ->
            Column(modifier = Modifier.padding(insets).verticalScroll(rememberScrollState())) {
                if (soundEnabled != null) SoundRow(soundEnabled, onSoundChange)
                if (animation != null) AnimationChoice(animation, onAnimationChange)
            }
        }
    }
}

@Composable
private fun SoundRow(enabled: Boolean, onChange: (Boolean) -> Unit) {
    ListItem(
        supportingContent = { Text(stringResource(R.string.settings_sound_summary)) },
        trailingContent = { Switch(checked = enabled, onCheckedChange = null) },
        modifier = Modifier
            .toggleable(value = enabled, role = Role.Switch, onValueChange = onChange)
            .testTag(PomodoroTags.SETTINGS_SOUND)
    ) {
        Text(stringResource(R.string.settings_sound_title))
    }
}

@Composable
private fun AnimationChoice(chosen: PomodoroAnimation, onChange: (PomodoroAnimation) -> Unit) {
    Text(
        stringResource(R.string.settings_animation_title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp).semantics { heading() }
    )
    Column(Modifier.selectableGroup()) {
        PomodoroAnimation.entries.forEach { animation ->
            val selected = animation == chosen
            ListItem(
                leadingContent = { RadioButton(selected = selected, onClick = null) },
                modifier = Modifier
                    .selectable(selected = selected, role = Role.RadioButton, onClick = { onChange(animation) })
                    .testTag(PomodoroTags.SETTINGS_ANIMATION + animation.id)
            ) {
                Text(stringResource(animation.title))
            }
        }
    }
}

@Preview
@Composable
private fun SettingsScreenPreview() {
    SettingsScreen(soundEnabled = true, onSoundChange = {}, PomodoroAnimation.DEFAULT, onAnimationChange = {})
}
