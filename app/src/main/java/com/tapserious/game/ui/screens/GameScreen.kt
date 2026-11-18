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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tapserious.game.R
import com.tapserious.game.game.Banner
import com.tapserious.game.game.BannerKind
import com.tapserious.game.game.BubbleStyle
import com.tapserious.game.game.CachopasPose
import com.tapserious.game.game.CachopasState
import com.tapserious.game.game.CachopasVariant
import com.tapserious.game.game.Content
import com.tapserious.game.game.CutsceneLine
import com.tapserious.game.game.GameEffect
import com.tapserious.game.game.GameUiState
import com.tapserious.game.game.GameViewModel
import com.tapserious.game.game.HenriqueLine
import com.tapserious.game.game.Ticker
import com.tapserious.game.game.fmt
import com.tapserious.game.ui.components.BurstShape
import com.tapserious.game.ui.components.ComicText
import com.tapserious.game.ui.components.SpeechBubble
import com.tapserious.game.ui.components.comicPanel
import com.tapserious.game.ui.components.drawSunburst
import com.tapserious.game.ui.theme.Palette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.random.Random

private const val HEN_RATIO = 737f / 760f
private const val CACH_RATIO = 317f / 320f
private const val TABLE_FAR_EDGE = 0.80f // fração da altura do Henrique onde fica o bordo do tampo

/** Geometria do palco em px (calculada para qualquer tamanho de ecrã). */
private data class StageGeo(
    val w: Float,
    val h: Float,
    val hudBottom: Float,
    val henLeft: Float,
    val henTop: Float,
    val henW: Float,
    val henH: Float,
    val tableLeft: Float,
    val tableTop: Float,
    val tableW: Float,
    val tableH: Float,
) {
    fun hand(side: Int): Offset =
        if (side < 0) Offset(henLeft + 0.085f * henW, henTop + 0.95f * henH)
        else Offset(henLeft + 0.915f * henW, henTop + 0.90f * henH)

    val head: Offset get() = Offset(henLeft + 0.55f * henW, henTop + 0.15f * henH)

    companion object {
        fun compute(w: Float, h: Float, bottomBar: Float): StageGeo {
            val hudBottom = h * 0.20f
            var tableW = w * 0.97f
            var tableH = tableW * 0.46f
            val tableBottom = h - bottomBar
            var tableTop = tableBottom - tableH
            val henHMax = (tableTop - hudBottom) / TABLE_FAR_EDGE
            val henW = min(w * 0.95f, henHMax / HEN_RATIO)
            val henH = henW * HEN_RATIO
            if (henW * 1.2f < tableW) {
                tableW = henW * 1.2f
                tableH = tableW * 0.46f
                tableTop = tableBottom - tableH
            }
            return StageGeo(
                w, h, hudBottom,
                henLeft = (w - henW) / 2f,
                henTop = tableTop - TABLE_FAR_EDGE * henH,
                henW = henW, henH = henH,
                tableLeft = (w - tableW) / 2f,
                tableTop = tableTop,
                tableW = tableW, tableH = tableH,
            )
        }
    }
}

