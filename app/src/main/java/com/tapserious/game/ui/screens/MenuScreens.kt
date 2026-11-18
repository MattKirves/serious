package com.tapserious.game.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tapserious.game.BuildConfig
import com.tapserious.game.R
import com.tapserious.game.game.BubbleStyle
import com.tapserious.game.game.Content
import com.tapserious.game.game.GameViewModel
import com.tapserious.game.game.Tuning
import com.tapserious.game.game.fmt
import com.tapserious.game.ui.components.ComicButton
import com.tapserious.game.ui.components.ComicText
import com.tapserious.game.ui.components.SpeechBubble
import com.tapserious.game.ui.components.comicPanel
import com.tapserious.game.ui.components.drawSunburst
import com.tapserious.game.ui.theme.Bangers
import com.tapserious.game.ui.theme.Palette
import kotlinx.coroutines.delay
import kotlin.random.Random

/** Fundo comum dos menus: raios de BD a rodar lentamente. */
@Composable
fun ComicBackground(content: @Composable () -> Unit) {
    val spin by rememberInfiniteTransition(label = "bg").animateFloat(
        0f, 360f, infiniteRepeatable(tween(90_000, easing = LinearEasing)), label = "spin",
    )
    Box(Modifier.fillMaxSize().background(Palette.Navy)) {
        Canvas(Modifier.fillMaxSize()) {
            drawSunburst(Offset(size.width / 2, size.height * 0.33f), spin, 26, Palette.Orange, Palette.OrangeLight)
            drawRect(Brush.verticalGradient(0f to Color.Transparent, 0.6f to Color.Transparent, 1f to Palette.Navy))
        }
        content()
    }
}

@Composable
fun MenuScreen(
    vm: GameViewModel,
    onPlay: () -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val wobble by rememberInfiniteTransition(label = "title").animateFloat(
        -1f, 1f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "w",
    )
    // O Cachopas espreita de vez em quando no canto do menu
    val peek = remember { Animatable(0f) }
    var peekLine by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(2_500, 6_000))
            peekLine = if (Random.nextFloat() < 0.4f) null else Content.CACHOPAS_LINES.random()
            peek.animateTo(1f, spring(0.5f, 350f))
            delay(Random.nextLong(1_800, 3_000))
            peek.animateTo(0f, tween(200))
        }
    }

    ComicBackground {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            val w = maxWidth
            Column(
                Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(8.dp))
                ComicText(
                    "TAP SERIOUS", 64.sp,
                    Modifier.graphicsLayer { rotationZ = -4f + wobble * 1.2f; scaleX = 1f + wobble * 0.02f; scaleY = scaleX },
                    color = Palette.Yellow, outlineFraction = 0.12f,
                )
                ComicText(Content.ENERGIA.removeSuffix("!"), 20.sp, color = Palette.Paper, outlineFraction = 0.16f)
                Spacer(Modifier.height(14.dp))
                // Painel com a cena original (recortada) inclinado como numa BD
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .aspectRatio(1.5f)
                            .graphicsLayer { rotationZ = 2.5f }
                            .comicPanel(RectangleShape, Palette.Paper, stroke = 5.dp, shadow = 8.dp)
                            .padding(5.dp),
                    ) {
                        Image(
                            painterResource(R.drawable.menu_hero), "Henrique e a mesa da energia",
                            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                ComicButton(
                    "JOGAR",
                    onClick = { vm.uiClick(); onPlay() },
                    modifier = Modifier.fillMaxWidth(0.88f),
                    textSize = 40.sp,
                    subtitle = if (ui.score > 0) "CONTINUAR A PARTIR A MESA" else "COMEÇAR A PARTIR A MESA",
                )
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(0.88f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ComicButton("ESTATÍSTICAS", { vm.uiClick(); onStats() }, Modifier.weight(1f), fill = Palette.NavyLight, textSize = 20.sp)
                    ComicButton("DEFINIÇÕES", { vm.uiClick(); onSettings() }, Modifier.weight(1f), fill = Palette.NavyLight, textSize = 20.sp)
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(0.88f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (ui.score > 0) {
                        ComicButton("NOVA REUNIÃO", { vm.uiClick(); vm.newMeeting() }, Modifier.weight(1f), fill = Palette.Brown, textSize = 17.sp)
                    }
                    ComicButton("SOBRE", { vm.uiClick(); onAbout() }, Modifier.weight(1f), fill = Palette.Brown, textSize = 17.sp)
                }
                Spacer(Modifier.height(10.dp))
                if (ui.bestScore > 0) {
                    ComicText("RECORDE: ${ui.bestScore.fmt()}", 18.sp, color = Palette.Yellow)
                }
            }
            // Cachopas a espreitar no canto inferior esquerdo
            val cw = w * 0.34f
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .size(cw)
                    .graphicsLayer {
                        translationX = -cw.toPx() * (1f - peek.value * 0.75f)
                        rotationZ = 25f - peek.value * 8f
                        transformOrigin = TransformOrigin(0f, 1f)
                    },
            ) {
                Image(painterResource(R.drawable.cachopas), "Cachopas", modifier = Modifier.fillMaxSize())
            }
            if (peek.value > 0.7f && peekLine != null) {
                SpeechBubble(
                    peekLine!!, BubbleStyle.SPEECH,
                    Modifier.align(Alignment.BottomStart).padding(start = cw * 0.55f, bottom = cw * 0.85f),
                    fontSize = 15.sp, maxWidth = 170.dp, tailX = 0.15f,
                )
            }
        }
    }
}

