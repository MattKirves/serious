package com.tapserious.todos.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tapserious.todos.BuildConfig
import com.tapserious.todos.R
import com.tapserious.todos.game.LineStyle
import com.tapserious.todos.game.Sites
import com.tapserious.todos.ui.components.ComicButton
import com.tapserious.todos.ui.components.ComicText
import com.tapserious.todos.ui.components.SpeechBubble
import com.tapserious.todos.ui.components.comicPanel
import com.tapserious.todos.ui.components.drawSunburst
import com.tapserious.todos.ui.theme.Bangers
import com.tapserious.todos.ui.theme.Palette
import com.tapserious.todos.vm.GameViewModel

@Composable
fun MenuScreen(
    vm: GameViewModel,
    onPlay: () -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val spin by rememberInfiniteTransition(label = "menu").animateFloat(
        0f, 360f, infiniteRepeatable(tween(60_000, easing = LinearEasing)), label = "spin",
    )
    val bob by rememberInfiniteTransition(label = "bob").animateFloat(
        -1f, 1f, infiniteRepeatable(tween(1300), RepeatMode.Reverse), label = "b",
    )
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            drawSunburst(Offset(size.width / 2, size.height * 0.42f), spin, 28, Palette.Navy, Palette.NavyLight)
        }
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(8.dp))
            ComicText("EU TENHO", 58.sp, color = Palette.Yellow, outlineFraction = 0.12f)
            ComicText("TODOS!", 84.sp, color = Palette.Yellow, outlineFraction = 0.12f)
            Text(
                "Um site em cada concelho de Portugal. Os ${Sites.total}.",
                style = TextStyle(fontSize = 15.sp, color = Palette.Paper, textAlign = TextAlign.Center, fontWeight = FontWeight.Medium),
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
                Image(
                    painterResource(R.drawable.henrique), "Henrique",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxSize().padding(top = 40.dp)
                        .graphicsLayer { translationY = bob * 3.dp.toPx() },
                )
                SpeechBubble(
                    "QUANTO SITES TU TENS?", LineStyle.SHOUT,
                    fontSize = 22.sp, maxWidth = 170.dp, seed = 4,
                    modifier = Modifier.align(Alignment.TopStart).padding(top = 12.dp),
                )
            }
            Column(
                Modifier.fillMaxWidth().comicPanel(RoundedCornerShape(8.dp), Palette.NavyDeep, shadow = 0.dp).padding(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (ui.campaign > 1) "CAMPANHA ${ui.campaign}" else "CAMPANHA",
                        style = TextStyle(fontFamily = Bangers, fontSize = 18.sp, color = Palette.Cyan),
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "${ui.sitesOwned} / ${Sites.total} SITES",
                        style = TextStyle(fontFamily = Bangers, fontSize = 18.sp, color = Palette.Paper),
                    )
                }
                ComicBar(ui.sitesOwned / Sites.total.toFloat(), Palette.Yellow, height = 10.dp)
            }
            Spacer(Modifier.height(14.dp))
            ComicButton(
                if (!ui.loaded) "A CARREGAR…" else if (ui.sitesOwned > 0 || ui.campaign > 1) "CONTINUAR" else "JOGAR",
                onPlay,
                enabled = ui.loaded,
                fill = Palette.Yellow,
                textColor = Palette.Paper,
                textSize = 36.sp,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ComicButton("ESTATÍSTICAS", onStats, Modifier.weight(1f), fill = Palette.Blue, textSize = 20.sp)
                ComicButton("DEFINIÇÕES", onSettings, Modifier.weight(1f), fill = Palette.Blue, textSize = 20.sp)
            }
            Spacer(Modifier.height(10.dp))
            ComicButton("SOBRE", onAbout, Modifier.fillMaxWidth(0.5f), fill = Palette.NavyLight, textSize = 18.sp)
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun SubScreen(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    BackHandler { onBack() }
    Box(Modifier.fillMaxSize().background(Palette.Navy)) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ComicButton("‹", onBack, fill = Palette.NavyLight, textSize = 26.sp)
                Spacer(Modifier.size(12.dp))
                ComicText(title, 32.sp, color = Palette.Yellow, align = TextAlign.Start)
            }
            Spacer(Modifier.height(14.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { content() }
        }
    }
}

