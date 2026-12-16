package com.tapserious.todos.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tapserious.todos.R
import com.tapserious.todos.game.Blocker
import com.tapserious.todos.game.Economy
import com.tapserious.todos.game.LineStyle
import com.tapserious.todos.game.Portugal
import com.tapserious.todos.game.SiteKind
import com.tapserious.todos.game.Sites
import com.tapserious.todos.game.Upgrade
import com.tapserious.todos.game.compact
import com.tapserious.todos.game.euros
import com.tapserious.todos.ui.components.BurstShape
import com.tapserious.todos.ui.components.ComicButton
import com.tapserious.todos.ui.components.ComicText
import com.tapserious.todos.ui.components.SpeechBubble
import com.tapserious.todos.ui.components.comicPanel
import com.tapserious.todos.ui.components.drawSunburst
import com.tapserious.todos.ui.components.drawTower
import com.tapserious.todos.ui.theme.Bangers
import com.tapserious.todos.ui.theme.Palette
import com.tapserious.todos.vm.Fx
import com.tapserious.todos.vm.GameViewModel
import com.tapserious.todos.vm.UiState
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.random.Random

/** Proporções das imagens (largura / altura), para escalarem acima do tamanho natural. */
internal const val CACHOPAS_RATIO = 320f / 317f
internal const val HENRIQUE_RATIO = 760f / 737f

enum class Tab(val label: String) { OBRA("OBRA"), MAPA("MAPA"), ARMAZEM("ARMAZÉM") }

internal val SmallText = TextStyle(fontSize = 13.sp, color = Palette.Steel, fontWeight = FontWeight.Medium)
internal val BodyText = TextStyle(fontSize = 15.sp, color = Palette.Paper, lineHeight = 20.sp)

/** Conta toques (multi-toque incluído) sem consumir eventos. */
internal fun Modifier.tapCounter(onTaps: State<(Int, Offset) -> Unit>): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val ev = awaitPointerEvent()
            if (ev.type == PointerEventType.Press) {
                val downs = ev.changes.filter { it.changedToDown() }
                if (downs.isNotEmpty()) onTaps.value(downs.size, downs.first().position)
            }
        }
    }
}

/** Barra de progresso de BD. */
@Composable
internal fun ComicBar(fraction: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 12.dp) {
    Canvas(modifier.fillMaxWidth().height(height)) {
        val r = CornerRadius(size.height / 2, size.height / 2)
        drawRoundRect(Palette.Ink, cornerRadius = r)
        val inset = 2.dp.toPx()
        val inner = Size(size.width - inset * 2, size.height - inset * 2)
        drawRoundRect(Palette.NavyDeep, Offset(inset, inset), inner, r)
        val fw = inner.width * fraction.coerceIn(0f, 1f)
        if (fw > 0f) drawRoundRect(color, Offset(inset, inset), Size(fw, inner.height), r)
    }
}

@Composable
fun PlayScreen(vm: GameViewModel, onExit: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(Tab.OBRA) }
    BackHandler {
        when {
            ui.story != null -> vm.storyDone()
            ui.offline != null -> vm.dismissOffline()
            ui.license != null || ui.duel != null -> vm.abandonMinigame()
            tab != Tab.OBRA -> tab = Tab.OBRA
            else -> onExit()
        }
    }
    Box(Modifier.fillMaxSize().background(Palette.Navy)) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Hud(ui)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    Tab.OBRA -> ObraTab(vm, ui)
                    Tab.MAPA -> MapTab(ui, onPick = { id -> if (vm.select(id)) tab = Tab.OBRA })
                    Tab.ARMAZEM -> ShopTab(ui, onBuy = vm::buy)
                }
            }
            BottomBar(tab, ui.anyAffordable) { tab = it }
        }
        ui.license?.let { LicenseOverlay(it, vm) }
        ui.duel?.let { DuelOverlay(it, ui, vm) }
        ResultBanner(vm)
        ui.offline?.let { OfflineDialog(it, vm::dismissOffline) }
        ui.story?.let { s -> key(s.kind, s.chapter) { StoryOverlay(s, onDone = vm::storyDone) } }
    }
}

