package app.keyalarm

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** After a reboot or an app update: tidy up old notifications and keep the background check. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        Channels.ensure(context)
        Prefs.dropLegacy(context)
        Watchdog.schedule(context)
        Watchdog.onStateChanged(context)
    }
}

/** Handles the buttons on the alarm notification. */
class ActionReceiver : BroadcastReceiver() {
    companion object {
        private const val STOP = "app.keyalarm.STOP"
        private const val PAUSE = "app.keyalarm.PAUSE"
        private const val MINUTES = "minutes"

        private fun pending(c: Context, code: Int, intent: Intent): PendingIntent = PendingIntent.getBroadcast(
            c, code, intent.setClass(c, ActionReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        fun stop(c: Context): PendingIntent = pending(c, 1, Intent(STOP))

        fun pause(c: Context, minutes: Int): PendingIntent =
            pending(c, 100 + minutes, Intent(PAUSE).putExtra(MINUTES, minutes))
    }

    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            STOP -> AlarmPlayer.stop(context)
            PAUSE -> {
                AlarmPlayer.stop(context)
                Prefs.pause(context, intent.getIntExtra(MINUTES, 60))
            }
        }
        Watchdog.onStateChanged(context)
    }
}
