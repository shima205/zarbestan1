package com.zarbestan.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

enum class Mastery(val title: String, val emoji: String) {
    NEW("تازه‌آموز", "🌱"),
    LEARNING("در حال یادگیری", "🌿"),
    CONSOLIDATED("تثبیت‌شده", "🌳"),
    MASTERED("مسلط", "⭐")
}

/** پرونده‌ی یادگیری یک جفت ضرب */
data class FactProgress(
    val key: String,
    val attempts: Int = 0,
    val correct: Int = 0,
    val errors: Int = 0,
    val correctStreak: Int = 0,
    val box: Int = 0,          // ۰ تا ۴ : سطح مرور فاصله‌دار
    val avgTimeMs: Long = 0L,  // میانگین زمان پاسخ درست
    val lastSeen: Long = 0L,
    val due: Long = 0L         // زمان مرور بعدی
)

data class Profile(
    val name: String = "",
    val avatar: String = "🦊",
    val onboarded: Boolean = false,
    val xp: Int = 0,
    val streak: Int = 0,
    val lastDay: Long = -1L,
    val totalAnswered: Int = 0,
    val totalCorrect: Int = 0,
    val sound: Boolean = true,
    val haptic: Boolean = true,
    val relaxed: Boolean = false,
    val speedBest: Int = 0,
    val balloonBest: Int = 0,
    val memoryWins: Int = 0,
    val perfectSessions: Int = 0
)

/** موتور مرور هوشمند (Review Engine) */
object ReviewEngine {
    const val MIN = 60_000L
    const val DAY = 86_400_000L

    // فاصله‌ی مرور بعدی بر اساس سطح جدید: ۱۰ دقیقه، ۳ روز، ۷ روز، ۱۴ روز، ۳۰ روز
    private val intervals = longArrayOf(10 * MIN, 3 * DAY, 7 * DAY, 14 * DAY, 30 * DAY)

    fun fastMs(relaxed: Boolean): Long = if (relaxed) 9000L else 5000L

    fun update(
        p: FactProgress, correct: Boolean, timeMs: Long, usedHint: Boolean,
        relaxed: Boolean, now: Long
    ): FactProgress {
        val attempts = p.attempts + 1
        if (!correct) {
            // پاسخ اشتباه: بازآموزی در همین جلسه
            return p.copy(
                attempts = attempts, errors = p.errors + 1, correctStreak = 0,
                box = if (p.box >= 2) p.box - 1 else 0, lastSeen = now, due = now
            )
        }
        val avg = if (p.correct == 0 || p.avgTimeMs == 0L) timeMs else (p.avgTimeMs * 2 + timeMs) / 3
        val wasDue = now >= p.due
        val fast = timeMs <= fastMs(relaxed) && !usedHint
        var box = p.box
        var due = p.due
        when {
            usedHint -> due = if (wasDue) now + 10 * MIN else minOf(p.due, now + 10 * MIN)
            !fast -> due = if (wasDue) now + DAY else minOf(p.due, now + DAY)
            wasDue -> {
                box = (box + 1).coerceAtMost(4)
                due = now + intervals[box]
            }
        }
        return p.copy(
            attempts = attempts, correct = p.correct + 1, correctStreak = p.correctStreak + 1,
            box = box, avgTimeMs = avg, lastSeen = now, due = due
        )
    }

    fun mastery(p: FactProgress, relaxed: Boolean): Mastery = when {
        p.correct == 0 -> Mastery.NEW
        p.box <= 1 -> Mastery.LEARNING
        p.box == 2 -> Mastery.CONSOLIDATED
        p.avgTimeMs <= fastMs(relaxed) -> Mastery.MASTERED
        else -> Mastery.CONSOLIDATED
    }

    fun weight(m: Mastery): Float = when (m) {
        Mastery.NEW -> 0f
        Mastery.LEARNING -> 0.3f
        Mastery.CONSOLIDATED -> 0.7f
        Mastery.MASTERED -> 1f
    }

    /** اولین جدولی (به ترتیب یادگیری) که هنوز همه‌ی ضرب‌هایش معرفی نشده */
    fun currentTable(progress: Map<String, FactProgress>): Int? =
        FactRepository.learningOrder.firstOrNull { t ->
            FactRepository.pairsForTable(t).any { (progress[it.key]?.correct ?: 0) == 0 }
        }

