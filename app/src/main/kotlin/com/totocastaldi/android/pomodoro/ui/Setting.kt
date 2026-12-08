package com.totocastaldi.android.pomodoro.ui

/** A setting of [SettingsScreen]: the saved choice, null until it is read, and [onChange], which gets the new one. */
class Setting<T : Any>(val saved: T?, val onChange: (T) -> Unit)
