package com.joy.ironwill

import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.util.Calendar

class SettingsActivity : Activity() {

    private lateinit var btnStartDate: Button
    private lateinit var btnSecStatus: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        val isDark = WillStore.isDarkTheme(this)
        setTheme(if (isDark) android.R.style.Theme_DeviceDefault_NoActionBar else android.R.style.Theme_DeviceDefault_Light_NoActionBar)
        super.onCreate(savedInstanceState)

        val cPage = if (isDark) "#000000" else "#F8FAFC"
        val cCard = if (isDark) "#111315" else "#FFFFFF"
        val cText = if (isDark) "#F8FAFC" else "#0F172A"
        val cSub = if (isDark) "#94A3B8" else "#475569"

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor(cPage))
            setPadding(dp(18), dp(22), dp(18), dp(18))
        }

        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(TextView(this).apply {
            text = "←"
            textSize = 22f
            setTextColor(Color.parseColor(cText))
            setPadding(dp(4), dp(4), dp(14), dp(4))
            setOnClickListener { finish() }
        })
        top.addView(TextView(this).apply {
            text = "Settings"
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor(cText))
        })
        root.addView(top, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(20) })

        // 1. Dark theme toggle
        val darkRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        darkRow.addView(TextView(this).apply {
            text = "Dark theme"
            textSize = 15.5f
            setTextColor(Color.parseColor(cText))
        }, LinearLayout.LayoutParams(0, -2, 1f))
        val swDark = Switch(this).apply {
            isChecked = isDark
            setOnCheckedChangeListener { _, checked ->
                WillStore.setDarkTheme(this@SettingsActivity, checked)
                recreate()
            }
        }
        darkRow.addView(swDark)
        root.addView(darkRow, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(20) })

        // 2. Start date and time
        val dateRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        dateRow.addView(TextView(this).apply {
            text = "Start date and time"
            textSize = 15.5f
            setTextColor(Color.parseColor(cText))
        }, LinearLayout.LayoutParams(0, -2, 1f))
        btnStartDate = Button(this).apply {
            text = WillStore.formatShortDateTime(WillStore.getStartMs(this@SettingsActivity))
            textSize = 13f
            isAllCaps = false
            setTextColor(Color.parseColor(cText))
            background = roundBg(cCard, 20, if (isDark) "#27272A" else "#CBD5E1")
            minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0
            setPadding(dp(14), dp(8), dp(14), dp(8))
            setOnClickListener { pickStartDateTime() }
        }
        dateRow.addView(btnStartDate)
        root.addView(dateRow, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(20) })

        // 3. Rank milestone notifications
        val notifRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        notifRow.addView(TextView(this).apply {
            text = "Rank notifications"
            textSize = 15.5f
            setTextColor(Color.parseColor(cText))
        }, LinearLayout.LayoutParams(0, -2, 1f))
        val swNotif = Switch(this).apply {
            isChecked = WillStore.isNotifEnabled(this@SettingsActivity)
            setOnCheckedChangeListener { _, checked ->
                WillStore.setNotifEnabled(this@SettingsActivity, checked)
                if (checked) MilestoneReceiver.scheduleNext(this@SettingsActivity)
            }
        }
        notifRow.addView(swNotif)
        root.addView(notifRow, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(22) })

        // 4. Optional PIN & Fingerprint Security (with Remove Security)
        val secRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        secRow.addView(TextView(this).apply {
            text = "App Lock (PIN / Fingerprint)"
            textSize = 15.5f
            setTextColor(Color.parseColor(cText))
        }, LinearLayout.LayoutParams(0, -2, 1f))
        btnSecStatus = Button(this).apply {
            textSize = 12.5f
            isAllCaps = false
            setTextColor(Color.parseColor(cText))
            background = roundBg(cCard, 20, if (isDark) "#27272A" else "#CBD5E1")
            minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0
            setPadding(dp(14), dp(8), dp(14), dp(8))
            setOnClickListener { showSecurityDialog() }
        }
        secRow.addView(btnSecStatus)
        root.addView(secRow)
        refreshSecButton()

        root.addView(TextView(this).apply {
            text = "PIN & Fingerprint lock is optional and can be removed anytime."
            textSize = 11.5f
            setTextColor(Color.parseColor(cSub))
            setPadding(0, dp(8), 0, 0)
        })

        setContentView(root)
    }

    private fun refreshSecButton() {
        btnSecStatus.text = if (WillStore.isLockEnabled(this)) "🔒 On" else "🔓 Off"
    }

    private fun showSecurityDialog() {
        val lockOn = WillStore.isLockEnabled(this)
        val bioOn = WillStore.isBioEnabled(this)
        val opts = if (lockOn) {
            arrayOf(
                "🔑 Change PIN",
                if (bioOn) "👆 Fingerprint: ON (Tap to turn off)" else "👆 Fingerprint: OFF (Tap to turn on)",
                "🗑 Remove Security (Turn Off)"
            )
        } else {
            arrayOf("🔒 Set PIN & Enable Lock")
        }

        AlertDialog.Builder(this)
            .setTitle("Security")
            .setItems(opts) { _, which ->
                if (!lockOn) {
                    SecurityHelper.askSetPin(this) { refreshSecButton() }
                } else {
                    when (which) {
                        0 -> SecurityHelper.askSetPin(this) { refreshSecButton() }
                        1 -> {
                            WillStore.setBioEnabled(this, !bioOn)
                            Toast.makeText(this, if (!bioOn) "Fingerprint enabled" else "Fingerprint disabled", Toast.LENGTH_SHORT).show()
                        }
                        2 -> {
                            SecurityHelper.authenticate(this, "Remove Security") {
                                WillStore.removeSecurity(this)
                                refreshSecButton()
                                Toast.makeText(this, "Security removed", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            }.show()
    }

    private fun pickStartDateTime() {
        val cal = Calendar.getInstance().apply { timeInMillis = WillStore.getStartMs(this@SettingsActivity) }
        DatePickerDialog(this, { _, y, m, d ->
            TimePickerDialog(this, { _, h, min ->
                cal.set(y, m, d, h, min, 0)
                val chosen = cal.timeInMillis.coerceAtMost(System.currentTimeMillis())
                WillStore.setStartMs(this, chosen)
                MilestoneReceiver.scheduleNext(this)
                btnStartDate.text = WillStore.formatShortDateTime(chosen)
                Toast.makeText(this, "Start time updated", Toast.LENGTH_SHORT).show()
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show()
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun roundBg(colorHex: String, radiusDp: Int, strokeHex: String): GradientDrawable = GradientDrawable().apply {
        setColor(Color.parseColor(colorHex))
        cornerRadius = dp(radiusDp).toFloat()
        setStroke(dp(1), Color.parseColor(strokeHex))
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()
}
