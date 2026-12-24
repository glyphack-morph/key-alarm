package app.keyalarm

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.media.RingtoneManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.keyalarm.ui.AppActions
import app.keyalarm.ui.AppState
import app.keyalarm.ui.KeyAlarmApp
import app.keyalarm.ui.KeyAlarmTheme

class MainActivity : ComponentActivity(), AppActions {
    private val handler = Handler(Looper.getMainLooper())
    private var state by mutableStateOf<AppState?>(null)
    private val version by lazy {
        try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: ""
        } catch (e: Exception) {
            ""
        }
    }

    private val ticker = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, 1000)
        }
    }

    private val soundPicker = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == RESULT_OK) {
            @Suppress("DEPRECATION")
            val uri: Uri? = r.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            Prefs.setSound(this, uri?.takeUnless { it == Settings.System.DEFAULT_ALARM_ALERT_URI }?.toString())
            refresh()
        }
    }

    private val nearbyPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted && !shouldShowRequestPermissionRationale(Manifest.permission.BLUETOOTH_CONNECT)) {
            openAppSettings()
        }
        refresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Channels.ensure(this)
        Prefs.dropLegacy(this)
        Watchdog.schedule(this)
        // Clear bars over the app's own background, with icons that suit light or dark mode.
        val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val bars = if (night == Configuration.UI_MODE_NIGHT_YES) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        refresh()
        setContent {
            KeyAlarmTheme {
                state?.let { KeyAlarmApp(it, this) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        Watchdog.onStateChanged(this)
        handler.post(ticker)
    }

    override fun onPause() {
        handler.removeCallbacks(ticker)
        super.onPause()
    }

    private fun refresh() {
        state = AppState.read(this, version)
    }

    // ---- AppActions ----

    override fun pause(minutes: Int) {
        Prefs.pause(this, minutes)
        AlarmPlayer.stop(this)
        Watchdog.onStateChanged(this)
        refresh()
    }

    override fun resume() {
        Prefs.resume(this)
        Watchdog.onStateChanged(this)
        refresh()
    }

    override fun fix(check: Health.Check) {
        val pkgUri = Uri.parse("package:$packageName")
        try {
            when (check) {
                Health.Check.NOTIFICATION_ACCESS -> {
                    Health.rebindIfNeeded(this)
                    startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                }
                Health.Check.BLUETOOTH -> startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                Health.Check.LOCATION -> startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                Health.Check.NEARBY_PERMISSION -> nearbyPermission.launch(Manifest.permission.BLUETOOTH_CONNECT)
                Health.Check.NOTIFICATIONS_ALLOWED ->
                    startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                    )
                Health.Check.BATTERY_UNRESTRICTED ->
                    startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkgUri))
            }
        } catch (e: Exception) {
            openAppSettings()
        }
    }

    override fun openAppSettings() {
        try {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        } catch (e: Exception) {
        }
    }

    override fun testAlarm() {
        AlarmPlayer.start(this, AlarmPlayer.Kind.TEST, "")
    }

    override fun testChain() {
        Toast.makeText(this, "Lock your phone now. It rings in 5 seconds.", Toast.LENGTH_LONG).show()
        handler.postDelayed({ postSelfTest() }, 5000)
    }

    private fun postSelfTest() {
        val n = Notification.Builder(this, Channels.SELFTEST)
            .setSmallIcon(R.drawable.ic_stat_key)
            .setContentTitle("Key Alarm test")
            .setContentText("If the alarm rings, everything works.")
            .setAutoCancel(true)
            .build()
        val nm = getSystemService(NotificationManager::class.java)
        nm.cancel(Channels.ID_SELFTEST)
        nm.notify(Channels.ID_SELFTEST, n)
    }

    override fun useAsTrigger(rule: String) {
        Prefs.addRule(this, rule)
        refresh()
    }

    override fun removeTrigger(rule: String) {
        Prefs.removeRule(this, rule)
        refresh()
    }

    override fun clearSeen() {
        Prefs.clearCaptured(this)
        refresh()
    }

    override fun setWarnings(on: Boolean) {
        Prefs.setWarnings(this, on)
        if (on) Watchdog.check(this) else Watchdog.clear(this)
        refresh()
    }

    override fun setVibrate(on: Boolean) {
        Prefs.setVibrate(this, on)
        refresh()
    }

    override fun pickSound() {
        val current = Prefs.sound(this)?.let { Uri.parse(it) } ?: Settings.System.DEFAULT_ALARM_ALERT_URI
        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Alarm sound")
            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, Settings.System.DEFAULT_ALARM_ALERT_URI)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, current)
        try {
            soundPicker.launch(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "This phone has no sound picker.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun soundName(uri: String?): String {
        if (uri == null) return "Phone's alarm sound"
        return try {
            RingtoneManager.getRingtone(this, Uri.parse(uri))?.getTitle(this) ?: "Custom sound"
        } catch (e: Exception) {
            "Custom sound"
        }
    }
}
