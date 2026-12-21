package com.zarbestan.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

object Zc {
    val Purple = Color(0xFF6B4EFF); val PurpleDark = Color(0xFF4A31D1)
    val Sun = Color(0xFFFFC93C); val SunDark = Color(0xFFE0A100)
    val Mint = Color(0xFF2ED8A7); val MintDark = Color(0xFF12A883)
    val Pink = Color(0xFFFF6FA5); val PinkDark = Color(0xFFD9487F)
    val Sky = Color(0xFF4DB8FF); val SkyDark = Color(0xFF2A8FDB)
    val Orange = Color(0xFFFF9A3C); val OrangeDark = Color(0xFFD97A1F)
    val Red = Color(0xFFFF5C5C); val RedDark = Color(0xFFD33F3F)
    val Cream = Color(0xFFFFF7E6); val Ink = Color(0xFF2B2350); val Soft = Color(0xFFEDE8FF)
    val Grey = Color(0xFFE6E2F5)

    val tableColors = listOf(
        Pair(Sky, SkyDark), Pair(Pink, PinkDark), Pair(Mint, MintDark),
        Pair(Orange, OrangeDark), Pair(Purple, PurpleDark), Pair(Sun, SunDark),
        Pair(Color(0xFF5CD65C), Color(0xFF3AAE3A)), Pair(Color(0xFFB36BFF), Color(0xFF8B45D6)),
        Pair(Red, RedDark)
    )
}

fun tableColor(n: Int): Pair<Color, Color> = Zc.tableColors[(n - 1).coerceIn(0, 8)]

fun masteryColor(m: Mastery): Color = when (m) {
    Mastery.NEW -> Zc.Grey
    Mastery.LEARNING -> Zc.Sun
    Mastery.CONSOLIDATED -> Zc.Sky
    Mastery.MASTERED -> Zc.Mint
}

@Composable
fun ZarbTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Zc.Purple, secondary = Zc.Sun, background = Zc.Cream,
            surface = Color.White, onSurface = Zc.Ink, onBackground = Zc.Ink
        )
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(modifier = Modifier.fillMaxSize(), color = Zc.Cream, contentColor = Zc.Ink, content = content)
        }
    }
}