// ---------------------------------------------------------------------- HUD

@Composable
private fun Hud(ui: UiState) {
    Column(Modifier.fillMaxWidth().background(Palette.NavyDeep).padding(horizontal = 12.dp, vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                ComicText(ui.money.euros(), 30.sp, color = Palette.Yellow, align = TextAlign.Start)
                Text("+${ui.rentRate.compact()} €/s em rendas", style = SmallText)
            }
            Column(horizontalAlignment = Alignment.End) {
                ComicText("${ui.sitesOwned} / ${Sites.total}", 28.sp, align = TextAlign.End)
                Text("SITES LIGADOS", style = SmallText)
            }
        }
        Spacer(Modifier.height(4.dp))
        val ch = Portugal.chapters[ui.chapter]
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "CAP. ${ui.chapter + 1} · ${ch.key.uppercase()}",
                style = TextStyle(fontFamily = Bangers, fontSize = 18.sp, color = Palette.Cyan, letterSpacing = 1.sp),
                modifier = Modifier.weight(1f),
            )
            Text(
                "${ui.chapterOwned}/${ui.chapterTotal}",
                style = TextStyle(fontFamily = Bangers, fontSize = 18.sp, color = Palette.Cyan),
            )
        }
        ComicBar(ui.chapterOwned / ui.chapterTotal.toFloat().coerceAtLeast(1f), Palette.Cyan, height = 9.dp)
    }
}