@Composable
fun StatsScreen(vm: GameViewModel, onBack: () -> Unit) {
    val rows = remember { vm.stats() }
    SubScreen("RELATÓRIO DE OBRA", onBack) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painterResource(R.drawable.henrique_gala), "Henrique",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(110.dp, 140.dp).clip(RoundedCornerShape(8.dp)),
            )
            Spacer(Modifier.size(12.dp))
            Column {
                ComicText("ENG.º HENRIQUE", 24.sp, color = Palette.Paper, align = TextAlign.Start)
                Text("Engenheiro eletrotécnico (e muito mais).", style = SmallText)
                Text("Sites em carteira: TODOS (ou quase).", style = SmallText)
            }
        }
        Spacer(Modifier.height(14.dp))
        Column(
            Modifier.fillMaxWidth().comicPanel(RoundedCornerShape(8.dp), Palette.NavyDeep, shadow = 0.dp).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            rows.forEach { (k, v) ->
                Row {
                    Text(k, style = BodyText, modifier = Modifier.weight(1f))
                    Text(v, style = TextStyle(fontFamily = Bangers, fontSize = 18.sp, color = Palette.Yellow))
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(vm: GameViewModel, onBack: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf(false) }
    var replayed by remember { mutableStateOf(false) }
    SubScreen("DEFINIÇÕES", onBack) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ComicButton(
                if (ui.settings.sound) "SOM: LIGADO" else "SOM: DESLIGADO",
                { vm.setSound(!ui.settings.sound) },
                Modifier.fillMaxWidth(),
                fill = if (ui.settings.sound) Palette.Blue else Palette.NavyLight,
                textSize = 24.sp,
            )
            ComicButton(
                if (ui.settings.vibration) "VIBRAÇÃO: LIGADA" else "VIBRAÇÃO: DESLIGADA",
                { vm.setVibration(!ui.settings.vibration) },
                Modifier.fillMaxWidth(),
                fill = if (ui.settings.vibration) Palette.Blue else Palette.NavyLight,
                textSize = 24.sp,
            )
            ComicButton(
                if (replayed) "PRÓLOGO NA PRÓXIMA OBRA" else "REVER O PRÓLOGO",
                { vm.replayPrologue(); replayed = true },
                Modifier.fillMaxWidth(),
                fill = Palette.NavyLight,
                textSize = 22.sp,
            )
            Spacer(Modifier.height(20.dp))
            ComicButton(
                "APAGAR PROGRESSO",
                { confirm = true },
                Modifier.fillMaxWidth(),
                fill = Palette.Red,
                textSize = 22.sp,
            )
            Text(
                "Apaga a campanha, as melhorias e as estatísticas. Não dá para desfazer.",
                style = SmallText,
            )
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Apagar tudo?") },
            text = { Text("O Henrique volta a ter 0 sites. O Cachopas fica com os 10 dele.") },
            confirmButton = { TextButton(onClick = { vm.resetAll(); confirm = false }) { Text("APAGAR") } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("CANCELAR") } },
        )
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    SubScreen("SOBRE", onBack) {
        val p = BodyText
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ComicText("EU TENHO TODOS!", 30.sp, color = Palette.Yellow, align = TextAlign.Start)
            Text("Versão ${BuildConfig.VERSION_NAME}", style = SmallText)
            Text(
                "Jogo de toque, de uma piada interna com o Henrique e o Cachopas. O objetivo é simples: " +
                    "ter um site de telecomunicações em cada um dos ${Sites.total} concelhos de Portugal " +
                    "(278 no continente, 11 na Madeira e 19 nos Açores).",
                style = p,
            )
            ComicText("COMO SE JOGA", 22.sp, color = Palette.Cyan, align = TextAlign.Start)
            Text(
                "• Toca no ecrã para montar a torre: fundação, mastro, antenas e energia.\n" +
                    "• Toques rápidos fazem combo e rendem mais.\n" +
                    "• Cada site ligado paga uma recompensa e passa a dar renda.\n" +
                    "• No Armazém compras ferramentas, equipa, contratos, café e gabinete.\n" +
                    "• A sede de cada distrito precisa de licença da Câmara: carimba os papéis a tempo.\n" +
                    "• O Cachopas tem 10 sites. Para os teres, ganha-lhe a disputa.\n" +
                    "• Quando aparecer \"EU TENHO TODOS!\", toca: tudo rende ×3 durante 10 segundos.\n" +
                    "• Fora do jogo, as rendas e a equipa continuam a trabalhar (até 8 horas).",
                style = p,
            )
            ComicText("CRÉDITOS E LICENÇAS", 22.sp, color = Palette.Cyan, align = TextAlign.Start)
            Text(
                "• Lista de concelhos: pacote \"portugal-holidays\" (MIT), revista e completada (308 concelhos).\n" +
                    "• Contornos dos distritos: \"react-map-portugal-svg\" (MIT, © Orivelton César).\n" +
                    "• Fonte Bangers: SIL Open Font License 1.1.\n" +
                    "• Sons gerados por síntese para o TAP SERIOUS.\n" +
                    "• As imagens do Henrique e do Cachopas são de uso pessoal e não estão abrangidas pela licença do código.",
                style = p,
            )
        }
    }
}
