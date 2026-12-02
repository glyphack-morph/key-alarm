package app.keyalarm

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.drawable.Icon
import android.location.LocationManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import java.text.DateFormat
import java.util.Date

/**
 * Always-on watchdog. Keeps the process alive, shows the protection status, and raises a
 * warning alarm when something the alert chain depends on (Bluetooth, Location, notification
 * access) is switched off and cannot be repaired.
 */
class GuardService : Service() {
    companion object {
        private const val TICK_MS = 30_000L
        private const val GRACE_MS = 20_000L
        private const val RENAG_MS = 15 * 60_000L
        private const val REMINDER_MS = 12 * 60 * 60_000L

        @Volatile
        private var instance: GuardService? = null

        /** Starts the service, or just re-evaluates if it is already running. Never throws. */
        fun start(ctx: Context) {
            val running = instance
            if (running != null) {
                running.handler.post { running.evaluate() }
                return
            }
            try {
                ctx.applicationContext.startForegroundService(Intent(ctx.applicationContext, GuardService::class.java))
            } catch (e: Exception) {
                Log.w("KeyAlarm", "could not start service", e)
            }
        }

        fun statusLine(c: Context): String {
            val until = Prefs.pausedUntil(c)
            val problems = Health.problems(c)
            return when {
                until == Prefs.INDEFINITE -> "DISABLED until you re-arm"
                until > System.currentTimeMillis() ->
                    "DISABLED until " + DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(until))
                problems.isNotEmpty() && !Prefs.armedOnce(c) -> "SETUP NOT FINISHED"
                problems.isNotEmpty() -> "NOT PROTECTED: " + Health.describe(problems)
                else -> "ARMED"
            }
        }
    }

    val handler = Handler(Looper.getMainLooper())
    private var unhealthySince = 0L
    private var lastWarn = 0L

    private val tick = object : Runnable {
        override fun run() {
            evaluate()
            handler.postDelayed(this, TICK_MS)
        }
    }

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            evaluate()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        Channels.ensure(this)
        startForeground(Channels.ID_STATUS, buildStatus())
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(LocationManager.MODE_CHANGED_ACTION)
            addAction(LocationManager.PROVIDERS_CHANGED_ACTION)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
        }
        registerReceiver(stateReceiver, filter)
        handler.post(tick)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        evaluate()
        return START_STICKY
    }

    override fun onDestroy() {
        instance = null
        handler.removeCallbacksAndMessages(null)
        try {
            unregisterReceiver(stateReceiver)
        } catch (e: Exception) {
        }
        super.onDestroy()
    }

    fun evaluate() {
        val now = System.currentTimeMillis()
        val problems = Health.problems(this)
        val paused = Prefs.isPaused(this)

        if (problems.isEmpty() && !Prefs.armedOnce(this)) Prefs.setArmedOnce(this)

        if (problems.isEmpty() || paused || !Prefs.armedOnce(this)) {
            unhealthySince = 0L
            lastWarn = 0L
            if (AlarmPlayer.active == AlarmPlayer.Kind.WARNING) AlarmPlayer.stop(this)
            // During first setup, repair quietly. While disabled on purpose, leave things alone.
            if (problems.isNotEmpty() && !paused) Health.tryFix(this, problems)
        } else if (unhealthySince == 0L) {
            // Something just broke. Try to repair it, then check again after a short grace period.
            unhealthySince = now
            Health.tryFix(this, problems)
            try {
                getSystemService(PowerManager::class.java)
                    .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "keyalarm:grace")
                    .acquire(GRACE_MS + 10_000L)
            } catch (e: Exception) {
            }
            handler.postDelayed({ evaluate() }, GRACE_MS + 1_000L)
        } else if (now - unhealthySince >= GRACE_MS && (lastWarn == 0L || now - lastWarn >= RENAG_MS)) {
            lastWarn = now
            Health.tryFix(this, problems)
            AlarmPlayer.start(
                this, AlarmPlayer.Kind.WARNING,
                "Key Alarm cannot warn you right now: " + Health.describe(problems) +
                    ". Fix it, or disable Key Alarm on purpose."
            )
        }

        if (Prefs.pausedUntil(this) == Prefs.INDEFINITE && now - Prefs.lastReminder(this) >= REMINDER_MS) {
            Prefs.setLastReminder(this, now)
            remind()
        }

        getSystemService(NotificationManager::class.java).notify(Channels.ID_STATUS, buildStatus())
    }

    private fun remind() {
        val n = Notification.Builder(this, Channels.REMINDER)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle("Key Alarm is still disabled")
            .setContentText("Tap to open and re-arm.")
            .setContentIntent(openApp())
            .setAutoCancel(true)
            .build()
        getSystemService(NotificationManager::class.java).notify(Channels.ID_REMINDER, n)
    }

    private fun openApp(): PendingIntent = PendingIntent.getActivity(
        this, 20, Intent(this, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun buildStatus(): Notification {
        val noIcon: Icon? = null
        val b = Notification.Builder(this, Channels.STATUS)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle("Key Alarm: " + statusLine(this))
            .setOngoing(true)
            .setContentIntent(openApp())
        if (Prefs.isPaused(this)) {
            b.addAction(Notification.Action.Builder(noIcon, "Re-arm now", ActionReceiver.resume(this)).build())
        } else {
            b.addAction(Notification.Action.Builder(noIcon, "Disable 1 h", ActionReceiver.pause(this, 60)).build())
            b.addAction(Notification.Action.Builder(noIcon, "Disable", ActionReceiver.pause(this, 0)).build())
        }
        return b.build()
    }
}
