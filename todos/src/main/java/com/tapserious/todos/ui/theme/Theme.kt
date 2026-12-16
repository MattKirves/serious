package com.tapserious.todos.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.tapserious.todos.R

/** Paleta do cartaz "EU TENHO TODOS!": azul-marinho, azul elétrico, amarelo, ciano, vermelho. */
object Palette {
    val Navy = Color(0xFF0F1F4D)
    val NavyDeep = Color(0xFF0A1433)
    val NavyLight = Color(0xFF16296A)
    val Blue = Color(0xFF1E4BB8)
    val BlueLight = Color(0xFF2F63D9)
    val Yellow = Color(0xFFFFD21F)
    val YellowLight = Color(0xFFFFF3B0)
    val Gold = Color(0xFFF2B705)
    val Cyan = Color(0xFF7DF9FF)
    val Red = Color(0xFFE63323)
    val RedLight = Color(0xFFFF5A4A)
    val Green = Color(0xFF2BD96B)
    val Ink = Color(0xFF0E0E0E)
    val Paper = Color(0xFFFFFBF2)
    val Caption = Color(0xFFFFF1A8)
    val Steel = Color(0xFF9FB2E8)
    val Concrete = Color(0xFFB9B3A6)
    val Locked = Color(0xFF1A2650)
}

val Bangers = FontFamily(Font(R.font.bangers))

@Composable
fun TodosTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Palette.Yellow,
            secondary = Palette.Cyan,
            background = Palette.Navy,
            surface = Palette.Navy,
            onPrimary = Palette.Ink,
            onBackground = Palette.Paper,
            onSurface = Palette.Paper,
        ),
        content = content,
    )
}
