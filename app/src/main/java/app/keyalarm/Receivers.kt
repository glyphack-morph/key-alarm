package app.keyalarm

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Restarts the watchdog after a reboot or an app update. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        GuardService.start(context)
    }
}

/** Handles the buttons on the notifications. */
class ActionReceiver : BroadcastReceiver() {
    companion object {
        private const val STOP = "app.keyalarm.STOP"
        private const val PAUSE = "app.keyalarm.PAUSE"
        private const val RESUME = "app.keyalarm.RESUME"
        private const val MINUTES = "minutes"

        private fun pending(c: Context, code: Int, intent: Intent): PendingIntent = PendingIntent.getBroadcast(
            c, code, intent.setClass(c, ActionReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        fun stop(c: Context): PendingIntent = pending(c, 1, Intent(STOP))

        fun pause(c: Context, minutes: Int): PendingIntent =
            pending(c, 100 + minutes, Intent(PAUSE).putExtra(MINUTES, minutes))

        fun resume(c: Context): PendingIntent = pending(c, 2, Intent(RESUME))
    }

    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            STOP -> AlarmPlayer.stop(context)
            PAUSE -> {
                AlarmPlayer.stop(context)
                Prefs.pause(context, intent.getIntExtra(MINUTES, 60))
            }
            RESUME -> Prefs.resume(context)
        }
        GuardService.start(context)
    }
}
