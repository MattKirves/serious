package com.tapserious.todos.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tapserious.todos.R
import com.tapserious.todos.game.OfflineReport
import com.tapserious.todos.game.Portugal
import com.tapserious.todos.game.SiteKind
import com.tapserious.todos.game.Sites
import com.tapserious.todos.game.Upgrade
import com.tapserious.todos.game.compact
import com.tapserious.todos.game.duration
import com.tapserious.todos.game.euros
import com.tapserious.todos.ui.components.ComicButton
import com.tapserious.todos.ui.components.ComicText
import com.tapserious.todos.ui.components.District
import com.tapserious.todos.ui.components.PortugalMap
import com.tapserious.todos.ui.components.SpeechBubble
import com.tapserious.todos.ui.components.comicPanel
import com.tapserious.todos.game.LineStyle
import com.tapserious.todos.ui.theme.Bangers
import com.tapserious.todos.ui.theme.Palette
import com.tapserious.todos.vm.DuelView
import com.tapserious.todos.vm.GameViewModel
import com.tapserious.todos.vm.LicenseView
import com.tapserious.todos.vm.UiState
import com.tapserious.todos.vm.UpgradeView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.min

// ---------------------------------------------------------------------- MAPA

@Composable
internal fun MapTab(ui: UiState, onPick: (Int) -> Unit) {
    val context = LocalContext.current
    val districts by produceState<List<District>?>(null) {
        value = withContext(Dispatchers.Default) { PortugalMap.load(context.applicationContext) }
    }
    var selected by rememberSaveable { mutableIntStateOf(ui.chapter) }
    val measurer = rememberTextMeasurer()
    val pulse by rememberInfiniteTransition(label = "map").animateFloat(
        0f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulse",
    )
    val owned = ui.owned

    fun ownedIn(ch: Int): Int = if (owned.isEmpty()) 0 else Sites.range(ch).count { owned[it] }
    fun total(ch: Int): Int = Sites.range(ch).count()

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().weight(0.56f)) {
            val ds = districts
            if (ds == null) {
                Text("A carregar o mapa…", style = BodyText, modifier = Modifier.align(Alignment.Center))
            } else {
                Canvas(
                    Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                        .pointerInput(ds) {
                            detectTapGestures { pos ->
                                val s = min(size.width / PortugalMap.WIDTH, size.height / PortugalMap.HEIGHT)
                                val ox = (size.width - PortugalMap.WIDTH * s) / 2f
                                val oy = (size.height - PortugalMap.HEIGHT * s) / 2f
                                PortugalMap.hitTest(ds, (pos.x - ox) / s, (pos.y - oy) / s)?.let { selected = it }
                            }
                        },
                ) {
                    val s = min(size.width / PortugalMap.WIDTH, size.height / PortugalMap.HEIGHT)
                    val ox = (size.width - PortugalMap.WIDTH * s) / 2f
                    val oy = (size.height - PortugalMap.HEIGHT * s) / 2f
                    val line = 1.1.dp.toPx() / s
                    withTransform({ translate(ox, oy); scale(s, s, pivot = Offset.Zero) }) {
                        ds.forEach { d ->
                            val ch = d.chapter
                            val frac = ownedIn(ch) / total(ch).toFloat()
                            val fill = when {
                                frac >= 1f -> Palette.Yellow
                                ch == ui.chapter -> lerp(Palette.Blue, Palette.Gold, frac * 0.8f)
                                ch < ui.chapter -> Palette.Yellow
                                else -> Palette.Locked
                            }
                            d.paths.forEach { p ->
                                drawPath(p, fill)
                                drawPath(p, Palette.Paper.copy(alpha = 0.85f), style = Stroke(width = line))
                            }
                        }
                        // Contornos de destaque: capítulo atual (a pulsar) e distrito escolhido
                        ds.firstOrNull { it.chapter == ui.chapter }?.paths?.forEach { p ->
                            drawPath(p, Palette.Cyan.copy(alpha = 0.5f + 0.5f * pulse), style = Stroke(width = line * 2.6f))
                        }
                        ds.firstOrNull { it.chapter == selected }?.paths?.forEach { p ->
                            drawPath(p, Palette.Ink, style = Stroke(width = line * 4.2f))
                            drawPath(p, Palette.Paper, style = Stroke(width = line * 2.2f))
                        }
                    }
                    // Marcadores com contagem
                    ds.forEach { d ->
                        val ch = d.chapter
                        val c = Offset(ox + d.marker.x * s, oy + d.marker.y * s)
                        val locked = ch > ui.chapter
                        val label = if (locked) "${total(ch)}" else "${ownedIn(ch)}/${total(ch)}"
                        val style = TextStyle(
                            fontFamily = Bangers,
                            fontSize = 12.sp,
                            color = if (locked) Palette.Steel else Palette.Ink,
                        )
                        val layout = measurer.measure(label, style)
                        val pad = 3.dp.toPx()
                        val tl = Offset(c.x - layout.size.width / 2f - pad, c.y - layout.size.height / 2f - pad / 2)
                        val bs = Size(layout.size.width + pad * 2, layout.size.height + pad)
                        drawRoundRect(Palette.Ink, tl - Offset(1.5f, 1.5f), Size(bs.width + 3f, bs.height + 3f), CornerRadius(pad * 2))
                        drawRoundRect(if (locked) Palette.NavyDeep else Palette.Paper, tl, bs, CornerRadius(pad * 2))
                        drawText(layout, topLeft = Offset(tl.x + pad, tl.y + pad / 2))
                        val cachopasHere = Sites.inChapter(ch).any { it.kind == SiteKind.CACHOPAS && (owned.isEmpty() || !owned[it.id]) }
                        if (cachopasHere) {
                            val dot = Offset(tl.x + bs.width + 2.dp.toPx(), tl.y)
                            drawCircle(Palette.Ink, 5.dp.toPx(), dot)
                            drawCircle(Palette.Red, 3.5.dp.toPx(), dot)
                        }
                    }
                }
            }
            Text(
                "Toca num distrito para ver os concelhos",
                style = SmallText.copy(fontSize = 12.sp),
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 4.dp),
            )
        }
        Legend()
        DistrictPanel(selected, ui, onPick, Modifier.weight(0.44f))
    }
}

