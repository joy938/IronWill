package com.joy.ironwill

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView

class RankActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        val isDark = WillStore.isDarkTheme(this)
        setTheme(if (isDark) android.R.style.Theme_DeviceDefault_NoActionBar else android.R.style.Theme_DeviceDefault_Light_NoActionBar)
        super.onCreate(savedInstanceState)

        val cPage = if (isDark) "#000000" else "#F8FAFC"
        val cCard = if (isDark) "#111315" else "#FFFFFF"
        val cText = if (isDark) "#F8FAFC" else "#0F172A"
        val cSub = if (isDark) "#94A3B8" else "#475569"

        val days = WillStore.currentDays(this)
        val currentRank = WillStore.currentRank(days)
        val nextRank = WillStore.nextRank(days)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor(cPage))
            setPadding(dp(16), dp(22), dp(16), dp(16))
        }

        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val back = TextView(this).apply {
            text = "←"
            textSize = 22f
            setTextColor(Color.parseColor(cText))
            setPadding(dp(4), dp(4), dp(14), dp(4))
            setOnClickListener { finish() }
        }
        top.addView(back)
        top.addView(TextView(this).apply {
            text = "My Rank"
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor(cText))
        })
        root.addView(top, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        if (nextRank != null) {
            val pct = ((days.toFloat() / nextRank.daysRequired) * 100f).toInt().coerceIn(0, 100)
            val progCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = roundBg(cCard, 12, "#1F2937")
                setPadding(dp(14), dp(10), dp(14), dp(10))
            }
            progCard.addView(TextView(this).apply {
                text = "Next: ${nextRank.name} (${nextRank.daysRequired - days} days left)"
                textSize = 12.5f
                setTextColor(Color.parseColor("#10B981"))
            })
            val pb = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                progress = pct
            }
            progCard.addView(pb, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
            root.addView(progCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        }

        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        for (r in WillStore.RANKS) {
            val isCur = currentRank?.name == r.name
            val achieved = days >= r.daysRequired
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = roundBg(cCard, 10, if (isCur) "#10B981" else (if (isDark) "#1C2126" else "#CBD5E1"))
                setPadding(dp(16), dp(14), dp(16), dp(14))
            }
            card.addView(TextView(this).apply {
                text = r.name
                textSize = 16.5f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor(if (isCur) "#F59E0B" else if (achieved) "#10B981" else cText))
            })
            card.addView(TextView(this).apply {
                text = "Reach ${WillStore.formatDaysLabel(r.daysRequired)}"
                textSize = 12f
                setTextColor(Color.parseColor(cSub))
                setPadding(0, dp(6), 0, 0)
            })
            list.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        }

        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun roundBg(colorHex: String, radiusDp: Int, strokeHex: String): GradientDrawable = GradientDrawable().apply {
        setColor(Color.parseColor(colorHex))
        cornerRadius = dp(radiusDp).toFloat()
        setStroke(dp(1), Color.parseColor(strokeHex))
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()
}
