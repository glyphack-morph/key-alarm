package app.keyalarm

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock

/**
 * Notices when the app cannot protect you (notification access, Bluetooth or Location switched
 * off), repairs what it can, and otherwise shows ONE notification. It never shows anything
 * while things are fine, never repeats the same warning, and removes it once fixed.
 *
 * It runs inside the notification listener (state changes) and a 15 minute background job
 * (in case the listener itself was switched off). There is no permanent notification.
 */
object Watchdog {
    private const val JOB_ID = 1
    private const val GRACE_MS = 60_000L
    private val TOKEN = Any()
    private val handler = Handler(Looper.getMainLooper())

    /** Registers the periodic check once. Cheap to call often. */
    fun schedule(c: Context) {
        try {
            val js = c.getSystemService(JobScheduler::class.java)
            if (js.getPendingJob(JOB_ID) != null) return
            val job = JobInfo.Builder(JOB_ID, ComponentName(c, HealthJob::class.java))
                .setPeriodic(15 * 60_000L)
                .setPersisted(true)
                .build()
            js.schedule(job)
        } catch (e: Exception) {
            android.util.Log.w("KeyAlarm", "could not schedule health job", e)
        }
    }

    /** Something may have changed. Repair at once; judge only after a grace period. */
    fun onStateChanged(ctx: Context) {
        val c = ctx.applicationContext
        val problems = Health.blockers(c)
        if (problems.isEmpty()) {
            Prefs.setArmedOnce(c)
            handler.removeCallbacksAndMessages(TOKEN)
            clear(c)
            return
        }
        if (Prefs.isPaused(c)) {
            clear(c)
            return
        }
        Health.tryFix(c, problems)
        try {
            c.getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "keyalarm:grace")
                .acquire(GRACE_MS + 10_000L)
        } catch (e: Exception) {
        }
        handler.removeCallbacksAndMessages(TOKEN)
        handler.postAtTime({ check(c) }, TOKEN, SystemClock.uptimeMillis() + GRACE_MS)
    }

    /** Decides whether the user has to be told. */
    fun check(ctx: Context) {
        val c = ctx.applicationContext
        Health.rebindIfNeeded(c)
        val problems = Health.blockers(c)
        if (problems.isEmpty()) {
            Prefs.setArmedOnce(c)
            clear(c)
            return
        }
        if (Prefs.isPaused(c) || !Prefs.armedOnce(c) || !Prefs.warnings(c)) {
            clear(c)
            return
        }
        Health.tryFix(c, problems)
        val key = problems.joinToString(",") { it.name }
        if (Prefs.warnedFor(c) == key) return
        Prefs.setWarnedFor(c, key)
        warn(c, problems)
    }

    /** Removes the warning, if one is showing. */
    fun clear(c: Context) {
        if (Prefs.warnedFor(c).isEmpty()) return
        Prefs.setWarnedFor(c, "")
        c.getSystemService(NotificationManager::class.java).cancel(Channels.ID_PROTECTION)
    }

    private fun warn(c: Context, problems: List<Health.Check>) {
        Channels.ensure(c)
        val open = PendingIntent.getActivity(
            c, 20, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = Notification.Builder(c, Channels.PROTECTION)
            .setSmallIcon(R.drawable.ic_stat_key)
            .setColor(Channels.COLOR)
            .setContentTitle("Key Alarm can't protect you")
            .setContentText(Health.describe(problems) + ". Tap to fix.")
            .setContentIntent(open)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()
        c.getSystemService(NotificationManager::class.java).notify(Channels.ID_PROTECTION, n)
    }
}

/** Periodic safety net: catches problems while the listener is not running. */
class HealthJob : JobService() {
    override fun onStartJob(params: JobParameters?): Boolean {
        try {
            Watchdog.check(this)
        } catch (e: Exception) {
            android.util.Log.e("KeyAlarm", "health job failed", e)
        }
        return false
    }

    override fun onStopJob(params: JobParameters?): Boolean = false
}
