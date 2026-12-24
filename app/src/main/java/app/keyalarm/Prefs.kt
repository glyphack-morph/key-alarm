package app.keyalarm

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** One captured notification from a tracker app, shown on the Tracker message page. */
data class Captured(
    val time: Long,
    val pkg: String,
    val channel: String,
    val title: String,
    val text: String,
) {
    /** The kind of message: learning one makes every message of that kind ring. */
    val ruleKey: String get() = "$pkg|$channel"

    /** Its wording already makes the alarm ring, also without learning it. */
    val saysLeftBehind: Boolean get() = Matcher.saysLeftBehind(title, text)
}

/** The last left-behind message: it either rang the alarm or was ignored because of a pause. */
data class Event(val time: Long, val title: String, val text: String) {
    val rang: Boolean get() = title != IGNORED

    companion object {
        /** Stored on the phone by older versions too, so the wording has to stay. */
        const val IGNORED = "Alert ignored while paused"
    }
}

object Prefs {
    const val INDEFINITE = Long.MAX_VALUE
    private const val MAX_CAPTURED = 30

    private fun sp(c: Context): SharedPreferences =
        c.applicationContext.getSharedPreferences("guard", Context.MODE_PRIVATE)

    // ---- pause / resume ----

    fun pausedUntil(c: Context): Long = sp(c).getLong("pausedUntil", 0L)

    fun isPaused(c: Context): Boolean = pausedUntil(c) > System.currentTimeMillis()

    /** minutes <= 0 means "until I resume". */
    fun pause(c: Context, minutes: Int) {
        val until = if (minutes <= 0) INDEFINITE else System.currentTimeMillis() + minutes * 60_000L
        sp(c).edit().putLong("pausedUntil", until).apply()
    }

    fun resume(c: Context) {
        sp(c).edit().putLong("pausedUntil", 0L).apply()
    }

    // ---- setup state ----

    /** True once every required check has passed at least once. Warnings only start after that. */
    fun armedOnce(c: Context): Boolean = sp(c).getBoolean("armedOnce", false)

    fun setArmedOnce(c: Context) {
        if (!armedOnce(c)) sp(c).edit().putBoolean("armedOnce", true).apply()
    }

    // ---- settings ----

    /** Show one notification when protection stops (Bluetooth, Location or access switched off). */
    fun warnings(c: Context): Boolean = sp(c).getBoolean("warnings", true)

    fun setWarnings(c: Context, on: Boolean) {
        sp(c).edit().putBoolean("warnings", on).apply()
    }

    fun vibrate(c: Context): Boolean = sp(c).getBoolean("vibrate", true)

    fun setVibrate(c: Context, on: Boolean) {
        sp(c).edit().putBoolean("vibrate", on).apply()
    }

    /** Alarm sound URI, or null for the phone's alarm sound. */
    fun sound(c: Context): String? = sp(c).getString("sound", null)

    fun setSound(c: Context, uri: String?) {
        sp(c).edit().putString("sound", uri).apply()
    }

    /** The set of problems the user was last warned about, so the same warning is never repeated. */
    fun warnedFor(c: Context): String = sp(c).getString("warnedFor", "") ?: ""

    fun setWarnedFor(c: Context, key: String) {
        sp(c).edit().putString("warnedFor", key).apply()
    }

    // ---- learned trigger rules ("package|channelId") ----

    fun rules(c: Context): Set<String> = sp(c).getStringSet("rules", emptySet())?.toSet() ?: emptySet()

    fun addRule(c: Context, rule: String) {
        sp(c).edit().putStringSet("rules", rules(c) + rule).apply()
    }

    fun removeRule(c: Context, rule: String) {
        sp(c).edit().putStringSet("rules", rules(c) - rule).apply()
    }

    // ---- last event ----

    fun lastEvent(c: Context): Event? {
        val p = sp(c)
        val t = p.getLong("eventTime", 0L)
        if (t == 0L) return null
        return Event(t, p.getString("eventTitle", "") ?: "", p.getString("eventText", "") ?: "")
    }

    fun setLastEvent(c: Context, title: String, text: String) {
        sp(c).edit()
            .putLong("eventTime", System.currentTimeMillis())
            .putString("eventTitle", title)
            .putString("eventText", text)
            .apply()
    }

    // ---- captured notifications ----

    @Synchronized
    fun capture(c: Context, item: Captured) {
        val list = captured(c).toMutableList()
        list.add(0, item)
        val arr = JSONArray()
        list.take(MAX_CAPTURED).forEach {
            arr.put(
                JSONObject()
                    .put("t", it.time)
                    .put("p", it.pkg)
                    .put("c", it.channel)
                    .put("ti", it.title)
                    .put("tx", it.text)
            )
        }
        sp(c).edit().putString("captured", arr.toString()).apply()
    }

    fun captured(c: Context): List<Captured> {
        val raw = sp(c).getString("captured", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                Captured(o.getLong("t"), o.getString("p"), o.getString("c"), o.getString("ti"), o.getString("tx"))
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun clearCaptured(c: Context) {
        sp(c).edit().remove("captured").apply()
    }

    /** Drops keys that older versions wrote and nothing reads any more. */
    fun dropLegacy(c: Context) {
        val p = sp(c)
        if (p.contains("lastReminder") || p.contains("lastEvent")) {
            p.edit().remove("lastReminder").remove("lastEvent").apply()
        }
    }
}
