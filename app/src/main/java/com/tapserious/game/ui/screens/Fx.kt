package com.tapserious.game.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.TextUnit
import com.tapserious.game.ui.theme.Palette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** Coloca o conteúdo de modo a que o ponto (ax, ay) do conteúdo (0..1) fique em (x, y) do pai. */
fun Modifier.placeAt(x: Float, y: Float, ax: Float = 0.5f, ay: Float = 0.5f, clamp: Boolean = false): Modifier =
    this.layout { measurable, constraints ->
        val p = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
        layout(constraints.maxWidth, constraints.maxHeight) {
            var px = (x - ax * p.width).roundToInt()
            var py = (y - ay * p.height).roundToInt()
            if (clamp) {
                // Mantém balões dentro do ecrã
                px = px.coerceIn(0, (constraints.maxWidth - p.width).coerceAtLeast(0))
                py = py.coerceIn(0, (constraints.maxHeight - p.height).coerceAtLeast(0))
            }
            p.place(px, py)
        }
    }

enum class PKind { SPLINTER, CHUNK, DUST, BURST, SPARK }

class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var rot: Float,
    val vrot: Float,
    var life: Float,
    val maxLife: Float,
    val size: Float,
    val color: Color,
    val kind: PKind,
    val gravity: Float,
)

data class Floater(
    val id: Long,
    val text: String,
    val x: Float,
    val y: Float,
    val color: Color,
    val size: TextUnit,
    val rotation: Float,
    val durationMs: Int,
    val risePx: Float,
)

/** Sistema de partículas e textos flutuantes (onomatopeias, pontos). */
class FxState {
    val particles = ArrayList<Particle>(400)
    var frame by mutableLongStateOf(0L)
    val floaters = mutableStateListOf<Floater>()
    var spin = 0f
    private var floaterSeq = 0L
    private val rnd = Random(System.nanoTime())
    private val path = Path()
    private val woods = listOf(Palette.Wood, Palette.WoodLight, Palette.WoodDark, Palette.Brown)

    fun update(dt: Float, height: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life -= dt
            if (p.life <= 0f || p.y > height + 200f) {
                it.remove(); continue
            }
            p.vy += p.gravity * dt
            if (p.kind == PKind.DUST) {
                p.vx *= 0.96f; p.vy *= 0.96f
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.rot += p.vrot * dt
        }
    }

    fun splinters(x: Float, y: Float, count: Int, power: Float, unit: Float) {
        repeat(count) {
            val a = (-PI / 2 + (rnd.nextFloat() - 0.5f) * 2.4f).toFloat()
            val sp = (0.5f + rnd.nextFloat()) * power
            add(
                Particle(
                    x, y, cos(a) * sp, sin(a) * sp,
                    rnd.nextFloat() * 360f, (rnd.nextFloat() - 0.5f) * 900f,
                    0.9f + rnd.nextFloat() * 0.6f, 1.5f,
                    unit * (10f + rnd.nextFloat() * 14f), woods[rnd.nextInt(woods.size)], PKind.SPLINTER, unit * 2600f,
                )
            )
        }
        repeat(count / 2 + 1) {
            val a = (rnd.nextFloat() * 2 * PI).toFloat()
            val sp = rnd.nextFloat() * power * 0.5f
            add(
                Particle(
                    x, y, cos(a) * sp, sin(a) * sp - power * 0.2f, 0f, 0f,
                    0.5f + rnd.nextFloat() * 0.4f, 0.9f,
                    unit * (4f + rnd.nextFloat() * 7f), Palette.WoodLight, PKind.DUST, -unit * 60f,
                )
            )
        }
    }

    fun sparks(x: Float, y: Float, count: Int, unit: Float) {
        repeat(count) {
            val a = (rnd.nextFloat() * 2 * PI).toFloat()
            val sp = unit * (500f + rnd.nextFloat() * 700f)
            add(Particle(x, y, cos(a) * sp, sin(a) * sp, Math.toDegrees(a.toDouble()).toFloat(), 0f, 0.25f, 0.25f, unit * 16f, Palette.Yellow, PKind.SPARK, 0f))
        }
    }

