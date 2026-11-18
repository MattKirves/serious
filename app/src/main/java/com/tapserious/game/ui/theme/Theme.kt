package com.tapserious.game.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.tapserious.game.R

/** Paleta da imagem de referência: laranja, castanho, azul-marinho, branco. */
object Palette {
    val Orange = Color(0xFFF28C28)
    val OrangeDeep = Color(0xFFD9661A)
    val OrangeLight = Color(0xFFFFB55C)
    val Brown = Color(0xFF7A4A21)
    val BrownDark = Color(0xFF4A2A10)
    val Wood = Color(0xFFC98A45)
    val WoodLight = Color(0xFFE2A866)
    val WoodDark = Color(0xFF8E5527)
    val Navy = Color(0xFF14213D)
    val NavyLight = Color(0xFF243B6B)
    val Ink = Color(0xFF0E0E0E)
    val Paper = Color(0xFFFFFBF2)
    val Caption = Color(0xFFFFF1A8)
    val Yellow = Color(0xFFFFD23F)
    val Red = Color(0xFFE63946)
    val Cyan = Color(0xFF7FDBFF)
}

val Bangers = FontFamily(Font(R.font.bangers))

@Composable
fun TapSeriousTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Palette.Orange,
            secondary = Palette.Yellow,
            background = Palette.Navy,
            surface = Palette.Navy,
            onPrimary = Palette.Ink,
            onBackground = Palette.Paper,
            onSurface = Palette.Paper,
        ),
        content = content,
    )
}
