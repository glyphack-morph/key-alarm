package app.keyalarm

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/** Full-screen alarm, shown over the lock screen. */
class AlarmActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var title: TextView
    private lateinit var body: TextView

    private val poll = object : Runnable {
        override fun run() {
            val kind = AlarmPlayer.active
            if (kind == null) {
                finish()
                return
            }
            title.text = kind.title
            body.text = AlarmPlayer.reason
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val pad = (24 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(pad, pad, pad, pad)
            setBackgroundColor(Color.rgb(183, 28, 28))
        }
        title = TextView(this).apply {
            textSize = 30f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        body = TextView(this).apply {
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, pad, 0, pad * 2)
        }
        val stop = Button(this).apply {
            text = "STOP"
            textSize = 24f
            setOnClickListener {
                AlarmPlayer.stop(this@AlarmActivity)
                finish()
            }
        }
        val stopPause = Button(this).apply {
            text = "Stop and disable for 1 hour"
            setOnClickListener {
                AlarmPlayer.stop(this@AlarmActivity)
                Prefs.pause(this@AlarmActivity, 60)
                GuardService.start(this@AlarmActivity)
                finish()
            }
        }
        root.addView(title)
        root.addView(body)
        root.addView(stop, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, pad * 5))
        root.addView(stopPause)
        setContentView(root)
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
