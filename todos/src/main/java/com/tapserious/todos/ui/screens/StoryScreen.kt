package com.tapserious.todos.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tapserious.todos.R
import com.tapserious.todos.game.LineStyle
import com.tapserious.todos.game.Speaker
import com.tapserious.todos.game.StoryLine
import com.tapserious.todos.ui.components.SpeechBubble
import com.tapserious.todos.ui.components.comicPanel
import com.tapserious.todos.ui.components.drawSunburst
import com.tapserious.todos.ui.theme.Bangers
import com.tapserious.todos.ui.theme.Palette
import com.tapserious.todos.vm.StoryKind
import com.tapserious.todos.vm.StoryView

/** Cena de BD: uma fala de cada vez. Toca para avançar; "SALTAR" fecha. */
@Composable
fun StoryOverlay(story: StoryView, onDone: () -> Unit) {
    var index by remember { mutableIntStateOf(0) }
    val last = story.lines.lastIndex
    val advance: () -> Unit = { if (index < last) index += 1 else onDone() }
    val line = story.lines[index.coerceIn(0, last)]
    val title = when (story.kind) {
        StoryKind.PROLOGUE -> "PRÓLOGO"
        StoryKind.CHAPTER -> "CAPÍTULO ${story.chapter + 1}"
        StoryKind.EPILOGUE -> "EPÍLOGO"
    }
    val shout = line.style == LineStyle.SHOUT
    Box(
        Modifier
            .fillMaxSize()
            .clickable(remember { MutableInteractionSource() }, null) { advance() },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawSunburst(
                Offset(size.width / 2, size.height * 0.45f), index * 9f, 24,
                if (shout) Palette.Red else Palette.Navy,
                if (shout) Palette.Yellow.copy(alpha = 0.65f) else Palette.NavyLight,
            )
        }
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            val w = maxWidth
            Text(
                title,
                style = TextStyle(fontFamily = Bangers, fontSize = 22.sp, color = Palette.Cyan, letterSpacing = 2.sp),
                modifier = Modifier.align(Alignment.TopStart).padding(16.dp),
            )
            Text(
                "SALTAR ›",
                style = TextStyle(fontFamily = Bangers, fontSize = 22.sp, color = Palette.Paper),
                modifier = Modifier.align(Alignment.TopEnd).clickable { onDone() }.padding(16.dp),
            )
            AnimatedContent(
                targetState = index,
                transitionSpec = { (scaleIn(spring(0.55f, 500f), initialScale = 0.85f) + fadeIn(tween(160))) togetherWith fadeOut(tween(90)) },
                label = "story",
                modifier = Modifier.fillMaxSize(),
            ) { i ->
                StoryPanel(story.lines[i.coerceIn(0, last)], w.value)
            }
            Text(
                "TOCA PARA CONTINUAR · ${index + 1}/${story.lines.size}",
                style = TextStyle(fontFamily = Bangers, fontSize = 18.sp, color = Palette.Paper.copy(alpha = 0.8f)),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp),
            )
        }
    }
}

@Composable
private fun StoryPanel(line: StoryLine, widthDp: Float) {
    Box(Modifier.fillMaxSize()) {
        when (line.speaker) {
            Speaker.NARRATOR -> {
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                        .widthIn(max = 440.dp)
                        .comicPanel(RectangleShape, Palette.Caption, shadow = 6.dp)
                        .padding(18.dp),
                ) {
                    Text(
                        line.text,
                        style = TextStyle(fontFamily = Bangers, fontSize = 26.sp, color = Palette.Ink, lineHeight = 30.sp, textAlign = TextAlign.Center, letterSpacing = 0.8.sp),
                    )
                }
            }
            Speaker.HENRIQUE -> {
                Image(
                    painterResource(R.drawable.henrique), "Henrique",
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 40.dp)
                        .fillMaxWidth(0.92f)
                        .aspectRatio(HENRIQUE_RATIO)
                        .graphicsLayer { if (line.style == LineStyle.SHOUT) { scaleX = 1.04f; scaleY = 1.04f } },
                )
                Column(Modifier.align(Alignment.TopCenter).padding(top = 64.dp, start = 16.dp, end = 16.dp)) {
                    SpeechBubble(
                        line.text, line.style,
                        fontSize = if (line.style == LineStyle.SHOUT) 40.sp else 28.sp,
                        maxWidth = (widthDp * 0.8f).dp,
                        tailX = 0.55f,
                        seed = line.text.length,
                    )
                }
            }
            Speaker.CACHOPAS -> {
                Image(
                    painterResource(R.drawable.cachopas), "Cachopas",
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 40.dp)
                        .offset(x = 12.dp)
                        .width((widthDp * 0.78f).dp)
                        .aspectRatio(CACHOPAS_RATIO),
                )
                Column(Modifier.align(Alignment.TopStart).padding(top = 80.dp, start = 16.dp, end = 40.dp)) {
                    SpeechBubble(
                        line.text, LineStyle.SPEECH,
                        fontSize = 28.sp,
                        maxWidth = (widthDp * 0.8f).dp,
                        tailX = 0.7f,
                    )
                }
            }
        }
    }
}

