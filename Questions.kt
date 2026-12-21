package com.zarbestan.app

import kotlin.random.Random

enum class QType { DIRECT, BLANK, UNKNOWN, CHOICE, VISUAL }

data class Question(
    val fact: Fact,
    val a: Int,
    val b: Int,
    val type: QType,
    val options: List<Int>,
    val answer: Int
)

/** مولد تمرین‌های متنوع؛ نوع سؤال با سطح تسلط هر ضرب تغییر می‌کند */
object QuestionFactory {
    fun make(f: Fact, m: Mastery, rnd: Random, easy: Boolean = false): Question {
        val swap = rnd.nextBoolean()
        val a = if (swap) f.b else f.a
        val b = if (swap) f.a else f.b
        val type = if (easy) QType.CHOICE else when (m) {
            Mastery.NEW -> listOf(QType.VISUAL, QType.CHOICE).random(rnd)
            Mastery.LEARNING -> listOf(QType.CHOICE, QType.BLANK, QType.VISUAL).random(rnd)
            Mastery.CONSOLIDATED -> listOf(QType.DIRECT, QType.BLANK, QType.CHOICE, QType.UNKNOWN).random(rnd)
            Mastery.MASTERED -> listOf(QType.DIRECT, QType.UNKNOWN, QType.BLANK, QType.DIRECT).random(rnd)
        }
        val r = a * b
        val answer = when (type) {
            QType.BLANK -> b
            QType.UNKNOWN -> a
            else -> r
        }
        val options = if (type == QType.CHOICE || type == QType.VISUAL) options(r, a, b, rnd) else emptyList()
        return Question(f, a, b, type, options, answer)
    }

    fun direct(f: Fact, rnd: Random): Question {
        val swap = rnd.nextBoolean()
        val a = if (swap) f.b else f.a
        val b = if (swap) f.a else f.b
        return Question(f, a, b, QType.DIRECT, emptyList(), a * b)
    }

    fun choice(f: Fact, rnd: Random): Question = make(f, Mastery.LEARNING, rnd, easy = true)

    /** گزینه‌های غلط «نزدیک به واقعیت» (اشتباهات رایج کودکان) */
    private fun options(r: Int, a: Int, b: Int, rnd: Random): List<Int> {
        val cands = listOf(
            r - a, r + a, r - b, r + b, r + 1, r - 1, r + 10, r - 10,
            (a + 1) * b, (a - 1) * b, a * (b + 1), a * (b - 1)
        ).shuffled(rnd)
        val set = LinkedHashSet<Int>()
        for (c in cands) if (c > 0 && c != r) set.add(c)
        val d = set.take(3).toMutableList()
        while (d.size < 3) {
            val x = rnd.nextInt(2, 82)
            if (x != r && x !in d) d.add(x)
        }
        return (d + r).shuffled(rnd)
    }
}
