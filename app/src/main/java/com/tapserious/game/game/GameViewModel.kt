package com.tapserious.game.game

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tapserious.game.TapSeriousApplication
import com.tapserious.game.audio.Sfx
import com.tapserious.game.data.Settings
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class CachopasPose { PEEK_LEFT, PEEK_RIGHT, BEHIND_TABLE, JUMP, PORTRAIT }
enum class CachopasVariant { COMIC, PHOTO }
enum class BubbleStyle { SPEECH, SHOUT, CAPTION }
enum class BannerKind { DESTROY, INSPECTION, MILESTONE, CELEBRATION, EVENT }

data class CachopasState(
    val id: Long,
    val pose: CachopasPose,
    val variant: CachopasVariant,
    val line: String?,
    val durationMs: Long,
    val fromLeft: Boolean,
)

data class HenriqueLine(val id: Long, val text: String, val style: BubbleStyle)
data class CutsceneLine(val id: Long, val text: String, val index: Int, val total: Int)
data class Banner(val id: Long, val title: String, val subtitle: String?, val kind: BannerKind, val durationMs: Long)
data class Ticker(val id: Long, val text: String)

data class GameUiState(
    val loaded: Boolean = false,
    val score: Long = 0,
    val bestScore: Long = 0,
    val combo: Int = 0,
    val comboMultiplier: Int = 1,
    val totalTaps: Long = 0,
    val totalPoints: Long = 0,
    val tablesDestroyed: Long = 0,
    val highestCombo: Int = 0,
    val milestones: Set<Int> = emptySet(),
    val tableStage: Int = 1,
    val tableIntegrity: Float = 1f,
    val tableInspection: Boolean = false,
    val multiplier: Int = 1,
    val multiplierLabel: String? = null,
    val multiplierRemaining: Float = 0f,
    val cachopas: CachopasState? = null,
    val henrique: HenriqueLine? = null,
    val cutscene: CutsceneLine? = null,
    val banner: Banner? = null,
    val ticker: Ticker? = null,
)

/** Efeitos visuais instantâneos (partículas, tremor, flashes) consumidos pelo ecrã de jogo. */
sealed interface GameEffect {
    data class Hit(val side: Int, val points: Long, val critical: Boolean, val combo: Int) : GameEffect
    data class Crack(val stage: Int) : GameEffect
    data class Destroyed(val word: String) : GameEffect
    data class ComboPop(val combo: Int) : GameEffect
    data object Lightning : GameEffect
    data class Flash(val gold: Boolean) : GameEffect
    data object Triumph : GameEffect
}

class GameViewModel(app: Application) : AndroidViewModel(app) {

    private val deps = app as TapSeriousApplication
    private val repo = deps.repository
    private val sound = deps.sound
    private val haptics = deps.haptics

    private var engine: GameEngine? = null
    private val random = Random.Default

    private val _ui = MutableStateFlow(GameUiState())
    val ui: StateFlow<GameUiState> = _ui.asStateFlow()