@Composable
private fun BottomBar(tab: Tab, shopBadge: Boolean, onTab: (Tab) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Palette.NavyDeep).padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Tab.entries.forEach { t ->
            val selected = t == tab
            Box(
                Modifier
                    .weight(1f)
                    .height(48.dp)
                    .comicPanel(RoundedCornerShape(8.dp), if (selected) Palette.Yellow else Palette.NavyLight, shadow = if (selected) 2.dp else 4.dp)
                    .clickable(remember { MutableInteractionSource() }, null) { onTab(t) },
                contentAlignment = Alignment.Center,
            ) {
                ComicText(t.label, 22.sp, color = if (selected) Palette.Ink else Palette.Paper, outline = if (selected) Palette.Paper else Palette.Ink, shadow = false)
                if (t == Tab.ARMAZEM && shopBadge && !selected) {
                    Box(
                        Modifier.align(Alignment.TopEnd).offset(x = (-6).dp, y = 4.dp).size(14.dp)
                            .comicPanel(CircleShape, Palette.Red, stroke = 2.dp, shadow = 0.dp),
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------- OBRA

private data class Floater(
    val id: Long,
    val text: String,
    val x: Float,
    val y: Float,
    val color: Color,
    val sizeSp: Int,
    val born: Long,
    val life: Long,
    val rise: Float,
)

@Composable
private fun ObraTab(vm: GameViewModel, ui: UiState) {
    val floaters = remember { mutableStateListOf<Floater>() }
    var now by remember { mutableLongStateOf(0L) }
    var time by remember { mutableFloatStateOf(0f) }
    val kick = remember { Animatable(0f) }
    val shake = remember { Animatable(0f) }
    val flash = remember { Animatable(0f) }
    var flashColor by remember { mutableStateOf(Palette.Yellow) }
    var lastTap by remember { mutableStateOf(Offset.Zero) }
    var box by remember { mutableStateOf(IntSize.Zero) }
    var nextId by remember { mutableLongStateOf(0L) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        while (true) {
            withFrameMillis { t ->
                now = t
                time = t / 1000f
                if (floaters.isNotEmpty()) floaters.removeAll { t - it.born > it.life }
            }
        }
    }

    LaunchedEffect(Unit) {
        vm.fx.collect { f ->
            val w = box.width.toFloat()
            val h = box.height.toFloat()
            fun add(text: String, x: Float, y: Float, color: Color, sp: Int, life: Long, rise: Float) {
                if (floaters.size > 40) floaters.removeAt(0)
                floaters += Floater(++nextId, text, x, y, color, sp, now, life, rise)
            }
            when (f) {
                is Fx.Tap -> {
                    add("+${f.value.compact()}", lastTap.x + Random.nextInt(-30, 30), lastTap.y - 30f, Palette.Paper, 26, 650, h * 0.12f)
                    scope.launch { kick.snapTo(1f); kick.animateTo(0f, tween(220)) }
                }
                is Fx.Built -> {
                    add(if (f.site.kind == SiteKind.NORMAL) "LIGADO!" else "${f.site.name.uppercase()}!", w / 2, h * 0.30f, Palette.Yellow, 50, 1300, h * 0.08f)
                    add("+${f.reward.euros()}", w / 2, h * 0.42f, Palette.Green, 30, 1300, h * 0.10f)
                    scope.launch { shake.snapTo(0.8f); shake.animateTo(0f, tween(450)) }
                    flashColor = Palette.Yellow
                    scope.launch { flash.snapTo(0.45f); flash.animateTo(0f, tween(400)) }
                }
                is Fx.Stage -> add("${f.stage.label}!", w * 0.62f, h * 0.22f, Palette.Cyan, 32, 900, h * 0.06f)
                is Fx.ComboTier -> add("COMBO ${f.combo}!", w * 0.78f, h * 0.30f, Palette.Yellow, 26, 800, h * 0.08f)
                Fx.Frenzy -> {
                    flashColor = Palette.YellowLight
                    scope.launch { flash.snapTo(0.7f); flash.animateTo(0f, tween(600)) }
                    scope.launch { shake.snapTo(0.6f); shake.animateTo(0f, tween(500)) }
                }
                else -> {}
            }
        }
    }

    val frenzy = ui.frenzyLeft > 0f
    val onTaps = rememberUpdatedState<(Int, Offset) -> Unit> { n, pos ->
        lastTap = pos
        vm.tap(n)
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { box = it }
            .graphicsLayer {
                val s = shake.value
                if (s > 0f) {
                    val amp = 14.dp.toPx() * s
                    translationX = (Random.nextFloat() - 0.5f) * 2f * amp
                    translationY = (Random.nextFloat() - 0.5f) * 2f * amp
                }
            },
    ) {
        val maxW = maxWidth
        val bottomPanel = 74.dp
        // Fundo
        Canvas(Modifier.fillMaxSize()) {
            drawSunburst(
                Offset(size.width * 0.6f, size.height * 0.35f), time * 6f, 26,
                if (frenzy) Palette.Blue else Palette.Navy,
                if (frenzy) Palette.Gold.copy(alpha = 0.55f) else Palette.NavyLight,
            )
        }
        // Camada de toque (por baixo de tudo o que é interativo)
        Box(Modifier.fillMaxSize().tapCounter(onTaps))

        // Torre (à direita, para dar espaço ao Henrique)
        Canvas(
            Modifier
                .align(Alignment.TopEnd)
                .fillMaxWidth(0.80f)
                .fillMaxHeight()
                .padding(top = 64.dp, bottom = bottomPanel),
        ) {
            drawTower(ui.progress, kick.value, time, frenzy)
        }

        SiteHeader(ui, Modifier.align(Alignment.TopCenter).padding(top = 6.dp, start = 12.dp, end = 12.dp))

        // Combo e "EU TENHO TODOS!" ativo
        Column(
            Modifier.align(Alignment.TopEnd).padding(top = 70.dp, end = 10.dp),
            horizontalAlignment = Alignment.End,
        ) {
            if (ui.combo >= 3) {
                ComicText("COMBO ${ui.combo}", 24.sp, color = Palette.Yellow, align = TextAlign.End)
                Text("×" + String.format(java.util.Locale.forLanguageTag("pt-PT"), "%.2f", ui.comboMult), style = SmallText.copy(color = Palette.Paper))
            }
            if (frenzy) {
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier.comicPanel(RoundedCornerShape(6.dp), Palette.Yellow, shadow = 3.dp).padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        "TODOS! ×3 · ${ceil(ui.frenzyLeft).toInt()} s",
                        style = TextStyle(fontFamily = Bangers, fontSize = 18.sp, color = Palette.Ink),
                    )
                }
            }
        }

        // Henrique (canto inferior esquerdo) e a sua fala
        val henW = maxW * 0.40f
        Image(
            painterResource(R.drawable.henrique),
            contentDescription = "Henrique",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = bottomPanel - 6.dp)
                .offset(x = (-10).dp)
                .width(henW)
                .aspectRatio(HENRIQUE_RATIO)
                .graphicsLayer {
                    val k = kick.value
                    scaleX = 1f + k * 0.02f
                    scaleY = 1f - k * 0.02f
                    translationY = k * 4.dp.toPx()
                },
        )
        AnimatedVisibility(
            visible = ui.henrique != null && ui.license == null && ui.duel == null,
            enter = scaleIn(spring(0.5f, 500f)) + fadeIn(),
            exit = fadeOut(tween(150)),
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 6.dp, bottom = bottomPanel + henW * 0.92f),
        ) {
            val b = ui.henrique
            if (b != null) {
                key(b.id) {
                    SpeechBubble(b.text, b.style, fontSize = 17.sp, maxWidth = 210.dp, tailX = 0.3f, seed = (b.id % 9).toInt())
                }
            }
        }

        // Cachopas a espreitar pela direita
        AnimatedVisibility(
            visible = ui.cachopas != null && ui.duel == null,
            enter = slideInHorizontally { it } + fadeIn(),
            exit = slideOutHorizontally { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = bottomPanel + 4.dp),
        ) {
            Column(horizontalAlignment = Alignment.End) {
                ui.cachopas?.let { b ->
                    key(b.id) {
                        SpeechBubble(b.text, LineStyle.SPEECH, fontSize = 16.sp, maxWidth = 190.dp, tailX = 0.75f, modifier = Modifier.padding(end = 8.dp))
                    }
                }
                Image(
                    painterResource(R.drawable.cachopas),
                    contentDescription = "Cachopas",
                    modifier = Modifier.width(maxW * 0.32f).aspectRatio(CACHOPAS_RATIO).offset(x = 18.dp).graphicsLayer { rotationZ = -6f },
                )
            }
        }

        // Painel inferior: fase, progresso, números
        ProgressPanel(ui, Modifier.align(Alignment.BottomCenter).height(bottomPanel))

        // Bloqueios: licença, disputa, campanha concluída
        if (ui.blocker != Blocker.NONE) {
            BlockerPanel(ui, vm, Modifier.align(Alignment.Center).padding(horizontal = 24.dp))
        }

        // Oferta "EU TENHO TODOS!"
        if (ui.offerLeft > 0f && ui.blocker == Blocker.NONE) {
            OfferButton(ui.offerLeft, time, vm::acceptFrenzy, Modifier.align(Alignment.CenterStart).padding(start = 12.dp, bottom = 60.dp))
        }

        // Textos flutuantes
        floaters.forEach { f ->
            key(f.id) {
                val age = ((now - f.born).toFloat() / f.life).coerceIn(0f, 1f)
                ComicText(
                    f.text, f.sizeSp.sp, color = f.color,
                    modifier = Modifier
                        .layout { m, c ->
                            val p = m.measure(c.copy(minWidth = 0, minHeight = 0))
                            layout(p.width, p.height) {
                                p.place((f.x - p.width / 2f).toInt(), (f.y - f.rise * age - p.height / 2f).toInt())
                            }
                        }
                        .graphicsLayer {
                            alpha = 1f - age * age
                            val pop = if (age < 0.15f) 0.6f + age / 0.15f * 0.4f else 1f
                            scaleX = pop
                            scaleY = pop
                        },
                )
            }
        }

        // Flash
        if (flash.value > 0f) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = flash.value }.background(flashColor))
        }
    }
}

