package app.keyalarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.util.Log

object Channels {
    const val ALARM = "alarm"
    const val SELFTEST = "selftest"
    const val PROTECTION = "protection"

    const val ID_ALARM = 2
    const val ID_SELFTEST = 4
    const val ID_PROTECTION = 5

    /** Accent colour of the app's notifications (the app's mint). */
    const val COLOR = 0xFF0B7461.toInt()

    /** Channels and notification ids of older versions: the permanent status and the reminder. */
    private val OLD_CHANNELS = listOf("status", "reminder")
    private val OLD_IDS = listOf(1, 3)

    fun ensure(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(ALARM, "Keys alarm", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "The alarm that rings when your keys are left behind."
                // The sound is played by the app on the alarm stream, not by the notification.
                setSound(null, null)
                enableVibration(false)
                setBypassDnd(true)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(PROTECTION, "Not working", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "One notification when Bluetooth, Location or notification access is switched off."
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(SELFTEST, "Lock screen test", NotificationManager.IMPORTANCE_LOW)
        )
        for (id in OLD_IDS) nm.cancel(id)
        for (ch in OLD_CHANNELS) {
            if (nm.getNotificationChannel(ch) != null) nm.deleteNotificationChannel(ch)
        }
    }
}

/** Plays the alarm: full volume on the alarm stream, vibration, full-screen notification. */
object AlarmPlayer {
    enum class Kind(val title: String, val maxMillis: Long) {
        KEYS("Keys left behind", 10 * 60_000L),
        TEST("Only a test", 15_000L),
    }

    @Volatile
    var active: Kind? = null
        private set

    @Volatile
    var reason: String = ""
        private set

    @Volatile
    var lastStopped: Long = 0L
        private set

    private val handler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var savedVolume = -1
    private var wakeLock: PowerManager.WakeLock? = null
    private var autoStop: Runnable? = null

    @Synchronized
    fun start(ctx: Context, kind: Kind, why: String) {
        val c = ctx.applicationContext
        val current = active
        // A real alarm is never replaced by a test.
        if (current == Kind.KEYS) return
        if (current != null) release(c)

        active = kind
        reason = why
        if (kind == Kind.KEYS) Prefs.setLastEvent(c, kind.title, why)

        try {
            val pm = c.getSystemService(PowerManager::class.java)
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "keyalarm:alarm").apply {
                acquire(kind.maxMillis + 5_000L)
            }
        } catch (e: Exception) {
            Log.w("KeyAlarm", "wake lock failed", e)
        }

        try {
            val am = c.getSystemService(AudioManager::class.java)
            savedVolume = am.getStreamVolume(AudioManager.STREAM_ALARM)
            am.setStreamVolume(AudioManager.STREAM_ALARM, am.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0)
        } catch (e: Exception) {
            Log.w("KeyAlarm", "volume change failed", e)
        }

        startSound(c)
        if (Prefs.vibrate(c)) startVibration(c)
        showNotification(c, kind, why)

        try {
            c.startActivity(Intent(c, AlarmActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            // Background starts are often blocked. The full-screen notification covers that.
        }

        val r = Runnable { stop(c) }
        autoStop = r
        handler.postDelayed(r, kind.maxMillis)
    }

    @Synchronized
    fun stop(ctx: Context) {
        if (active == null) return
        release(ctx.applicationContext)
        lastStopped = System.currentTimeMillis()
    }

    private fun release(c: Context) {
        autoStop?.let { handler.removeCallbacks(it) }
        autoStop = null
        try {
            player?.stop()
        } catch (e: Exception) {
        }
        try {
            player?.release()
        } catch (e: Exception) {
        }
        player = null
        try {
            c.getSystemService(Vibrator::class.java)?.cancel()
        } catch (e: Exception) {
        }
        try {
            if (savedVolume >= 0) {
                c.getSystemService(AudioManager::class.java)
                    .setStreamVolume(AudioManager.STREAM_ALARM, savedVolume, 0)
            }
        } catch (e: Exception) {
        }
        savedVolume = -1
        try {
            wakeLock?.let { if (it.isHeld) it.release() }
        } catch (e: Exception) {
        }
        wakeLock = null
        c.getSystemService(NotificationManager::class.java).cancel(Channels.ID_ALARM)
        active = null
    }

    private fun startSound(c: Context) {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val chosen = Prefs.sound(c)?.let { Uri.parse(it) }
        val candidates: List<Uri?> = listOf(
            chosen,
            RingtoneManager.getActualDefaultRingtoneUri(c, RingtoneManager.TYPE_ALARM),
            Settings.System.DEFAULT_ALARM_ALERT_URI,
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
            Settings.System.DEFAULT_NOTIFICATION_URI,
        )
        for (uri in candidates) {
            if (uri == null) continue
            try {
                val mp = MediaPlayer()
                mp.setAudioAttributes(attrs)
                mp.setDataSource(c, uri)
                mp.isLooping = true
                mp.prepare()
                mp.start()
                player = mp
                return
            } catch (e: Exception) {
                Log.w("KeyAlarm", "could not play $uri", e)
            }
        }
    }

    private fun startVibration(c: Context) {
        try {
            val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
            val effect = VibrationEffect.createWaveform(longArrayOf(0, 800, 400), 0)
            @Suppress("DEPRECATION")
            c.getSystemService(Vibrator::class.java)?.vibrate(effect, attrs)
        } catch (e: Exception) {
            Log.w("KeyAlarm", "vibration failed", e)
        }
    }

    private fun showNotification(c: Context, kind: Kind, why: String) {
        Channels.ensure(c)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val open = PendingIntent.getActivity(
            c, 10, Intent(c, AlarmActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), flags
        )
        // Stopping is one touch: the "Stop" button, a tap anywhere on the notification
        // (also on Samsung's small pop-ups, which hide buttons) or swiping it away all stop it.
        // The full-screen alarm only takes over when the phone is locked.
        val stop = ActionReceiver.stop(c)
        val hint = "Tap to stop the alarm."
        val noIcon: Icon? = null
        val n = Notification.Builder(c, Channels.ALARM)
            .setSmallIcon(R.drawable.ic_stat_key)
            .setColor(Channels.COLOR)
            .setContentTitle(if (kind == Kind.KEYS) "Your keys were left behind" else kind.title)
            .setContentText(hint)
            .setStyle(Notification.BigTextStyle().bigText(if (why.isBlank()) hint else "$hint\n$why"))
            .setCategory(Notification.CATEGORY_ALARM)
            .setContentIntent(stop)
            .setDeleteIntent(stop)
            .setFullScreenIntent(open, true)
            .addAction(Notification.Action.Builder(noIcon, "Stop", stop).build())
            .addAction(
                Notification.Action.Builder(noIcon, "Stop and pause 1 hour", ActionReceiver.pause(c, 60)).build()
            )
            .build()
        c.getSystemService(NotificationManager::class.java).notify(Channels.ID_ALARM, n)
    }
}
