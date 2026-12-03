package com.example.bolita

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.os.*
import android.view.*

class BallService : Service() {

    companion object {
        var running = false
        var instance: BallService? = null
    }

    private lateinit var wm: WindowManager
    private var ball: BallView? = null
    private lateinit var lp: WindowManager.LayoutParams
    private val handler = Handler(Looper.getMainLooper())
    private var holding = false

    // Ajustes (los guarda MainActivity)
    var fixed = false
    var sizeDp = 100
    var opacity = 75
    var color = Color.parseColor("#00B0FF")
    var swipeDistancePx = 25f      // cuánto sube cada tramo (lo calcula la INTENSIDAD)
    var swipeIntervalMs = 45L      // cada cuánto se repite

    override fun onBind(i: Intent?) = null

    override fun onCreate() {
        super.onCreate()
        instance = this; running = true
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        startForeground(1, buildNotification())
        loadPrefs()
        createBall()
    }

    private fun loadPrefs() {
        val p = getSharedPreferences("bolita", MODE_PRIVATE)
        sizeDp = p.getInt("size", 100); opacity = p.getInt("opacity", 75)
        color = p.getInt("color", color); fixed = p.getBoolean("fixed", false)
        val intensity = p.getInt("intensity", 30)          // 1..100
        swipeDistancePx = intensity * resources.displayMetrics.density * 0.5f
    }

    private fun buildNotification(): Notification {
        val ch = "bolita"
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(ch, "Bolita", NotificationManager.IMPORTANCE_LOW))
        return Notification.Builder(this, ch)
            .setContentTitle("Bolita activa")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation).build()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun createBall() {
        val p = getSharedPreferences("bolita", MODE_PRIVATE)
        lp = WindowManager.LayoutParams(
            dp(sizeDp), dp(sizeDp),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = p.getInt("x", 300); y = p.getInt("y", 600)
        }
        ball = BallView(this).also { wm.addView(it, lp) }
        refresh()
    }

    /** Llamar cuando cambian tamaño / opacidad / color. */
    fun refresh() {
        loadPrefs()
        lp.width = dp(sizeDp); lp.height = dp(sizeDp)
        ball?.let { it.invalidate(); wm.updateViewLayout(it, lp) }
    }

    private val swipeLoop = object : Runnable {
        override fun run() {
            if (!holding) return
            val cx = lp.x + lp.width / 2f
            val cy = lp.y + lp.height / 2f
            AimAccessibilityService.instance?.swipeUp(cx, cy, swipeDistancePx)
            handler.postDelayed(this, swipeIntervalMs)
        }
    }

    inner class BallView(ctx: Context) : View(ctx) {
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 6f }
        private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        private var dx = 0f; private var dy = 0f

        override fun onDraw(c: Canvas) {
            val a = (opacity * 255 / 100)
            fill.color = color; fill.alpha = a
            stroke.color = color; stroke.alpha = 255.coerceAtMost(a + 60)
            val r = width / 2f
            c.drawCircle(r, r, r - 4f, fill)
            c.drawCircle(r, r, r - 4f, stroke)
            c.drawCircle(r, r, 6f, dot)
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    if (fixed) { holding = true; handler.post(swipeLoop) }
                    else { dx = e.rawX - lp.x; dy = e.rawY - lp.y }
                }
                MotionEvent.ACTION_MOVE -> if (!fixed) {
                    lp.x = (e.rawX - dx).toInt(); lp.y = (e.rawY - dy).toInt()
                    wm.updateViewLayout(this, lp)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    holding = false; handler.removeCallbacks(swipeLoop)
                    getSharedPreferences("bolita", MODE_PRIVATE).edit()
                        .putInt("x", lp.x).putInt("y", lp.y).apply()
                }
            }
            return true
        }
    }

    override fun onDestroy() {
        holding = false; handler.removeCallbacksAndMessages(null)
        ball?.let { wm.removeView(it) }
        running = false; instance = null
        super.onDestroy()
    }
}
