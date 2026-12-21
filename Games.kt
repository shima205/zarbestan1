package com.zarbestan.app

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ------------------------------------------------------------------ منوی بازی‌ها
@Composable
fun GamesScreen(vm: AppVM, nav: Nav) {
    val p = vm.profile
    Column(Modifier.fillMaxSize().background(Zc.Cream)) {
        ScreenHeader("بازی‌ها 🎮") { nav.pop() }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            GameCard("⚡", "مسابقه سریع", "در یک دقیقه چند ضرب جواب می‌دی؟", "رکورد: ${p.speedBest.fa()}", Zc.Orange, Zc.OrangeDark) { nav.push(Screen.Speed) }
            GameCard("🎈", "بادکنک‌ترکان", "بادکنک درست رو قبل از فرار بترکون!", "رکورد: ${p.balloonBest.fa()}", Zc.Pink, Zc.PinkDark) { nav.push(Screen.Balloon) }
            GameCard("🧠", "حافظه‌ی ضرب", "هر ضرب رو پیدا کن و به جوابش وصل کن.", "برد: ${p.memoryWins.fa()}", Zc.Sky, Zc.SkyDark) { nav.push(Screen.Memory) }
        }
    }
}

@Composable
private fun GameCard(emoji: String, title: String, sub: String, record: String, c: Color, d: Color, onClick: () -> Unit) {
    KidCard(Modifier.fillMaxWidth(), c, d, onClick) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 52.sp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text(sub, color = Color.White, fontSize = 14.sp)
                Chip(record, Color.White, d)
            }
        }
    }
}

