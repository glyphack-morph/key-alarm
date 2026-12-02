package app.keyalarm

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

object Matcher {
    const val FIND_HUB = "com.google.android.apps.adm"
    const val PLAY_SERVICES = "com.google.android.gms"

    /** Wording used until a rule has been learned. English plus Dutch. */
    val KEYWORDS = Regex(
        "out of range|left behind|left .{0,40}behind|separated|no longer (with|near)|not with you|" +
            "buiten bereik|achtergelaten|achtergebleven|niet meer bij je",
        RegexOption.IGNORE_CASE
    )

    /** Apps whose notifications are always recorded on the Learn screen. */
    fun isTrackerApp(pkg: String): Boolean = pkg.contains("chipolo", ignoreCase = true) || pkg == FIND_HUB

    fun mayAlert(pkg: String): Boolean = isTrackerApp(pkg) || pkg == PLAY_SERVICES
}

/** Watches the Chipolo and Find Hub notifications and turns a left-behind alert into the alarm. */
class GuardListener : NotificationListenerService() {
    companion object {
        @Volatile
        var connected = false
    }

    override fun onListenerConnected() {
        connected = true
        GuardService.start(this)
    }

    override fun onListenerDisconnected() {
        connected = false
        GuardService.start(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        try {
            handle(sbn)
        } catch (e: Exception) {
            Log.e("KeyAlarm", "listener failed", e)
        }
    }

    private fun handle(sbn: StatusBarNotification) {
        val pkg = sbn.packageName ?: return
        val n = sbn.notification ?: return
        val channel = n.channelId ?: ""

        if (pkg == packageName) {
            if (channel == Channels.SELFTEST) {
                AlarmPlayer.start(
                    this, AlarmPlayer.Kind.TEST,
                    "Self-test passed: a notification was seen and turned into this alarm."
                )
            }
            return
        }
        if (sbn.isOngoing) return

        val extras = n.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val text = listOf(Notification.EXTRA_TEXT, Notification.EXTRA_BIG_TEXT)
            .mapNotNull { extras?.getCharSequence(it)?.toString() }
            .distinct()
            .joinToString(" ")
        val keyword = Matcher.KEYWORDS.containsMatchIn("$title $text")

        if (Matcher.isTrackerApp(pkg) || (pkg == Matcher.PLAY_SERVICES && keyword)) {
            Prefs.capture(this, Captured(System.currentTimeMillis(), pkg, channel, title, text))
        }

        val learned = "$pkg|$channel" in Prefs.rules(this)
        val guessed = Matcher.mayAlert(pkg) && keyword
        if (!learned && !guessed) return

        val stamp = java.text.DateFormat.getDateTimeInstance().format(java.util.Date())
        if (Prefs.isPaused(this)) {
            Prefs.setLastEvent(this, "$stamp: alert ignored because Key Alarm was disabled. $title")
            return
        }
        // A stopped alarm is not restarted by the same notification being updated.
        if (System.currentTimeMillis() - AlarmPlayer.lastStopped < 60_000L) return

        AlarmPlayer.start(this, AlarmPlayer.Kind.KEYS, "$title $text".trim())
    }
}