@Composable
private fun SiteHeader(ui: UiState, modifier: Modifier) {
    val site = ui.site
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (site == null) {
            ComicText("EU TENHO TODOS!", 34.sp, color = Palette.Yellow)
            return@Column
        }
        ComicText(site.name.uppercase(), if (site.name.length > 18) 28.sp else 36.sp, color = Palette.Paper)
        val (tag, color) = when (site.kind) {
            SiteKind.CAPITAL -> "SEDE DE DISTRITO" to Palette.Yellow
            SiteKind.CACHOPAS -> "SITE DO CACHOPAS" to Palette.RedLight
            SiteKind.NORMAL -> Portugal.chapters[site.chapter].region.uppercase() to Palette.Steel
        }
        Text(tag, style = TextStyle(fontFamily = Bangers, fontSize = 16.sp, color = color, letterSpacing = 1.sp))
    }
}

@Composable
private fun ProgressPanel(ui: UiState, modifier: Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .background(Palette.NavyDeep.copy(alpha = 0.92f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                when {
                    ui.site == null -> "CONCLUÍDO"
                    ui.blocker == Blocker.NEEDS_DUEL -> "À ESPERA DA DISPUTA"
                    ui.blocker == Blocker.NEEDS_LICENSE || ui.blocker == Blocker.LICENSE_COOLDOWN -> "À ESPERA DA LICENÇA"
                    else -> ui.stage.label
                },
                style = TextStyle(fontFamily = Bangers, fontSize = 20.sp, color = Palette.Cyan, letterSpacing = 1.sp),
                modifier = Modifier.weight(1f),
            )
            Text(
                "${ui.siteWork.compact()} / ${ui.required.compact()}",
                style = TextStyle(fontFamily = Bangers, fontSize = 20.sp, color = Palette.Paper),
            )
        }
        ComicBar(ui.progress, if (ui.frenzyLeft > 0) Palette.Yellow else Palette.Green, height = 14.dp)
        Spacer(Modifier.height(3.dp))
        Text(
            "${ui.tapValue.compact()} por toque · equipa ${ui.autoRate.compact()}/s",
            style = SmallText,
        )
    }
}

