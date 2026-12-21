package com.zarbestan.app

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class Fb(val ok: Boolean, val q: Question, val fast: Boolean)

private val praise = listOf("آفرین! 🎉", "عالی بود! 🌟", "دمت گرم! 💪", "درست گفتی! 👏", "ایول! 🚀", "محشر! 🤩")
private val optColors = listOf(
    Pair(Zc.Sky, Zc.SkyDark), Pair(Zc.Pink, Zc.PinkDark), Pair(Zc.Orange, Zc.OrangeDark), Pair(Zc.Purple, Zc.PurpleDark)
)

@Composable
fun PracticeScreen(vm: AppVM, focus: Int?, nav: Nav) {
    val haptic = LocalHapticFeedback.current
    val queue = remember { mutableStateListOf<Question>().also { it.addAll(vm.buildSession(10, focus)) } }
    var index by remember { mutableIntStateOf(0) }
    var typed by remember { mutableStateOf("") }
    var fb by remember { mutableStateOf<Fb?>(null) }
    var hintShown by remember { mutableStateOf(false) }
    var start by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var correctCount by remember { mutableIntStateOf(0) }
    var wrongCount by remember { mutableIntStateOf(0) }
    var done by remember { mutableStateOf(false) }
    val wrongFacts = remember { mutableStateListOf<Fact>() }

    fun submit(value: Int) {
        if (fb != null) return
        val q = queue[index]
        val ok = value == q.answer
        val t = SystemClock.elapsedRealtime() - start
        vm.record(q.fact, ok, t, hintShown)
        vm.beep(ok)
        if (vm.profile.haptic) haptic.performHapticFeedback(if (ok) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress)
        if (ok) correctCount++ else {
            wrongCount++
            if (q.fact !in wrongFacts) wrongFacts.add(q.fact)
            // ضرب اشتباه، کمی بعد با سؤال ساده‌تر دوباره می‌آید
            queue.add(minOf(index + 3, queue.size), QuestionFactory.choice(q.fact, vm.rnd))
        }
        fb = Fb(ok, q, t <= ReviewEngine.fastMs(vm.profile.relaxed) && !hintShown)
    }

    fun next() {
        fb = null; typed = ""; hintShown = false
        if (index + 1 >= queue.size) {
            done = true
            vm.finishSession(wrongCount == 0)
        } else {
            index++
            start = SystemClock.elapsedRealtime()
        }
    }

    if (done) {
        ResultView(vm, correctCount, correctCount + wrongCount, wrongFacts.toList(), focus, nav)
        return
    }

    Box(Modifier.fillMaxSize().background(Zc.Cream)) {
        val q = queue[index]
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton("✕") { nav.pop() }
                Spacer(Modifier.width(12.dp))
                LinearProgressIndicator(
                    progress = { index.toFloat() / queue.size }, color = Zc.Mint, trackColor = Zc.Soft,
                    modifier = Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(50))
                )
                Spacer(Modifier.width(12.dp))
                Chip("${(index + 1).fa()}/${queue.size.fa()}")
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
            ) {
                when (q.type) {
                    QType.VISUAL -> {
                        Text("همه‌اش چند تاست؟ 🤔", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                        Text("${q.a.fa()} ردیف، هر ردیف ${q.b.fa()} تا", fontSize = 16.sp)
                        Spacer(Modifier.height(8.dp))
                        KidCard(Modifier.fillMaxWidth().height(190.dp).padding(2.dp)) {
                            DotsArray(q.a, q.b, tableColor(maxOf(q.a, q.b)).first, Modifier.fillMaxSize().padding(10.dp))
                        }
                    }
                    else -> {
                        Text(
                            when (q.type) {
                                QType.BLANK, QType.UNKNOWN -> "جای خالی رو پر کن ✏️"
                                QType.CHOICE -> "جواب درست کدومه؟"
                                else -> "جواب چنده؟"
                            }, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.height(16.dp))
                        EquationView(q, typed, when (val f = fb) { null -> 0; else -> if (f.ok) 1 else 2 })
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (hintShown) {
                    KidCard(Modifier.fillMaxWidth(), Color(0xFFFFF1C2), Zc.Sun) {
                        Text("💡 " + FactRepository.hint(q.fact), Modifier.padding(12.dp), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    ChunkyButton("💡 راهنما", { hintShown = true }, Modifier.width(150.dp), Zc.Sun, Zc.SunDark, Zc.Ink, 16.sp, height = 42.dp)
                }
            }
            if (q.type == QType.CHOICE || q.type == QType.VISUAL) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    q.options.chunked(2).forEachIndexed { ri, row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            row.forEachIndexed { ci, opt ->
                                val (c, d) = optColors[ri * 2 + ci]
                                ChunkyButton(opt.fa(), { submit(opt) }, Modifier.weight(1f), c, d, fontSize = 34.sp, height = 70.dp, enabled = fb == null)
                            }
                        }
                    }
                }
            } else {
                NumberPad(
                    onDigit = { dg ->
                        if (fb == null && typed.length < 3) {
                            typed += dg.toString()
                            if (typed.length >= q.answer.toString().length) submit(typed.toInt())
                        }
                    },
                    onDelete = { if (fb == null && typed.isNotEmpty()) typed = typed.dropLast(1) },
                    onSubmit = { if (typed.isNotEmpty()) submit(typed.toInt()) },
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
        fb?.let { f ->
            FeedbackPanel(f, vm.profile.avatar, ::next, Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun FeedbackPanel(fb: Fb, avatar: String, onNext: () -> Unit, modifier: Modifier) {
    val msg = remember(fb) { praise.random() }
    val bg = if (fb.ok) Color(0xFFD9FBEF) else Color(0xFFFFE3EC)
    val fg = if (fb.ok) Zc.MintDark else Zc.RedDark
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(bg).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Mascot(avatar, if (fb.ok) Mood.CHEER else Mood.OOPS, 60.dp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    if (fb.ok) msg else "اشکالی نداره، با هم یاد می‌گیریم! 💪",
                    color = fg, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold
                )
                if (fb.ok && fb.fast) Text("چه سریع! ⚡", color = fg, fontSize = 14.sp)
            }
        }
        if (!fb.ok) {
            val f = fb.q
            LtrText("${f.a.fa()} × ${f.b.fa()} = ${(f.a * f.b).fa()}", 28.sp, fg, FontWeight.ExtraBold, Modifier.fillMaxWidth())
            Text("💡 " + FactRepository.hint(f.fact), fontSize = 14.sp, textAlign = TextAlign.Start)
        }
        ChunkyButton(
            "ادامه", onNext, Modifier.fillMaxWidth(),
            if (fb.ok) Zc.Mint else Zc.Pink, if (fb.ok) Zc.MintDark else Zc.PinkDark
        )
    }
}

@Composable
private fun ResultView(vm: AppVM, correct: Int, total: Int, wrong: List<Fact>, focus: Int?, nav: Nav) {
    val acc = if (total == 0) 0f else correct.toFloat() / total
    val stars = if (acc >= 0.9f) 3 else if (acc >= 0.7f) 2 else 1
    Box(Modifier.fillMaxSize().background(Zc.Cream)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
        ) {
            Mascot(vm.profile.avatar, Mood.CHEER, 120.dp)
            Text(
                if (stars == 3) "فوق‌العاده بودی ${vm.profile.name}! 🏆" else "آفرین ${vm.profile.name}! 👏",
                fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 1..3) Star(i <= stars, i * 350)
            }
            Text("${correct.fa()} جواب درست از ${total.fa()} سؤال", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Chip("+۲۰ امتیاز تکمیل جلسه ✨", Zc.Sun)
            if (wrong.isNotEmpty()) {
                KidCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("برای مرور بیشتر 🔁", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        wrong.forEach { f ->
                            LtrText("${f.a.fa()} × ${f.b.fa()} = ${f.answer.fa()}", 20.sp, Zc.Ink, FontWeight.Bold, Modifier.fillMaxWidth())
                        }
                        Text("این‌ها زودتر دوباره سراغت می‌آیند تا کاملاً یاد بگیری.", fontSize = 13.sp)
                    }
                }
            }
            ChunkyButton("یه دور دیگه 🔄", { nav.pop(); nav.push(Screen.Practice(focus)) }, Modifier.fillMaxWidth(), Zc.Purple, Zc.PurpleDark)
            ChunkyButton("برگرد خونه 🏠", { nav.home() }, Modifier.fillMaxWidth(), Zc.Sky, Zc.SkyDark)
        }
        if (stars >= 2) Confetti()
    }
}
