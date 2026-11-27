package com.neural.trigger

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val etColor = findViewById<EditText>(R.id.etColorHex)
        val etOffset = findViewById<EditText>(R.id.etOffset)
        val etTolerance = findViewById<EditText>(R.id.etTolerance)
        val etBoxSize = findViewById<EditText>(R.id.etBoxSize)
        val etCooldown = findViewById<EditText>(R.id.etCooldown)
        
        val btnSave = findViewById<Button>(R.id.btnSave)
        val btnAccessibility = findViewById<Button>(R.id.btnAccessibility)
        val btnOverlay = findViewById<Button>(R.id.btnOverlay)
        val btnStart = findViewById<Button>(R.id.btnStart)

        val prefs = getSharedPreferences("NeuralPrefs", MODE_PRIVATE)
        etColor.setText(prefs.getString("colorHex", "#FF2A2A"))
        etOffset.setText(prefs.getInt("offset", 150).toString())
        etTolerance.setText(prefs.getInt("tolerance", 40).toString())
        etBoxSize.setText(prefs.getInt("boxSize", 200).toString())
        etCooldown.setText(prefs.getInt("cooldown", 250).toString())

        btnSave.setOnClickListener {
            prefs.edit().apply {
                putString("colorHex", etColor.text.toString())
                putInt("offset", etOffset.text.toString().toIntOrNull() ?: 150)
                putInt("tolerance", etTolerance.text.toString().toIntOrNull() ?: 40)
                putInt("boxSize", etBoxSize.text.toString().toIntOrNull() ?: 200)
                putInt("cooldown", etCooldown.text.toString().toIntOrNull() ?: 250)
                apply()
            }
            Toast.makeText(this, "Settings Saved!", Toast.LENGTH_SHORT).show()
        }

        btnAccessibility.setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }

        btnOverlay.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            }
        }

        btnStart.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Please enable Overlay permission first!", Toast.LENGTH_SHORT).show()
            } else {
                startService(Intent(this, FloatingButtonService::class.java))
                Toast.makeText(this, "Floating Button Active!", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }
}
