package com.tapserious.game.ui.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import com.tapserious.game.ui.theme.Palette
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Geometria da mesa gerada a partir de uma semente (cada mesa parte de forma diferente). */
class TableDamage(seed: Int) {
    class Crack(val points: List<Offset>)

    /** Fissuras em coordenadas normalizadas (x: 0..1 largura, y: 0..1 altura do tampo+frente). */
    val cracks: List<Crack>
    val notches: List<List<Offset>>
    val splitLine: List<Offset>

    init {
        val r = Random(seed)
        cracks = List(9) {
            val pts = ArrayList<Offset>()
            var x = 0.12f + r.nextFloat() * 0.76f
            var y = r.nextFloat() * 0.9f
            var ang = r.nextFloat() * 6.283f
            pts += Offset(x, y)
            repeat(5 + r.nextInt(4)) {
                ang += (r.nextFloat() - 0.5f) * 1.6f
                x += cos(ang) * 0.045f
                y += sin(ang) * 0.12f
                pts += Offset(x.coerceIn(0.01f, 0.99f), y.coerceIn(0.01f, 0.99f))
            }
            Crack(pts)
        }
        notches = List(3) { i ->
            val cx = listOf(0.08f, 0.55f, 0.9f)[i] + (r.nextFloat() - 0.5f) * 0.08f
            val onTop = i != 1
            val w = 0.05f + r.nextFloat() * 0.05f
            val baseY = if (onTop) 0f else 1f
            val dir = if (onTop) 1f else -1f
            listOf(
                Offset(cx - w, baseY),
                Offset(cx - w * 0.3f, baseY + dir * (0.15f + r.nextFloat() * 0.2f)),
                Offset(cx + w * 0.2f, baseY + dir * (0.08f + r.nextFloat() * 0.1f)),
                Offset(cx + w * 0.6f, baseY + dir * (0.25f + r.nextFloat() * 0.15f)),
                Offset(cx + w, baseY),
            )
        }
        splitLine = buildList {
            val n = 8
            for (i in 0..n) {
                add(Offset(0.47f + (r.nextFloat() - 0.5f) * 0.12f, i.toFloat() / n))
            }
        }
    }
}

/**
 * Desenha a mesa (tampo em perspetiva, frente, pernas) no estado de dano indicado.
 * Coordenadas locais: (0,0) canto superior esquerdo da caixa da mesa, tamanho [size].
 */
fun DrawScope.drawTable(size: Size, stage: Int, damage: TableDamage, inspection: Boolean, ink: Float) {
    val w = size.width
    val h = size.height
    val sd = w * 0.13f // profundidade do tampo
    val ap = w * 0.075f // espessura da frente
    if (stage >= 4) {
        val split = damage.splitLine.map { Offset(it.x * w, it.y * (sd + ap)) }
        val left = Path().apply {
            moveTo(-w, -h); lineTo(split.first().x, -h)
            split.forEach { lineTo(it.x, it.y) }
            lineTo(split.last().x, h * 2); lineTo(-w, h * 2); close()
        }
        val right = Path().apply {
            moveTo(w * 2, -h); lineTo(split.first().x, -h)
            split.forEach { lineTo(it.x, it.y) }
            lineTo(split.last().x, h * 2); lineTo(w * 2, h * 2); close()
        }
        rotate(5f, Offset(w * 0.04f, h)) {
            clipPath(left) { tableBody(w, h, sd, ap, stage, damage, inspection, ink) }
        }
        rotate(-6f, Offset(w * 0.96f, h)) {
            clipPath(right) { tableBody(w, h, sd, ap, stage, damage, inspection, ink) }
        }
        // bordas partidas com lascas
        val jag = Path()
        split.forEachIndexed { i, p -> if (i == 0) jag.moveTo(p.x, p.y) else jag.lineTo(p.x, p.y) }
        drawPath(jag, Palette.Ink, style = Stroke(ink * 1.6f, join = StrokeJoin.Miter))
    } else {
        tableBody(w, h, sd, ap, stage, damage, inspection, ink)
    }
}