    fun pickSession(
        progress: Map<String, FactProgress>, count: Int, focus: Int?,
        now: Long, rnd: Random
    ): List<Fact> {
        val pool = if (focus != null) FactRepository.pairsForTable(focus) else FactRepository.uniquePairs
        val cur = currentTable(progress)
        val scored = ArrayList<Pair<Fact, Double>>()
        for (f in pool) {
            val p = progress[f.key]
            val s: Double = when {
                p == null || p.attempts == 0 ->
                    if (focus != null || (cur != null && (f.a == cur || f.b == cur))) 60.0 else -1.0
                p.due <= now -> 100.0 + ((now - p.due) / DAY).coerceAtMost(10L) * 4 + p.errors * 2
                else -> 20.0 - p.box * 3 + (1.0 - p.correct.toDouble() / p.attempts) * 15
            }
            if (s >= 0) scored.add(Pair(f, s + rnd.nextDouble() * 8))
        }
        scored.sortByDescending { it.second }

        val chosen = ArrayList<Fact>()
        var newLeft = if (focus != null) count else 5
        val skipped = ArrayList<Fact>()
        for ((f, _) in scored) {
            if (chosen.size >= count) break
            val isNew = (progress[f.key]?.attempts ?: 0) == 0
            if (isNew) {
                if (newLeft <= 0) { skipped.add(f); continue }
                newLeft--
            }
            chosen.add(f)
        }
        for (f in skipped) if (chosen.size < count) chosen.add(f)
        while (chosen.size < count) {
            chosen.add(if (chosen.isNotEmpty()) chosen.random(rnd) else pool.random(rnd))
        }
        return chosen.shuffled(rnd)
    }
}

/** ذخیره‌سازی ساده روی SharedPreferences (بدون نیاز به حساب کاربری یا اینترنت) */
class Store(ctx: Context) {
    private val sp = ctx.getSharedPreferences("zarbestan", Context.MODE_PRIVATE)

    fun loadProgress(): Map<String, FactProgress> {
        val s = sp.getString("progress", null) ?: return emptyMap()
        return try {
            val o = JSONObject(s)
            val m = HashMap<String, FactProgress>()
            for (k in o.keys()) {
                val a = o.getJSONArray(k)
                m[k] = FactProgress(
                    k, a.getInt(0), a.getInt(1), a.getInt(2), a.getInt(3), a.getInt(4),
                    a.getLong(5), a.getLong(6), a.getLong(7)
                )
            }
            m
        } catch (e: Exception) {
            emptyMap()
        }
    }

    fun saveProgress(m: Map<String, FactProgress>) {
        val o = JSONObject()
        for ((k, p) in m) {
            o.put(k, JSONArray(listOf(p.attempts, p.correct, p.errors, p.correctStreak, p.box,
                p.avgTimeMs, p.lastSeen, p.due)))
        }
        sp.edit().putString("progress", o.toString()).apply()
    }

    fun clearProgress() { sp.edit().remove("progress").apply() }

    fun loadProfile(): Profile {
        val s = sp.getString("profile", null) ?: return Profile()
        return try {
            val o = JSONObject(s)
            Profile(
                name = o.optString("name"), avatar = o.optString("avatar", "🦊"),
                onboarded = o.optBoolean("onboarded"), xp = o.optInt("xp"),
                streak = o.optInt("streak"), lastDay = o.optLong("lastDay", -1L),
                totalAnswered = o.optInt("totalAnswered"), totalCorrect = o.optInt("totalCorrect"),
                sound = o.optBoolean("sound", true), haptic = o.optBoolean("haptic", true),
                relaxed = o.optBoolean("relaxed"), speedBest = o.optInt("speedBest"),
                balloonBest = o.optInt("balloonBest"), memoryWins = o.optInt("memoryWins"),
                perfectSessions = o.optInt("perfectSessions")
            )
        } catch (e: Exception) {
            Profile()
        }
    }

    fun saveProfile(p: Profile) {
        val o = JSONObject()
        o.put("name", p.name); o.put("avatar", p.avatar); o.put("onboarded", p.onboarded)
        o.put("xp", p.xp); o.put("streak", p.streak); o.put("lastDay", p.lastDay)
        o.put("totalAnswered", p.totalAnswered); o.put("totalCorrect", p.totalCorrect)
        o.put("sound", p.sound); o.put("haptic", p.haptic); o.put("relaxed", p.relaxed)
        o.put("speedBest", p.speedBest); o.put("balloonBest", p.balloonBest)
        o.put("memoryWins", p.memoryWins); o.put("perfectSessions", p.perfectSessions)
        sp.edit().putString("profile", o.toString()).apply()
    }
}
