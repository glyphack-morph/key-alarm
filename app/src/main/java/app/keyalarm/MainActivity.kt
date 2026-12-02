package app.keyalarm

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.DateFormat
import java.util.Date

class MainActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var status: TextView
    private lateinit var lastEvent: TextView
    private lateinit var disableRow: LinearLayout
    private lateinit var rearm: Button
    private lateinit var checks: LinearLayout
    private lateinit var learn: LinearLayout
    private var renderedSignature = ""

    private val refresher = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, 2000)
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Channels.ensure(this)
        GuardService.start(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(24), dp(16), dp(32))
        }

        status = TextView(this).apply {
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(dp(16), dp(20), dp(16), dp(20))
        }
        root.addView(status)

        lastEvent = TextView(this).apply { setPadding(0, dp(8), 0, 0) }
        root.addView(lastEvent)

        root.addView(heading("Disable (leaving the keys on purpose)"))
        disableRow = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        disableRow.addView(button("Disable for 1 hour") { pause(60) })
        disableRow.addView(button("Disable for 8 hours") { pause(480) })
        disableRow.addView(button("Disable until I re-arm") { pause(0) })
        root.addView(disableRow)
        rearm = button("RE-ARM NOW") {
            Prefs.resume(this)
            GuardService.start(this)
            refresh()
        }
        root.addView(rearm)

        root.addView(heading("Setup checklist"))
        checks = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(checks)

        root.addView(heading("Test"))
        root.addView(button("Test alarm sound (15 s)") {
            AlarmPlayer.start(this, AlarmPlayer.Kind.TEST, "This is how loud the alarm is.")
        })
        root.addView(button("Test the full chain (fires in 5 s)") {
            Toast.makeText(this, "Lock the phone or leave the app. Alarm in 5 seconds.", Toast.LENGTH_LONG).show()
            handler.postDelayed({ postSelfTest() }, 5000)
        })

        root.addView(heading("Learn the left-behind alert"))
        root.addView(TextView(this).apply {
            text = "Walk away from the keys once so the Chipolo app or Find Hub shows its alert. " +
                "It then appears below. Tap \"Use as trigger\" on it, and from then on that kind of " +
                "notification always sets off the alarm, whatever its wording or language."
        })
        learn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(learn)

        setContentView(ScrollView(this).apply { addView(root) })

        if (checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 1)
        }
    }

    override fun onResume() {
        super.onResume()
        renderedSignature = ""
        handler.post(refresher)
    }

    override fun onPause() {
        handler.removeCallbacks(refresher)
        super.onPause()
    }

    private fun pause(minutes: Int) {
        Prefs.pause(this, minutes)
        AlarmPlayer.stop(this)
        GuardService.start(this)
        refresh()
    }

    private fun heading(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 18f
        setTypeface(null, Typeface.BOLD)
        setPadding(0, dp(28), 0, dp(8))
    }

    private fun button(label: String, onClick: () -> Unit): Button = Button(this).apply {
        text = label
        isAllCaps = false
        setOnClickListener { onClick() }
    }

    private fun refresh() {
        val line = GuardService.statusLine(this)
        status.text = line
        status.setBackgroundColor(
            when {
                line == "ARMED" -> Color.rgb(46, 125, 50)
                line.startsWith("DISABLED") -> Color.rgb(239, 108, 0)
                else -> Color.rgb(198, 40, 40)
            }
        )
        val paused = Prefs.isPaused(this)
        disableRow.visibility = if (paused) View.GONE else View.VISIBLE
        rearm.visibility = if (paused) View.VISIBLE else View.GONE

        val event = Prefs.lastEvent(this)
        lastEvent.text = if (event.isEmpty()) "No alarm has fired yet." else "Last event: $event"

        // Rebuild the lists only when something changed, so buttons stay tappable.
        val results = Health.Check.values().map { it to Health.passes(this, it) }
        val captured = Prefs.captured(this)
        val rules = Prefs.rules(this)
        val signature = results.toString() + captured.size + (captured.firstOrNull()?.time ?: 0) + rules
        if (signature == renderedSignature) return
        renderedSignature = signature

        checks.removeAllViews()
        for ((check, ok) in results) {
            checks.addView(TextView(this).apply {
                text = (if (ok) "OK   " else "FIX  ") + check.label
                textSize = 16f
                setTextColor(if (ok) Color.rgb(46, 125, 50) else Color.rgb(198, 40, 40))
                setPadding(0, dp(8), 0, 0)
            })
            if (!ok) checks.addView(button("Fix: " + check.label) { fix(check) })
        }

        learn.removeAllViews()
        if (rules.isNotEmpty()) {
            learn.addView(heading("Active triggers"))
            for (rule in rules) {
                learn.addView(TextView(this).apply { text = rule.replace("|", "\nchannel: ") })
                learn.addView(button("Remove this trigger") {
                    Prefs.removeRule(this, rule)
                    refresh()
                })
            }
        }
        learn.addView(heading("Seen notifications"))
        if (captured.isEmpty()) {
            learn.addView(TextView(this).apply { text = "Nothing seen yet from the Chipolo app or Find Hub." })
        }
        for (item in captured) {
            learn.addView(TextView(this).apply {
                text = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(item.time)) +
                    "\n" + item.pkg + "\n" + item.title + "\n" + item.text
                setPadding(0, dp(12), 0, 0)
            })
            if (item.ruleKey in rules) {
                learn.addView(TextView(this).apply {
                    text = "Already a trigger"
                    setTextColor(Color.rgb(46, 125, 50))
                })
            } else {
                learn.addView(button("Use as trigger") {
                    Prefs.addRule(this, item.ruleKey)
                    refresh()
                })
            }
        }
        if (captured.isNotEmpty()) {
            learn.addView(button("Clear this list") {
                Prefs.clearCaptured(this)
                refresh()
            })
        }
    }

    private fun fix(check: Health.Check) {
        val pkgUri = Uri.parse("package:$packageName")
        try {
            when (check) {
                Health.Check.NOTIFICATION_ACCESS, Health.Check.LISTENER_CONNECTED ->
                    startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                Health.Check.BLUETOOTH -> startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                Health.Check.LOCATION -> startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                Health.Check.NEARBY_PERMISSION -> {
                    if (shouldShowRequestPermissionRationale(Manifest.permission.BLUETOOTH_CONNECT)) {
                        requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 1)
                    } else {
                        requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 1)
                        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri))
                    }
                }
                Health.Check.NOTIFICATIONS_ALLOWED ->
                    startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                    )
                Health.Check.BATTERY_UNRESTRICTED ->
                    startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkgUri))
            }
        } catch (e: Exception) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri))
        }
    }

    private fun postSelfTest() {
        val n = Notification.Builder(this, Channels.SELFTEST)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle("Key Alarm self-test")
            .setContentText("If the alarm sounds, the full chain works.")
            .setAutoCancel(true)
            .build()
        val nm = getSystemService(NotificationManager::class.java)
        nm.cancel(Channels.ID_SELFTEST)
        nm.notify(Channels.ID_SELFTEST, n)
    }
}