@Composable
fun ScreenScaffold(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    BackHandler { onBack() }
    ComicBackground {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(48.dp)
                        .comicPanel(RoundedCornerShape(10.dp), Palette.Paper, shadow = 3.dp)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) { ComicText("<", 30.sp, color = Palette.Ink, outline = Palette.Paper, shadow = false, outlineFraction = 0f) }
                Spacer(Modifier.width(12.dp))
                ComicText(title, 30.sp, Modifier.graphicsLayer { rotationZ = -2f }, color = Palette.Yellow)
            }
            Spacer(Modifier.height(14.dp))
            Column(
                Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { content() }
        }
    }
}

@Composable
fun StatsScreen(vm: GameViewModel, onBack: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf(false) }
    ScreenScaffold("RELATÓRIO DE DESTRUIÇÃO", onBack) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .width(130.dp)
                    .aspectRatio(500f / 640f)
                    .graphicsLayer { rotationZ = -4f }
                    .comicPanel(RectangleShape, Palette.Paper, stroke = 4.dp, shadow = 6.dp)
                    .padding(4.dp),
            ) {
                Image(painterResource(R.drawable.henrique_gala), "Henrique premiado", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            Spacer(Modifier.width(14.dp))
            SpeechBubble(
                "INOVAÇÃO EM ENGENHARIA: DESTRUIÇÃO CONTROLADA DE MOBILIÁRIO.",
                BubbleStyle.CAPTION, fontSize = 18.sp, maxWidth = 220.dp,
            )
        }
        Spacer(Modifier.height(18.dp))
        Column(
            Modifier.fillMaxWidth().comicPanel(RoundedCornerShape(12.dp), Palette.Paper, stroke = 4.dp, shadow = 6.dp).padding(14.dp),
        ) {
            StatRow("MESAS DESTRUÍDAS", ui.tablesDestroyed.fmt())
            StatRow("TAPS REALIZADOS", ui.totalTaps.fmt())
            StatRow("PONTUAÇÃO TOTAL", ui.totalPoints.fmt())
            StatRow("COMBO MÁXIMO", "x${ui.highestCombo.fmt()}")
            StatRow("RECORDE", ui.bestScore.fmt())
            StatRow("REUNIÃO ATUAL", ui.score.fmt())
        }
        Spacer(Modifier.height(18.dp))
        ComicText("CERTIFICAÇÕES", 26.sp, color = Palette.Yellow)
        Spacer(Modifier.height(6.dp))
        Tuning.TAP_MILESTONES.forEach { m ->
            val got = m.taps in ui.milestones
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .comicPanel(RoundedCornerShape(8.dp), if (got) Palette.Yellow else Palette.Navy, stroke = 2.5.dp, shadow = 3.dp)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (got) m.title else "???",
                    Modifier.weight(1f),
                    style = TextStyle(fontFamily = Bangers, fontSize = 18.sp, color = if (got) Palette.Ink else Palette.Paper),
                )
                Text(
                    "${m.taps.fmt()} TAPS",
                    style = TextStyle(fontFamily = Bangers, fontSize = 15.sp, color = if (got) Palette.Ink else Palette.OrangeLight),
                )
            }
        }
        Spacer(Modifier.height(22.dp))
        ComicButton("APAGAR TUDO", { confirm = true }, Modifier.fillMaxWidth(0.8f), fill = Palette.Red, textSize = 24.sp)
        Spacer(Modifier.height(24.dp))
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("APAGAR O RELATÓRIO?", style = TextStyle(fontFamily = Bangers, fontSize = 24.sp)) },
            text = { Text("Todas as mesas, taps, recordes e certificações voltam a zero. O Cachopas agradece.") },
            confirmButton = {
                TextButton(onClick = { vm.resetAll(); confirm = false }) {
                    Text("APAGAR", style = TextStyle(fontFamily = Bangers, fontSize = 20.sp, color = Palette.Red))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirm = false }) {
                    Text("CANCELAR", style = TextStyle(fontFamily = Bangers, fontSize = 20.sp))
                }
            },
        )
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = TextStyle(fontFamily = Bangers, fontSize = 20.sp, color = Palette.Brown))
        Text(value, style = TextStyle(fontFamily = Bangers, fontSize = 26.sp, color = Palette.Ink))
    }
}