    private val _effects = MutableSharedFlow<GameEffect>(
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val effects: SharedFlow<GameEffect> = _effects.asSharedFlow()

    val settings: StateFlow<Settings> = repo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    // --- Estado transitório das personagens / mensagens ---
    private var idSeq = 0L
    private fun nextId() = ++idSeq
    private var cachopas: CachopasState? = null
    private var cachopasUntil = 0L
    private var henrique: HenriqueLine? = null
    private var henriqueUntil = 0L
    private var cutscene: CutsceneLine? = null
    private var cutsceneJob: Job? = null
    private var banner: Banner? = null
    private var bannerUntil = 0L
    private val bannerQueue = ArrayDeque<Banner>()
    private var ticker: Ticker? = null
    private var tickerUntil = 0L

    private var lastTapAt = 0L
    private var nextCachopasAt = 0L
    private var nextPhraseAt = 0L
    private var nextEventAt = 0L
    private var dirty = false
    private var lastSaveAt = 0L
    private var directorJob: Job? = null

    init {
        viewModelScope.launch {
            settings.collect {
                sound.enabled = it.sound
                haptics.enabled = it.vibration
            }
        }
        viewModelScope.launch {
            engine = GameEngine(repo.loadProgress())
            publish()
        }
    }

    // ------------------------------------------------------------------ ciclo de vida

    fun setGameVisible(visible: Boolean) {
        if (visible) {
            if (directorJob?.isActive == true) return
            val now = SystemClock.elapsedRealtime()
            nextCachopasAt = now + random.nextLong(6_000, 14_000)
            nextPhraseAt = now + random.nextLong(3_000, 7_000)
            nextEventAt = now + random.nextLong(20_000, 35_000)
            directorJob = viewModelScope.launch { directorLoop() }
        } else {
            directorJob?.cancel()
            directorJob = null
            save()
        }
    }

    fun save() {
        engine?.let { repo.saveProgress(it.progress) }
        dirty = false
        lastSaveAt = SystemClock.elapsedRealtime()
    }

    override fun onCleared() {
        save()
        super.onCleared()
    }

    // ------------------------------------------------------------------ input

    /** side: -1 mão esquerda, 1 mão direita. */
    fun onTap(side: Int) {
        val e = engine ?: return
        val now = SystemClock.elapsedRealtime()
        lastTapAt = now
        val r = e.tap(now)
        dirty = true

        sound.slap(r.critical)
        if (r.critical) haptics.critical() else haptics.tap()
        _effects.tryEmit(GameEffect.Hit(side, r.points, r.critical, r.combo))

        if (!r.destroyed && r.stageAfter > r.stageBefore) {
            sound.play(Sfx.CRACK, 0.9f, random.nextDouble(0.9, 1.1).toFloat())
            _effects.tryEmit(GameEffect.Crack(r.stageAfter))
            if (r.stageAfter == 4) showTicker(Content.STRUCTURE_AT_RISK, now)
        }

        if (r.destroyed) onTableDestroyed(r, now)

        r.comboMilestone?.let { c ->
            sound.play(Sfx.COMBO, 0.8f, 1f + (c / 100f).coerceAtMost(0.4f))
            _effects.tryEmit(GameEffect.ComboPop(c))
            when {
                c == 25 -> showCachopas(now, Content.CACHOPAS_COMBO_25, forced = true, pose = CachopasPose.JUMP)
                c >= 50 && random.nextFloat() < 0.6f -> showCachopas(now, randomCachopasLine(), forced = true)
                else -> Unit
            }
        }

        r.newMilestones.forEach { m ->
            sound.play(Sfx.FANFARE)
            enqueueBanner(m.title, "${m.taps.fmt()} TAPS", BannerKind.MILESTONE, 2_200, now)
            if (random.nextFloat() < 0.5f) showCachopas(now, randomCachopasLine(), forced = false)
        }

        publish()
    }

    private fun onTableDestroyed(r: TapResult, now: Long) {
        sound.play(Sfx.BREAK)
        sound.play(Sfx.EXPLOSION, 0.6f, random.nextDouble(0.9, 1.1).toFloat())
        haptics.destroy()
        _effects.tryEmit(GameEffect.Destroyed(Content.BREAK_WORDS.random()))
        _effects.tryEmit(GameEffect.Triumph)

        if (r.inspectionFailed) {
            // Banner urgente: substitui o atual
            showBannerNow(Banner(nextId(), Content.INSPECTION_FAIL, "BÓNUS +${r.inspectionBonus.fmt()}", BannerKind.INSPECTION, 1_600), now)
        } else {
            showBannerNow(Banner(nextId(), Content.DESTROY_TITLES.random(), null, BannerKind.DESTROY, 1_100), now)
        }
        r.tableCelebration?.let { n ->
            enqueueBanner("$n MESAS DESTRUÍDAS!", Content.CELEBRATION_SUBTITLES.random(), BannerKind.CELEBRATION, 2_600, now)
            sound.play(Sfx.FANFARE)
        }
        when {
            random.nextFloat() < 0.25f -> showCachopas(
                now,
                if (random.nextBoolean()) Content.CACHOPAS_PANIC else randomCachopasLine(),
                forced = false,
            )
            random.nextFloat() < 0.3f -> henriqueSays(Content.PROJETO_SERIO, now, force = true)
            else -> Unit
        }
        save()
    }

    // ------------------------------------------------------------------ menu / estatísticas

    fun newMeeting() {
        engine?.newMeeting()
        save()
        publish()
    }

    fun resetAll() {
        engine?.resetAll()
        save()
        publish()
    }

    fun setSound(on: Boolean) {
        repo.setSound(on)
        sound.enabled = on
        if (on) sound.play(Sfx.POP)
    }

    fun setVibration(on: Boolean) {
        repo.setVibration(on)
        haptics.enabled = on
        if (on) haptics.event()
    }

    fun uiClick() = sound.play(Sfx.POP, 0.5f, 1.3f)

    // ------------------------------------------------------------------ realizador (eventos aleatórios)

    private suspend fun directorLoop() {
        while (viewModelScope.isActive) {
            val now = SystemClock.elapsedRealtime()
            val e = engine
            var changed = e?.tick(now) ?: false

            if (cachopas != null && now >= cachopasUntil) { cachopas = null; changed = true }
            if (henrique != null && now >= henriqueUntil) { henrique = null; changed = true }
            if (ticker != null && now >= tickerUntil) { ticker = null; changed = true }
            if (banner != null && now >= bannerUntil) { banner = null; changed = true }
            if (banner == null && bannerQueue.isNotEmpty()) {
                showBannerNow(bannerQueue.removeFirst(), now); changed = true
            }

            val active = now - lastTapAt < 8_000
            if (e != null && active) {
                if (now >= nextCachopasAt) {
                    // Às vezes só a cara aterrorizada, sem fala.
                    val line = if (random.nextFloat() < 0.25f) null else randomCachopasLine()
                    showCachopas(now, line, forced = false)
                    nextCachopasAt = now + random.nextLong(10_000, 35_000)
                }
                if (now >= nextPhraseAt) {
                    if (cutscene == null) henriqueSays(Content.HENRIQUE_RANDOM.random(), now, force = false)
                    nextPhraseAt = now + random.nextLong(7_000, 16_000)
                }
                if (now >= nextEventAt) {
                    triggerRandomEvent(now)
                    nextEventAt = now + random.nextLong(25_000, 50_000)
                }
            } else {
                // Sem atividade: adia os eventos para não aparecerem "do nada" com o jogo parado.
                nextCachopasAt = maxOf(nextCachopasAt, now + 2_000)
                nextPhraseAt = maxOf(nextPhraseAt, now + 2_000)
                nextEventAt = maxOf(nextEventAt, now + 5_000)
            }

            if (e != null && e.eventMultiplier > 1) changed = true // barra do multiplicador
            if (dirty && now - lastSaveAt > 3_000) save()
            if (changed) publish()
            delay(100)
        }
    }

    private fun triggerRandomEvent(now: Long) {
        val e = engine ?: return
        when (random.nextInt(100)) {
            in 0 until 30 -> playSequence()
            in 30 until 55 -> energyEvent(now)
            in 55 until 75 -> showCachopas(now, Content.CACHOPAS_PANIC, forced = true, pose = CachopasPose.JUMP)
            in 75 until 88 -> tenhoTodosEvent(now)
            else -> if (!e.progress.tableInspection) {
                e.startInspection()
                sound.play(Sfx.POP, 1f, 0.7f)
                enqueueBanner(Content.INSPECTION_START, "PARTE A MESA PARA REPROVAR", BannerKind.INSPECTION, 1_600, now)
            } else energyEvent(now)
        }
    }

    private fun tenhoTodosEvent(now: Long) {
        val e = engine ?: return
        e.startMultiplier(2, 8_000, Content.TENHO_TODOS, now)
        sound.play(Sfx.FANFARE, 0.9f, 1.15f)
        haptics.event()
        _effects.tryEmit(GameEffect.Flash(gold = true))
        henriqueSays(Content.TENHO_TODOS, now, force = true)
        publish()
    }

    private fun energyEvent(now: Long) {
        val e = engine ?: return
        e.startMultiplier(3, 6_000, "ENERGIA!", now)
        sound.play(Sfx.ZAP)
        haptics.event()
        _effects.tryEmit(GameEffect.Lightning)
        _effects.tryEmit(GameEffect.Flash(gold = false))
        henriqueSays(Content.ENERGIA, now, force = true)
        publish()
    }

    /** "CACHOPAS!" → "QUANTO SITES TU TENS?" → "10?" → "E VOCÊ? 10?" → "EU TENHO TODOS!" */
    private fun playSequence() {
        if (cutsceneJob?.isActive == true) return
        cutsceneJob = viewModelScope.launch {
            val lines = Content.SEQUENCE
            lines.forEachIndexed { i, text ->
                val now = SystemClock.elapsedRealtime()
                cutscene = CutsceneLine(nextId(), text, i, lines.size)
                sound.play(Sfx.POP, 0.8f, 0.8f + i * 0.08f)
                if (text == Content.DEZ) {
                    showCachopas(now, null, forced = true, pose = CachopasPose.PEEK_RIGHT, duration = 2_600)
                }
                if (text == Content.TENHO_TODOS) {
                    cutscene = null
                    tenhoTodosEvent(now)
                } else {
                    publish()
                }
                delay(if (i == lines.lastIndex) 0 else 1_350)
            }
            cutscene = null
            publish()
        }
    }

    // ------------------------------------------------------------------ helpers

    private fun randomCachopasLine() = Content.CACHOPAS_LINES.random()

    private fun showCachopas(
        now: Long,
        line: String?,
        forced: Boolean,
        pose: CachopasPose? = null,
        duration: Long? = null,
    ) {
        if (!forced && cachopas != null) return
        val p = pose ?: CachopasPose.entries.random()
        val variant = if (p != CachopasPose.JUMP && p != CachopasPose.BEHIND_TABLE && random.nextFloat() < 0.22f)
            CachopasVariant.PHOTO else CachopasVariant.COMIC
        val d = duration ?: random.nextLong(2_000, 4_000)
        cachopas = CachopasState(nextId(), p, variant, line, d, fromLeft = random.nextBoolean())
        cachopasUntil = now + d + 600
        sound.play(Sfx.POP, 0.7f, random.nextDouble(1.0, 1.35).toFloat())
        publish()
    }

    private fun henriqueSays(text: String, now: Long, force: Boolean) {
        if (!force && henrique != null) return
        val style = when {
            text in Content.HENRIQUE_SHOUTS -> BubbleStyle.SHOUT
            text.length > 28 -> BubbleStyle.CAPTION
            else -> if (random.nextBoolean()) BubbleStyle.SPEECH else BubbleStyle.CAPTION
        }
        henrique = HenriqueLine(nextId(), text, style)
        henriqueUntil = now + 2_400 + text.length * 25L
        publish()
    }

    private fun showTicker(text: String, now: Long) {
        ticker = Ticker(nextId(), text)
        tickerUntil = now + 1_500
    }

    private fun enqueueBanner(title: String, subtitle: String?, kind: BannerKind, duration: Long, now: Long) {
        val b = Banner(nextId(), title, subtitle, kind, duration)
        if (banner == null) showBannerNow(b, now) else bannerQueue.addLast(b)
    }

    private fun showBannerNow(b: Banner, now: Long) {
        banner = b
        bannerUntil = now + b.durationMs
    }

    private fun publish() {
        val e = engine ?: return
        val now = SystemClock.elapsedRealtime()
        val p = e.progress
        _ui.value = GameUiState(
            loaded = true,
            score = p.score,
            bestScore = p.bestScore,
            combo = e.combo,
            comboMultiplier = Tuning.comboMultiplier(e.combo),
            totalTaps = p.totalTaps,
            totalPoints = p.totalPoints,
            tablesDestroyed = p.tablesDestroyed,
            highestCombo = p.highestCombo,
            milestones = p.milestones,
            tableStage = e.tableStage,
            tableIntegrity = e.tableIntegrity,
            tableInspection = p.tableInspection,
            multiplier = e.activeMultiplier(now),
            multiplierLabel = e.eventLabel,
            multiplierRemaining = e.multiplierRemaining(now),
            cachopas = cachopas,
            henrique = henrique,
            cutscene = cutscene,
            banner = banner,
            ticker = ticker,
        )
    }
}
