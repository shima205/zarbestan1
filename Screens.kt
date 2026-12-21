package com.zarbestan.app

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

sealed class Screen {
    object Onboarding : Screen()
    object Home : Screen()
    object Learn : Screen()
    data class Lesson(val table: Int) : Screen()
    data class Practice(val table: Int?, val id: Long = System.nanoTime()) : Screen()
    object Games : Screen()
    object Speed : Screen()
    object Memory : Screen()
    object Balloon : Screen()
    object Dashboard : Screen()
    object Settings : Screen()
}

class Nav(val stack: SnapshotStateList<Screen>) {
    fun push(s: Screen) { stack.add(s) }
    fun pop() { if (stack.size > 1) stack.removeAt(stack.lastIndex) }
    fun home() { stack.clear(); stack.add(Screen.Home) }
}

val avatars = listOf("🦊", "🐼", "🐯", "🦁", "🐸", "🐵", "🦄", "🐙")

// ------------------------------------------------------------------ خوش‌آمدگویی
@Composable
fun OnboardingScreen(vm: AppVM, nav: Nav) {
    var name by remember { mutableStateOf("") }
    var avatar by remember { mutableStateOf("🦊") }
    Column(
        Modifier.fillMaxSize().background(Zc.Cream).verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Mascot(avatar, Mood.CHEER, 130.dp)
        Text("به ضرب‌ستان خوش اومدی! 🎉", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
        Text("اینجا جدول ضرب رو با بازی و تمرین یاد می‌گیری.", fontSize = 16.sp, textAlign = TextAlign.Center)
        Text("دوستت رو انتخاب کن:", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        avatars.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { a ->
                    KidCard(
                        Modifier.size(64.dp), if (a == avatar) Zc.Sun else Color.White,
                        if (a == avatar) Zc.SunDark else Zc.Soft, onClick = { avatar = a }
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(a, fontSize = 32.sp) }
                    }
                }
            }
        }
        OutlinedTextField(
            value = name, onValueChange = { if (it.length <= 14) name = it },
            label = { Text("اسمت چیه؟") }, singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        ChunkyButton(
            "بزن بریم! 🚀", {
                vm.updateProfile { it.copy(name = name.trim(), avatar = avatar, onboarded = true) }
                nav.home()
            },
            Modifier.fillMaxWidth(), Zc.Mint, Zc.MintDark, enabled = name.isNotBlank()
        )
    }
}

// ------------------------------------------------------------------ خانه
@Composable
fun HomeScreen(vm: AppVM, nav: Nav) {
    val p = vm.profile
    val due = vm.dueCount()
    val fresh = vm.newCount()
    val msg = when {
        p.totalAnswered == 0 -> "بیا اولین تمرینمون رو شروع کنیم!"
        due > 0 -> "${due.fa()} ضرب منتظر مروره. بریم سراغشون؟"
        else -> "امروز همه‌چی مرتبه! یه بازی کنیم؟ 🎮"
    }
    Column(
        Modifier.fillMaxSize().background(Zc.Cream).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Mascot(p.avatar, size = 56.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("سلام ${p.name}!", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Text("سطح ${vm.level.fa()} • ${vm.xpInLevel.fa()} از ۱۰۰", fontSize = 13.sp)
                LinearProgressIndicator(
                    progress = { vm.xpInLevel / 100f }, color = Zc.Purple, trackColor = Zc.Soft,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(8.dp).clip(RoundedCornerShape(50))
                )
            }
            Spacer(Modifier.width(8.dp))
            Chip("🔥 ${p.streak.fa()}", Zc.Sun, Zc.Ink)
            Spacer(Modifier.width(8.dp))
            RoundIconButton("⚙️") { nav.push(Screen.Settings) }
        }

        SpeechBubble(msg, Modifier.fillMaxWidth())

        KidCard(Modifier.fillMaxWidth(), Zc.Purple, Zc.PurpleDark) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("تمرین پیشنهادی امروز ✨", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                Text("حدود ۵ دقیقه • ۱۰ سؤال ترکیبی", fontSize = 14.sp, color = Color.White)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("🔁 ${due.fa()} مرور", Color.White, Zc.PurpleDark)
                    Chip("🌱 ${fresh.fa()} ضرب جدید", Color.White, Zc.PurpleDark)
                }
                ChunkyButton("شروع تمرین 🚀", { nav.push(Screen.Practice(null)) }, Modifier.fillMaxWidth(), Zc.Sun, Zc.SunDark, Zc.Ink)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MenuTile("📚", "یادگیری جدول‌ها", Zc.Sky, Zc.SkyDark, Modifier.weight(1f)) { nav.push(Screen.Learn) }
            MenuTile("🎮", "بازی‌ها", Zc.Pink, Zc.PinkDark, Modifier.weight(1f)) { nav.push(Screen.Games) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MenuTile("📊", "پیشرفت من", Zc.Mint, Zc.MintDark, Modifier.weight(1f)) { nav.push(Screen.Dashboard) }
            MenuTile("⚡", "مسابقه سریع", Zc.Orange, Zc.OrangeDark, Modifier.weight(1f)) { nav.push(Screen.Speed) }
        }
    }
}

