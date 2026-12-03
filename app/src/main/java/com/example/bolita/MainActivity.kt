package com.example.bolita

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.*
import android.app.Activity

class MainActivity : Activity() {

    private val prefs by lazy { getSharedPreferences("bolita", MODE_PRIVATE) }
    private lateinit var btnToggle: Button
    private lateinit var btnFix: Button

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 0)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 80, 48, 48); setBackgroundColor(Color.parseColor("#0A0F1E"))
        }
        fun title(t: String) = TextView(this).apply { text = t; setTextColor(Color.parseColor("#00B0FF")); textSize = 16f; setPadding(0, 40, 0, 8) }

        root.addView(TextView(this).apply {
            text = "BOLITA FLOTANTE"; textSize = 26f; setTextColor(Color.parseColor("#00B0FF")); gravity = Gravity.CENTER
        })

        btnToggle = Button(this).apply { setOnClickListener { toggleBall() } }
        btnFix = Button(this).apply { setOnClickListener { toggleFix() } }
        root.addView(btnToggle); root.addView(btnFix)

        root.addView(Button(this).apply {
            text = "1) Dar permiso de superposición"
            setOnClickListener { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) }
        })
        root.addView(Button(this).apply {
            text = "2) Activar servicio de accesibilidad"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        })

        root.addView(title("TAMAÑO"))
        root.addView(seek(prefs.getInt("size", 100), 40, 250) { prefs.edit().putInt("size", it).apply(); BallService.instance?.refresh() })
        root.addView(title("OPACIDAD"))
        root.addView(seek(prefs.getInt("opacity", 75), 10, 100) { prefs.edit().putInt("opacity", it).apply(); BallService.instance?.refresh() })

        root.addView(title("INTENSIDAD (cuánto sube)"))
        val lblInt = TextView(this).apply { setTextColor(Color.WHITE); text = "${prefs.getInt("intensity", 30)}" }
        root.addView(lblInt)
        root.addView(seek(prefs.getInt("intensity", 30), 1, 100) {
            prefs.edit().putInt("intensity", it).apply(); lblInt.text = "$it"; BallService.instance?.refresh()
        })

        root.addView(title("COLOR"))
        val row = LinearLayout(this)
        listOf("#00B0FF", "#FF1744", "#00E676", "#FFFFFF", "#FFEB3B", "#E040FB").forEach { hex ->
            row.addView(Button(this).apply {
                setBackgroundColor(Color.parseColor(hex))
                layoutParams = LinearLayout.LayoutParams(0, 120, 1f).apply { setMargins(6, 0, 6, 0) }
                setOnClickListener { prefs.edit().putInt("color", Color.parseColor(hex)).apply(); BallService.instance?.refresh() }
            })
        }
        root.addView(row)
        setContentView(ScrollView(this).apply { addView(root) })
        updateButtons()
    }

    private fun seek(start: Int, min: Int, max: Int, onChange: (Int) -> Unit) = SeekBar(this).apply {
        this.max = max - min; progress = start - min
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) { onChange(p + min) }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
    }

    private fun toggleBall() {
        if (BallService.running) {
            stopService(Intent(this, BallService::class.java))
        } else {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Primero dá el permiso de superposición", Toast.LENGTH_LONG).show(); return
            }
            startForegroundService(Intent(this, BallService::class.java))
        }
        window.decorView.postDelayed({ updateButtons() }, 300)
    }

    private fun toggleFix() {
        val fixed = !prefs.getBoolean("fixed", false)
        prefs.edit().putBoolean("fixed", fixed).apply()
        BallService.instance?.refresh()
        updateButtons()
    }

    private fun updateButtons() {
        btnToggle.text = if (BallService.running) "DETENER BOLITA" else "INICIAR BOLITA"
        btnFix.text = if (prefs.getBoolean("fixed", false)) "FIJADA (tocá para mover)" else "MOVIBLE (tocá para fijar y jugar)"
    }

    override fun onResume() { super.onResume(); updateButtons() }
}
