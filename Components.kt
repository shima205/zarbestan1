package com.zarbestan.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.sin
import kotlin.random.Random

/** دکمه‌ی سه‌بعدی و کودکانه */
@Composable
fun ChunkyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Zc.Purple,
    dark: Color = Zc.PurpleDark,
    textColor: Color = Color.White,
    fontSize: TextUnit = 22.sp,
    enabled: Boolean = true,
    height: Dp = 56.dp
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val shape = RoundedCornerShape(20.dp)
    val c = if (enabled) color else Color(0xFFCFCBDD)
    val d = if (enabled) dark else Color(0xFFB0ABC4)
    Box(
        modifier
            .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
            .padding(bottom = 6.dp)
    ) {
        Box(Modifier.matchParentSize().offset(y = 6.dp).background(d, shape))
        Box(
            Modifier.fillMaxWidth().height(height).offset(y = if (pressed) 6.dp else 0.dp).background(c, shape),
            contentAlignment = Alignment.Center
        ) {
            Text(text, color = textColor, fontSize = fontSize, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun KidCard(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    border: Color = Zc.Soft,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier
            .clip(shape)
            .background(color)
            .border(3.dp, border, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        content = content
    )
}

@Composable
fun Chip(text: String, bg: Color = Zc.Soft, fg: Color = Zc.Ink) {
    Box(Modifier.background(bg, RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 6.dp)) {
        Text(text, color = fg, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
fun RoundIconButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).background(Color.White, CircleShape).border(3.dp, Zc.Soft, CircleShape)
            .clip(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(label, fontSize = 20.sp) }
}

@Composable
fun ScreenHeader(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundIconButton("➡️", onBack)
        Spacer(Modifier.width(12.dp))
        Text(title, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
    }
}

/** متن چپ‌به‌راست (برای عبارت‌های ریاضی در رابط راست‌به‌چپ) */
@Composable
fun LtrText(
    text: String, fontSize: TextUnit = 18.sp, color: Color = Zc.Ink,
    weight: FontWeight = FontWeight.Bold, modifier: Modifier = Modifier
) {
    Text(
        text, modifier = modifier, fontSize = fontSize, color = color, fontWeight = weight,
        textAlign = TextAlign.Center,
        style = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr)
    )
}

enum class Mood { IDLE, CHEER, OOPS }

@Composable
fun Mascot(emoji: String, mood: Mood = Mood.IDLE, size: Dp = 96.dp) {
    val t = rememberInfiniteTransition(label = "mascot")
    val amp = when (mood) { Mood.IDLE -> 6f; Mood.CHEER -> 22f; Mood.OOPS -> 2f }
    val dur = if (mood == Mood.CHEER) 350 else 1200
    val y by t.animateFloat(
        initialValue = 0f, targetValue = -amp,
        animationSpec = infiniteRepeatable(tween(dur, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "y"
    )
    val rot by t.animateFloat(
        initialValue = -4f, targetValue = 4f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "rot"
    )
    Box(
        Modifier.size(size)
            .graphicsLayer { translationY = y; rotationZ = if (mood == Mood.OOPS) rot * 2f else rot / 2f }
            .background(Color.White, CircleShape).border(4.dp, Zc.Soft, CircleShape),
        contentAlignment = Alignment.Center
    ) { Text(emoji, fontSize = (size.value * 0.55f).sp) }
}

@Composable
fun SpeechBubble(text: String, modifier: Modifier = Modifier) {
    Box(modifier.background(Color.White, RoundedCornerShape(22.dp)).border(3.dp, Zc.Soft, RoundedCornerShape(22.dp)).padding(14.dp)) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ProgressRing(progress: Float, diameter: Dp, label: String, color: Color = Zc.Purple) {
    val anim by animateFloatAsState(progress.coerceIn(0f, 1f), tween(900), label = "ring")
    Box(Modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = this.size.minDimension * 0.14f
            val tl = Offset(sw / 2, sw / 2)
            val sz = Size(this.size.width - sw, this.size.height - sw)
            drawArc(Zc.Soft, 0f, 360f, false, topLeft = tl, size = sz, style = Stroke(sw))
            drawArc(color, -90f, 360f * anim, false, topLeft = tl, size = sz, style = Stroke(sw, cap = StrokeCap.Round))
        }
        Text(label, fontSize = (diameter.value * 0.24f).sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
fun DotsArray(rows: Int, cols: Int, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val cell = minOf(size.width / cols, size.height / rows, 38.dp.toPx())
        val ox = (size.width - cell * cols) / 2
        val oy = (size.height - cell * rows) / 2
        for (r in 0 until rows) for (c in 0 until cols) {
            drawCircle(
                if (r % 2 == 0) color else color.copy(alpha = 0.65f), radius = cell * 0.38f,
                center = Offset(ox + c * cell + cell / 2, oy + r * cell + cell / 2)
            )
        }
    }
}

@Composable
fun Star(filled: Boolean, delayMs: Int, size: Dp = 56.dp) {
    val s = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs.toLong())
        s.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    }
    Text(
        if (filled) "⭐" else "☆", fontSize = size.value.sp,
        modifier = Modifier.graphicsLayer { scaleX = s.value; scaleY = s.value }
    )
}

@Composable
fun Confetti() {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) { p.animateTo(1f, tween(3200, easing = LinearEasing)) }
    val parts = remember { List(70) { Triple(Random.nextFloat(), Random.nextFloat() * 0.35f, Random.nextInt(5)) } }
    val colors = listOf(Zc.Pink, Zc.Sun, Zc.Mint, Zc.Sky, Zc.Purple)
    Canvas(Modifier.fillMaxSize()) {
        for ((x, d, ci) in parts) {
            val t = ((p.value - d) / 0.6f).coerceIn(0f, 1f)
            if (t > 0f && t < 1f) {
                drawCircle(colors[ci], radius = 9f, center = Offset(x * size.width + sin(t * 12f + x * 10f) * 30f, t * size.height))
            }
        }
    }
}

/** صفحه‌کلید عددی (همیشه چپ‌به‌راست مثل ماشین‌حساب) */
@Composable
fun NumberPad(onDigit: (Int) -> Unit, onDelete: () -> Unit, onSubmit: () -> Unit, modifier: Modifier = Modifier) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9)).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { d ->
                        ChunkyButton(d.fa(), { onDigit(d) }, Modifier.weight(1f), Zc.Sky, Zc.SkyDark, fontSize = 28.sp, height = 54.dp)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ChunkyButton("⌫", onDelete, Modifier.weight(1f), Zc.Orange, Zc.OrangeDark, fontSize = 26.sp, height = 54.dp)
                ChunkyButton("۰", { onDigit(0) }, Modifier.weight(1f), Zc.Sky, Zc.SkyDark, fontSize = 28.sp, height = 54.dp)
                ChunkyButton("✓", onSubmit, Modifier.weight(1f), Zc.Mint, Zc.MintDark, fontSize = 28.sp, height = 54.dp)
            }
        }
    }
}