@Composable
private fun GameOver(vm: AppVM, title: String, line: String, again: () -> Unit, nav: Nav, stars: Int = 0) {
    Box(Modifier.fillMaxSize().background(Zc.Cream)) {
        Column(
            Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
        ) {
            Mascot(vm.profile.avatar, Mood.CHEER, 120.dp)
            Text(title, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            if (stars > 0) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { for (i in 1..3) Star(i <= stars, i * 350) }
            Text(line, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            ChunkyButton("دوباره 🔄", again, Modifier.fillMaxWidth(), Zc.Purple, Zc.PurpleDark)
            ChunkyButton("بازی‌ها 🎮", { nav.pop() }, Modifier.fillMaxWidth(), Zc.Sky, Zc.SkyDark)
        }
        Confetti()
    }
}

// ------------------------------------------------------------------ مسابقه سریع
@Composable
fun SpeedScreen(vm: AppVM, nav: Nav) {
    val total = if (vm.profile.relaxed) 90 else 60
    val haptic = LocalHapticFeedback.current
    var phase by remember { mutableIntStateOf(0) } // ۰ آماده، ۱ در حال بازی، ۲ پایان
    var timeLeft by remember { mutableIntStateOf(total) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var q by remember { mutableStateOf(vm.speedQuestion()) }
    var typed by remember { mutableStateOf("") }
    var flash by remember { mutableIntStateOf(0) }
    var qStart by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    LaunchedEffect(phase) {
        if (phase == 1) {
            timeLeft = total
            while (timeLeft > 0) { delay(1000); timeLeft-- }
            phase = 2
            vm.finishSpeed(score)
        }
    }
    LaunchedEffect(flash) { if (flash != 0) { delay(350); flash = 0 } }

    fun submit(v: Int) {
        val ok = v == q.answer
        vm.record(q.fact, ok, SystemClock.elapsedRealtime() - qStart, false)
        vm.beep(ok)
        if (!ok && vm.profile.haptic) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (ok) { score++; combo++ } else combo = 0
        flash = if (ok) 1 else 2
        typed = ""
        q = vm.speedQuestion()
        qStart = SystemClock.elapsedRealtime()
    }

    when (phase) {
        0 -> Column(
            Modifier.fillMaxSize().background(Zc.Cream).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
        ) {
            Mascot("⚡", Mood.CHEER, 120.dp)
            Text("مسابقه سریع", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
            Text("در ${total.fa()} ثانیه تا می‌توانی ضرب حل کن!\nجواب غلط امتیاز نمی‌دهد، پس دقیق و تند.", textAlign = TextAlign.Center, fontSize = 16.sp)
            Text("رکورد تو: ${vm.profile.speedBest.fa()}", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            ChunkyButton("شروع! 🚦", { phase = 1; qStart = SystemClock.elapsedRealtime() }, Modifier.fillMaxWidth(), Zc.Orange, Zc.OrangeDark)
            ChunkyButton("بازگشت", { nav.pop() }, Modifier.fillMaxWidth(), Zc.Sky, Zc.SkyDark)
        }
        1 -> Column(Modifier.fillMaxSize().background(Zc.Cream)) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoundIconButton("✕") { phase = 0 }
                Chip("⏳ ${timeLeft.fa()}", Zc.Sky, Color.White)
                Chip("⭐ ${score.fa()}", Zc.Sun)
                if (combo >= 3) Chip("🔥 ${combo.fa()}", Zc.Orange, Color.White)
            }
            LinearProgressIndicator(
                progress = { timeLeft / total.toFloat() }, color = Zc.Orange, trackColor = Zc.Soft,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(12.dp).clip(RoundedCornerShape(50))
            )
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                EquationView(q, typed, flash)
            }
            NumberPad(
                onDigit = { dg ->
                    if (typed.length < 3) {
                        typed += dg.toString()
                        if (typed.length >= q.answer.toString().length) submit(typed.toInt())
                    }
                },
                onDelete = { typed = typed.dropLast(1) },
                onSubmit = { if (typed.isNotEmpty()) submit(typed.toInt()) },
                modifier = Modifier.padding(16.dp)
            )
        }
        else -> GameOver(
            vm, if (score >= vm.profile.speedBest && score > 0) "رکورد جدید! 🏆" else "وقت تمام شد! ⏰",
            "${score.fa()} ضرب درست حل کردی\nرکورد تو: ${vm.profile.speedBest.fa()}",
            { phase = 0 }, nav
        )
    }
}

// ------------------------------------------------------------------ حافظه
private data class MCard(val pair: Int, val text: String)

@Composable
fun MemoryScreen(vm: AppVM, nav: Nav) {
    var round by remember { mutableIntStateOf(0) }
    val cards = remember(round) {
        val used = HashSet<Int>()
        val facts = FactRepository.uniquePairs.filter { it.a >= 2 }.shuffled(vm.rnd).filter { used.add(it.answer) }.take(6)
        facts.mapIndexed { i, f -> listOf(MCard(i, "${f.a.fa()}×${f.b.fa()}"), MCard(i, f.answer.fa())) }
            .flatten().shuffled(vm.rnd)
    }
    val up = remember(round) { mutableStateListOf<Boolean>().also { l -> repeat(12) { l.add(false) } } }
    val matched = remember(round) { mutableStateListOf<Boolean>().also { l -> repeat(12) { l.add(false) } } }
    var first by remember(round) { mutableStateOf<Int?>(null) }
    var lock by remember(round) { mutableStateOf(false) }
    var moves by remember(round) { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val won = matched.all { it }
    LaunchedEffect(won, round) { if (won) vm.memoryWin() }

    fun tap(i: Int) {
        if (lock || up[i] || matched[i]) return
        up[i] = true
        val f = first
        if (f == null) {
            first = i
        } else {
            moves++
            first = null
            if (cards[f].pair == cards[i].pair) {
                matched[f] = true; matched[i] = true
                vm.beep(true)
            } else {
                lock = true
                vm.beep(false)
                scope.launch { delay(850); up[f] = false; up[i] = false; lock = false }
            }
        }
    }

    if (won) {
        val stars = if (moves <= 10) 3 else if (moves <= 14) 2 else 1
        GameOver(vm, "حافظه‌ات عالیه! 🧠", "${moves.fa()} حرکت", { round++ }, nav, stars)
        return
    }
    Column(Modifier.fillMaxSize().background(Zc.Cream)) {
        ScreenHeader("حافظه‌ی ضرب 🧠") { nav.pop() }
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("حرکت: ${moves.fa()}", Zc.Sky, Color.White)
            Chip("جفت‌ها: ${(matched.count { it } / 2).fa()}/۶", Zc.Mint, Color.White)
        }
        Text("ضرب را به جوابش وصل کن!", Modifier.padding(16.dp), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (r in 0 until 4) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (c in 0 until 3) {
                        val i = r * 3 + c
                        FlipCard(up[i] || matched[i], matched[i], cards[i].text, Modifier.weight(1f).aspectRatio(1.1f)) { tap(i) }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlipCard(faceUp: Boolean, matched: Boolean, text: String, modifier: Modifier, onClick: () -> Unit) {
    val rot by animateFloatAsState(if (faceUp) 180f else 0f, tween(350), label = "flip")
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier.graphicsLayer { rotationY = rot; cameraDistance = 14f * density }
            .clip(shape)
            .background(if (rot > 90f) (if (matched) Zc.Mint else Color.White) else Zc.Purple)
            .border(3.dp, if (rot > 90f) (if (matched) Zc.MintDark else Zc.Soft) else Zc.PurpleDark, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (rot > 90f) {
            LtrText(text, 26.sp, if (matched) Color.White else Zc.Ink, FontWeight.ExtraBold, Modifier.graphicsLayer { rotationY = 180f })
        } else {
            Text("؟", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

// ------------------------------------------------------------------ بادکنک‌ترکان
@Composable
fun BalloonScreen(vm: AppVM, nav: Nav) {
    val rounds = 10
    val haptic = LocalHapticFeedback.current
    var game by remember { mutableIntStateOf(0) }
    var round by remember(game) { mutableIntStateOf(0) }
    var lives by remember(game) { mutableIntStateOf(3) }
    var score by remember(game) { mutableIntStateOf(0) }
    var over by remember(game) { mutableStateOf(false) }
    var q by remember(game) { mutableStateOf(vm.balloonQuestion()) }
    var popped by remember(game) { mutableIntStateOf(-1) }
    var resolved by remember(game) { mutableStateOf(false) }
    val wrong = remember(game) { mutableStateListOf<Int>() }
    val prog = remember(game) { Animatable(0f) }
    val dur = if (vm.profile.relaxed) 11000 else 8000
    val scope = rememberCoroutineScope()

    fun end() { over = true; vm.finishBalloon(score) }
    fun advance() {
        if (round + 1 >= rounds) end() else { q = vm.balloonQuestion(); round++ }
    }

    LaunchedEffect(game, round, over) {
        if (over) return@LaunchedEffect
        resolved = false; popped = -1; wrong.clear()
        prog.snapTo(0f)
        prog.animateTo(1f, tween(dur, easing = LinearEasing))
        if (!resolved) {
            resolved = true
            vm.record(q.fact, false, dur.toLong(), false)
            vm.beep(false)
            lives--
            if (lives <= 0) end() else advance()
        }
    }

    if (over) {
        GameOver(vm, "بازی تمام شد! 🎈", "${score.fa()} بادکنک درست ترکاندی\nرکورد تو: ${vm.profile.balloonBest.fa()}", { game++ }, nav)
        return
    }

    val balloonColors = listOf(Zc.Pink, Zc.Sky, Zc.Sun, Zc.Mint)
    Column(Modifier.fillMaxSize().background(Color(0xFFE7F6FF))) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RoundIconButton("✕") { nav.pop() }
            Chip("⭐ ${score.fa()}", Zc.Sun)
            Chip(("❤️".repeat(lives)).ifEmpty { "💔" }, Color.White)
            Chip("${(round + 1).fa()}/${rounds.fa()}", Zc.Soft)
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            LtrText("${q.a.fa()} × ${q.b.fa()} = ؟", 44.sp, Zc.Ink, FontWeight.ExtraBold)
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp)) {
            val laneW = maxWidth / 4
            val travel = maxHeight - 100.dp
            q.options.forEachIndexed { i, opt ->
                val isPopped = popped == i
                val isWrong = i in wrong
                Box(
                    Modifier
                        .offset { IntOffset((laneW * i + (laneW - 70.dp) / 2).roundToPx(), (travel * (1f - prog.value)).roundToPx()) }
                        .size(70.dp, 100.dp)
                        .graphicsLayer { alpha = if (isWrong) 0.35f else 1f }
                        .clickable(enabled = !isPopped && !isWrong && !resolved) {
                            if (opt == q.answer) {
                                resolved = true; popped = i; score++
                                vm.record(q.fact, true, (prog.value * dur).toLong(), false)
                                vm.beep(true)
                                scope.launch { delay(650); advance() }
                            } else {
                                wrong.add(i); lives--
                                vm.record(q.fact, false, (prog.value * dur).toLong(), false)
                                vm.beep(false)
                                if (vm.profile.haptic) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (lives <= 0) { resolved = true; end() }
                            }
                        },
                    contentAlignment = Alignment.TopCenter
                ) {
                    if (isPopped) {
                        Text("💥", fontSize = 52.sp)
                    } else {
                        val col = balloonColors[i % 4]
                        Canvas(Modifier.fillMaxSize()) {
                            drawLine(Color(0xFF8A84A8), Offset(size.width / 2, size.height * 0.72f), Offset(size.width / 2, size.height), strokeWidth = 3f)
                            drawOval(col, Offset.Zero, Size(size.width, size.height * 0.74f))
                        }
                        Box(Modifier.size(70.dp, 74.dp), contentAlignment = Alignment.Center) {
                            Text(opt.fa(), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}
