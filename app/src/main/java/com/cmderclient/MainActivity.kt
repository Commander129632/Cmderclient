package com.cmderclient

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 60, 40, 40)
        }
        root.addView(TextView(this).apply {
            text = "Cmderclient Overlay\n1. オーバーレイ権限を許可\n2. ユーザー補助で AutoTapService を有効化\n3. 座標(tapX, tapY)はマイクラの攻撃ボタンに合わせる"
        })
        root.addView(Button(this).apply {
            text = "オーバーレイ権限を開く"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                }
            }
        })
        root.addView(Button(this).apply {
            text = "ユーザー補助設定を開く"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        })
        root.addView(Button(this).apply {
            text = "Cmderclient 起動"
            setOnClickListener { startService(Intent(this@MainActivity, OverlayService::class.java)) }
        })
        setContentView(root)
    }
}
