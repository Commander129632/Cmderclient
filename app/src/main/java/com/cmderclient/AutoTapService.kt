package com.cmderclient

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

class AutoTapService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var running = false

    companion object {
        var instance: AutoTapService? = null
    }

    private val tapRunnable = object : Runnable {
        override fun run() {
            if (ClientState.attackAuto) {
                dispatchTap(ClientState.tapX, ClientState.tapY)
                ClientState.recordTap()
                val delayMs = (1000L / ClientState.targetCps.coerceIn(1, 20)).coerceAtLeast(50L)
                handler.postDelayed(this, delayMs)
            } else {
                running = false
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onDestroy() {
        running = false
        handler.removeCallbacks(tapRunnable)
        instance = null
        super.onDestroy()
    }

    fun syncState() {
        if (ClientState.attackAuto && !running) {
            running = true
            handler.post(tapRunnable)
        } else if (!ClientState.attackAuto) {
            running = false
            handler.removeCallbacks(tapRunnable)
        }
    }

    private fun dispatchTap(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 10L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, null)
    }
}
