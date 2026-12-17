package com.shivam.tvlauncher

import android.view.KeyEvent
import androidx.compose.runtime.Immutable

/** The remote's four color buttons. The Fire TV remote's key layout maps them to PROG_*. */
enum class ColorKey(val keyCode: Int, val label: String) {
    Red(KeyEvent.KEYCODE_PROG_RED, "Red"),
    Green(KeyEvent.KEYCODE_PROG_GREEN, "Green"),
    Yellow(KeyEvent.KEYCODE_PROG_YELLOW, "Yellow"),
    Blue(KeyEvent.KEYCODE_PROG_BLUE, "Blue");

    companion object {
        fun fromKeyCode(keyCode: Int): ColorKey? = entries.firstOrNull { it.keyCode == keyCode }
    }
}

/**
 * The colour buttons as the settings panels show them: what each does, whether the service that
 * makes them work over other apps is on, and the adb commands that would turn it on, built from
 * the current list so they append to it.
 */
@Immutable
data class RemoteShortcut(
    val actions: Map<ColorKey, KeyAction>,
    val serviceOn: Boolean,
    val enableCommands: List<String> = emptyList(),
) {
    fun actionFor(key: ColorKey): KeyAction = actions[key] ?: KeyAction.None

    /** Some button does something outside the launcher, so the service matters. */
    val anyAssigned: Boolean get() = actions.values.any { it != KeyAction.None }
}