@Composable
fun GameScreen(vm: GameViewModel, onExit: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    BackHandler { onExit() }
    LifecycleStartEffect(Unit) {
        vm.setGameVisible(true)
        onStopOrDispose { vm.setGameVisible(false) }
    }

    val density = LocalDensity.current
    val unit = density.density / 2.75f // escala de partículas relativa a um ecrã ~xxhdpi
    val ink = with(density) { 3.dp.toPx() }
    val scope = rememberCoroutineScope()
    val fx = remember { FxState() }

    // Animações de impacto
    val slam = remember { Animatable(0f) }
    var slamSide by remember { mutableIntStateOf(1) }
    var slamCrit by remember { mutableStateOf(false) }
    val shake = remember { Animatable(0f) }
    val tableKick = remember { Animatable(0f) }
    val tableDrop = remember { Animatable(0f) }
    var tableVisible by remember { mutableStateOf(true) }
    var tableSeed by remember { mutableIntStateOf(Random.nextInt()) }
    val triumph = remember { Animatable(0f) }
    val flash = remember { Animatable(0f) }
    var flashColor by remember { mutableStateOf(Color.White) }
    val lightning = remember { Animatable(0f) }
    var boltSeed by remember { mutableIntStateOf(0) }
    val scoreBump = remember { Animatable(0f) }
    val comboBump = remember { Animatable(0f) }
    var lastWordAt by remember { mutableLongStateOf(0L) }
    var geo by remember { mutableStateOf<StageGeo?>(null) }
    val comboState = rememberUpdatedState(ui.combo)

    val breathe by rememberInfiniteTransition(label = "breathe").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b",
    )

    // Ciclo de frames: partículas e rotação do fundo
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { t ->
                val dt = if (last == 0L) 0f else ((t - last) / 1e9f).coerceAtMost(0.05f)
                last = t
                fx.spin += dt * (5f + min(comboState.value, 80) * 0.5f)
                fx.update(dt, geo?.h ?: 3000f)
                fx.frame = t
            }
        }
    }

    // Efeitos vindos do ViewModel
    LaunchedEffect(Unit) {
        vm.effects.collect { e ->
            val g = geo ?: return@collect
            when (e) {
                is GameEffect.Hit -> {
                    slamSide = e.side
                    slamCrit = e.critical
                    scope.launch { slam.snapTo(1f); slam.animateTo(0f, spring(0.38f, 700f)) }
                    scope.launch { tableKick.snapTo(e.side.toFloat()); tableKick.animateTo(0f, spring(0.3f, 900f)) }
                    scope.launch { scoreBump.snapTo(1f); scoreBump.animateTo(0f, tween(160)) }
                    val p = g.hand(e.side)
                    fx.burst(p.x, p.y, (if (e.critical) 190f else 110f) * unit)
                    fx.splinters(p.x, p.y, if (e.critical) 14 else 5, unit * (if (e.critical) 1500f else 950f), unit)
                    val now = System.currentTimeMillis()
                    if (e.critical) {
                        fx.floater(Content.CRIT_WORDS.random(), p.x, p.y - 140f * unit, Palette.Red, 40.sp, 120f * unit, 800)
                        fx.sparks(p.x, p.y, 10, unit)
                        scope.launch { shake.snapTo(0.6f); shake.animateTo(0f, tween(260)) }
                        flashColor = Color.White
                        scope.launch { flash.snapTo(0.25f); flash.animateTo(0f, tween(160)) }
                    } else if (now - lastWordAt > 140) {
                        lastWordAt = now
                        fx.floater(Content.HIT_WORDS.random(), p.x, p.y - 110f * unit, Palette.Yellow, 30.sp, 90f * unit)
                    }
                    if (e.points > 1 || e.combo % 3 == 0) {
                        val x = if (e.side < 0) p.x + 90f * unit else p.x - 90f * unit
                        fx.floater("+${e.points.fmt()}", x, p.y - 40f * unit, Palette.Paper, 24.sp, 160f * unit, 700)
                    }
                }
                is GameEffect.Crack -> {
                    fx.splinters(g.tableLeft + g.tableW / 2, g.tableTop + g.tableW * 0.1f, 8, unit * 1100f, unit)
                    scope.launch { shake.snapTo(0.35f); shake.animateTo(0f, tween(220)) }
                }
                is GameEffect.Destroyed -> {
                    fx.tableExplosion(g.tableLeft, g.tableTop, g.tableW, g.tableH, unit)
                    fx.floater(e.word, g.w / 2, g.tableTop - 30f * unit, Palette.Yellow, 56.sp, 160f * unit, 1000)
                    scope.launch { shake.snapTo(1f); shake.animateTo(0f, tween(650)) }
                    flashColor = Palette.Paper
                    scope.launch { flash.snapTo(0.55f); flash.animateTo(0f, tween(320)) }
                    scope.launch {
                        tableVisible = false
                        tableDrop.snapTo(1f)
                        delay(380)
                        tableSeed = Random.nextInt()
                        tableVisible = true
                        tableDrop.animateTo(0f, spring(0.42f, 320f))
                    }
                }
                is GameEffect.ComboPop -> {
                    scope.launch { comboBump.snapTo(1f); comboBump.animateTo(0f, spring(0.3f, 400f)) }
                    fx.sparks(g.w / 2, g.hudBottom * 0.8f, 12, unit)
                }
                GameEffect.Lightning -> {
                    boltSeed = Random.nextInt()
                    scope.launch {
                        lightning.snapTo(1f)
                        repeat(3) {
                            lightning.animateTo(0.25f, tween(70)); lightning.animateTo(1f, tween(50))
                        }
                        lightning.animateTo(0f, tween(450))
                    }
                    scope.launch { shake.snapTo(0.7f); shake.animateTo(0f, tween(500)) }
                }
                is GameEffect.Flash -> {
                    flashColor = if (e.gold) Palette.Yellow else Palette.Cyan
                    scope.launch { flash.snapTo(0.7f); flash.animateTo(0f, tween(450)) }
                }
                GameEffect.Triumph -> scope.launch {
                    triumph.snapTo(1f); triumph.animateTo(0f, tween(1100, easing = LinearEasing))
                }
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Palette.Navy)) {
        // Fundo: raios de BD, gira mais depressa com combos
        Canvas(Modifier.fillMaxSize()) {
            fx.frame
            val g = geo
            val heat = (comboState.value / 60f).coerceIn(0f, 1f)
            val center = g?.head ?: Offset(size.width / 2, size.height * 0.4f)
            drawSunburst(
                center, fx.spin, 28,
                lerp(Palette.Orange, Palette.Red, heat * 0.55f),
                lerp(Palette.OrangeLight, Palette.Yellow, triumph.value * 0.8f),
            )
            drawRect(
                Brush.verticalGradient(
                    0f to Palette.Navy, 0.22f to Palette.Navy.copy(alpha = 0.55f), 0.42f to Color.Transparent,
                )
            )
            // Linhas de velocidade nas margens (mais intensas com combo)
            val lines = 10 + (heat * 20).toInt()
            val rnd = Random((fx.frame / 50_000_000L).toInt())
            repeat(lines) {
                val left = rnd.nextBoolean()
                val y = rnd.nextFloat() * size.height
                val len = size.width * (0.08f + rnd.nextFloat() * 0.12f) * (0.6f + heat)
                val x0 = if (left) 0f else size.width
                val x1 = if (left) len else size.width - len
                drawLine(Palette.Paper, Offset(x0, y), Offset(x1, y), strokeWidth = 2.5f + heat * 4f, alpha = 0.35f + heat * 0.3f)
            }
            // Aura de agressividade atrás do Henrique
            if (g != null && heat > 0.05f) {
                drawCircle(
                    Brush.radialGradient(
                        listOf(Palette.Red.copy(alpha = 0.55f * heat), Color.Transparent),
                        center = Offset(g.henLeft + g.henW / 2, g.henTop + g.henH * 0.45f),
                        radius = g.henW * 0.75f,
                    ),
                    radius = g.henW * 0.75f,
                    center = Offset(g.henLeft + g.henW / 2, g.henTop + g.henH * 0.45f),
                )
            }
        }

        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .graphicsLayer {
                    val s = shake.value
                    if (s > 0f) {
                        val amp = 22.dp.toPx() * s
                        translationX = (Random.nextFloat() - 0.5f) * 2f * amp
                        translationY = (Random.nextFloat() - 0.5f) * 2f * amp
                        rotationZ = (Random.nextFloat() - 0.5f) * 2.5f * s
                    }
                },
        ) {
            val w = constraints.maxWidth.toFloat()
            val h = constraints.maxHeight.toFloat()
            val bottomBar = with(density) { 64.dp.toPx() }
            val g = remember(w, h) { StageGeo.compute(w, h, bottomBar) }
            SideEffect { geo = g }
            val damage = remember(tableSeed) { TableDamage(tableSeed) }

            // Camada de toque: o ecrã inteiro parte a mesa (multi-toque incluído)
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.type == PointerEventType.Press) {
                                    event.changes.forEach { c ->
                                        if (c.changedToDown()) vm.onTap(if (c.position.x < size.width / 2) -1 else 1)
                                    }
                                }
                            }
                        }
                    },
            )

            val agg = (ui.combo / 50f).coerceIn(0f, 1f)
            val depth = g.henH * (if (slamCrit) 0.07f else 0.04f)

            // Henrique (corpo)
            Image(
                painterResource(R.drawable.henrique),
                contentDescription = "Henrique",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .placeAt(g.henLeft, g.henTop, 0f, 0f)
                    .size(with(density) { g.henW.toDp() }, with(density) { g.henH.toDp() })
                    .graphicsLayer {
                        fx.frame
                        val s = slam.value
                        val t = triumph.value
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        translationY = s * depth - t * g.henH * 0.03f
                        val tri = t * 0.07f
                        scaleY = 1f - 0.03f * s + 0.008f * breathe + tri
                        scaleX = 1f + 0.02f * s + tri
                        rotationZ = slamSide * 2.4f * s + (breathe - 0.5f) * 0.8f +
                            if (agg > 0.2f) (Random.nextFloat() - 0.5f) * agg * 2.2f else 0f
                    },
            )

            // Cachopas escondido atrás da mesa (à frente do Henrique, atrás do tampo)
            ui.cachopas?.takeIf { it.pose == CachopasPose.BEHIND_TABLE }?.let { c ->
                key(c.id) { CachopasActor(c, g) }
            }

            // Mesa
            if (tableVisible) {
                Canvas(
                    Modifier
                        .placeAt(g.tableLeft, g.tableTop, 0f, 0f)
                        .size(with(density) { g.tableW.toDp() }, with(density) { g.tableH.toDp() })
                        .graphicsLayer {
                            translationX = tableKick.value * 6.dp.toPx()
                            translationY = -tableDrop.value * (g.tableTop + g.tableH) +
                                slam.value * (if (slamCrit) 10.dp.toPx() else 4.dp.toPx())
                            rotationZ = tableKick.value * 0.8f
                        },
                ) {
                    drawTable(size, ui.tableStage, damage, ui.tableInspection, ink)
                }
            }

            // Mãos (por cima do tampo) — batem com mais força do lado do toque
            HandSprite(R.drawable.hand_left, g, side = -1, left = 0f, top = 585f / 737f, wFrac = 125f / 760f, hFrac = 152f / 737f, slam = { slam.value }, slamSide = slamSide, crit = slamCrit, triumph = { triumph.value }, breathe = { breathe })
            HandSprite(R.drawable.hand_right, g, side = 1, left = 630f / 760f, top = 555f / 737f, wFrac = 130f / 760f, hFrac = 145f / 737f, slam = { slam.value }, slamSide = slamSide, crit = slamCrit, triumph = { triumph.value }, breathe = { breathe })

            // Partículas e linhas de movimento
            Canvas(Modifier.fillMaxSize()) {
                fx.frame
                val s = slam.value
                if (s > 0.25f) {
                    val p = g.hand(slamSide)
                    for (i in -2..2) {
                        val x = p.x + i * 18.dp.toPx()
                        val top = p.y - g.henH * (0.42f - kotlin.math.abs(i) * 0.05f)
                        drawLine(Palette.Ink, Offset(x, top), Offset(x, p.y - g.henH * 0.12f), strokeWidth = 7.dp.toPx() * s, alpha = s)
                        drawLine(Palette.Paper, Offset(x, top), Offset(x, p.y - g.henH * 0.12f), strokeWidth = 4.dp.toPx() * s, alpha = s)
                    }
                }
                fx.draw(this, ink)
                if (lightning.value > 0f) {
                    val r = Random(boltSeed)
                    repeat(3) { i ->
                        val from = Offset(size.width * (0.15f + 0.35f * i + r.nextFloat() * 0.1f), 0f)
                        val to = if (i == 1) g.head else Offset(g.tableLeft + g.tableW * r.nextFloat(), g.tableTop + g.tableH * 0.15f)
                        drawBolt(from, to, boltSeed + i, lightning.value, 5.dp.toPx())
                    }
                }
            }

            // Cachopas (aparições à frente de tudo)
            ui.cachopas?.takeIf { it.pose != CachopasPose.BEHIND_TABLE }?.let { c ->
                key(c.id) { CachopasActor(c, g) }
            }

            // Falas do Henrique
            ui.henrique?.let { line -> key(line.id) { HenriqueBubble(line, g) } }

            // Textos flutuantes (onomatopeias, pontos)
            fx.floaters.forEach { f -> key(f.id) { FloaterView(f, fx) } }

            ui.ticker?.let { t -> key(t.id) { TickerView(t, g) } }
            ui.banner?.let { b -> key(b.id) { BannerView(b, g) } }
            ui.cutscene?.let { c -> key(c.id) { CutsceneView(c, g) } }

            Hud(ui, { scoreBump.value }, { comboBump.value }, onExit)
            BottomBar(ui, Modifier.align(Alignment.BottomCenter))
        }

        // Flash de ecrã
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = flash.value }.background(flashColor))
    }
}

