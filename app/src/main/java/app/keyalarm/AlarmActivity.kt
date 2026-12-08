package app.keyalarm

import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.keyalarm.ui.AlarmScreen
import app.keyalarm.ui.KeyAlarmTheme

/** Full-screen alarm, shown over the lock screen. Closes itself when the alarm stops. */
class AlarmActivity : ComponentActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private var kind by mutableStateOf(AlarmPlayer.active)
    private var reason by mutableStateOf(AlarmPlayer.reason)

    private val poll = object : Runnable {
        override fun run() {
            val k = AlarmPlayer.active
            if (k == null) {
                finish()
                return
            }
            kind = k
            reason = AlarmPlayer.reason
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            KeyAlarmTheme {
                AlarmScreen(
                    isTest = kind == AlarmPlayer.Kind.TEST,
                    reason = reason,
                    onStop = {
                        AlarmPlayer.stop(this)
                        finish()
                    },
                    onStopAndPause = {
                        AlarmPlayer.stop(this)
                        Prefs.pause(this, 60)
                        Watchdog.onStateChanged(this)
                        finish()
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        handler.post(poll)
    }

    override fun onPause() {
        handler.removeCallbacks(poll)
        super.onPause()
    }
}
