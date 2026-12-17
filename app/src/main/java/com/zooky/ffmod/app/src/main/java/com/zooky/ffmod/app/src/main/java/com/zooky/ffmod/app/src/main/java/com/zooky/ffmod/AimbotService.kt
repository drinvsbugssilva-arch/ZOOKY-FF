package com.zooky.ffmod

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

class AimbotService : AccessibilityService() {

    companion object {
        var instancia: AimbotService? = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instancia = this
    }

    override fun onDestroy() {
        super.onDestroy()
        instancia = null
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    fun arrastar(dx: Float, dy: Float) {
        val cx = resources.displayMetrics.widthPixels / 2f
        val cy = resources.displayMetrics.heightPixels / 2f

        val path = Path()
        path.moveTo(cx, cy)
        path.lineTo(cx + dx, cy + dy)

        val gesto = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 40))
            .build()

        dispatchGesture(gesto, null, null)
    }
}