@Composable
private fun HandSprite(
    res: Int, g: StageGeo, side: Int, left: Float, top: Float, wFrac: Float, hFrac: Float,
    slam: () -> Float, slamSide: Int, crit: Boolean, triumph: () -> Float, breathe: () -> Float,
) {
    val density = LocalDensity.current
    val active = crit || side == slamSide
    val depth = g.henH * (if (crit) 0.08f else 0.05f)
    Image(
        painterResource(res),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier
            .placeAt(g.henLeft + left * g.henW, g.henTop + top * g.henH, 0f, 0f)
            .size(with(density) { (wFrac * g.henW).toDp() }, with(density) { (hFrac * g.henH).toDp() })
            .graphicsLayer {
                val k = if (active) 1f else 0.3f
                val s = slam()
                val t = triumph()
                translationY = s * depth * k + breathe() * 2f - t * g.henH * 0.05f
                translationX = -side * s * depth * 0.15f * k
                rotationZ = side * s * 6f * k
                val sc = 1f + s * 0.08f * k + t * 0.06f
                scaleX = sc; scaleY = sc
            },
    )
}

@Composable
private fun Hud(ui: GameUiState, scoreBump: () -> Float, comboBump: () -> Float, onExit: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            ComicText("TAP SERIOUS", 22.sp, Modifier.align(Alignment.CenterStart).graphicsLayer { rotationZ = -3f }, color = Palette.Yellow)
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .size(44.dp)
                    .comicPanel(CircleShape, Palette.Paper, shadow = 3.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onExit),
                contentAlignment = Alignment.Center,
            ) {
                Row {
                    Box(Modifier.size(6.dp, 18.dp).background(Palette.Ink))
                    Spacer(Modifier.width(5.dp))
                    Box(Modifier.size(6.dp, 18.dp).background(Palette.Ink))
                }
            }
        }
        ComicText(
            ui.score.fmt(), 56.sp,
            Modifier.graphicsLayer { scaleX = 1f + 0.10f * scoreBump(); scaleY = scaleX },
            color = Palette.Paper, outlineFraction = 0.12f,
        )
        Box(Modifier.height(64.dp), contentAlignment = Alignment.TopCenter) {
            if (ui.combo >= 2) {
                val c = ui.combo
                val col = when {
                    c >= 50 -> Palette.Red
                    c >= 25 -> Palette.OrangeDeep
                    c >= 10 -> Palette.Orange
                    else -> Palette.Yellow
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ComicText(
                        "COMBO x$c", 34.sp,
                        Modifier.graphicsLayer {
                            val cb = comboBump()
                            val s = 1f + 0.35f * cb + min(c, 100) * 0.002f
                            scaleX = s; scaleY = s; rotationZ = -4f + cb * 6f
                        },
                        color = col,
                    )
                    if (ui.comboMultiplier > 1) {
                        ComicText("PONTOS x${ui.comboMultiplier}", 16.sp, color = Palette.Paper, shadow = false)
                    }
                }
            }
        }
        if (ui.multiplier > 1) {
            val label = ui.multiplierLabel ?: ""
            Column(
                Modifier
                    .padding(top = 2.dp)
                    .comicPanel(RoundedCornerShape(10.dp), if (ui.multiplier >= 3) Palette.Cyan else Palette.Yellow, shadow = 3.dp)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ComicText("x${ui.multiplier}  $label", 20.sp, color = Palette.Paper)
                Box(Modifier.width(140.dp).height(6.dp).background(Palette.Ink.copy(alpha = 0.3f))) {
                    Box(Modifier.fillMaxWidth(ui.multiplierRemaining).height(6.dp).background(Palette.Red))
                }
            }
        }
    }
}