@Composable
private fun Legend() {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        @Composable
        fun item(color: Color, text: String, round: Boolean = false) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).comicPanel(if (round) CircleShape else RoundedCornerShape(2.dp), color, stroke = 1.5.dp, shadow = 0.dp))
                Spacer(Modifier.width(4.dp))
                Text(text, style = SmallText.copy(fontSize = 12.sp))
            }
        }
        item(Palette.Yellow, "Todos")
        item(Palette.Blue, "Em obra")
        item(Palette.Locked, "Por abrir")
        item(Palette.Red, "Cachopas", round = true)
    }
}

@Composable
private fun DistrictPanel(chapter: Int, ui: UiState, onPick: (Int) -> Unit, modifier: Modifier) {
    val ch = Portugal.chapters[chapter]
    val sites = Sites.inChapter(chapter)
    val owned = ui.owned
    val locked = chapter > ui.chapter
    val busy = ui.license != null || ui.duel != null
    val othersDone = sites.filter { it.kind != SiteKind.CAPITAL }.all { owned.getOrElse(it.id) { false } }
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .comicPanel(RoundedCornerShape(10.dp), Palette.NavyDeep, shadow = 0.dp)
            .padding(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ComicText(ch.region.uppercase(), 20.sp, color = Palette.Yellow, align = TextAlign.Start, modifier = Modifier.weight(1f))
            Text("${sites.count { owned.getOrElse(it.id) { false } }}/${sites.size}", style = TextStyle(fontFamily = Bangers, fontSize = 20.sp, color = Palette.Paper))
        }
        Text(
            when {
                locked -> "Por abrir. Primeiro tens de terminar o capítulo ${ui.chapter + 1} (${Portugal.chapters[ui.chapter].key})."
                chapter < ui.chapter || sites.all { owned.getOrElse(it.id) { false } } -> "Todos os concelhos ligados."
                else -> "Escolhe o próximo concelho. A sede (${ch.capital}) fica para o fim."
            },
            style = SmallText,
        )
        Spacer(Modifier.height(6.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(sites, key = { it.id }) { s ->
                val isOwned = owned.getOrElse(s.id) { false }
                val current = ui.site?.id == s.id
                val selectable = !locked && !isOwned && !current && !busy && chapter == ui.chapter &&
                    (s.kind != SiteKind.CAPITAL || othersDone)
                val (status, color) = when {
                    isOwned -> "LIGADO" to Palette.Yellow
                    current -> "EM OBRA" to Palette.Cyan
                    s.kind == SiteKind.CACHOPAS -> "DO CACHOPAS" to Palette.RedLight
                    s.kind == SiteKind.CAPITAL -> "SEDE" to Palette.Steel
                    locked -> "POR ABRIR" to Palette.Steel
                    else -> "LIVRE" to Palette.Paper
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(if (current) Palette.NavyLight else Color.Transparent, RoundedCornerShape(6.dp))
                        .then(if (selectable) Modifier.clickable { onPick(s.id) } else Modifier)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        s.name,
                        style = BodyText.copy(color = if (isOwned) Palette.Steel else Palette.Paper),
                        modifier = Modifier.weight(1f),
                    )
                    Text(status, style = TextStyle(fontFamily = Bangers, fontSize = 15.sp, color = color, letterSpacing = 1.sp))
                    if (selectable) {
                        Spacer(Modifier.width(8.dp))
                        Text("CONSTRUIR", style = TextStyle(fontFamily = Bangers, fontSize = 15.sp, color = Palette.Cyan))
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------- ARMAZÉM

private fun describe(u: Upgrade): String = when (u) {
    Upgrade.TOOLS -> "Mais trabalho em cada toque. A cada 25 níveis, rende ×1,8."
    Upgrade.TEAM -> "Técnicos que montam sozinhos. Continuam quando não estás, a 50 %, até 8 horas."
    Upgrade.CONTRACTS -> "Cada site rende mais 25 %: recompensa e renda. Máximo 12."
    Upgrade.COFFEE -> "O Henrique aguenta combos maiores. Máximo 8 cafés."
    Upgrade.OFFICE -> "Mais 1 segundo para carimbar os papéis na Câmara. Máximo 5."
}

@Composable
internal fun ShopTab(ui: UiState, onBuy: (Upgrade) -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().comicPanel(RoundedCornerShape(8.dp), Palette.NavyDeep, shadow = 0.dp).padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Stat("POR TOQUE", ui.tapValue.compact())
                Stat("EQUIPA", ui.autoRate.compact() + "/s")
                Stat("RENDAS", ui.rentRate.compact() + " €/s")
            }
        }
        items(ui.upgrades, key = { it.upgrade.name }) { u -> UpgradeCard(u, onBuy) }
        item {
            Text(
                "As rendas pagam-se sozinhas. Quando sais do jogo, as rendas e a equipa continuam a trabalhar (até 8 horas).",
                style = SmallText,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = SmallText.copy(fontSize = 12.sp))
        Text(value, style = TextStyle(fontFamily = Bangers, fontSize = 20.sp, color = Palette.Paper))
    }
}

@Composable
private fun UpgradeCard(u: UpgradeView, onBuy: (Upgrade) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .comicPanel(RoundedCornerShape(8.dp), Palette.NavyLight, shadow = 4.dp)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ComicText(u.upgrade.title.uppercase(), 20.sp, color = Palette.Yellow, align = TextAlign.Start)
                Spacer(Modifier.width(8.dp))
                Text("NV. ${u.level}", style = TextStyle(fontFamily = Bangers, fontSize = 16.sp, color = Palette.Cyan))
            }
            Text(describe(u.upgrade), style = SmallText.copy(color = Palette.Paper, fontSize = 13.sp, lineHeight = 17.sp))
            Text("${u.now}  ›  ${u.next}", style = SmallText.copy(color = Palette.Cyan, fontWeight = FontWeight.Bold))
        }
        Spacer(Modifier.width(10.dp))
        if (u.maxed) {
            Text("MÁX.", style = TextStyle(fontFamily = Bangers, fontSize = 22.sp, color = Palette.Yellow))
        } else {
            ComicButton(
                u.cost.euros(),
                onClick = { onBuy(u.upgrade) },
                enabled = u.affordable,
                textSize = 18.sp,
                fill = Palette.Green,
                modifier = Modifier.widthIn(min = 96.dp),
            )
        }
    }
}