@Composable
private fun MenuTile(emoji: String, title: String, c: Color, d: Color, modifier: Modifier, onClick: () -> Unit) {
    KidCard(modifier.height(130.dp), c, d, onClick) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(emoji, fontSize = 44.sp)
            Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

// ------------------------------------------------------------------ مسیر یادگیری
@Composable
fun LearnScreen(vm: AppVM, nav: Nav) {
    val rec = ReviewEngine.currentTable(vm.progress)
    Column(Modifier.fillMaxSize().background(Zc.Cream)) {
        ScreenHeader("یادگیری جدول‌ها 📚") { nav.pop() }
        Text(
            "از ساده به سخت پیش برو. جدول ✨ پیشنهادیِ توست!",
            Modifier.padding(horizontal = 16.dp), fontSize = 15.sp
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(2), modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(FactRepository.learningOrder) { n ->
                val (c, d) = tableColor(n)
                val pct = vm.tablePercent(n)
                KidCard(Modifier.fillMaxWidth().height(150.dp), Color.White, c, { nav.push(Screen.Lesson(n)) }) {
                    Column(
                        Modifier.fillMaxSize().padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(n.fa(), fontSize = 52.sp, fontWeight = FontWeight.ExtraBold, color = d)
                            if (n == rec) { Spacer(Modifier.width(6.dp)); Chip("✨", Zc.Sun) }
                        }
                        Text("جدول ضرب ${n.fa()}", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        LinearProgressIndicator(
                            progress = { pct }, color = c, trackColor = Zc.Soft,
                            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50))
                        )
                        Text("${(pct * 100).toInt().fa()}٪", fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ درس یک جدول
@Composable
fun LessonScreen(vm: AppVM, n: Int, nav: Nav) {
    val (c, d) = tableColor(n)
    var k by remember { mutableIntStateOf(3) }
    Column(Modifier.fillMaxSize().background(Zc.Cream)) {
        ScreenHeader("جدول ضرب ${n.fa()}") { nav.pop() }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            KidCard(Modifier.fillMaxWidth(), Color.White, c) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("۱) ببین و بشمار 👀", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    Text("${k.fa()} گروه ${n.fa()}تایی", fontSize = 16.sp)
                    DotsArray(k, n, c, Modifier.fillMaxWidth().height(190.dp))
                    LtrText((1..k).joinToString(" + ") { n.fa() } + " = " + (n * k).fa(), 16.sp)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ChunkyButton("−", { if (k > 1) k-- }, Modifier.width(70.dp), Zc.Orange, Zc.OrangeDark, height = 48.dp)
                        LtrText("${n.fa()} × ${k.fa()} = ${(n * k).fa()}", 26.sp, d, FontWeight.ExtraBold, Modifier.width(150.dp))
                        ChunkyButton("+", { if (k < 9) k++ }, Modifier.width(70.dp), Zc.Mint, Zc.MintDark, height = 48.dp)
                    }
                }
            }
            KidCard(Modifier.fillMaxWidth(), Color.White, c) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("۲) جدول ${n.fa()} 📋", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    for (i in 1..9) {
                        val f = Fact(n, i)
                        Row(
                            Modifier.fillMaxWidth().background(if (i % 2 == 0) Zc.Soft else Color.White, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LtrText("${n.fa()} × ${i.fa()} = ${f.answer.fa()}", 22.sp, Zc.Ink, FontWeight.ExtraBold, Modifier.weight(1f))
                            Text(vm.mastery(f.key).emoji, fontSize = 20.sp)
                        }
                    }
                }
            }
            val ex = if (n < 9) Pair(n, n + 1) else Pair(9, 8)
            KidCard(Modifier.fillMaxWidth(), Color(0xFFFFF1C2), Zc.Sun) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("💡 ترفند جدول ${n.fa()}", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    Text(FactRepository.tableTip(n), fontSize = 16.sp)
                    if (n > 1) Text(
                        "🔁 ${ex.first.fa()} × ${ex.second.fa()} همان ${ex.second.fa()} × ${ex.first.fa()} است! پس نصف کار را از قبل بلدی.",
                        fontSize = 14.sp
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        ChunkyButton(
            "تمرین جدول ${n.fa()} 🚀", { nav.push(Screen.Practice(n)) },
            Modifier.fillMaxWidth().padding(16.dp), c, d
        )
    }
}
