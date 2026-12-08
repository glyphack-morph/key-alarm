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
 * Everything that has to be true for a left-behind alert to reach the alarm.
 * Required checks are shown first in Setup. Blockers (access, Bluetooth, Location) are the
 * ones the watchdog warns about once setup is finished.
 */
object Health {
    enum class Check(val title: String, val detail: String, val required: Boolean) {
        NOTIFICATION_ACCESS(
            "Notification access",
            "Lets Key Alarm read the left-behind alerts from Chipolo and Find Hub.",
            true,
        ),
        BLUETOOTH("Bluetooth", "Your phone talks to the tag over Bluetooth.", true),
        LOCATION("Location", "Android needs Location on to find Bluetooth tags.", true),
        NOTIFICATIONS_ALLOWED(
            "Alarm screen",
            "Allow notifications so the alarm can show over the lock screen.",
            true,
        ),
        NEARBY_PERMISSION(
            "Nearby devices",
            "Lets Key Alarm switch Bluetooth back on if it gets turned off.",
            false,
        ),
        BATTERY_UNRESTRICTED(
            "Battery: unrestricted",
            "Stops Android from putting Key Alarm to sleep.",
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

    /** Short text for a list of blockers, e.g. "Location is off". */
    fun describe(problems: List<Check>): String = problems.joinToString(", ") {
        when (it) {
            Check.NOTIFICATION_ACCESS -> "notification access was removed"
            Check.BLUETOOTH -> "Bluetooth is off"
            Check.LOCATION -> "Location is off"
            else -> it.title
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