private fun DrawScope.tableBody(
    w: Float, h: Float, sd: Float, ap: Float,
    stage: Int, damage: TableDamage, inspection: Boolean, ink: Float,
) {
    val outline = Stroke(ink, join = StrokeJoin.Round)
    val legW = w * 0.075f
    val far = w * 0.085f

    // Pernas traseiras
    listOf(w * 0.16f, w * 0.84f - legW * 0.8f).forEach { x ->
        drawRect(Palette.WoodDark, Offset(x, sd), Size(legW * 0.8f, h * 0.84f - sd))
        drawRect(Palette.Ink, Offset(x, sd), Size(legW * 0.8f, h * 0.84f - sd), style = outline)
    }
    // Pernas da frente (a direita entorta no estádio 3+)
    listOf(w * 0.035f, w * 0.965f - legW).forEachIndexed { i, x ->
        val bend = if (stage >= 3 && i == 1) 7f else 0f
        rotate(bend, Offset(x + legW / 2, sd + ap)) {
            drawRect(Palette.Wood, Offset(x, sd + ap - 2f), Size(legW, h - sd - ap + 2f))
            drawRect(Palette.WoodLight, Offset(x + legW * 0.12f, sd + ap), Size(legW * 0.18f, h - sd - ap))
            drawRect(Palette.Ink, Offset(x, sd + ap - 2f), Size(legW, h - sd - ap + 2f), style = outline)
        }
    }
    // Frente (avental)
    drawRect(Palette.WoodDark, Offset(0f, sd), Size(w, ap))
    for (i in 1..3) {
        val y = sd + ap * i / 4f
        drawLine(Palette.Brown, Offset(w * 0.02f, y), Offset(w * 0.98f, y), strokeWidth = ink * 0.35f, alpha = 0.6f)
    }
    if (inspection) {
        // Fita de inspeção amarela e preta
        val tapeTop = sd + ap * 0.18f
        val tapeH = ap * 0.64f
        drawRect(Palette.Yellow, Offset(0f, tapeTop), Size(w, tapeH))
        var x = -tapeH
        while (x < w) {
            val p = Path().apply {
                moveTo(x, tapeTop + tapeH); lineTo(x + tapeH * 0.6f, tapeTop + tapeH)
                lineTo(x + tapeH * 1.4f, tapeTop); lineTo(x + tapeH * 0.8f, tapeTop); close()
            }
            clipPath(Path().apply { addRect(androidx.compose.ui.geometry.Rect(0f, tapeTop, w, tapeTop + tapeH)) }) {
                drawPath(p, Palette.Ink)
            }
            x += tapeH * 1.3f
        }
    }
    drawRect(Palette.Ink, Offset(0f, sd), Size(w, ap), style = outline)

    // Tampo em perspetiva
    val top = Path().apply {
        moveTo(far, 0f); lineTo(w - far, 0f); lineTo(w, sd); lineTo(0f, sd); close()
    }
    drawPath(top, Palette.Wood)
    // veios da madeira
    for (i in 1..5) {
        val t = i / 6f
        val y = sd * t
        val inset = far * (1f - t)
        val grain = Path().apply {
            moveTo(inset + w * 0.02f, y)
            cubicTo(w * 0.3f, y - sd * 0.06f, w * 0.6f, y + sd * 0.07f, w - inset - w * 0.02f, y)
        }
        drawPath(grain, Palette.WoodDark, alpha = 0.55f, style = Stroke(ink * 0.35f, cap = StrokeCap.Round))
    }
    drawLine(Palette.WoodLight, Offset(far + 4f, 3f), Offset(w - far - 4f, 3f), strokeWidth = ink * 0.6f, alpha = 0.8f)
    drawPath(top, Palette.Ink, style = outline)

    // Dano: entalhes (pedaços que saltaram)
    if (stage >= 3) {
        val bodyH = sd + ap
        damage.notches.forEach { pts ->
            val p = Path()
            pts.forEachIndexed { i, o ->
                val x = o.x * w
                val y = o.y * bodyH
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            p.close()
            drawPath(p, Palette.BrownDark)
            drawPath(p, Palette.Ink, style = Stroke(ink * 0.8f, join = StrokeJoin.Miter))
        }
    }
    // Dano: fissuras
    if (stage >= 2) {
        val count = when (stage) { 2 -> 3; 3 -> 6; else -> 9 }
        val lenFrac = if (stage == 2) 0.5f else 1f
        val bodyH = sd + ap
        damage.cracks.take(count).forEach { c ->
            val n = (c.points.size * lenFrac).toInt().coerceAtLeast(2)
            val p = Path()
            c.points.take(n).forEachIndexed { i, o ->
                val x = o.x * w
                val y = o.y * bodyH
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            drawPath(p, Palette.WoodLight, alpha = 0.9f, style = Stroke(ink * 1.1f, join = StrokeJoin.Miter))
            drawPath(p, Palette.Ink, style = Stroke(ink * (if (stage >= 3) 0.75f else 0.5f), join = StrokeJoin.Miter))
        }
    }
}

/** Raio elétrico em ziguezague. */
fun DrawScope.drawBolt(from: Offset, to: Offset, seed: Int, alpha: Float, width: Float) {
    val r = Random(seed)
    val p = Path()
    p.moveTo(from.x, from.y)
    val segs = 9
    for (i in 1..segs) {
        val t = i.toFloat() / segs
        val x = from.x + (to.x - from.x) * t + if (i < segs) (r.nextFloat() - 0.5f) * size.width * 0.12f else 0f
        val y = from.y + (to.y - from.y) * t
        p.lineTo(x, y)
    }
    drawPath(p, Palette.Cyan, alpha = alpha * 0.5f, style = Stroke(width * 3.2f, join = StrokeJoin.Miter))
    drawPath(p, Color.White, alpha = alpha, style = Stroke(width, join = StrokeJoin.Miter))
}