@Composable
private fun BlockerPanel(ui: UiState, vm: GameViewModel, modifier: Modifier) {
    val site = ui.site
    Column(
        modifier
            .widthIn(max = 380.dp)
            .comicPanel(RoundedCornerShape(10.dp), Palette.Paper, shadow = 6.dp)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val ink = TextStyle(fontSize = 15.sp, color = Palette.Ink, textAlign = TextAlign.Center, lineHeight = 20.sp)
        when (ui.blocker) {
            Blocker.NEEDS_LICENSE, Blocker.LICENSE_COOLDOWN -> {
                val office = ui.upgrades.firstOrNull { it.upgrade == Upgrade.OFFICE }?.level ?: 0
                Text("CÂMARA MUNICIPAL DE", style = TextStyle(fontFamily = Bangers, fontSize = 18.sp, color = Palette.Ink))
                ComicText((site?.name ?: "").uppercase(), 34.sp, color = Palette.Yellow)
                Text(
                    "A sede de distrito precisa de licença. Carimba ${Economy.licensePapers(ui.chapter)} papéis em " +
                        "${Economy.licenseSeconds(office).toInt()} segundos.",
                    style = ink,
                )
                if (ui.blocker == Blocker.LICENSE_COOLDOWN) {
                    Text(
                        "Reclamação em análise… ${ceil(ui.licenseCooldown).toInt()} s",
                        style = ink.copy(color = Palette.Red, fontWeight = FontWeight.Bold),
                    )
                } else {
                    ComicButton("PEDIR LICENÇA", vm::startLicense, textSize = 26.sp, fill = Palette.Blue)
                }
            }
            Blocker.NEEDS_DUEL -> {
                Text("SITE DO CACHOPAS", style = TextStyle(fontFamily = Bangers, fontSize = 18.sp, color = Palette.Red))
                ComicText((site?.name ?: "").uppercase(), 34.sp, color = Palette.Yellow)
                Text("O Cachopas não larga este site. Ganha a disputa: toca mais depressa do que ele.", style = ink)
                ComicButton("DISPUTAR!", vm::startDuel, textSize = 28.sp, fill = Palette.Red)
            }
            Blocker.ALL_DONE -> {
                ComicText("EU TENHO TODOS!", 36.sp, color = Palette.Yellow)
                Text("${Sites.total} de ${Sites.total} concelhos. Campanha ${ui.campaign} concluída.", style = ink)
                Text(
                    "Uma nova campanha recomeça do zero, mas tudo o que o Henrique produz fica " +
                        "×${(Economy.campaignMult(ui.campaign + 1)).compact()}.",
                    style = ink,
                )
                ComicButton("NOVA CAMPANHA", vm::newCampaign, textSize = 26.sp, fill = Palette.Blue)
            }
            Blocker.NONE -> {}
        }
    }
}