// ---------------------------------------------------------------------- LICENCIAMENTO

@Composable
internal fun LicenseOverlay(l: LicenseView, vm: GameViewModel) {
    val onTaps = rememberUpdatedState<(Int, Offset) -> Unit> { n, _ -> vm.tap(n) }
    Box(
        Modifier.fillMaxSize().background(Palette.NavyDeep.copy(alpha = 0.97f)).tapCounter(onTaps),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .padding(20.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .comicPanel(RectangleShape, Palette.Paper, shadow = 6.dp)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("CÂMARA MUNICIPAL DE", style = TextStyle(fontFamily = Bangers, fontSize = 18.sp, color = Palette.Ink))
            ComicText(l.capital.uppercase(), 34.sp, color = Palette.Yellow)
            Text(
                "Carimba todos os papéis antes do fim do prazo!",
                style = TextStyle(fontSize = 15.sp, color = Palette.Ink, textAlign = TextAlign.Center),
            )
            Paperwork(l.stamped, l.papers)
            ComicText("${l.stamped.coerceAtMost(l.papers)} / ${l.papers}", 42.sp, color = Palette.Paper)
            ComicBar(l.timeLeft / l.total, if (l.timeLeft < 3f) Palette.Red else Palette.Green, height = 16.dp)
            Text(
                "${ceil(l.timeLeft.coerceAtLeast(0f)).toInt()} s · TOCA EM QUALQUER SÍTIO PARA CARIMBAR",
                style = TextStyle(fontFamily = Bangers, fontSize = 17.sp, color = Palette.Ink, textAlign = TextAlign.Center),
            )
        }
        Text(
            "DESISTIR",
            style = TextStyle(fontFamily = Bangers, fontSize = 18.sp, color = Palette.Paper),
            modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).clickable { vm.abandonMinigame() }.padding(8.dp),
        )
    }
}

