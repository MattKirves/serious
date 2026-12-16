package com.tapserious.todos.game

import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

private val PT = Locale.forLanguageTag("pt-PT")
private val suffixes = listOf("", "K", "M", "MM", "B", "MB", "T")

/** Números compactos no formato português: 950 · 1,2K · 34,5M · 1,2MM (mil milhões). */
fun Double.compact(): String {
    if (!isFinite()) return "∞"
    val v = abs(this)
    if (v < 1000) return String.format(PT, if (v < 10 && v != floor(v)) "%.1f" else "%.0f", this)
    var x = v
    var i = 0
    while (x >= 1000 && i < suffixes.lastIndex) { x /= 1000; i++ }
    val txt = if (x >= 100) String.format(PT, "%.0f", floor(x)) else String.format(PT, "%.1f", floor(x * 10) / 10)
    return (if (this < 0) "-" else "") + txt + suffixes[i]
}

fun Double.euros(): String = compact() + " €"

fun Long.grouped(): String = String.format(PT, "%,d", this)
fun Int.grouped(): String = toLong().grouped()

fun Double.duration(): String {
    val s = this.toLong()
    val h = s / 3600
    val m = (s % 3600) / 60
    return when {
        h > 0 -> "${h} h ${m} min"
        m > 0 -> "${m} min"
        else -> "${s} s"
    }
}
