package app.keyalarm

import android.Manifest
import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.PowerManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.util.Log

/**
 * Everything that has to be true for a left-behind message to reach the alarm, in the order
 * Setup asks for it: the four required switches (easy ones first), then the two extras.
 * Blockers (access, Bluetooth, Location) are the ones the watchdog warns about once setup is
 * finished.
 */
object Health {
    /**
     * [why] and [action] are shown in Setup. [problem] is what Home says when a required
     * switch that worked is off again.
     */
    enum class Check(
        val title: String,
        val why: String,
        val action: String,
        val required: Boolean,
        val problem: String = "",
    ) {
        BLUETOOTH(
            "Bluetooth",
            "Your phone finds the tracker over Bluetooth.",
            "Turn on Bluetooth",
            true,
            "Bluetooth is off, so your tracker can't tell when your keys are left behind.",
        ),
        LOCATION(
            "Location",
            "Android only looks for trackers while Location is on.",
            "Turn on Location",
            true,
            "Location is off. Android needs it to find your tracker.",
        ),
        NOTIFICATIONS_ALLOWED(
            "Notifications",
            "So the alarm can appear on your lock screen.",
            "Allow notifications",
            true,
            "Notifications for Key Alarm are blocked, so the alarm can't show.",
        ),
        NOTIFICATION_ACCESS(
            "Notification access",
            "So Key Alarm can see the message from Chipolo or Find Hub. In the list that opens, switch on Key Alarm.",
            "Open notification access",
            true,
            "Key Alarm can no longer see your tracker's messages.",
        ),
        BATTERY_UNRESTRICTED(
            "Battery",
            "Let Key Alarm use the battery without limits, so Android does not put it to sleep.",
            "Allow",
            false,
        ),
        NEARBY_PERMISSION(
            "Nearby devices",
            "Lets Key Alarm switch Bluetooth back on when it gets turned off.",
            "Allow",
            false,
        ),
    }

    /** Checks the watchdog warns about: without them the app is blind. */
    private val BLOCKERS = listOf(Check.NOTIFICATION_ACCESS, Check.BLUETOOTH, Check.LOCATION)

    fun passes(c: Context, check: Check): Boolean = when (check) {
        Check.NOTIFICATION_ACCESS -> listenerEnabled(c)
        Check.BLUETOOTH -> bluetoothOn(c)
        Check.LOCATION -> locationOn(c)
        Check.NOTIFICATIONS_ALLOWED ->
            c.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
        Check.NEARBY_PERMISSION ->
            c.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        Check.BATTERY_UNRESTRICTED ->
            c.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(c.packageName)
    }

    fun blockers(c: Context): List<Check> = BLOCKERS.filter { !passes(c, it) }

    /** Short text for switches that are off, e.g. "Bluetooth is off, Location is off". */
    fun describe(problems: List<Check>): String = problems.joinToString(", ") {
        when (it) {
            Check.NOTIFICATION_ACCESS -> "notification access was taken away"
            Check.NOTIFICATIONS_ALLOWED -> "notifications are blocked"
            else -> "${it.title} is off"
        }
    }.replaceFirstChar { it.uppercase() }

    /** Best-effort self repair. Never throws. */
    fun tryFix(c: Context, problems: List<Check>) {
        if (Check.BLUETOOTH in problems) {
            try {
                @Suppress("DEPRECATION", "MissingPermission")
                c.getSystemService(BluetoothManager::class.java)?.adapter?.enable()
            } catch (e: Exception) {
                Log.w("KeyAlarm", "Could not switch Bluetooth on", e)
            }
        }
        rebindIfNeeded(c)
    }

    /** Access is granted but the listener is not running: ask Android to start it again. */
    fun rebindIfNeeded(c: Context) {
        if (GuardListener.connected || !listenerEnabled(c)) return
        try {
            NotificationListenerService.requestRebind(ComponentName(c, GuardListener::class.java))
        } catch (e: Exception) {
            Log.w("KeyAlarm", "Could not rebind listener", e)
        }
    }

    private fun listenerEnabled(c: Context): Boolean {
        val flat = Settings.Secure.getString(c.contentResolver, "enabled_notification_listeners") ?: return false
        val me = ComponentName(c, GuardListener::class.java)
        return flat.split(":").any { ComponentName.unflattenFromString(it) == me }
    }

    private fun bluetoothOn(c: Context): Boolean = try {
        c.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled == true
    } catch (e: Exception) {
        false
    }

    private fun locationOn(c: Context): Boolean = try {
        c.getSystemService(LocationManager::class.java).isLocationEnabled
    } catch (e: Exception) {
        false
    }
}
