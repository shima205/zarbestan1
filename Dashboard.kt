package com.zarbestan.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DashboardScreen(vm: AppVM, nav: Nav) {
    val p = vm.profile
    Column(Modifier.fillMaxSize().background(Zc.Cream)) {
        ScreenHeader("پیشرفت من 📊") { nav.pop() }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            KidCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    ProgressRing(vm.overallPercent(), 110.dp, "${(vm.overallPercent() * 100).toInt().fa()}٪")
                    Spacer(Modifier.width(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("پیشرفت کلی یادگیری", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        Text("سطح ${vm.level.fa()} • ${p.xp.fa()} امتیاز", fontSize = 14.sp)
                        Text("🔥 ${p.streak.fa()} روز پیاپی", fontSize = 14.sp)
                        Text("✅ ${p.totalCorrect.fa()} پاسخ درست از ${p.totalAnswered.fa()}", fontSize = 14.sp)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(vm.masteredCount().fa(), "ضرب مسلط", Zc.Mint, Modifier.weight(1f))
                StatTile(vm.learningCount().fa(), "در حال یادگیری", Zc.Sun, Modifier.weight(1f))
                StatTile(vm.dueCount().fa(), "نیازمند مرور", Zc.Pink, Modifier.weight(1f))
            }
            KidCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("وضعیت جدول‌های ضرب", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    for (n in 1..9) {
                        val (c, _) = tableColor(n)
                        val pct = vm.tablePercent(n)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("جدول ${n.fa()}", Modifier.width(70.dp), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            LinearProgressIndicator(
                                progress = { pct }, color = c, trackColor = Zc.Soft,
                                modifier = Modifier.weight(1f).height(12.dp).clip(RoundedCornerShape(50))
                            )
                            Text("${(pct * 100).toInt().fa()}٪", Modifier.width(52.dp), fontSize = 13.sp, textAlign = TextAlign.End)
                        }
                    }
                }
            }
            KidCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("نقشه‌ی ضرب‌های من 🗺️", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            for (r in 1..9) {
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    for (c in 1..9) {
                                        val m = vm.mastery(Fact(r, c).key)
                                        Box(
                                            Modifier.weight(1f).aspectRatio(1f)
                                                .background(masteryColor(m), RoundedCornerShape(6.dp)),
                                            contentAlignment = Alignment.Center
                                        ) { Text((r * c).fa(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Zc.Ink) }
                                    }
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Mastery.values().forEach { m ->
                            Box(Modifier.size(12.dp).background(masteryColor(m), RoundedCornerShape(4.dp)))
                            Text(m.title, fontSize = 11.sp)
                        }
                    }
                }
            }
            KidCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("نشان‌های من 🏅", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    vm.badges().chunked(4).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { b ->
                                Column(
                                    Modifier.weight(1f).graphicsLayer { alpha = if (b.earned) 1f else 0.3f },
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(b.emoji, fontSize = 34.sp)
                                    Text(b.title, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    }
                    Text("نشان‌های کم‌رنگ هنوز قفل‌اند؛ تمرین کن تا بازشان کنی!", fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun StatTile(value: String, label: String, c: Color, modifier: Modifier) {
    Column(
        modifier.background(c, RoundedCornerShape(20.dp)).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Zc.Ink)
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Zc.Ink, textAlign = TextAlign.Center)
    }
}

@Composable
fun SettingsScreen(vm: AppVM, nav: Nav) {
    val p = vm.profile
    var confirm by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(Zc.Cream)) {
        ScreenHeader("تنظیمات ⚙️") { nav.pop() }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = p.name, onValueChange = { if (it.length <= 14) vm.updateProfile { pr -> pr.copy(name = it) } },
                label = { Text("اسم من") }, singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Text("دوست من", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            avatars.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { a ->
                        KidCard(
                            Modifier.weight(1f).aspectRatio(1f), if (a == p.avatar) Zc.Sun else Color.White,
                            if (a == p.avatar) Zc.SunDark else Zc.Soft, onClick = { vm.updateProfile { it.copy(avatar = a) } }
                        ) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(a, fontSize = 30.sp) } }
                    }
                }
            }
            SettingRow("🔊 صدا", "صدای درست و غلط", p.sound) { v -> vm.updateProfile { it.copy(sound = v) } }
            SettingRow("📳 لرزش", "لرزش ملایم هنگام پاسخ", p.haptic) { v -> vm.updateProfile { it.copy(haptic = v) } }
            SettingRow("🐢 حالت آرام", "زمان بیشتر در بازی‌ها و فشار کمتر برای سرعت", p.relaxed) { v -> vm.updateProfile { it.copy(relaxed = v) } }
            ChunkyButton("پاک‌کردن همه‌ی پیشرفت 🗑️", { confirm = true }, Modifier.fillMaxWidth(), Zc.Red, Zc.RedDark, fontSize = 18.sp)
            Text("ضرب‌ستان • نسخه ۱٫۰", Modifier.fillMaxWidth(), fontSize = 12.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("مطمئنی؟") },
            text = { Text("همه‌ی پیشرفت، امتیازها و نشان‌ها پاک می‌شود و قابل برگشت نیست.") },
            confirmButton = { TextButton(onClick = { vm.resetProgress(); confirm = false }) { Text("بله، پاک کن") } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("نه، ماندم") } }
        )
    }
}

@Composable
private fun SettingRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    KidCard(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                Text(sub, fontSize = 12.sp)
            }
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}
