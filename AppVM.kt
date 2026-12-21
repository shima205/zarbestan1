package com.zarbestan.app

import android.app.Application
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import java.time.LocalDate
import kotlin.random.Random

data class Badge(val emoji: String, val title: String, val desc: String, val earned: Boolean)

class AppVM(app: Application) : AndroidViewModel(app) {
    private val store = Store(app)
    val rnd = Random(System.currentTimeMillis())
    private var tone: ToneGenerator? = null

    var profile by mutableStateOf(store.loadProfile())
        private set
    val progress = mutableStateMapOf<String, FactProgress>().also { it.putAll(store.loadProgress()) }

    private val now: Long get() = System.currentTimeMillis()

    fun updateProfile(block: (Profile) -> Profile) {
        profile = block(profile)
        store.saveProfile(profile)
    }

    // ---------- سطح و امتیاز ----------
    val level: Int get() = profile.xp / 100 + 1
    val xpInLevel: Int get() = profile.xp % 100

    // ---------- تسلط ----------
    fun mastery(key: String): Mastery =
        progress[key]?.let { ReviewEngine.mastery(it, profile.relaxed) } ?: Mastery.NEW

    fun tablePercent(n: Int): Float {
        val ps = FactRepository.pairsForTable(n)
        return ps.map { ReviewEngine.weight(mastery(it.key)) }.average().toFloat()
    }

    fun overallPercent(): Float =
        FactRepository.uniquePairs.map { ReviewEngine.weight(mastery(it.key)) }.average().toFloat()

    fun masteredCount(): Int = FactRepository.uniquePairs.count { mastery(it.key) == Mastery.MASTERED }

    fun learningCount(): Int = FactRepository.uniquePairs.count {
        val m = mastery(it.key)
        m == Mastery.LEARNING || m == Mastery.CONSOLIDATED
    }

    fun dueCount(): Int = FactRepository.uniquePairs.count {
        val p = progress[it.key]
        p != null && p.attempts > 0 && p.due <= now
    }

    fun newCount(): Int {
        val cur = ReviewEngine.currentTable(progress) ?: return 0
        return FactRepository.pairsForTable(cur).count { (progress[it.key]?.attempts ?: 0) == 0 }
    }

    // ---------- ساخت جلسه تمرین ----------
    fun buildSession(count: Int, focus: Int?): List<Question> =
        ReviewEngine.pickSession(progress, count, focus, now, rnd).map {
            QuestionFactory.make(it, mastery(it.key), rnd)
        }

    fun speedQuestion(): Question {
        val weak = FactRepository.uniquePairs.filter { mastery(it.key) != Mastery.MASTERED }
        val pool = if (weak.isNotEmpty() && rnd.nextFloat() < 0.6f) weak else FactRepository.uniquePairs
        return QuestionFactory.direct(pool.random(rnd), rnd)
    }

    fun balloonQuestion(): Question {
        val f = FactRepository.uniquePairs.filter { it.a >= 2 }.random(rnd)
        return QuestionFactory.choice(f, rnd)
    }

    // ---------- ثبت پاسخ ----------
    fun record(f: Fact, correct: Boolean, timeMs: Long, usedHint: Boolean) {
        val old = progress[f.key] ?: FactProgress(f.key)
        progress[f.key] = ReviewEngine.update(old, correct, timeMs, usedHint, profile.relaxed, now)
        store.saveProgress(progress)
        val day = LocalDate.now().toEpochDay()
        var streak = profile.streak
        if (profile.lastDay != day) streak = if (profile.lastDay == day - 1) streak + 1 else 1
        val fast = !usedHint && timeMs <= ReviewEngine.fastMs(profile.relaxed)
        val gain = if (!correct) 1 else if (fast) 15 else 10
        updateProfile {
            it.copy(
                xp = it.xp + gain, streak = streak, lastDay = day,
                totalAnswered = it.totalAnswered + 1,
                totalCorrect = it.totalCorrect + if (correct) 1 else 0
            )
        }
    }

    fun finishSession(perfect: Boolean) =
        updateProfile { it.copy(xp = it.xp + 20, perfectSessions = it.perfectSessions + if (perfect) 1 else 0) }

    fun finishSpeed(score: Int) =
        updateProfile { it.copy(xp = it.xp + score, speedBest = maxOf(it.speedBest, score)) }

    fun finishBalloon(score: Int) =
        updateProfile { it.copy(xp = it.xp + score * 2, balloonBest = maxOf(it.balloonBest, score)) }

    fun memoryWin() = updateProfile { it.copy(xp = it.xp + 30, memoryWins = it.memoryWins + 1) }

    fun resetProgress() {
        progress.clear()
        store.clearProgress()
        updateProfile { it.copy(xp = 0, streak = 0, lastDay = -1L, totalAnswered = 0, totalCorrect = 0,
            speedBest = 0, balloonBest = 0, memoryWins = 0, perfectSessions = 0) }
    }

    // ---------- نشان‌ها ----------
    fun badges(): List<Badge> {
        val p = profile
        val tablesDone = (1..9).count { t ->
            FactRepository.pairsForTable(t).all {
                val m = mastery(it.key); m == Mastery.CONSOLIDATED || m == Mastery.MASTERED
            }
        }
        return listOf(
            Badge("🐣", "اولین قدم", "اولین پاسخت را بده", p.totalAnswered >= 1),
            Badge("🔥", "سه روز پیاپی", "سه روز پشت‌سرهم تمرین کن", p.streak >= 3),
            Badge("🚀", "صد پاسخ درست", "۱۰۰ جواب درست بده", p.totalCorrect >= 100),
            Badge("⚡", "برق‌آسا", "در مسابقه سریع ۱۵ امتیاز بگیر", p.speedBest >= 15),
            Badge("🎯", "ده‌تایی بی‌نقص", "یک تمرین را بدون اشتباه تمام کن", p.perfectSessions >= 1),
            Badge("🧠", "باغ حافظه", "بازی حافظه را ببر", p.memoryWins >= 1),
            Badge("🎈", "بادکنک‌ترکان", "در بادکنک‌ها ۸ امتیاز بگیر", p.balloonBest >= 8),
            Badge("🏆", "استاد جدول", "یک جدول کامل را تثبیت کن", tablesDone >= 1)
        )
    }

    // ---------- صدا ----------
    fun beep(ok: Boolean) {
        if (!profile.sound) return
        try {
            if (tone == null) tone = ToneGenerator(AudioManager.STREAM_MUSIC, 70)
            tone?.startTone(if (ok) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_NACK, 130)
        } catch (e: Exception) {
        }
    }

    override fun onCleared() {
        tone?.release()
        super.onCleared()
    }
}
