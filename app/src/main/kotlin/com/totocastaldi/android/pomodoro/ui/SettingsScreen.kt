package com.totocastaldi.android.pomodoro.ui

import androidx.annotation.StringRes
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.totocastaldi.android.pomodoro.FlashDuration
import com.totocastaldi.android.pomodoro.PomodoroAnimation
import com.totocastaldi.android.pomodoro.R

/**
 * The settings screen (REQ-DREAM-004), in the colors of the system: the end-of-phase [sound], whose whole row is the
 * switch, and the single choices of the transition [animation] among all the [PomodoroAnimation] entries and of the
 * [flashDuration] among all the [FlashDuration] ones. The rows of a setting not read yet are not there.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    sound: Setting<Boolean>,
    animation: Setting<PomodoroAnimation>,
    flashDuration: Setting<FlashDuration>
) {
    val context = LocalContext.current
    val colors = if (isSystemInDarkTheme()) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    MaterialTheme(colorScheme = colors) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) }
        ) { insets ->
            Column(modifier = Modifier.padding(insets).verticalScroll(rememberScrollState())) {
                if (sound.saved != null) SoundRow(sound.saved, sound.onChange)
                SingleChoice(R.string.settings_animation_title, animation, PomodoroAnimation.entries) {
                    Option(stringResource(it.title), PomodoroTags.SETTINGS_ANIMATION + it.id)
                }
                SingleChoice(R.string.settings_flash_title, flashDuration, FlashDuration.entries) {
                    Option(flashDurationName(it), PomodoroTags.SETTINGS_FLASH + it.id)
                }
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

/** How the list of a [SingleChoice] shows one of its entries. */
private class Option(val label: String, val testTag: String)

/** The [title] and one row for each of [entries], shown as [option] says, with the saved one selected. */
@Composable
private fun <T : Any> SingleChoice(
    @StringRes title: Int,
    setting: Setting<T>,
    entries: List<T>,
    option: @Composable (T) -> Option
) {
    if (setting.saved == null) return
    Text(
        stringResource(title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp).semantics { heading() }
    )
    Column(Modifier.selectableGroup()) {
        entries.forEach { entry ->
            val selected = entry == setting.saved
            val shown = option(entry)
            ListItem(
                leadingContent = { RadioButton(selected = selected, onClick = null) },
                modifier = Modifier
                    .selectable(selected = selected, role = Role.RadioButton, onClick = { setting.onChange(entry) })
                    .testTag(shown.testTag)
            ) {
                Text(shown.label)
            }
        }
    }
}

@Composable
private fun flashDurationName(duration: FlashDuration): String {
    val seconds = duration.limit?.inWholeSeconds?.toInt() ?: return stringResource(R.string.flash_until_tap)
    return pluralStringResource(R.plurals.flash_seconds, seconds, seconds)
}

@Preview
@Composable
private fun SettingsScreenPreview() {
    SettingsScreen(
        sound = Setting(true) {},
        animation = Setting(PomodoroAnimation.DEFAULT) {},
        flashDuration = Setting(FlashDuration.DEFAULT) {}
    )
}