/** Pilha de papéis: o de cima recebe o carimbo vermelho "APROVADO". */
@Composable
private fun Paperwork(stamped: Int, papers: Int) {
    val measurer = rememberTextMeasurer()
    Canvas(Modifier.size(230.dp, 130.dp)) {
        val left = (papers - stamped).coerceAtLeast(0)
        val pw = size.width * 0.62f
        val ph = size.height * 0.86f
        val layers = min(left, 6)
        for (i in layers downTo 0) {
            val o = Offset(size.width * 0.19f + i * 4.dp.toPx(), size.height * 0.04f + i * 3.dp.toPx())
            drawRect(Palette.Ink, o - Offset(2f, 2f), Size(pw + 4f, ph + 4f))
            drawRect(if (i == 0) Color.White else Palette.Caption, o, Size(pw, ph))
            if (i == 0) {
                for (r in 1..6) {
                    val y = o.y + ph * r / 8f
                    drawLine(Palette.Steel, Offset(o.x + pw * 0.1f, y), Offset(o.x + pw * (if (r % 3 == 0) 0.6f else 0.9f), y), strokeWidth = 2.dp.toPx())
                }
                if (stamped > 0) {
                    val center = Offset(o.x + pw * 0.55f, o.y + ph * 0.55f)
                    rotate(-14f + (stamped % 5) * 5f, pivot = center) {
                        val layout = measurer.measure(
                            "APROVADO",
                            TextStyle(fontFamily = Bangers, fontSize = 26.sp, color = Palette.Red, letterSpacing = 2.sp),
                        )
                        val tl = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f)
                        drawRect(
                            Palette.Red, tl - Offset(6f, 3f),
                            Size(layout.size.width + 12f, layout.size.height + 6f), style = Stroke(3.dp.toPx()),
                        )
                        drawText(layout, topLeft = tl)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------- DISPUTA

@Composable
internal fun DuelOverlay(d: DuelView, ui: UiState, vm: GameViewModel) {
    val onTaps = rememberUpdatedState<(Int, Offset) -> Unit> { n, _ -> vm.tap(n) }
    Box(
        Modifier.fillMaxSize().background(Palette.NavyDeep.copy(alpha = 0.97f)).tapCounter(onTaps),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(16.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ComicText("DISPUTA!", 52.sp, color = Palette.Red)
            ComicText(d.site.uppercase(), 32.sp, color = Palette.Yellow)
            Box(Modifier.fillMaxWidth().height(200.dp)) {
                Image(
                    painterResource(R.drawable.henrique), "Henrique",
                    modifier = Modifier.align(Alignment.BottomStart).width(190.dp).aspectRatio(HENRIQUE_RATIO),
                )
                Image(
                    painterResource(R.drawable.cachopas), "Cachopas",
                    modifier = Modifier.align(Alignment.BottomEnd).width(160.dp).aspectRatio(CACHOPAS_RATIO),
                )
                ComicText("VS", 46.sp, color = Palette.Yellow, modifier = Modifier.align(Alignment.Center))
                ui.cachopas?.let { b ->
                    SpeechBubble(
                        b.text, LineStyle.SPEECH, fontSize = 15.sp, maxWidth = 170.dp, tailX = 0.8f,
                        modifier = Modifier.align(Alignment.TopEnd),
                    )
                }
            }
            TugBar(d.position)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("HENRIQUE", style = TextStyle(fontFamily = Bangers, fontSize = 18.sp, color = Palette.Cyan))
                Text("${ceil(d.timeLeft.coerceAtLeast(0f)).toInt()} s", style = TextStyle(fontFamily = Bangers, fontSize = 22.sp, color = Palette.Paper))
                Text("CACHOPAS", style = TextStyle(fontFamily = Bangers, fontSize = 18.sp, color = Palette.RedLight))
            }
            ComicText("TOCA MAIS DEPRESSA DO QUE ELE!", 24.sp, color = Palette.Paper)
            Text("Leva a corda até à ponta azul antes do fim do tempo.", style = SmallText.copy(textAlign = TextAlign.Center))
        }
        Text(
            "DESISTIR",
            style = TextStyle(fontFamily = Bangers, fontSize = 18.sp, color = Palette.Paper),
            modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).clickable { vm.abandonMinigame() }.padding(8.dp),
        )
    }
}

/** Cabo de guerra: posição -1 (Cachopas) a +1 (Henrique). O Henrique puxa para a esquerda. */
@Composable
private fun TugBar(position: Float) {
    Canvas(Modifier.fillMaxWidth().height(46.dp)) {
        val r = CornerRadius(size.height / 2, size.height / 2)
        drawRoundRect(Palette.Ink, cornerRadius = r)
        val inset = 3.dp.toPx()
        val inner = Size(size.width - inset * 2, size.height - inset * 2)
        val mid = inset + inner.width / 2f
        drawRoundRect(Palette.Blue, Offset(inset, inset), Size(inner.width / 2f, inner.height), r)
        drawRoundRect(Palette.Red, Offset(mid, inset), Size(inner.width / 2f, inner.height), r)
        drawRect(Palette.Blue, Offset(mid - inner.height, inset), Size(inner.height, inner.height))
        drawRect(Palette.Red, Offset(mid, inset), Size(inner.height, inner.height))
        // corda
        val y = size.height / 2f
        drawLine(Palette.Caption, Offset(inset * 3, y), Offset(size.width - inset * 3, y), strokeWidth = 5.dp.toPx())
        // marcador (lenço) — Henrique ganha à esquerda
        val x = mid - position.coerceIn(-1f, 1f) * (inner.width / 2f - inner.height / 2f)
        drawCircle(Palette.Ink, inner.height / 2f + 2.dp.toPx(), Offset(x, y))
        drawCircle(Palette.Yellow, inner.height / 2f - 1.dp.toPx(), Offset(x, y))
        drawLine(Palette.Paper, Offset(mid, 0f), Offset(mid, size.height), strokeWidth = 2.dp.toPx())
    }
}

// ---------------------------------------------------------------------- OFFLINE

@Composable
internal fun OfflineDialog(r: OfflineReport, onOk: () -> Unit) {
    Dim {
        Column(
            Modifier
                .padding(24.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .comicPanel(RoundedCornerShape(10.dp), Palette.Paper, shadow = 6.dp)
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val ink = TextStyle(fontSize = 15.sp, color = Palette.Ink, textAlign = TextAlign.Center, lineHeight = 20.sp)
            ComicText("ENQUANTO ESTAVAS FORA", 26.sp, color = Palette.Yellow)
            Text("Estiveste fora ${r.seconds.duration()}.", style = ink)
            ComicText("+${r.money.euros()}", 34.sp, color = Palette.Green)
            Text("em rendas", style = ink)
            if (r.sitesBuilt.isNotEmpty()) {
                val names = r.sitesBuilt.map { it.name }
                val shown = names.take(6).joinToString(", ") + if (names.size > 6) " e mais ${names.size - 6}" else ""
                Text(
                    "A equipa ligou ${names.size} ${if (names.size == 1) "site" else "sites"}: $shown.",
                    style = ink.copy(fontWeight = FontWeight.Bold),
                )
            }
            Spacer(Modifier.height(4.dp))
            ComicButton("BOA!", onOk, textSize = 26.sp, fill = Palette.Blue)
        }
    }
}

@Suppress("unused")
private val unusedCircle = CircleShape