@Composable
fun SettingsScreen(vm: GameViewModel, onBack: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    ScreenScaffold("DEFINIÇÕES", onBack) {
        ToggleRow("SOM", settings.sound) { vm.setSound(it) }
        Spacer(Modifier.height(14.dp))
        ToggleRow("VIBRAÇÃO", settings.vibration) { vm.setVibration(it) }
        Spacer(Modifier.height(28.dp))
        SpeechBubble(
            "SÓ PARA LEMBRAR: O PROJETO TAMBÉM É SÉRIO!", BubbleStyle.SHOUT,
            fontSize = 20.sp, maxWidth = 260.dp,
        )
    }
}

@Composable
private fun ToggleRow(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .comicPanel(RoundedCornerShape(12.dp), Palette.Paper, stroke = 3.5.dp, shadow = 5.dp)
            .clickable { onChange(!on) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), style = TextStyle(fontFamily = Bangers, fontSize = 28.sp, color = Palette.Ink))
        Box(
            Modifier
                .width(92.dp)
                .height(42.dp)
                .comicPanel(RoundedCornerShape(21.dp), if (on) Palette.Orange else Palette.Brown.copy(alpha = 0.5f), stroke = 3.dp, shadow = 2.dp),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            ComicText(if (on) "ON " else " OFF", 22.sp, Modifier.padding(horizontal = 10.dp), shadow = false)
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    ScreenScaffold("SOBRE", onBack) {
        SpeechBubble(Content.ENGENHARIA, BubbleStyle.CAPTION, fontSize = 20.sp, maxWidth = 320.dp)
        Spacer(Modifier.height(16.dp))
        val body = TextStyle(fontFamily = Bangers, fontSize = 19.sp, lineHeight = 24.sp, color = Palette.Ink, textAlign = TextAlign.Start)
        Column(
            Modifier.fillMaxWidth().comicPanel(RoundedCornerShape(12.dp), Palette.Paper, stroke = 4.dp, shadow = 6.dp).padding(16.dp),
        ) {
            Text("TAP SERIOUS é um arcade de toque ridículo: o Henrique, engenheiro eletrotécnico, parte mesas com a máxima seriedade. Tu tocas no ecrã. A mesa não sobrevive. O Cachopas fica aterrorizado.", style = body)
            Spacer(Modifier.height(10.dp))
            Text("COMO JOGAR: toca em qualquer sítio. Toques rápidos fazem COMBO e multiplicam os pontos. Cada mesa tem integridade — parte-a e aparece outra.", style = body)
            Spacer(Modifier.height(10.dp))
            Text("Paródia entre amigos. Nenhuma mesa real foi magoada (até ver).", style = body)
            Spacer(Modifier.height(10.dp))
            Text("Fonte Bangers (SIL Open Font License). Sons gerados por síntese. Sem anúncios, sem internet, sem login.", style = body.copy(fontSize = 15.sp, color = Palette.Brown))
            Spacer(Modifier.height(6.dp))
            Text("Versão ${BuildConfig.VERSION_NAME}", style = body.copy(fontSize = 15.sp, color = Palette.Brown))
        }
    }
}
