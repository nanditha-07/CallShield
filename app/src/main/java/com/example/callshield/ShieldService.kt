package com.example.callshield

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.net.Uri
import android.os.IBinder
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

class ShieldService : Service() {
    companion object {
        var instance: ShieldService? = null
    }
    private var warning: View? = null

    fun showWarning(number: String, score: Int) {
        clearWarning()
        val view = TextView(this)
        view.text = "⚠️ POTENTIAL SCAMMER\nShield score: $score/100\n" +
                "Reported ${ScoreStore.reports(this, number)} times. Don't rush to answer."
        view.textSize = 20f
        view.setTextColor(Color.WHITE)
        view.setBackgroundColor(Color.rgb(190, 0, 0))
        view.setPadding(48, 40, 48, 40)
        view.setOnClickListener { clearWarning() }
        val params = overlayParams(WindowManager.LayoutParams.MATCH_PARENT)
        params.gravity = Gravity.TOP
        params.y = 600
        wm.addView(view, params)
        warning = view
        view.postDelayed({ if (warning === view) clearWarning() }, 20000)
    }

    private fun clearWarning() {
        warning?.let { wm.removeView(it) }
        warning = null
    }

    private fun openCyberReport(number: String, reports: Int, score: Int) {
        val text = "Suspected scam caller: $number\nCallShield reports: $reports\nShield score: $score/100"
        getSystemService(android.content.ClipboardManager::class.java)
            .setPrimaryClip(android.content.ClipData.newPlainText("Report", text))
        openApp(Intent(Intent.ACTION_VIEW, Uri.parse("https://cybercrime.gov.in")))
    }
    // CHANGE THIS to your trusted family member's number
    private val familyNumber: String
        get() = getSharedPreferences("callshield", MODE_PRIVATE)
            .getString("family", "") ?: ""

    private val redFlags = listOf(
        "Says they are police or CBI" to 2,
        "Threatens to arrest me" to 3,
        "Asks for money or bank details" to 3,
        "Told me not to tell anyone" to 2,
        "Wants me to stay on video call" to 2
    )

    private lateinit var wm: WindowManager
    private var icon: View? = null
    private var panel: View? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        wm = getSystemService(WindowManager::class.java)
        val channel = NotificationChannel(
            "shield", "CallShield", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(channel)
        startForeground(1, Notification.Builder(this, "shield")
            .setContentTitle("CallShield is on")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build())
        showIcon()
    }

    private fun overlayParams(width: Int) = WindowManager.LayoutParams(
        width,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT)