@Composable
private fun BottomBar(ui: GameUiState, modifier: Modifier) {
    Column(modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ComicText("INTEGRIDADE", 13.sp, shadow = false, color = Palette.Paper)
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier
                    .weight(1f)
                    .height(10.dp)
                    .comicPanel(RectangleShape, Palette.Ink.copy(alpha = 0.5f), stroke = 2.dp, shadow = 0.dp),
            ) {
                val col = when {
                    ui.tableIntegrity > 0.55f -> Palette.Yellow
                    ui.tableIntegrity > 0.3f -> Palette.Orange
                    else -> Palette.Red
                }
                Box(Modifier.fillMaxWidth(ui.tableIntegrity).height(10.dp).background(col))
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth()) {
            StatChip("MESAS", ui.tablesDestroyed.fmt(), Modifier.weight(1f))
            StatChip("COMBO MÁX", ui.highestCombo.fmt(), Modifier.weight(1f))
            StatChip("TAPS", ui.totalTaps.fmt(), Modifier.weight(1f))
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, modifier: Modifier) {
    Column(modifier.padding(horizontal = 3.dp).comicPanel(RoundedCornerShape(8.dp), Palette.Navy, stroke = 2.dp, shadow = 2.dp).padding(vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        ComicText(label, 11.sp, color = Palette.Yellow, shadow = false, outlineFraction = 0.1f)
        ComicText(value, 17.sp, color = Palette.Paper, shadow = false, outlineFraction = 0.1f)
    }
}

@Composable
private fun FloaterView(f: Floater, fx: FxState) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(f.id) {
        p.animateTo(1f, tween(f.durationMs, easing = LinearEasing))
        fx.remove(f)
    }
    ComicText(
        f.text, f.size,
        Modifier
            .placeAt(f.x, f.y)
            .graphicsLayer {
                val t = p.value
                translationY = -f.risePx * t
                val pop = if (t < 0.15f) 0.4f + t / 0.15f * 0.8f else 1.2f - (t - 0.15f) * 0.25f
                scaleX = pop; scaleY = pop
                rotationZ = f.rotation
                alpha = if (t > 0.7f) 1f - (t - 0.7f) / 0.3f else 1f
            },
        color = f.color,
    )
}

@Composable
private fun HenriqueBubble(line: HenriqueLine, g: StageGeo) {
    val density = LocalDensity.current
    val p = remember { Animatable(0f) }
    LaunchedEffect(line.id) { p.animateTo(1f, spring(0.45f, 500f)) }
    // Balão à esquerda e acima da cabeça, sem tapar a cara
    val maxW = with(density) { (g.henLeft + g.henW * 0.40f).toDp() }.coerceAtLeast(150.dp).coerceAtMost(250.dp)
    val anchorX = with(density) { 8.dp.toPx() }
    val anchorY = g.henTop + g.henH * 0.07f
    SpeechBubble(
        line.text, line.style,
        Modifier
            .placeAt(anchorX, anchorY, 0f, 1f)
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.9f, 1f)
                scaleX = p.value; scaleY = p.value
                rotationZ = -3f
            },
        fontSize = if (line.style == BubbleStyle.SHOUT) 22.sp else 19.sp,
        maxWidth = maxW,
        tailX = 0.82f,
        seed = line.id.toInt(),
    )
}

