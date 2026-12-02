package app.keyalarm

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** One captured notification from an alert source app, shown on the Learn screen. */
data class Captured(
    val time: Long,
    val pkg: String,
    val channel: String,
    val title: String,
    val text: String,
) {
    val ruleKey: String get() = "$pkg|$channel"
}

object Prefs {
    const val INDEFINITE = Long.MAX_VALUE
    private const val MAX_CAPTURED = 30

    private fun sp(c: Context): SharedPreferences =
        c.applicationContext.getSharedPreferences("guard", Context.MODE_PRIVATE)

    // ---- disable / re-arm ----

    fun pausedUntil(c: Context): Long = sp(c).getLong("pausedUntil", 0L)

    fun isPaused(c: Context): Boolean = pausedUntil(c) > System.currentTimeMillis()

    /** minutes <= 0 means "until I re-arm". */
    fun pause(c: Context, minutes: Int) {
        val until = if (minutes <= 0) INDEFINITE else System.currentTimeMillis() + minutes * 60_000L
        sp(c).edit().putLong("pausedUntil", until).putLong("lastReminder", System.currentTimeMillis()).apply()
    }

    fun resume(c: Context) {
        sp(c).edit().putLong("pausedUntil", 0L).apply()
    }

    fun lastReminder(c: Context): Long = sp(c).getLong("lastReminder", 0L)

    fun setLastReminder(c: Context, t: Long) {
        sp(c).edit().putLong("lastReminder", t).apply()
    }

    // ---- setup state ----

    /** True once every health check has passed at least once. Warnings only start after that. */
    fun armedOnce(c: Context): Boolean = sp(c).getBoolean("armedOnce", false)

    fun setArmedOnce(c: Context) {
        sp(c).edit().putBoolean("armedOnce", true).apply()
    }

    // ---- learned trigger rules ("package|channelId") ----

    fun rules(c: Context): Set<String> = sp(c).getStringSet("rules", emptySet())?.toSet() ?: emptySet()

    fun addRule(c: Context, rule: String) {
        sp(c).edit().putStringSet("rules", rules(c) + rule).apply()
    }

    fun removeRule(c: Context, rule: String) {
        sp(c).edit().putStringSet("rules", rules(c) - rule).apply()
    }

    // ---- last event, for the status screen ----

    fun lastEvent(c: Context): String = sp(c).getString("lastEvent", "") ?: ""

    fun setLastEvent(c: Context, s: String) {
        sp(c).edit().putString("lastEvent", s).apply()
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
}
