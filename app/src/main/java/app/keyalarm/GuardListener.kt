package app.keyalarm

import android.app.Notification
import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.location.LocationManager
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

    fun saysLeftBehind(title: String, text: String): Boolean = KEYWORDS.containsMatchIn("$title $text")

    /** Apps whose notifications are always recorded on the Tracker message page. */
    fun isTrackerApp(pkg: String): Boolean = pkg.contains("chipolo", ignoreCase = true) || pkg == FIND_HUB

    fun mayAlert(pkg: String): Boolean = isTrackerApp(pkg) || pkg == PLAY_SERVICES
}

/**
 * Watches the Chipolo and Find Hub notifications and turns a left-behind message into the alarm.
 * Android keeps this service running as long as notification access is granted, so it also
 * hosts the watchdog's Bluetooth / Location monitoring.
 */
class GuardListener : NotificationListenerService() {
    companion object {
        @Volatile
        var connected = false
    }

    private var receiverRegistered = false

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            Watchdog.onStateChanged(this@GuardListener)
        }
    }

    override fun onListenerConnected() {
        connected = true
        Channels.ensure(this)
        Watchdog.schedule(this)
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
                addAction(LocationManager.MODE_CHANGED_ACTION)
                addAction(LocationManager.PROVIDERS_CHANGED_ACTION)
                addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            }
            try {
                registerReceiver(stateReceiver, filter)
                receiverRegistered = true
            } catch (e: Exception) {
                Log.w("KeyAlarm", "could not watch Bluetooth / Location", e)
            }
        }
        Watchdog.onStateChanged(this)
    }

    override fun onListenerDisconnected() {
        connected = false
        unregister()
        Watchdog.onStateChanged(this)
    }

    override fun onDestroy() {
        connected = false
        unregister()
        super.onDestroy()
    }

    private fun unregister() {
        if (!receiverRegistered) return
        receiverRegistered = false
        try {
            unregisterReceiver(stateReceiver)
        } catch (e: Exception) {
        }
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
                cancelNotification(sbn.key)
                AlarmPlayer.start(
                    this, AlarmPlayer.Kind.TEST,
                    "Test passed. Key Alarm saw the test message and rang."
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
        val keyword = Matcher.saysLeftBehind(title, text)

        if (Matcher.isTrackerApp(pkg) || (pkg == Matcher.PLAY_SERVICES && keyword)) {
            Prefs.capture(this, Captured(System.currentTimeMillis(), pkg, channel, title, text))
        }

        val message = listOf(title, text).filter { it.isNotBlank() }.joinToString("\n")
        val learned = "$pkg|$channel" in Prefs.rules(this)
        val guessed = Matcher.mayAlert(pkg) && keyword
        if (!learned && !guessed) return

        if (Prefs.isPaused(this)) {
            Prefs.setLastEvent(this, Event.IGNORED, message)
            return
        }
        // A stopped alarm is not restarted by the same notification being updated.
        if (System.currentTimeMillis() - AlarmPlayer.lastStopped < 60_000L) return

        AlarmPlayer.start(this, AlarmPlayer.Kind.KEYS, message)
    }
}