@Composable
private fun CachopasActor(c: CachopasState, g: StageGeo) {
    val density = LocalDensity.current
    val p = remember { Animatable(0f) }
    val shiver by rememberInfiniteTransition(label = "shiver").animateFloat(
        -1f, 1f, infiniteRepeatable(tween(70, easing = LinearEasing), RepeatMode.Reverse), label = "s",
    )
    LaunchedEffect(c.id) {
        p.animateTo(1f, spring(0.5f, 420f))
        delay(c.durationMs)
        p.animateTo(0f, tween(220))
    }
    val v = p.value
    val photo = c.variant == CachopasVariant.PHOTO
    val bubbleStyle = if (c.line != null && c.line.length < 22 && c.line.endsWith("!")) BubbleStyle.SHOUT else BubbleStyle.SPEECH

    when (c.pose) {
        CachopasPose.PEEK_LEFT, CachopasPose.PEEK_RIGHT -> {
            val fromLeft = c.pose == CachopasPose.PEEK_LEFT
            val cw = g.w * 0.42f
            val ch = if (photo) cw * 460f / 566f else cw * CACH_RATIO
            val y = g.henTop + g.henH * 0.40f
            val hidden = if (fromLeft) -cw else g.w
            val shown = if (fromLeft) -cw * 0.16f else g.w - cw * 0.84f
            val x = hidden + (shown - hidden) * v
            Box(
                Modifier
                    .placeAt(x, y, 0f, 0f)
                    .size(with(density) { cw.toDp() }, with(density) { ch.toDp() })
                    .graphicsLayer {
                        rotationZ = (if (fromLeft) 14f else -14f) + shiver * 1.5f
                    },
            ) {
                CachopasImage(photo, mirror = !fromLeft)
            }
            if (c.line != null && v > 0.6f) {
                SpeechBubble(
                    c.line, bubbleStyle,
                    Modifier.placeAt(if (fromLeft) x + cw * 0.55f else x + cw * 0.45f, y + 4f, if (fromLeft) 0.2f else 0.8f, 1f, clamp = true),
                    fontSize = 18.sp, maxWidth = 190.dp, tailX = if (fromLeft) 0.2f else 0.8f, seed = c.id.toInt(),
                )
            }
            FearMarks(if (fromLeft) x + cw * 0.85f else x + cw * 0.15f, y + ch * 0.1f, v, shiver)
        }

        CachopasPose.BEHIND_TABLE -> {
            val cw = g.w * 0.36f
            val ch = cw * CACH_RATIO
            val x = if (c.fromLeft) g.tableLeft + g.tableW * 0.03f else g.tableLeft + g.tableW * 0.97f - cw
            val y = g.tableTop + ch * 0.05f - ch * 0.62f * v
            Box(
                Modifier
                    .placeAt(x, y, 0f, 0f)
                    .size(with(density) { cw.toDp() }, with(density) { ch.toDp() })
                    .graphicsLayer { rotationZ = shiver * 2f },
            ) { CachopasImage(false, mirror = !c.fromLeft) }
            if (c.line != null && v > 0.6f) {
                SpeechBubble(
                    c.line, bubbleStyle,
                    Modifier.placeAt(if (c.fromLeft) x + cw * 0.6f else x + cw * 0.4f, y - 6f, if (c.fromLeft) 0.1f else 0.9f, 1f, clamp = true),
                    fontSize = 18.sp, maxWidth = 210.dp, tailX = if (c.fromLeft) 0.15f else 0.85f, seed = c.id.toInt(),
                )
            }
        }

        CachopasPose.JUMP -> {
            val cw = g.w * 0.46f
            val ch = cw * CACH_RATIO
            val x = if (c.fromLeft) g.w * 0.02f else g.w * 0.52f
            val y = g.h - ch * 0.92f * v
            Box(
                Modifier
                    .placeAt(x, y, 0f, 0f)
                    .size(with(density) { cw.toDp() }, with(density) { ch.toDp() })
                    .graphicsLayer {
                        rotationZ = shiver * 3f
                        val s = 1f + shiver * 0.02f
                        scaleX = s; scaleY = s
                    },
            ) { CachopasImage(false, mirror = !c.fromLeft) }
            if (c.line != null && v > 0.6f) {
                SpeechBubble(
                    c.line, bubbleStyle,
                    Modifier.placeAt(x + cw / 2, y - 6f, 0.5f, 1f, clamp = true),
                    fontSize = 19.sp, maxWidth = 230.dp, tailX = if (c.fromLeft) 0.3f else 0.7f, seed = c.id.toInt(),
                )
            }
            FearMarks(x + cw * (if (c.fromLeft) 0.9f else 0.1f), y + ch * 0.05f, v, shiver)
        }

        CachopasPose.PORTRAIT -> {
            val d = g.w * 0.30f
            val cx = if (c.fromLeft) d * 0.62f else g.w - d * 0.62f
            val cy = g.hudBottom + d * 0.75f
            Box(
                Modifier
                    .placeAt(cx, cy)
                    .size(with(density) { d.toDp() })
                    .graphicsLayer { scaleX = v; scaleY = v; rotationZ = shiver * 2f }
                    .comicPanel(BurstShape(12, 0.12f, c.id.toInt()), Palette.Yellow, shadow = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(with(density) { (d * 0.72f).toDp() }).comicPanel(CircleShape, Palette.Paper, shadow = 0.dp).clip(CircleShape)) {
                    if (photo) {
                        Image(
                            painterResource(R.drawable.cachopas_photo), null,
                            contentScale = ContentScale.Crop,
                            alignment = androidx.compose.ui.BiasAlignment(-0.55f, -0.7f),
                            modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.7f; scaleY = 1.7f; transformOrigin = TransformOrigin(0.32f, 0.3f) },
                        )
                    } else {
                        Image(
                            painterResource(R.drawable.cachopas), null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.8f; scaleY = 1.8f; transformOrigin = TransformOrigin(0.62f, 0.32f) },
                        )
                    }
                }
            }
            if (c.line != null && v > 0.6f) {
                SpeechBubble(
                    c.line, bubbleStyle,
                    Modifier.placeAt(cx, cy + d * 0.5f, if (c.fromLeft) 0.15f else 0.85f, 0f, clamp = true),
                    fontSize = 18.sp, maxWidth = 220.dp, tailX = if (c.fromLeft) 0.15f else 0.85f, tailUp = true, seed = c.id.toInt(),
                )
            }
        }
    }
}

