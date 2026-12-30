package com.example.callshield

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var phone: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("callshield", MODE_PRIVATE)

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.gravity = Gravity.CENTER
        layout.setPadding(64, 64, 64, 64)

        val title = TextView(this)
        title.text = "🛡️ CallShield"
        title.textSize = 32f
        layout.addView(title)

        phone = EditText(this)
        phone.hint = "Father's number, e.g. +91..."
        phone.inputType = InputType.TYPE_CLASS_PHONE
        phone.setText(prefs.getString("family", ""))
        layout.addView(phone)
        val mother = EditText(this)
        mother.hint = "Mother's number, e.g. +91..."
        mother.inputType = InputType.TYPE_CLASS_PHONE
        mother.setText(prefs.getString("mother", ""))
        layout.addView(mother)

        val start = Button(this)
        start.text = "Save and start shield"
        start.setOnClickListener {
            val number = phone.text.toString().filter { it.isDigit() || it == '+' }
            if (number.length < 10) {
                phone.error = "Enter a valid number"
            } else {
                prefs.edit()
                    .putString("family", number)
                    .putString("mother", mother.text.toString().filter { it.isDigit() || it == '+' })
                    .apply()
                startShield()
            }
        }
        layout.addView(start)

        val stop = Button(this)
        stop.text = "Stop shield"
        stop.setOnClickListener {
            stopService(Intent(this, ShieldService::class.java))
        }
        layout.addView(stop)

        val check = Button(this)
        check.text = "Turn on caller check"
        check.setOnClickListener {
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                val roles = getSystemService(android.app.role.RoleManager::class.java)
                startActivityForResult(roles.createRequestRoleIntent(
                    android.app.role.RoleManager.ROLE_CALL_SCREENING), 2)
            }
        }
        layout.addView(check)

        val reset = Button(this)
        reset.text = "Reset demo scores"
        reset.setOnClickListener { ScoreStore.reset(this) }
        layout.addView(reset)

        setContentView(layout)
        requestPermissions(arrayOf(android.Manifest.permission.SEND_SMS), 1)
    }

    private fun startShield() {
        if (Settings.canDrawOverlays(this)) {
            startForegroundService(Intent(this, ShieldService::class.java))
        } else {
            startActivity(Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")))
        }
    }
}