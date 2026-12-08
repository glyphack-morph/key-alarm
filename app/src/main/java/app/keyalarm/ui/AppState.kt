package app.keyalarm.ui

import android.content.Context
import app.keyalarm.Captured
import app.keyalarm.Event
import app.keyalarm.Health
import app.keyalarm.Matcher
import app.keyalarm.Prefs

/** Everything the screens show, read fresh about once a second while the app is open. */
data class AppState(
    val checks: List<Pair<Health.Check, Boolean>>,
    val paused: Boolean,
    val pausedUntil: Long,
    val armedOnce: Boolean,
    val rules: Set<String>,
    val captured: List<Captured>,
    val lastEvent: Event?,
    val warnings: Boolean,
    val vibrate: Boolean,
    val sound: String?,
    val version: String,
) {
    enum class Status { PROTECTED, PAUSED, PROBLEM, SETUP }

    val missingRequired: List<Health.Check> get() = checks.filter { it.first.required && !it.second }.map { it.first }
    val missingRecommended: List<Health.Check> get() = checks.filter { !it.first.required && !it.second }.map { it.first }
    val doneCount: Int get() = checks.count { it.second }

    val status: Status
        get() = when {
            paused -> Status.PAUSED
            missingRequired.isNotEmpty() && !armedOnce -> Status.SETUP
            missingRequired.isNotEmpty() -> Status.PROBLEM
            else -> Status.PROTECTED
        }

    companion object {
        fun read(c: Context, version: String): AppState {
            val checks = Health.Check.entries.map { it to Health.passes(c, it) }
            if (checks.none { it.first.required && !it.second }) Prefs.setArmedOnce(c)
            return AppState(
                checks = checks,
                paused = Prefs.isPaused(c),
                pausedUntil = Prefs.pausedUntil(c),
                armedOnce = Prefs.armedOnce(c),
                rules = Prefs.rules(c),
                captured = Prefs.captured(c),
                lastEvent = Prefs.lastEvent(c),
                warnings = Prefs.warnings(c),
                vibrate = Prefs.vibrate(c),
                sound = Prefs.sound(c),
                version = version,
            )
        }
    }
}

/** What the screens can ask the app to do. Implemented by MainActivity. */
interface AppActions {
    fun pause(minutes: Int)
    fun resume()
    fun fix(check: Health.Check)
    fun testAlarm()
    fun testChain()
    fun useAsTrigger(rule: String)
    fun removeTrigger(rule: String)
    fun clearSeen()
    fun setWarnings(on: Boolean)
    fun setVibrate(on: Boolean)
    fun pickSound()
    fun soundName(uri: String?): String
}

/** Friendly name of an alert source app. */
fun appName(pkg: String): String = when {
    pkg.contains("chipolo", ignoreCase = true) -> "Chipolo"
    pkg == Matcher.FIND_HUB -> "Find Hub"
    pkg == Matcher.PLAY_SERVICES -> "Google"
    else -> pkg
}
