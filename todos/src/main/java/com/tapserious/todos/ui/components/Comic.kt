package com.tapserious.todos.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tapserious.todos.game.LineStyle
import com.tapserious.todos.ui.theme.Bangers
import com.tapserious.todos.ui.theme.Palette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Texto de banda desenhada: preenchimento + contorno grosso + sombra deslocada. */
@OptIn(ExperimentalTextApi::class)
@Composable
fun ComicText(
    text: String,
    size: TextUnit,
    modifier: Modifier = Modifier,
    color: Color = Palette.Paper,
    outline: Color = Palette.Ink,
    outlineFraction: Float = 0.14f,
    shadow: Boolean = true,
    align: TextAlign = TextAlign.Center,
    lineHeight: TextUnit = TextUnit.Unspecified,
) {
    val density = LocalDensity.current
    val strokePx = with(density) { size.toPx() } * outlineFraction
    val shadowDp = with(density) { (strokePx * 0.9f).toDp() }
    val base = TextStyle(
        fontFamily = Bangers,
        fontSize = size,
        lineHeight = if (lineHeight == TextUnit.Unspecified) size * 1.02f else lineHeight,
        textAlign = align,
        letterSpacing = 1.sp,
    )
    Box(modifier, contentAlignment = Alignment.Center) {
        if (shadow) {
            Text(
                text,
                modifier = Modifier.offset(shadowDp, shadowDp),
                style = base.copy(color = outline, drawStyle = Stroke(width = strokePx * 1.4f, join = StrokeJoin.Round)),
            )
        }
        Text(text, style = base.copy(color = outline, drawStyle = Stroke(width = strokePx, join = StrokeJoin.Round)))
        Text(text, style = base.copy(color = color))
    }
}

/** Painel desenhado: sombra preta deslocada + preenchimento + contorno preto. */
fun Modifier.comicPanel(
    shape: Shape,
    fill: Color,
    stroke: Dp = 3.dp,
    shadow: Dp = 5.dp,
    strokeColor: Color = Palette.Ink,
): Modifier = this.drawBehind {
    val outline = shape.createOutline(size, layoutDirection, this)
    val s = shadow.toPx()
    if (s > 0f) translate(s, s) { drawOutline(outline, Palette.Ink) }
    drawOutline(outline, fill)
    drawOutline(outline, strokeColor, style = Stroke(width = stroke.toPx(), join = StrokeJoin.Round))
}

/** Balão "explosivo" com picos (gritos). */
class BurstShape(
    private val spikes: Int = 14,
    private val depth: Float = 0.16f,
    private val seed: Int = 7,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rnd = Random(seed)
        val n = spikes * 2
        for (i in 0 until n) {
            val a = (i.toFloat() / n) * 2f * PI.toFloat() - PI.toFloat() / 2f
            val r = if (i % 2 == 0) 1f else 1f - depth * (0.7f + 0.6f * rnd.nextFloat())
            val x = cx + cos(a) * cx * r
            val y = cy + sin(a) * cy * r
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/** Balão de fala oval com cauda. tailX: posição horizontal da cauda (0..1). */
class BubbleShape(private val tailX: Float = 0.25f, private val tailHeight: Dp = 16.dp, private val tailUp: Boolean = false) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val t = with(density) { tailHeight.toPx() }
        val top = if (tailUp) t else 0f
        val bodyH = size.height - t
        val radius = min(bodyH / 2f, with(density) { 28.dp.toPx() })
        val body = Path().apply {
            addRoundRect(RoundRect(0f, top, size.width, top + bodyH, CornerRadius(radius, radius)))
        }
        val baseX = size.width * tailX
        val tipX = if (tailX < 0.5f) baseX - t * 0.9f else baseX + t * 0.9f
        val tail = Path().apply {
            if (tailUp) {
                moveTo(baseX - t * 0.6f, top + 2f); lineTo(tipX, 0f); lineTo(baseX + t * 0.6f, top + 2f)
            } else {
                moveTo(baseX - t * 0.6f, bodyH - 2f); lineTo(tipX, size.height); lineTo(baseX + t * 0.6f, bodyH - 2f)
            }
            close()
        }
        val result = Path()
        result.op(body, tail, PathOperation.Union)
        return Outline.Generic(result)
    }
}

