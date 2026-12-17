package com.shivam.tvlauncher

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.runtime.Immutable

/**
 * What one of the remote's colour buttons does. Each button does one thing, and each app or
 * console is on one button at most ([LauncherViewModel.setKeyAction] keeps it that way).
 * [OpenLauncher] is stored as [LauncherPrefs.shortcutKey]; apps and consoles as
 * [LauncherPrefs.keyShortcuts].
 */
@Immutable
sealed interface KeyAction {
    data object None : KeyAction
    data object OpenLauncher : KeyAction
    data class App(val packageName: String) : KeyAction
    data class Console(val inputId: String) : KeyAction
}

/** What [key] does under these prefs. */
fun LauncherPrefs.actionFor(key: ColorKey): KeyAction =
    if (shortcutKey == key) KeyAction.OpenLauncher else keyShortcuts[key] ?: KeyAction.None

/** Every button's action, in button order. */
fun LauncherPrefs.keyActions(): Map<ColorKey, KeyAction> = ColorKey.entries.associateWith { actionFor(it) }

/**
 * Opens an app or console from a colour button: from the launcher, or from the shortcut service
 * over any other app. The intent is resolved now, so an app reinstalled since still opens, and a
 * console still opens while its device is off (it shows "No signal" then). False if it can't.
 */
fun launchKeyAction(context: Context, action: KeyAction, consoleTiles: Map<String, PortTile>): Boolean {
    val (intent, name) = when (action) {
        is KeyAction.App -> appIntent(context, action.packageName) to appLabel(context, action.packageName)
        is KeyAction.Console -> consoleFor(context, action.inputId, consoleTiles).let { console ->
            console?.let { ConsoleActivity.intent(context, it) } to (console?.name ?: "That HDMI input")
        }
        KeyAction.None, KeyAction.OpenLauncher -> return false
    }
    if (intent == null) {
        Toast.makeText(context, "$name isn't installed", Toast.LENGTH_SHORT).show()
        return false
    }
    return try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "Can't open $name", Toast.LENGTH_SHORT).show()
        false
    } catch (e: SecurityException) {
        Toast.makeText(context, "Can't open $name", Toast.LENGTH_SHORT).show()
        false
    }
}

/** The TV activity if the app has one (as the launcher's tiles open it), else its phone one. */
private fun appIntent(context: Context, packageName: String): Intent? {
    val pm = context.packageManager
    return (pm.getLeanbackLaunchIntentForPackage(packageName) ?: pm.getLaunchIntentForPackage(packageName))
        ?.addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
}

private fun appLabel(context: Context, packageName: String): String = runCatching {
    val pm = context.packageManager
    pm.getApplicationInfo(packageName, 0).loadLabel(pm).toString()
}.getOrDefault("That app")

/** The port's console card if it has one now, else a plain card named after the port. */
private fun consoleFor(context: Context, inputId: String, tiles: Map<String, PortTile>): Console? {
    val ports = hdmiPorts(context)
    consolesFor(ports, tiles).firstOrNull { it.inputId == inputId }?.let { return it }
    val port = ports.firstOrNull { it.inputId == inputId } ?: return null
    return Console(consoleLabel(ports, tiles, inputId) ?: port.label, ConsoleBrand.Other, port.label, inputId)
}