@Composable
private fun OfferButton(left: Float, time: Float, onClick: () -> Unit, modifier: Modifier) {
    val pulse by rememberInfiniteTransition(label = "offer").animateFloat(
        0.92f, 1.08f, infiniteRepeatable(tween(380), RepeatMode.Reverse), label = "p",
    )
    Box(
        modifier
            .size(150.dp, 112.dp)
            .graphicsLayer { scaleX = pulse; scaleY = pulse; rotationZ = -6f + kotlin.math.sin(time * 3f) * 3f }
            .comicPanel(BurstShape(14, 0.18f, 5), Palette.Yellow, shadow = 5.dp)
            .clickable(remember { MutableInteractionSource() }, null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("EU TENHO", style = TextStyle(fontFamily = Bangers, fontSize = 18.sp, color = Palette.Ink))
            Text("TODOS!", style = TextStyle(fontFamily = Bangers, fontSize = 26.sp, color = Palette.Red))
            Text("×3 · ${ceil(left).toInt()} s", style = TextStyle(fontFamily = Bangers, fontSize = 14.sp, color = Palette.Ink))
        }
    }
}

// ---------------------------------------------------------------------- banner de resultados

@Composable
private fun ResultBanner(vm: GameViewModel) {
    var banner by remember { mutableStateOf<Triple<Long, String, String?>?>(null) }
    var color by remember { mutableStateOf(Palette.Yellow) }
    LaunchedEffect(Unit) {
        var id = 0L
        vm.fx.collect { f ->
            when (f) {
                is Fx.ChapterDone -> { color = Palette.Yellow; banner = Triple(++id, f.title, "Capítulo concluído") }
                is Fx.License -> {
                    color = if (f.ok) Palette.Green else Palette.Red
                    banner = Triple(++id, if (f.ok) "LICENÇA EMITIDA!" else "INDEFERIDO!", if (f.ok) "Já podes construir na sede" else "Tenta outra vez daqui a pouco")
                }
                is Fx.Duel -> {
                    color = if (f.won) Palette.Yellow else Palette.Red
                    banner = Triple(++id, if (f.won) "${f.site.uppercase()} É DO HENRIQUE!" else "O CACHOPAS AGUENTOU!", if (f.won) "Menos um para o Cachopas" else "Tenta outra vez")
                }
                else -> {}
            }
        }
    }
    val b = banner
    LaunchedEffect(b?.first) {
        if (b != null) {
            kotlinx.coroutines.delay(2200)
            if (banner?.first == b.first) banner = null
        }
    }
    AnimatedVisibility(
        visible = b != null,
        enter = scaleIn(spring(0.45f, 400f), initialScale = 0.4f) + fadeIn(),
        exit = fadeOut(tween(250)),
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val shown = banner ?: b
            if (shown != null) {
                Column(
                    Modifier
                        .padding(24.dp)
                        .comicPanel(BurstShape(18, 0.12f, 11), color, shadow = 6.dp)
                        .padding(horizontal = 40.dp, vertical = 44.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ComicText(shown.second, 34.sp, color = Palette.Paper)
                    shown.third?.let { Text(it, style = TextStyle(fontFamily = Bangers, fontSize = 18.sp, color = Palette.Ink, textAlign = TextAlign.Center)) }
                }
            }
        }
    }
}

@Composable
internal fun Dim(modifier: Modifier = Modifier, alpha: Float = 0.72f, content: @Composable () -> Unit) {
    Box(
        modifier.fillMaxSize().background(Color.Black.copy(alpha = alpha))
            .clickable(remember { MutableInteractionSource() }, null) { },
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Suppress("unused")
private val unusedShape = RectangleShape