    private fun showIcon() {
        val view = TextView(this)
        view.text = "🛡️"
        view.textSize = 44f
        val params = overlayParams(WindowManager.LayoutParams.WRAP_CONTENT)
        params.gravity = Gravity.TOP or Gravity.START
        params.x = 40
        params.y = 300

        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        view.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = e.rawX
                    touchY = e.rawY
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (e.rawX - touchX).toInt()
                    params.y = startY + (e.rawY - touchY).toInt()
                    wm.updateViewLayout(view, params)
                }
                MotionEvent.ACTION_UP -> {
                    if (abs(e.rawX - touchX) < 60 && abs(e.rawY - touchY) < 60) {
                        if (panel == null) showPanel() else closePanel()
                    }
                }
            }
            true
        }
        wm.addView(view, params)
        icon = view
    }

    private fun showPanel() {
        val ctx = ContextThemeWrapper(
            this, android.R.style.Theme_DeviceDefault_Light)
        val box = LinearLayout(ctx)
        box.orientation = LinearLayout.VERTICAL
        box.setBackgroundColor(Color.WHITE)
        box.setPadding(48, 40, 48, 40)

        val risk = TextView(ctx)
        risk.textSize = 20f
        risk.setTextColor(Color.BLACK)
        risk.text = "What is the caller doing?"
        box.addView(risk)

        val checks = redFlags.map { flag ->
            val check = CheckBox(ctx)
            check.text = flag.first
            check.textSize = 18f
            check.setTextColor(Color.BLACK)
            box.addView(check)
            check
        }

        fun updateRisk() {
            var score = 0
            checks.forEachIndexed { i, check ->
                if (check.isChecked) score += redFlags[i].second
            }
            if (score == 0) {
                risk.text = "What is the caller doing?"
                risk.setTextColor(Color.BLACK)
            } else if (score < 3) {
                risk.text = "⚠️ BE CAREFUL\nDon't share details or send money."
                risk.setTextColor(Color.rgb(180, 90, 0))
            } else {
                risk.text = "🚨 LIKELY SCAM: HANG UP NOW\nPolice don't arrest anyone over a call."
                risk.setTextColor(Color.rgb(190, 0, 0))
            }
        }
        checks.forEach { check ->
            check.setOnCheckedChangeListener { _, _ -> updateRisk() }
        }

        val lastDigits = ScoreStore.lastCaller(this)?.takeLast(4)
        val reportLabel = if (lastDigits == null) "Report this caller"
        else "Report caller ending $lastDigits"
        addButton(ctx, box, reportLabel) {
            val number = ScoreStore.lastCaller(this)
            if (number == null) {
                risk.text = "No caller number found"
            } else {
                val total = ScoreStore.addReport(this, number)
                val score = ScoreStore.score(this, number)
                risk.text = "Reported number ending ${number.takeLast(4)}\n" +
                        "Reports: $total   Shield score: $score/100"
                if (score < 80) openCyberReport(number, total, score)
            }
        }
        val motherNumber = getSharedPreferences("callshield", MODE_PRIVATE)
            .getString("mother", "") ?: ""

        fun alertFamily(numbers: List<String>) {
            val message = "I may be on a scam call. Please call me or come to me now. Sent from CallShield."
            val valid = numbers.filter { it.isNotBlank() }
            if (valid.isEmpty()) {
                risk.text = "No number saved"
                return
            }
            try {
                valid.forEach {
                    android.telephony.SmsManager.getDefault()
                        .sendTextMessage(it, null, message, null, null)
                }
                risk.text = "📨 Sending alert to family.\nHang up now."
            } catch (e: Exception) {
                val sms = Intent(Intent.ACTION_SENDTO,
                    Uri.parse("smsto:" + valid.joinToString(",")))
                sms.putExtra("sms_body", message)
                openApp(sms)
            }
        }
        addButton(ctx, box, "Alert father") { alertFamily(listOf(familyNumber)) }
        addButton(ctx, box, "Alert mother") { alertFamily(listOf(motherNumber)) }
        addButton(ctx, box, "Alert both") { alertFamily(listOf(familyNumber, motherNumber)) }
        addButton(ctx, box, "Call 1930 cyber helpline") {
            openApp(Intent(Intent.ACTION_DIAL, Uri.parse("tel:1930")))
        }
        val notes = android.widget.EditText(ctx)
        notes.hint = "What did the caller say? (optional)"
        notes.setTextColor(Color.BLACK)
        box.addView(notes)

        val aiText = TextView(ctx)
        aiText.textSize = 17f
        aiText.setTextColor(Color.BLACK)

        addButton(ctx, box, "Ask AI") {
            aiText.text = "Checking..."
            val ticked = checks.filter { it.isChecked }.map { it.text.toString() }
            AiHelper.explain(ticked, notes.text.toString()) { aiText.text = it }
        }
        box.addView(aiText)
        addButton(ctx, box, "Close") { closePanel() }

        val scroll = android.widget.ScrollView(ctx)
        scroll.addView(box)
        val params = overlayParams(WindowManager.LayoutParams.MATCH_PARENT)
        params.gravity = Gravity.BOTTOM
        params.flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        params.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        wm.addView(scroll, params)
        panel = scroll
    }

    private fun addButton(
        ctx: ContextThemeWrapper,
        box: LinearLayout,
        label: String,
        action: () -> Unit
    ) {
        val button = Button(ctx)
        button.text = label
        button.setOnClickListener { action() }
        box.addView(button)
    }

    private fun openApp(intent: Intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            startActivity(intent)
        } catch (e: Exception) {
            android.util.Log.e("CallShield", "Could not open app", e)
        }
        closePanel()
    }

    private fun closePanel() {
        panel?.let { wm.removeView(it) }
        panel = null
    }

    override fun onDestroy() {
        instance = null
        clearWarning()
        closePanel()
        icon?.let { wm.removeView(it) }
        super.onDestroy()
    }
}