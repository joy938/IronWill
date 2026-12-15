package com.joy.ironwill

import android.animation.ValueAnimator
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class MainActivity : Activity() {

    private var isDark = true
    private fun cPage() = if (isDark) "#000000" else "#F8FAFC"
    private fun cCard() = if (isDark) "#111315" else "#FFFFFF"
    private fun cTrack() = if (isDark) "#1C2126" else "#E2E8F0"
    private fun cText() = if (isDark) "#F8FAFC" else "#0F172A"
    private fun cSub() = if (isDark) "#94A3B8" else "#475569"

    private lateinit var ringView: CircularRingView
    private lateinit var tvDays: TextView
    private lateinit var tvClock: TextView
    private lateinit var tvRankBadge: TextView
    private lateinit var tvQuote: TextView
    private lateinit var tvAuthor: TextView
    private lateinit var mainWrap: FrameLayout

    private var quoteIdx = 0
    private var unlocked = false
    private val handler = Handler(Looper.getMainLooper())

    private val tickTask = object : Runnable {
        override fun run() {
            updateTimerUi()
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        isDark = WillStore.isDarkTheme(this)
        setTheme(if (isDark) android.R.style.Theme_DeviceDefault_NoActionBar else android.R.style.Theme_DeviceDefault_Light_NoActionBar)
        super.onCreate(savedInstanceState)

        quoteIdx = (WillStore.currentDays(this) % WillStore.QUOTES.size)
        buildUi()
        MilestoneReceiver.scheduleNext(this)

        if (WillStore.isLockEnabled(this) && !unlocked) {
            mainWrap.visibility = View.INVISIBLE
            SecurityHelper.authenticate(this, "Unlock Iron Will") {
                unlocked = true
                mainWrap.visibility = View.VISIBLE
            }
        } else {
            unlocked = true
        }
    }

    override fun onResume() {
        super.onResume()
        if (isDark != WillStore.isDarkTheme(this)) {
            recreate()
            return
        }
        updateTimerUi()
        handler.post(tickTask)
        IronWillWidgetProvider.updateAll(this)
    }

    override fun onPause() {
        handler.removeCallbacks(tickTask)
        super.onPause()
    }

    private fun updateTimerUi() {
        val elapsedMs = (System.currentTimeMillis() - WillStore.getStartMs(this)).coerceAtLeast(0L)
        val totalSec = elapsedMs / 1000L
        val days = (totalSec / 86400L).toInt()
        val remSec = totalSec % 86400L
        val h = remSec / 3600L
        val m = (remSec % 3600L) / 60L
        val s = remSec % 60L

        tvDays.text = WillStore.formatDaysLabel(days)
        tvClock.text = String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
        ringView.setProgress(remSec.toFloat() / 86400f)

        val rankName = WillStore.currentRank(days)?.name ?: "Starter"
        val best = WillStore.bestStreakDays(this)
        tvRankBadge.text = "$rankName  •  Best: ${WillStore.formatDaysLabel(best)}"
    }

    private fun showResetDialog() {
        val et = EditText(this).apply {
            hint = "reason/short note"
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(10), dp(18), dp(4))
            addView(et)
        }
        AlertDialog.Builder(this)
            .setTitle("Reset")
            .setView(wrap)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Reset") { _, _ ->
                WillStore.resetStreak(this, et.text.toString())
                MilestoneReceiver.scheduleNext(this)
                updateTimerUi()
                Toast.makeText(this, "Streak reset", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun showCalmDialog() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(22), dp(20), dp(22), dp(18))
        }
        val tvPhase = TextView(this).apply {
            text = "Breathe In..."
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#10B981"))
            gravity = Gravity.CENTER
        }
        val circle = View(this).apply {
            background = roundBg("#3310B981", 60, "#10B981")
        }
        val tvMsg = TextView(this).apply {
            text = "Urges pass in a few minutes. Stay strong and keep your streak alive."
            textSize = 13f
            setTextColor(Color.parseColor(cSub()))
            gravity = Gravity.CENTER
            setPadding(0, dp(16), 0, 0)
        }
        box.addView(tvPhase)
        box.addView(circle, LinearLayout.LayoutParams(dp(90), dp(90)).apply { topMargin = dp(18) })
        box.addView(tvMsg)

        val anim = ValueAnimator.ofFloat(0.75f, 1.35f).apply {
            duration = 4000L
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener { va ->
                val sc = va.animatedValue as Float
                circle.scaleX = sc
                circle.scaleY = sc
                tvPhase.text = if (sc > 1.05f) "Breathe Out Slowly..." else "Breathe In..."
            }
        }
        anim.start()

        val dlg = AlertDialog.Builder(this)
            .setTitle("Calm")
            .setView(box)
            .setPositiveButton("I'm Ready", null)
            .create()
        dlg.setOnDismissListener { anim.cancel() }
        dlg.show()
    }

    private fun buildUi() {
        mainWrap = FrameLayout(this).apply { setBackgroundColor(Color.parseColor(cPage())) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(24), dp(18), dp(22))
        }

        // Top Bar: Iron Will + Calm + Settings
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(makeText("Iron Will", 21f, cText(), bold = true), LinearLayout.LayoutParams(0, -2, 1f))

        val btnCalm = Button(this).apply {
            text = "Calm"
            textSize = 12f
            isAllCaps = false
            setTextColor(Color.parseColor("#10B981"))
            background = roundBg(cCard(), 16, "#10B981")
            minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0
            setPadding(dp(12), dp(6), dp(12), dp(6))
            setOnClickListener { showCalmDialog() }
        }
        top.addView(btnCalm, LinearLayout.LayoutParams(-2, -2).apply { rightMargin = dp(10) })

        val btnSet = Button(this).apply {
            text = "⚙"
            textSize = 18f
            setTextColor(Color.parseColor(cText()))
            background = roundBg(cCard(), 12)
            minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0
            setPadding(dp(10), dp(4), dp(10), dp(4))
            setOnClickListener { startActivity(Intent(this@MainActivity, SettingsActivity::class.java)) }
        }
        top.addView(btnSet)
        root.addView(top)

        // Center Ring + Red Reset Pill on Right
        val centerArea = FrameLayout(this).apply {
            setPadding(0, dp(24), 0, dp(12))
        }
        ringView = CircularRingView(this)
        centerArea.addView(ringView, FrameLayout.LayoutParams(dp(240), dp(240), Gravity.CENTER))

        val innerText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        tvDays = makeText("0 days", 32f, cText(), bold = true)
        tvClock = makeText("00:00:00", 16f, cSub()).apply { setPadding(0, dp(4), 0, 0) }
        tvRankBadge = makeText("Starter", 11.5f, "#10B981").apply { setPadding(0, dp(8), 0, 0) }
        innerText.addView(tvDays)
        innerText.addView(tvClock)
        innerText.addView(tvRankBadge)
        centerArea.addView(innerText, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER))

        val btnReset = Button(this).apply {
            text = "↻"
            textSize = 20f
            setTextColor(Color.parseColor("#0F172A"))
            background = roundBg("#EF4444", 22)
            minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0
            setPadding(dp(14), dp(7), dp(14), dp(7))
            setOnClickListener { showResetDialog() }
        }
        centerArea.addView(btnReset, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER_VERTICAL or Gravity.END))
        root.addView(centerArea, LinearLayout.LayoutParams(-1, 0, 1f))

        // Quote
        val quoteBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(10), dp(14), dp(22))
            setOnClickListener {
                quoteIdx = (quoteIdx + 1) % WillStore.QUOTES.size
                val q = WillStore.QUOTES[quoteIdx]
                tvQuote.text = q.first
                tvAuthor.text = "- ${q.second}"
            }
        }
        val q0 = WillStore.QUOTES[quoteIdx]
        tvQuote = makeText(q0.first, 13.5f, cText()).apply {
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.ITALIC)
        }
        tvAuthor = makeText("- ${q0.second}", 12.5f, cSub()).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, 0)
        }
        quoteBox.addView(tvQuote)
        quoteBox.addView(tvAuthor)
        root.addView(quoteBox)

        // Bottom Buttons: My Rank & History
        val botRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val btnRank = pillBtn("☆  My Rank") { startActivity(Intent(this, RankActivity::class.java)) }
        val btnHist = pillBtn("🕒  History") { startActivity(Intent(this, HistoryActivity::class.java)) }
        botRow.addView(btnRank, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(14) })
        botRow.addView(btnHist, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(botRow)

        mainWrap.addView(root, FrameLayout.LayoutParams(-1, -1))
        setContentView(mainWrap)
    }

    private fun pillBtn(lbl: String, onClick: () -> Unit): Button = Button(this).apply {
        text = lbl
        textSize = 14f
        isAllCaps = false
        setTextColor(Color.parseColor(cText()))
        background = roundBg(cCard(), 26)
        minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0
        setPadding(dp(14), dp(13), dp(14), dp(13))
        setOnClickListener { onClick() }
    }

    private fun makeText(txt: String, size: Float, colorHex: String, bold: Boolean = false): TextView = TextView(this).apply {
        text = txt
        textSize = size
        setTextColor(Color.parseColor(colorHex))
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun roundBg(colorHex: String, radiusDp: Int, strokeHex: String? = null): GradientDrawable = GradientDrawable().apply {
        setColor(Color.parseColor(colorHex))
        cornerRadius = dp(radiusDp).toFloat()
        if (strokeHex != null) setStroke(dp(1), Color.parseColor(strokeHex))
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

    private inner class CircularRingView(ctx: Context) : View(ctx) {
        private var progress = 0f
        private val rect = RectF()
        private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.parseColor(cTrack())
        }
        private val progPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            color = Color.parseColor("#10B981")
        }

        fun setProgress(p: Float) {
            progress = p.coerceIn(0f, 1f)
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val stroke = dp(13).toFloat()
            trackPaint.strokeWidth = stroke
            progPaint.strokeWidth = stroke
            val pad = stroke / 2f + dp(4)
            rect.set(pad, pad, width - pad, height - pad)
            canvas.drawArc(rect, 0f, 360f, false, trackPaint)
            canvas.drawArc(rect, -90f, 360f * progress, false, progPaint)
        }
    }
}
