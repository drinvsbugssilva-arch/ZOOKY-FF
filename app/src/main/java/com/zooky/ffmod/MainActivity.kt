package com.zooky.ffmod

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }

        layout.addView(Button(this).apply {
            text = "1. Permitir sobreposição"
            setOnClickListener {
                startActivity(Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                ))
            }
        })

        layout.addView(Button(this).apply {
            text = "2. Ativar Acessibilidade (aimbot)"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        })

        layout.addView(Button(this).apply {
            text = "3. Iniciar Zooky Mod Menu"
            setOnClickListener {
                startForegroundService(Intent(this@MainActivity, OverlayService::class.java))
                finish()
            }
        })

        setContentView(layout)
    }
}
