package com.joy.ironwill

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class HistoryActivity : Activity() {

    private lateinit var listCol: LinearLayout
    private lateinit var tvStats: TextView
    private var isDark = true

    override fun onCreate(savedInstanceState: Bundle?) {
        isDark = WillStore.isDarkTheme(this)
        setTheme(if (isDark) android.R.style.Theme_DeviceDefault_NoActionBar else android.R.style.Theme_DeviceDefault_Light_NoActionBar)
        super.onCreate(savedInstanceState)

        val cPage = if (isDark) "#000000" else "#F8FAFC"
        val cText = if (isDark) "#F8FAFC" else "#0F172A"
        val cSub = if (isDark) "#94A3B8" else "#475569"

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor(cPage))
            setPadding(dp(16), dp(22), dp(16), dp(16))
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
            text = "History"
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor(cText))
        }, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(TextView(this).apply {
            text = "⋮"
            textSize = 22f
            setTextColor(Color.parseColor(cText))
            setPadding(dp(10), dp(4), dp(6), dp(4))
            setOnClickListener { showMenu() }
        })
        root.addView(top, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })

        tvStats = TextView(this).apply {
            textSize = 12f
            setTextColor(Color.parseColor(cSub))
            setPadding(0, 0, 0, dp(10))
        }
        root.addView(tvStats)

        val scroll = ScrollView(this)
        listCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(listCol)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        setContentView(root)
        renderHistory()
    }

    private fun renderHistory() {
        listCol.removeAllViews()
        val cText = if (isDark) "#F8FAFC" else "#0F172A"
        val cSub = if (isDark) "#94A3B8" else "#475569"
        val cDiv = if (isDark) "#1F2937" else "#CBD5E1"

        val hist = WillStore.getHistory(this)
        val best = WillStore.bestStreakDays(this)
        tvStats.text = "Best Streak: ${WillStore.formatDaysLabel(best)}   •   Total Resets: ${hist.size}"

        if (hist.isEmpty()) {
            listCol.addView(TextView(this).apply {
                text = "No past streaks yet. Keep going!"
                textSize = 14f
                setTextColor(Color.parseColor(cSub))
                gravity = Gravity.CENTER
                setPadding(0, dp(40), 0, 0)
            })
            return
        }

        for (rec in hist) {
            val days = ((rec.endMs - rec.startMs) / 86400000L).toInt().coerceAtLeast(0)
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(4), dp(12), dp(4), dp(12))
            }
            row.addView(TextView(this).apply {
                text = WillStore.formatDaysLabel(days)
                textSize = 17f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor(cText))
            })
            row.addView(TextView(this).apply {
                text = "${WillStore.formatDateTime(rec.startMs)}  ->  ${WillStore.formatDateTime(rec.endMs)}"
                textSize = 12.5f
                setTextColor(Color.parseColor(cSub))
                setPadding(0, dp(4), 0, 0)
            })
            if (rec.reason.isNotEmpty()) {
                row.addView(TextView(this).apply {
                    text = "Note: ${rec.reason}"
                    textSize = 12.5f
                    setTextColor(Color.parseColor("#F59E0B"))
                    setPadding(0, dp(4), 0, 0)
                })
            }
            listCol.addView(row)
            listCol.addView(View(this).apply { setBackgroundColor(Color.parseColor(cDiv)) }, LinearLayout.LayoutParams(-1, 1))
        }
    }

    private fun showMenu() {
        AlertDialog.Builder(this)
            .setItems(arrayOf("Clear History")) { _, _ ->
                AlertDialog.Builder(this)
                    .setTitle("Clear History?")
                    .setPositiveButton("Clear") { _, _ ->
                        WillStore.clearHistory(this)
                        renderHistory()
                        Toast.makeText(this, "History cleared", Toast.LENGTH_SHORT).show()
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }.show()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()
}