@Composable
private fun CachopasImage(photo: Boolean, mirror: Boolean) {
    if (photo) {
        Box(Modifier.fillMaxSize().comicPanel(RectangleShape, Palette.Paper, stroke = 4.dp, shadow = 5.dp).padding(5.dp)) {
            Image(painterResource(R.drawable.cachopas_photo), "Cachopas", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            ComicText(
                "PROVA FOTOGRÁFICA", 11.sp,
                Modifier.align(Alignment.BottomCenter).background(Palette.Caption).padding(horizontal = 4.dp),
                color = Palette.Ink, outline = Palette.Caption, shadow = false, outlineFraction = 0f,
            )
        }
    } else {
        Image(
            painterResource(R.drawable.cachopas), "Cachopas",
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = if (mirror) -1f else 1f },
        )
    }
}

@Composable
private fun FearMarks(x: Float, y: Float, v: Float, shiver: Float) {
    if (v < 0.5f) return
    ComicText(
        "!!", 34.sp,
        Modifier.placeAt(x, y).graphicsLayer { rotationZ = 12f + shiver * 8f; alpha = v },
        color = Palette.Red,
    )
}

@Composable
private fun TickerView(t: Ticker, g: StageGeo) {
    val blink by rememberInfiniteTransition(label = "blink").animateFloat(
        0.35f, 1f, infiniteRepeatable(tween(140), RepeatMode.Reverse), label = "bl",
    )
    Box(
        Modifier
            .placeAt(g.w / 2, g.tableTop - g.tableH * 0.08f)
            .graphicsLayer { rotationZ = 3f; alpha = blink }
            .comicPanel(RectangleShape, Palette.Red, shadow = 3.dp)
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) { ComicText(t.text, 22.sp) }
}

