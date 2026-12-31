package com.madder.game

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import madder.lab

/** "#rrggbb" */
fun colorOf(hex: String): Color {
    if (hex.length < 7) return Color(0.5f, 0.5f, 0.5f)
    return Color(hex.substring(1, 3).toInt(16), hex.substring(3, 5).toInt(16), hex.substring(5, 7).toInt(16))
}

/** The colors a screen is drawn in. Dark backgrounds get light ink. */
class MadTheme(val bg: Color, val ink: Color, val sub: Color, val line: Color, val dark: Boolean, val bgHex: String) {
    companion object {
        fun from(hex: String): MadTheme {
            val dark = lab(hex)[0] < 0.6
            if (hex == "#c9c9c9") return MadTheme(colorOf(hex), colorOf("#161616"), colorOf("#454545"), colorOf("#8f8f8f"), false, hex)
            return MadTheme(colorOf(hex), if (dark) Color.White else colorOf("#161616"), colorOf(if (dark) "#dcdcdc" else "#454545"), colorOf(if (dark) "#a2a2a2" else "#777777"), dark, hex)
        }
    }
}

val LocalMad = compositionLocalOf { MadTheme.from("#c9c9c9") }

/** Familjen Grotesk, the web game's typeface. */
val Grotesk = FontFamily(
    Font(R.font.familjen_grotesk_regular, FontWeight.Normal),
    Font(R.font.familjen_grotesk_medium, FontWeight.Medium),
    Font(R.font.familjen_grotesk_semibold, FontWeight.SemiBold),
    Font(R.font.familjen_grotesk_bold, FontWeight.Bold),
)

fun mad(size: Float, weight: FontWeight = FontWeight.Normal, color: Color = Color.Unspecified, tracking: Float = 0f): TextStyle =
    TextStyle(fontFamily = Grotesk, fontSize = size.sp, fontWeight = weight, color = color, letterSpacing = TextUnit(tracking, androidx.compose.ui.unit.TextUnitType.Sp))