/** نمایش معادله با جای خالیِ رنگی. state: ۰ عادی، ۱ درست، ۲ غلط */
@Composable
fun EquationView(q: Question, typed: String, state: Int = 0) {
    val border = when (state) { 1 -> Zc.Mint; 2 -> Zc.Red; else -> Zc.Purple }
    val r = q.a * q.b
    @Composable
    fun tile(text: String, isBlank: Boolean) {
        Box(
            Modifier.width(68.dp).height(84.dp)
                .background(if (isBlank) Color.White else Zc.Soft, RoundedCornerShape(20.dp))
                .border(if (isBlank) 4.dp else 0.dp, if (isBlank) border else Color.Transparent, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) { LtrText(text, 44.sp, if (isBlank) border else Zc.Ink, FontWeight.ExtraBold) }
    }
    @Composable
    fun op(s: String) = LtrText(s, 36.sp, Zc.Purple, FontWeight.ExtraBold, Modifier.padding(horizontal = 6.dp))
    val blank = if (typed.isEmpty()) "؟" else typed.faDigits()
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            when (q.type) {
                QType.BLANK -> { tile(q.a.fa(), false); op("×"); tile(blank, true); op("="); tile(r.fa(), false) }
                QType.UNKNOWN -> { tile(blank, true); op("×"); tile(q.b.fa(), false); op("="); tile(r.fa(), false) }
                else -> { tile(q.a.fa(), false); op("×"); tile(q.b.fa(), false); op("="); tile(blank, true) }
            }
        }
    }
}
