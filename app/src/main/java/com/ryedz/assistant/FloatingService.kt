package com.ryedz.assistant

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.TextView
import androidx.core.app.NotificationCompat
import kotlin.math.abs

class FloatingService : Service() {

    companion object {
        const val ACTION_SET_ANSWER = "set_answer"
        const val EXTRA_TEXT = "text"
        var instance: FloatingService? = null
    }

    private lateinit var wm: WindowManager
    private var btnView: View? = null
    private var panelView: View? = null
    private var answerTv: TextView? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        startForeground(1, buildNotif())
        showButton()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_SET_ANSWER) {
            val t = intent.getStringExtra(EXTRA_TEXT) ?: ""
            answerTv?.post { answerTv?.text = t }
            if (panelView == null) showPanel()
        }
        return START_STICKY
    }

    private fun baseParams() = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = 200; y = 400
    }

    private fun showButton() {
        if (btnView != null) return
        val v = LayoutInflater.from(this).inflate(R.layout.overlay_button, null)
        val p = baseParams()
        v.setOnTouchListener(object : View.OnTouchListener {
            var sx = 0; var sy = 0; var ix = 0; var iy = 0; var moved = false
            override fun onTouch(view: View, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        sx = e.rawX.toInt(); sy = e.rawY.toInt()
                        ix = p.x; iy = p.y; moved = false; return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = e.rawX.toInt() - sx
                        val dy = e.rawY.toInt() - sy
                        if (abs(dx) > 8 || abs(dy) > 8) moved = true
                        p.x = ix + dx; p.y = iy + dy
                        wm.updateViewLayout(view, p); return true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!moved) togglePanel(); return true
                    }
                }
                return false
            }
        })
        wm.addView(v, p)
        btnView = v
    }

    private fun togglePanel() {
        if (panelView != null) { hidePanel(); return }
        showPanel()
    }

    private fun showPanel() {
        if (panelView != null) return
        val v = LayoutInflater.from(this).inflate(R.layout.overlay_panel, null)
        val p = baseParams().apply {
            width = (resources.displayMetrics.widthPixels * 0.9).toInt()
            height = (resources.displayMetrics.heightPixels * 0.6).toInt()
        }
        p.flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL

        answerTv = v.findViewById(R.id.panelAnswer)
        val input = v.findViewById<EditText>(R.id.panelInput)

        v.findViewById<View>(R.id.panelClose)?.setOnClickListener { hidePanel() }
        v.findViewById<View>(R.id.panelCrop)?.setOnClickListener {
            hidePanel() 
            // Panggil Activity untuk minta izin MediaProjection
            startActivity(Intent(this, CropOverlayActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        v.findViewById<View>(R.id.panelSend)?.setOnClickListener {
            val q = input.text.toString().trim()
            if (q.isNotBlank()) {
                answerTv?.text = "Memproses..."
                GeminiHelper.ask(this, q) { ans ->
                    answerTv?.post { answerTv?.text = ans }
                    FirebaseHelper.saveHistory(q, ans)
                }
            }
        }

        wm.addView(v, p)
        panelView = v
    }

    private fun hidePanel() {
        panelView?.let { wm.removeView(it) }
        panelView = null
        answerTv = null
    }

    fun setAnswer(t: String) { answerTv?.post { answerTv?.text = t } }

    private fun buildNotif(): Notification {
        val ch = "floating_ch"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(NotificationChannel(ch, "Floating", NotificationManager.IMPORTANCE_LOW))
        }
        return NotificationCompat.Builder(this, ch).setContentTitle("Assistant aktif").setSmallIcon(android.R.drawable.ic_menu_view).build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        btnView?.let { wm.removeView(it) }
        hidePanel()
        instance = null
    }
}