@Composable
fun SpeechBubble(
    text: String,
    style: LineStyle,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 20.sp,
    maxWidth: Dp = 230.dp,
    tailX: Float = 0.25f,
    tailUp: Boolean = false,
    seed: Int = 3,
) {
    val tail = 16.dp
    when (style) {
        LineStyle.SPEECH -> Box(
            modifier
                .widthIn(max = maxWidth)
                .comicPanel(BubbleShape(tailX, tail, tailUp), Palette.Paper, shadow = 4.dp)
                .padding(
                    start = 16.dp, end = 16.dp,
                    top = if (tailUp) tail + 10.dp else 10.dp,
                    bottom = if (tailUp) 10.dp else tail + 10.dp,
                ),
            contentAlignment = Alignment.Center,
        ) { BubbleText(text, fontSize) }

        LineStyle.SHOUT -> Box(
            modifier
                .widthIn(max = maxWidth + 40.dp)
                .comicPanel(BurstShape(16, 0.15f, seed), Palette.Paper, shadow = 4.dp)
                .padding(horizontal = 34.dp, vertical = 30.dp),
            contentAlignment = Alignment.Center,
        ) { BubbleText(text, fontSize * 1.05f) }

        LineStyle.CAPTION -> Box(
            modifier
                .widthIn(max = maxWidth)
                .comicPanel(androidx.compose.ui.graphics.RectangleShape, Palette.Caption, shadow = 4.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) { BubbleText(text, fontSize * 0.9f) }
    }
}

@Composable
private fun BubbleText(text: String, fontSize: TextUnit) {
    Text(
        text,
        style = TextStyle(
            fontFamily = Bangers,
            fontSize = fontSize,
            lineHeight = fontSize * 1.05f,
            color = Palette.Ink,
            textAlign = TextAlign.Center,
            letterSpacing = 0.6.sp,
        ),
    )
}

/** Botão de BD que "afunda" na sombra quando pressionado. */
@Composable
fun ComicButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fill: Color = Palette.Yellow,
    textSize: TextUnit = 30.sp,
    subtitle: String? = null,
    enabled: Boolean = true,
    textColor: Color = Palette.Paper,
    subtitleColor: Color = Palette.Paper,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = CutCornerShape(topStart = 4.dp, topEnd = 14.dp, bottomEnd = 4.dp, bottomStart = 14.dp)
    val down = pressed && enabled
    Box(
        modifier
            .graphicsLayer {
                val d = if (down) 4.dp.toPx() else 0f
                translationX = d; translationY = d
                alpha = if (enabled) 1f else 0.55f
            }
            .comicPanel(shape, if (enabled) fill else Palette.Steel, stroke = 3.5.dp, shadow = if (down) 1.dp else 6.dp)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ComicText(text, textSize, color = textColor)
            if (subtitle != null) {
                ComicText(subtitle, textSize * 0.5f, color = subtitleColor, outlineFraction = 0.12f, shadow = false)
            }
        }
    }
}

/** Raios de explosão de BD (fundo). */
fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSunburst(
    center: Offset,
    rotationDeg: Float,
    rays: Int,
    colorA: Color,
    colorB: Color,
) {
    val r = size.maxDimension * 1.2f
    drawRect(colorA)
    val step = 360f / rays
    for (i in 0 until rays step 2) {
        val a0 = Math.toRadians((rotationDeg + i * step).toDouble())
        val a1 = Math.toRadians((rotationDeg + (i + 1) * step).toDouble())
        val p = Path().apply {
            moveTo(center.x, center.y)
            lineTo(center.x + (cos(a0) * r).toFloat(), center.y + (sin(a0) * r).toFloat())
            lineTo(center.x + (cos(a1) * r).toFloat(), center.y + (sin(a1) * r).toFloat())
            close()
        }
        drawPath(p, colorB)
    }
}