    fun burst(x: Float, y: Float, radius: Float) {
        add(Particle(x, y, 0f, 0f, rnd.nextFloat() * 30f, 0f, 0.18f, 0.18f, radius, Palette.Yellow, PKind.BURST, 0f))
    }

    /** Explosão completa da mesa. */
    fun tableExplosion(left: Float, top: Float, w: Float, h: Float, unit: Float) {
        repeat(16) {
            val x = left + rnd.nextFloat() * w
            val y = top + rnd.nextFloat() * h * 0.5f
            val a = (-PI / 2 + (rnd.nextFloat() - 0.5f) * 2.8f).toFloat()
            val sp = unit * (700f + rnd.nextFloat() * 900f)
            add(
                Particle(
                    x, y, cos(a) * sp, sin(a) * sp, rnd.nextFloat() * 360f, (rnd.nextFloat() - 0.5f) * 720f,
                    1.6f, 1.6f, unit * (34f + rnd.nextFloat() * 40f), woods[rnd.nextInt(woods.size)], PKind.CHUNK, unit * 2400f,
                )
            )
        }
        repeat(6) { splinters(left + rnd.nextFloat() * w, top + rnd.nextFloat() * h * 0.4f, 9, unit * 1300f, unit) }
        sparks(left + w / 2, top + h * 0.2f, 14, unit)
    }

    private fun add(p: Particle) {
        if (particles.size > 380) particles.removeAt(0)
        particles.add(p)
    }

    fun floater(text: String, x: Float, y: Float, color: Color, size: TextUnit, risePx: Float, durationMs: Int = 650) {
        if (floaters.size > 9) floaters.removeAt(0)
        floaters.add(Floater(++floaterSeq, text, x, y, color, size, (rnd.nextFloat() - 0.5f) * 24f, durationMs, risePx))
    }

    fun remove(f: Floater) {
        floaters.remove(f)
    }

    fun draw(scope: DrawScope, strokePx: Float) = with(scope) {
        for (p in particles) {
            val a = (p.life / p.maxLife).coerceIn(0f, 1f)
            when (p.kind) {
                PKind.SPLINTER, PKind.CHUNK -> rotate(p.rot, Offset(p.x, p.y)) {
                    path.reset()
                    val l = p.size
                    val w = if (p.kind == PKind.CHUNK) l * 0.45f else l * 0.22f
                    path.moveTo(p.x - l / 2, p.y)
                    path.lineTo(p.x - l * 0.1f, p.y - w / 2)
                    path.lineTo(p.x + l / 2, p.y - w * 0.15f)
                    path.lineTo(p.x + l * 0.2f, p.y + w / 2)
                    path.close()
                    drawPath(path, p.color, alpha = a.coerceAtLeast(0.3f))
                    drawPath(path, Palette.Ink, alpha = a.coerceAtLeast(0.3f), style = Stroke(strokePx * 0.6f, join = StrokeJoin.Round))
                }
                PKind.DUST -> drawCircle(p.color, p.size * (1.6f - a * 0.6f), Offset(p.x, p.y), alpha = a * 0.55f)
                PKind.SPARK -> rotate(p.rot, Offset(p.x, p.y)) {
                    drawLine(p.color, Offset(p.x - p.size, p.y), Offset(p.x + p.size, p.y), strokeWidth = strokePx * 0.9f, alpha = a)
                }
                PKind.BURST -> {
                    val t = 1f - a
                    val r = p.size * (0.55f + 0.55f * t)
                    path.reset()
                    val n = 20
                    for (i in 0 until n) {
                        val ang = (i.toFloat() / n) * 2f * PI.toFloat() + Math.toRadians(p.rot.toDouble()).toFloat()
                        val rr = if (i % 2 == 0) r else r * 0.55f
                        val x = p.x + cos(ang) * rr
                        val y = p.y + sin(ang) * rr * 0.75f
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    path.close()
                    drawPath(path, Palette.Yellow, alpha = a)
                    drawPath(path, Palette.Ink, alpha = a, style = Stroke(strokePx, join = StrokeJoin.Round))
                    drawCircle(Palette.Paper, r * 0.28f, Offset(p.x, p.y), alpha = a)
                }
            }
        }
    }
}
