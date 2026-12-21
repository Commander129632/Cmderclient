package com.cmderclient

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private lateinit var gearView: Button
    private lateinit var hudView: TextView
    private var menuView: LinearLayout? = null
    private val handler = Handler(Looper.getMainLooper())
    private var lastFrameTime = System.nanoTime()
    private var fps = 60

    private val tick = object : Runnable {
        override fun run() {
            val now = System.nanoTime()
            val dt = (now - lastFrameTime) / 1_000_000_000.0
            lastFrameTime = now
            if (dt > 0.0) fps = (1.0 / dt).toInt().coerceIn(1, 240)

            val lines = mutableListOf<String>()
            if (ClientState.fpsVision) lines += "FPS: $fps"
            if (ClientState.cpsVision) lines += "CPS: ${ClientState.currentCps()}"
            if (ClientState.blockSelect) lines += "Block: Target"
            if (ClientState.pet) lines += "Pet: (=^･ω･^=)"
            if (ClientState.commandSupport) lines += "Cmd: /gamemode c"
            hudView.text = lines.joinToString("\n")
            hudView.visibility = if (lines.isEmpty()) View.GONE else View.VISIBLE

            AutoTapService.instance?.syncState()
            handler.postDelayed(this, 100L)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

        // インベントリ横想定の設定アイコン（ドラッグ移動可）
        gearView = Button(this).apply {
            text = "⚙"
            setBackgroundColor(Color.parseColor("#CC222222"))
            setTextColor(Color.WHITE)
        }
        val gearParams = baseParams(type, 140, 140, Gravity.TOP or Gravity.END, 40, 260)
        var dragX = 0f
        var dragY = 0f
        var moved = false
        gearView.setOnTouchListener { v, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    dragX = ev.rawX - gearParams.x
                    dragY = ev.rawY - gearParams.y
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    gearParams.x = (ev.rawX - dragX).toInt()
                    gearParams.y = (ev.rawY - dragY).toInt()
                    wm.updateViewLayout(v, gearParams)
                    moved = true
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) toggleMenu(type)
                    true
                }
                else -> false
            }
        }
        wm.addView(gearView, gearParams)

        // HUD表示
        hudView = TextView(this).apply {
            setBackgroundColor(Color.parseColor("#99000000"))
            setTextColor(Color.WHITE)
            setPadding(16, 10, 16, 10)
            textSize = 13f
        }
        val hudParams = baseParams(type, WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.START, 24, 40).apply {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        wm.addView(hudView, hudParams)

        handler.post(tick)
    }

    private fun toggleMenu(type: Int) {
        if (menuView != null) {
            wm.removeView(menuView)
            menuView = null
            return
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#EE181818"))
            setPadding(24, 24, 24, 24)
        }
        fun addSwitch(label: String, enabled: Boolean, initial: Boolean, onToggle: (Boolean) -> Unit) {
            val sw = Switch(this).apply {
                text = if (enabled) label else "$label (制限)"
                isChecked = initial
                isEnabled = enabled
                setTextColor(if (enabled) Color.WHITE else Color.GRAY)
                setOnCheckedChangeListener { _, checked -> onToggle(checked) }
            }
            box.addView(sw)
        }
        addSwitch("FPSVision", true, ClientState.fpsVision) { ClientState.fpsVision = it }
        addSwitch("CPSVision", true, ClientState.cpsVision) { ClientState.cpsVision = it }
        addSwitch("Blockselect", true, ClientState.blockSelect) { ClientState.blockSelect = it }
        addSwitch("Playerinfo", false, false) {}
        addSwitch("PvPsupport", false, false) {}
        addSwitch("AttackAuto", true, ClientState.attackAuto) {
            ClientState.attackAuto = it
            AutoTapService.instance?.syncState()
        }
        addSwitch("Pet", true, ClientState.pet) { ClientState.pet = it }
        addSwitch("CommandSupport", true, ClientState.commandSupport) { ClientState.commandSupport = it }

        val params = baseParams(type, 560, WindowManager.LayoutParams.WRAP_CONTENT, Gravity.CENTER, 0, 0).apply {
            flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        wm.addView(box, params)
        menuView = box
    }

    private fun baseParams(type: Int, w: Int, h: Int, gravity: Int, x: Int, y: Int) =
        WindowManager.LayoutParams(w, h, type, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT).apply {
            this.gravity = gravity
            this.x = x
            this.y = y
        }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        if (::gearView.isInitialized) wm.removeView(gearView)
        if (::hudView.isInitialized) wm.removeView(hudView)
        menuView?.let { wm.removeView(it) }
        super.onDestroy()
    }
}