@Composable
private fun BannerView(b: Banner, g: StageGeo) {
    val p = remember { Animatable(0f) }
    val tilt = remember { (Random.nextFloat() - 0.5f) * 12f }
    LaunchedEffect(b.id) {
        p.animateTo(1f, spring(0.42f, 380f))
        delay((b.durationMs - 450).coerceAtLeast(200))
        p.animateTo(0f, tween(220))
    }
    val (fill, textColor) = when (b.kind) {
        BannerKind.DESTROY -> Palette.Yellow to Palette.Red
        BannerKind.INSPECTION -> Palette.Red to Palette.Paper
        BannerKind.MILESTONE -> Palette.NavyLight to Palette.Yellow
        BannerKind.CELEBRATION -> Palette.Orange to Palette.Paper
        BannerKind.EVENT -> Palette.Cyan to Palette.Paper
    }
    Box(
        Modifier
            .placeAt(g.w / 2, g.henTop + g.henH * 0.32f)
            .graphicsLayer {
                scaleX = p.value; scaleY = p.value; rotationZ = tilt
                alpha = p.value.coerceIn(0f, 1f)
            }
            .comicPanel(BurstShape(18, 0.13f, b.id.toInt()), fill, stroke = 4.dp, shadow = 7.dp)
            .padding(horizontal = 44.dp, vertical = 40.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(240.dp)) {
            ComicText(b.title, if (b.title.length > 18) 30.sp else 44.sp, color = textColor)
            if (b.subtitle != null) {
                Spacer(Modifier.height(4.dp))
                ComicText(b.subtitle, 17.sp, color = Palette.Paper)
            }
        }
    }
}

@Composable
private fun CutsceneView(c: CutsceneLine, g: StageGeo) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(c.id) { p.animateTo(1f, spring(0.6f, 300f)) }
    Box(
        Modifier
            .placeAt(g.w / 2, g.hudBottom + (g.henTop - g.hudBottom) * 0.15f + 30f)
            .graphicsLayer { rotationZ = -3f }
            .fillMaxWidth()
            .background(Palette.Ink)
            .padding(vertical = 10.dp),
    ) {
        Column(Modifier.fillMaxWidth().graphicsLayer { translationX = (1f - p.value) * 600f; alpha = p.value }) {
            Row(Modifier.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                ComicText("HENRIQUE", 14.sp, color = Palette.Yellow, shadow = false)
                Spacer(Modifier.width(8.dp))
                repeat(c.total) { i ->
                    Box(
                        Modifier.padding(horizontal = 2.dp).size(8.dp).clip(CircleShape)
                            .background(if (i <= c.index) Palette.Orange else Palette.Paper.copy(alpha = 0.3f)),
                    )
                }
            }
            ComicText(c.text, 38.sp, Modifier.fillMaxWidth().padding(horizontal = 12.dp), color = Palette.Paper, outline = Palette.Red)
        }
    }
}
