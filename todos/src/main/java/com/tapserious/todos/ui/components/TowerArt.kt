package com.tapserious.todos.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.tapserious.todos.ui.theme.Palette
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

private const val SEGMENTS = 8

/**
 * Desenha a torre de telecomunicações em construção.
 * [progress] 0..1: fundação (0–0,2), mastro (0,2–0,6), antenas (0,6–0,85), energia (0,85–1).
 * A planta completa aparece sempre a tracejado ciano; o que já está feito aparece a amarelo.
 * [kick] (0..1) faz a torre vibrar após um toque; [time] em segundos anima a luz e os raios.
 */
fun DrawScope.drawTower(progress: Float, kick: Float, time: Float, frenzy: Boolean) {
    val w = size.width
    val h = size.height
    val ink = (min(w, h) * 0.012f).coerceAtLeast(3f)
    val cx = w / 2f + sin(time * 60f) * kick * w * 0.006f
    val groundY = h * 0.90f
    val baseY = h * 0.84f
    val topY = h * 0.12f
    val baseHalf = min(w * 0.19f, h * 0.15f)
    val topHalf = baseHalf * 0.18f

    // Chão
    drawRect(Palette.NavyDeep, Offset(0f, groundY), Size(w, h - groundY))
    drawLine(Palette.Ink, Offset(0f, groundY), Offset(w, groundY), strokeWidth = ink)

    fun legX(t: Float, side: Int) = cx + side * (baseHalf + (topHalf - baseHalf) * t)
    fun yAt(t: Float) = baseY + (topY - baseY) * t

    val built = lerp(Palette.Yellow, Palette.YellowLight, if (frenzy) 0.5f else 0f)
    val ghost = Palette.Cyan.copy(alpha = 0.35f)
    val dash = PathEffect.dashPathEffect(floatArrayOf(ink * 2.5f, ink * 2f))

    // ---------------------------------------------------------------- planta (tracejado)
    run {
        val p = latticePath(::legX, ::yAt, 0f, 1f)
        drawPath(p, ghost, style = Stroke(width = ink * 0.6f, pathEffect = dash))
        antennas(cx, yAt(1f), topHalf, h).forEach { r ->
            drawRect(ghost, r.first, r.second, style = Stroke(width = ink * 0.6f, pathEffect = dash))
        }
        drawRect(ghost, Offset(cx - baseHalf * 1.25f, baseY), Size(baseHalf * 2.5f, groundY - baseY), style = Stroke(width = ink * 0.6f, pathEffect = dash))
    }

    // ---------------------------------------------------------------- fundação
    val fFound = (progress / 0.20f).coerceIn(0f, 1f)
    if (fFound > 0f) {
        val fw = baseHalf * 2.5f
        val fh = (groundY - baseY) * fFound
        val tl = Offset(cx - fw / 2f, groundY - fh)
        drawRect(Palette.Ink, tl - Offset(ink / 2, ink / 2), Size(fw + ink, fh + ink))
        drawRect(Palette.Concrete, tl, Size(fw, fh))
        // armaduras a espreitar enquanto não fica completa
        if (fFound < 1f) {
            repeat(5) { i ->
                val x = tl.x + fw * (0.15f + i * 0.175f)
                drawLine(Palette.RedLight, Offset(x, tl.y), Offset(x, tl.y - h * 0.03f), strokeWidth = ink * 0.5f)
            }
        }
    }

    // ---------------------------------------------------------------- mastro
    val fMast = ((progress - 0.20f) / 0.40f).coerceIn(0f, 1f)
    if (fMast > 0f) {
        val p = latticePath(::legX, ::yAt, 0f, fMast)
        drawPath(p, Palette.Ink, style = Stroke(width = ink * 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(p, built, style = Stroke(width = ink * 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    // ---------------------------------------------------------------- antenas
    val fAnt = ((progress - 0.60f) / 0.25f).coerceIn(0f, 1f)
    if (fAnt > 0f) {
        val panels = antennas(cx, yAt(1f), topHalf, h)
        val shown = (fAnt * panels.size).toInt().coerceAtMost(panels.size)
        val partial = fAnt * panels.size - shown
        panels.forEachIndexed { i, (tl, sz) ->
            val a = when {
                i < shown -> 1f
                i == shown -> partial
                else -> 0f
            }
            if (a <= 0f) return@forEachIndexed
            val s = Size(sz.width, sz.height * a)
            drawRoundRect(Palette.Ink, tl - Offset(ink * 0.6f, ink * 0.6f), Size(s.width + ink * 1.2f, s.height + ink * 1.2f), CornerRadius(ink))
            drawRoundRect(Palette.Paper, tl, s, CornerRadius(ink * 0.6f))
            drawLine(Palette.Steel, Offset(tl.x + s.width / 2, tl.y + ink), Offset(tl.x + s.width / 2, tl.y + s.height - ink), strokeWidth = ink * 0.4f)
        }
        // Parabólica (micro-ondas) a meio do mastro
        if (fAnt > 0.5f) {
            val dy = yAt(0.62f)
            val dx = legX(0.62f, -1) - baseHalf * 0.22f
            val r = baseHalf * 0.26f
            drawCircle(Palette.Ink, r + ink * 0.7f, Offset(dx, dy))
            drawCircle(Palette.Paper, r, Offset(dx, dy))
            drawCircle(Palette.Steel, r * 0.35f, Offset(dx, dy))
        }
    }

    // ---------------------------------------------------------------- energia
    val fPow = ((progress - 0.85f) / 0.15f).coerceIn(0f, 1f)
    // Armário técnico
    if (fPow > 0f) {
        val bw = baseHalf * 0.7f
        val bh = (groundY - baseY) * 2.4f
        val tl = Offset(cx + baseHalf * 1.45f, groundY - bh)
        drawRect(Palette.Ink, tl - Offset(ink / 2, ink / 2), Size(bw + ink, bh + ink))
        drawRect(Palette.Steel, tl, Size(bw, bh))
        drawRect(if (fPow > 0.5f) Palette.Green else Palette.RedLight, tl + Offset(bw * 0.2f, bh * 0.2f), Size(bw * 0.18f, bw * 0.18f))
        // Cabo a subir pela torre
        val cable = Path().apply {
            moveTo(tl.x, tl.y + bh * 0.5f)
            lineTo(legX(0f, 1), baseY)
            lineTo(legX(fPow, 1) - ink, yAt(fPow))
        }
        drawPath(cable, Palette.Ink, style = Stroke(width = ink * 1.6f, join = StrokeJoin.Round))
        drawPath(cable, Palette.Cyan, style = Stroke(width = ink * 0.7f, join = StrokeJoin.Round))
    }

    // Farol no topo + ondas quando está ligada
    val beacon = Offset(cx, yAt(1f) - h * 0.025f)
    if (fMast >= 1f) {
        val glow = if (fPow >= 1f) 1f else fPow * 0.6f
        val pulse = 0.5f + 0.5f * sin(time * 4f)
        if (glow > 0f) {
            drawCircle(
                Brush.radialGradient(listOf(Palette.Yellow.copy(alpha = 0.7f * glow), Color.Transparent), center = beacon, radius = baseHalf * 1.4f),
                radius = baseHalf * 1.4f, center = beacon,
            )
            repeat(3) { i ->
                val r = baseHalf * (0.55f + i * 0.35f + pulse * 0.12f)
                val a = (0.85f - i * 0.25f) * glow
                drawArc(Palette.Cyan.copy(alpha = a), -55f, 110f, false, beacon - Offset(r, r), Size(r * 2, r * 2), style = Stroke(ink * 0.8f, cap = StrokeCap.Round))
                drawArc(Palette.Cyan.copy(alpha = a), 125f, 110f, false, beacon - Offset(r, r), Size(r * 2, r * 2), style = Stroke(ink * 0.8f, cap = StrokeCap.Round))
            }
        }
        drawCircle(Palette.Ink, ink * 2.6f, beacon)
        drawCircle(if (glow > 0f) lerp(Palette.RedLight, Palette.YellowLight, pulse * glow) else Palette.RedLight, ink * 1.7f, beacon)
    }

    // Raios em modo "EU TENHO TODOS!"
    if (frenzy) {
        repeat(2) { k ->
            val side = if (k == 0) -1 else 1
            val bolt = Path()
            var x = cx + side * baseHalf * 1.6f
            var y = topY
            bolt.moveTo(x, y)
            for (i in 1..5) {
                x += side * (if (i % 2 == 0) -1 else 1) * baseHalf * 0.35f
                y += (baseY - topY) / 6f
                bolt.lineTo(x, y)
            }
            val a = 0.5f + 0.5f * sin(time * 25f + k * PI.toFloat())
            drawPath(bolt, Palette.Cyan.copy(alpha = 0.4f * a), style = Stroke(ink * 3f))
            drawPath(bolt, Color.White.copy(alpha = a), style = Stroke(ink))
        }
    }
}

/** Treliça entre as alturas relativas [from] e [to] (0 = base, 1 = topo). */
private fun latticePath(legX: (Float, Int) -> Float, yAt: (Float) -> Float, from: Float, to: Float): Path {
    val p = Path()
    if (to <= from) return p
    p.moveTo(legX(from, -1), yAt(from)); p.lineTo(legX(to, -1), yAt(to))
    p.moveTo(legX(from, 1), yAt(from)); p.lineTo(legX(to, 1), yAt(to))
    for (i in 0 until SEGMENTS) {
        val a = i / SEGMENTS.toFloat()
        val b = (i + 1) / SEGMENTS.toFloat()
        if (a >= to) break
        val bb = min(b, to)
        // travessa
        p.moveTo(legX(a, -1), yAt(a)); p.lineTo(legX(a, 1), yAt(a))
        // cruz de S. André (parcial no segmento em construção)
        val k = (bb - a) / (b - a)
        val y0 = yAt(a)
        val y1 = yAt(b)
        val x0L = legX(a, -1)
        val x0R = legX(a, 1)
        val x1L = legX(b, -1)
        val x1R = legX(b, 1)
        p.moveTo(x0L, y0); p.lineTo(x0L + (x1R - x0L) * k, y0 + (y1 - y0) * k)
        p.moveTo(x0R, y0); p.lineTo(x0R + (x1L - x0R) * k, y0 + (y1 - y0) * k)
    }
    if (to >= 1f) { p.moveTo(legX(1f, -1), yAt(1f)); p.lineTo(legX(1f, 1), yAt(1f)) }
    return p
}

/** Três painéis de antena no topo: esquerdo, central e direito. */
private fun antennas(cx: Float, topY: Float, topHalf: Float, h: Float): List<Pair<Offset, Size>> {
    val pw = topHalf * 1.15f
    val ph = h * 0.11f
    val y = topY + h * 0.01f
    return listOf(
        Offset(cx - topHalf - pw * 1.1f, y) to Size(pw, ph),
        Offset(cx - pw / 2f, y + ph * 0.25f) to Size(pw, ph),
        Offset(cx + topHalf + pw * 0.1f, y) to Size(pw, ph),
    )
}
