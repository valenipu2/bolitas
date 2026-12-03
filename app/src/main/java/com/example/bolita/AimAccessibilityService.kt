package com.example.bolita

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

class AimAccessibilityService : AccessibilityService() {

    companion object { var instance: AimAccessibilityService? = null }

    private var busy = false

    override fun onServiceConnected() { instance = this }
    override fun onUnbind(intent: android.content.Intent?): Boolean { instance = null; return super.onUnbind(intent) }
    override fun onAccessibilityEvent(e: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    /** Desliza un tramo corto hacia arriba desde (x, y). Se llama en bucle mientras se toca la bolita. */
    fun swipeUp(x: Float, y: Float, distancePx: Float, durationMs: Long = 40) {
        if (busy) return
        val path = Path().apply {
            moveTo(x, y)
            lineTo(x, (y - distancePx).coerceAtLeast(1f))
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, durationMs))
            .build()
        busy = true
        val ok = dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(g: GestureDescription?) { busy = false }
            override fun onCancelled(g: GestureDescription?) { busy = false }
        }, null)
        if (!ok) busy = false
    }
}
