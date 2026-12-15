package com.joy.ironwill

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class StreakRecord(
    val startMs: Long,
    val endMs: Long,
    val reason: String
)

data class RankTier(
    val name: String,
    val daysRequired: Int
)

object WillStore {
    private const val PREF = "ironwill_prefs"
    private const val KEY_START_MS = "start_ms"
    private const val KEY_HISTORY = "history_json"
    private const val KEY_DARK = "dark_theme"
    private const val KEY_NOTIF = "milestone_notif"
    private const val KEY_LAST_RANK_NOTIFIED = "last_rank_days"
    private const val KEY_LOCK_ON = "lock_on"
    private const val KEY_BIO_ON = "bio_on"
    private const val KEY_PIN_HASH = "pin_hash"

    val RANKS = listOf(
        RankTier("Scout", 1),
        RankTier("Private", 3),
        RankTier("Corporal", 5),
        RankTier("Sergeant", 7),
        RankTier("Master Sergeant", 10),
        RankTier("Knight", 14),
        RankTier("Knight-Lieutenant", 21),
        RankTier("Knight-Captain", 30),
        RankTier("Knight-Champion", 60),
        RankTier("Champion of the Light", 90),
        RankTier("Grand Marshal", 180),
        RankTier("Immortal Legend", 365)
    )

    val QUOTES = listOf(
        "\"A man who has committed a mistake and doesn't correct it is committing another mistake.\"" to "Confucius",
        "\"Discipline is choosing between what you want now and what you want most.\"" to "Abraham Lincoln",
        "\"He who conquers himself is the mightiest warrior.\"" to "Confucius",
        "\"Fall seven times, stand up eight.\"" to "Japanese Proverb",
        "\"Self-control is strength. Right thought is mastery. Calmness is power.\"" to "James Allen",
        "\"Small daily improvements over time lead to stunning results.\"" to "Robin Sharma",
        "\"The pain of discipline is far less than the pain of regret.\"" to "Sarah Bombell",
        "\"You have power over your mind — not outside events. Realize this, and you will find strength.\"" to "Marcus Aurelius"
    )

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    fun getStartMs(ctx: Context): Long {
        val p = prefs(ctx)
        var v = p.getLong(KEY_START_MS, 0L)
        if (v <= 0L) {
            v = System.currentTimeMillis()
            p.edit().putLong(KEY_START_MS, v).apply()
        }
        return v
    }

    fun setStartMs(ctx: Context, ms: Long) {
        prefs(ctx).edit().putLong(KEY_START_MS, ms).apply()
        IronWillWidgetProvider.updateAll(ctx)
    }

    fun currentDays(ctx: Context): Int {
        val diff = (System.currentTimeMillis() - getStartMs(ctx)).coerceAtLeast(0L)
        return (diff / (24L * 60L * 60L * 1000L)).toInt()
    }

    fun currentRank(days: Int): RankTier? = RANKS.lastOrNull { days >= it.daysRequired }

    fun nextRank(days: Int): RankTier? = RANKS.firstOrNull { days < it.daysRequired }

    fun resetStreak(ctx: Context, reason: String) {
        val now = System.currentTimeMillis()
        val oldStart = getStartMs(ctx)
        if (now > oldStart + 60_000L) {
            val hist = getHistory(ctx)
            hist.add(0, StreakRecord(oldStart, now, reason.trim()))
            saveHistory(ctx, hist)
        }
        prefs(ctx).edit()
            .putLong(KEY_START_MS, now)
            .putInt(KEY_LAST_RANK_NOTIFIED, 0)
            .apply()
        IronWillWidgetProvider.updateAll(ctx)
    }

    fun getHistory(ctx: Context): MutableList<StreakRecord> {
        val raw = prefs(ctx).getString(KEY_HISTORY, "[]") ?: "[]"
        val out = ArrayList<StreakRecord>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(StreakRecord(o.getLong("startMs"), o.getLong("endMs"), o.optString("reason", "")))
            }
        } catch (_: Exception) {}
        return out
    }

    fun saveHistory(ctx: Context, list: List<StreakRecord>) {
        val arr = JSONArray()
        for (r in list) {
            arr.put(JSONObject().apply {
                put("startMs", r.startMs)
                put("endMs", r.endMs)
                put("reason", r.reason)
            })
        }
        prefs(ctx).edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    fun clearHistory(ctx: Context) {
        prefs(ctx).edit().putString(KEY_HISTORY, "[]").apply()
    }

    fun bestStreakDays(ctx: Context): Int {
        val cur = currentDays(ctx)
        val maxHist = getHistory(ctx).maxOfOrNull { ((it.endMs - it.startMs) / 86400000L).toInt() } ?: 0
        return maxOf(cur, maxHist)
    }

    fun formatDaysLabel(days: Int): String = if (days == 1) "1 day" else "$days days"

    fun formatDateTime(ms: Long): String =
        SimpleDateFormat("dd MMM yyyy HH:mm", Locale.US).format(Date(ms))

    fun formatShortDateTime(ms: Long): String =
        SimpleDateFormat("MM/dd/yy HH:mm", Locale.US).format(Date(ms))

    // Theme (Dark default matching screenshots, toggleable to Light)
    fun isDarkTheme(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_DARK, true)
    fun setDarkTheme(ctx: Context, dark: Boolean) = prefs(ctx).edit().putBoolean(KEY_DARK, dark).apply()

    // Milestone notifications
    fun isNotifEnabled(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_NOTIF, true)
    fun setNotifEnabled(ctx: Context, v: Boolean) = prefs(ctx).edit().putBoolean(KEY_NOTIF, v).apply()
    fun getLastRankNotified(ctx: Context): Int = prefs(ctx).getInt(KEY_LAST_RANK_NOTIFIED, 0)
    fun setLastRankNotified(ctx: Context, days: Int) = prefs(ctx).edit().putInt(KEY_LAST_RANK_NOTIFIED, days).apply()

    // Optional PIN & Fingerprint security (with Remove Security)
    fun isLockEnabled(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_LOCK_ON, false) && hasPin(ctx)
    fun setLockEnabled(ctx: Context, v: Boolean) = prefs(ctx).edit().putBoolean(KEY_LOCK_ON, v).apply()
    fun isBioEnabled(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_BIO_ON, true)
    fun setBioEnabled(ctx: Context, v: Boolean) = prefs(ctx).edit().putBoolean(KEY_BIO_ON, v).apply()
    fun hasPin(ctx: Context): Boolean = !prefs(ctx).getString(KEY_PIN_HASH, null).isNullOrEmpty()
    fun setPin(ctx: Context, pin: String) = prefs(ctx).edit().putString(KEY_PIN_HASH, sha256(pin)).apply()
    fun verifyPin(ctx: Context, pin: String): Boolean = prefs(ctx).getString(KEY_PIN_HASH, null) == sha256(pin)
    fun removeSecurity(ctx: Context) {
        prefs(ctx).edit()
            .putBoolean(KEY_LOCK_ON, false)
            .remove(KEY_PIN_HASH)
            .apply()
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
