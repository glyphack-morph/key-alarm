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

    /** The four switches Key Alarm cannot work without, and the two that keep it awake. */
    val switches: List<Pair<Health.Check, Boolean>> get() = checks.filter { it.first.required }
    val extras: List<Pair<Health.Check, Boolean>> get() = checks.filter { !it.first.required }
    val missingRequired: List<Health.Check> get() = switches.filter { !it.second }.map { it.first }
    val switchesOn: Int get() = switches.count { it.second }

    // The four steps of Setup. Only the first is needed for the alarm to work.
    val switchesDone: Boolean get() = missingRequired.isEmpty()
    val extrasDone: Boolean get() = extras.all { it.second }

    /** The real test: a message was learned, or the alarm has rung for a real one. */
    val triedDone: Boolean get() = rules.isNotEmpty() || lastEvent?.rang == true

    /** Key Alarm cannot look into the tracker app. A real message proves it is set up. */
    val trackerDone: Boolean get() = triedDone || lastEvent != null
    val steps: List<Boolean> get() = listOf(switchesDone, trackerDone, extrasDone, triedDone)
    val stepsLeft: Int get() = steps.count { !it }

    /**
     * One card per kind of message from the tracker apps, newest first. Learning works per
     * kind, so showing every single message would only repeat the same choice. Of each kind
     * the newest message that says "left behind" is shown, or else the newest one. Kinds that
     * say "left behind" come first: they are the ones the user is looking for.
     */
    val kinds: List<Captured>
        get() = captured.groupBy { it.ruleKey }.values
            .map { all -> all.firstOrNull { it.saysLeftBehind } ?: all.first() }
            .sortedByDescending { it.saysLeftBehind }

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
    fun openAppSettings()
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

/** Friendly name of a tracker app. */
fun appName(pkg: String): String = when {
    pkg.contains("chipolo", ignoreCase = true) -> "Chipolo"
    pkg == Matcher.FIND_HUB -> "Find Hub"
    pkg == Matcher.PLAY_SERVICES -> "Google"
    else -> pkg
}
