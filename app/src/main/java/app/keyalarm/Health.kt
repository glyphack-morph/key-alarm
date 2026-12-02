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
 * "Critical" problems mean the app is blind, so they raise a warning alarm.
 * The rest are setup advice shown in the app only.
 */
object Health {
    enum class Check(val label: String, val critical: Boolean) {
        NOTIFICATION_ACCESS("Notification access granted", true),
        LISTENER_CONNECTED("Notification listener running", true),
        BLUETOOTH("Bluetooth is on", true),
        LOCATION("Location is on", true),
        NEARBY_PERMISSION("Nearby devices permission (to switch Bluetooth back on)", false),
        NOTIFICATIONS_ALLOWED("Key Alarm may show notifications", false),
        BATTERY_UNRESTRICTED("Battery use unrestricted", false),
    }

    fun passes(c: Context, check: Check): Boolean = when (check) {
        Check.NOTIFICATION_ACCESS -> listenerEnabled(c)
        Check.LISTENER_CONNECTED -> GuardListener.connected
        Check.BLUETOOTH -> bluetoothOn(c)
        Check.LOCATION -> locationOn(c)
        Check.NEARBY_PERMISSION ->
            c.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        Check.NOTIFICATIONS_ALLOWED ->
            c.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
        Check.BATTERY_UNRESTRICTED ->
            c.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(c.packageName)
    }

    /** Critical problems only: the ones that make the app unable to raise the alarm. */
    fun problems(c: Context): List<Check> = Check.values().filter { it.critical && !passes(c, it) }

    fun describe(problems: List<Check>): String = problems.joinToString(", ") {
        when (it) {
            Check.NOTIFICATION_ACCESS -> "notification access was removed"
            Check.LISTENER_CONNECTED -> "notification listener is not running"
            Check.BLUETOOTH -> "Bluetooth is off"
            Check.LOCATION -> "Location is off"
            else -> it.label
        }
    }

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
        if (Check.LISTENER_CONNECTED in problems && listenerEnabled(c)) {
            try {
                NotificationListenerService.requestRebind(ComponentName(c, GuardListener::class.java))
            } catch (e: Exception) {
                Log.w("KeyAlarm", "Could not rebind listener", e)
            }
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
