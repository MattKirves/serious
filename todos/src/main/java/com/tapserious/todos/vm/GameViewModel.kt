package com.tapserious.todos.vm

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tapserious.todos.TodosApplication
import com.tapserious.todos.audio.Sfx
import com.tapserious.todos.data.Settings
import com.tapserious.todos.game.Blocker
import com.tapserious.todos.game.Economy
import com.tapserious.todos.game.Engine
import com.tapserious.todos.game.GameEvent
import com.tapserious.todos.game.GameState
import com.tapserious.todos.game.LineStyle
import com.tapserious.todos.game.OfflineReport
import com.tapserious.todos.game.Portugal
import com.tapserious.todos.game.Site
import com.tapserious.todos.game.SiteKind
import com.tapserious.todos.game.Sites
import com.tapserious.todos.game.Story
import com.tapserious.todos.game.StoryLine
import com.tapserious.todos.game.TowerStage
import com.tapserious.todos.game.Upgrade
import com.tapserious.todos.game.compact
import com.tapserious.todos.game.duration
import com.tapserious.todos.game.euros
import com.tapserious.todos.game.grouped
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.random.Random

enum class StoryKind { PROLOGUE, CHAPTER, EPILOGUE }

data class StoryView(val kind: StoryKind, val chapter: Int, val lines: List<StoryLine>)
data class Bubble(val id: Long, val text: String, val style: LineStyle)
data class UpgradeView(
    val upgrade: Upgrade,
    val level: Int,
    val cost: Double,
    val affordable: Boolean,
    val maxed: Boolean,
    val now: String,
    val next: String,
)
data class LicenseView(val capital: String, val papers: Int, val stamped: Int, val timeLeft: Float, val total: Float)
data class DuelView(val site: String, val position: Float, val timeLeft: Float, val total: Float)

data class UiState(
    val loaded: Boolean = false,
    val campaign: Int = 1,
    val money: Double = 0.0,
    val rentRate: Double = 0.0,
    val sitesOwned: Int = 0,
    val chapter: Int = 0,
    val chapterOwned: Int = 0,
    val chapterTotal: Int = 1,
    val site: Site? = null,
    val siteWork: Double = 0.0,
    val required: Double = 1.0,
    val progress: Float = 0f,
    val stage: TowerStage = TowerStage.FOUNDATION,
    val tapValue: Double = 1.0,
    val autoRate: Double = 0.0,
    val combo: Int = 0,
    val comboMult: Double = 1.0,
    val blocker: Blocker = Blocker.NONE,
    val licenseCooldown: Float = 0f,
    val license: LicenseView? = null,
    val duel: DuelView? = null,
    val frenzyLeft: Float = 0f,
    val offerLeft: Float = 0f,
    val upgrades: List<UpgradeView> = emptyList(),
    val anyAffordable: Boolean = false,
    val owned: List<Boolean> = emptyList(),
    val cachopasLeft: Int = 10,
    val henrique: Bubble? = null,
    val cachopas: Bubble? = null,
    val story: StoryView? = null,
    val offline: OfflineReport? = null,
    val settings: Settings = Settings(),
)

/** Efeitos instantâneos para o ecrã (partículas, textos, tremor). */
sealed interface Fx {
    data class Tap(val value: Double, val count: Int) : Fx
    data class Built(val site: Site, val reward: Double, val viaDuel: Boolean) : Fx
    data class Stage(val stage: TowerStage) : Fx
    data class ChapterDone(val title: String) : Fx
    data class License(val ok: Boolean) : Fx
    data class Duel(val won: Boolean, val site: String) : Fx
    data object Frenzy : Fx
    data class ComboTier(val combo: Int) : Fx
}

class GameViewModel(app: Application) : AndroidViewModel(app) {

    private val todos = app as TodosApplication
    private val repo = todos.repository
    private val sound = todos.sound
    private val haptics = todos.haptics

    private var engine: Engine? = null
    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    private val _fx = MutableSharedFlow<Fx>(extraBufferCapacity = 64, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val fx: SharedFlow<Fx> = _fx.asSharedFlow()

    private var running = false

    /** Só usado pelo smoke test (versão debug, extra "smoke_tap_mult"); no jogo normal é sempre 1. */
    var debugTapMultiplier = 1
    private var loop: Job? = null
    private var ownedSnapshot: List<Boolean> = emptyList()
    private var ownedCount = -1

    private var clock = 0.0 // segundos de jogo nesta sessão (para falas)
    private var nextHenrique = 6.0
    private var nextCachopas = 20.0
    private var henrique: Bubble? = null
    private var henriqueUntil = 0.0
    private var cachopas: Bubble? = null
    private var cachopasUntil = 0.0
    private var bubbleId = 0L
    private var storyHold = 0.0
    private var offline: OfflineReport? = null
    private var sinceSave = 0.0

    init {
        viewModelScope.launch {
            val st = GameState.decode(repo.loadState())
            val e = Engine(st)
            engine = e
            checkOffline(e)
            publish()
            _ui.update { it.copy(loaded = true) }
            startLoop()
        }
        viewModelScope.launch {
            repo.settings.collect { s ->
                sound.enabled = s.sound
                haptics.enabled = s.vibration
                _ui.update { it.copy(settings = s) }
            }
        }
    }

    // ------------------------------------------------------------------ ciclo de vida

    fun onStart() {
        running = true
        engine?.let { checkOffline(it); publish() }
        startLoop()
    }

    fun onStop() {
        running = false
        loop?.cancel()
        save()
    }

    private fun checkOffline(e: Engine) {
        val last = e.state.lastSavedAt
        val now = System.currentTimeMillis()
        if (last > 0 && now > last) {
            val r = e.applyOffline((now - last) / 1000.0)
            e.drainEvents()
            if (r.money > 0 || r.sitesBuilt.isNotEmpty()) offline = r
        }
        e.state.lastSavedAt = now
    }

    private fun startLoop() {
        if (!running || engine == null || loop?.isActive == true) return
        loop = viewModelScope.launch {
            var last = SystemClock.elapsedRealtime()
            while (isActive) {
                delay(33)
                val now = SystemClock.elapsedRealtime()
                val dt = ((now - last) / 1000.0).coerceIn(0.0, 0.5)
                last = now
                step(dt)
            }
        }
    }

    private fun paused(): Boolean = _ui.value.story != null || offline != null

    private fun step(dt: Double) {
        val e = engine ?: return
        if (!paused()) {
            clock += dt
            e.tick(dt)
            handleEvents(e)
            chatter(e)
            if (storyHold > 0) storyHold -= dt
        }
        sinceSave += dt
        if (sinceSave > 10) { sinceSave = 0.0; save() }
        publish()
    }

    // ------------------------------------------------------------------ ações

    fun tap(count: Int) {
        val e = engine ?: return
        if (paused() || count <= 0) return
        val inMinigame = e.license != null || e.duel != null
        val w = e.tap(count * debugTapMultiplier)
        if (inMinigame) {
            sound.play(if (e.license != null) Sfx.POP else Sfx.SLAP_1, 0.7f, Random.nextDouble(0.9, 1.2).toFloat())
            haptics.tap()
        } else if (w > 0) {
            sound.slap(false)
            haptics.tap()
            _fx.tryEmit(Fx.Tap(w, count))
        }
        handleEvents(e)
        publish()
    }

    fun buy(u: Upgrade) {
        val e = engine ?: return
        if (e.buy(u)) { handleEvents(e); publish() }
    }

    fun select(siteId: Int): Boolean {
        val e = engine ?: return false
        val ok = e.select(siteId)
        if (ok) publish()
        return ok
    }

    fun startLicense() {
        val e = engine ?: return
        if (e.startLicense()) {
            sound.play(Sfx.POP)
            henriqueSays("PAPELADA? EU TENHO TODOS OS PAPÉIS!", LineStyle.SHOUT, 3.0)
            publish()
        }
    }

    fun startDuel() {
        val e = engine ?: return
        if (e.startDuel()) {
            sound.play(Sfx.ZAP)
            haptics.event()
            cachopasSays(Story.duelStart.random(), 3.0)
            publish()
        }
    }

    fun abandonMinigame() {
        engine?.abandonMinigame()
        engine?.let { handleEvents(it) }
        publish()
    }

    fun acceptFrenzy() {
        val e = engine ?: return
        if (e.acceptFrenzy()) { handleEvents(e); publish() }
    }

    fun dismissOffline() {
        offline = null
        publish()
    }

    fun storyDone() {
        val e = engine ?: return
        val s = _ui.value.story ?: return
        when (s.kind) {
            StoryKind.PROLOGUE -> e.state.prologueSeen = true
            StoryKind.CHAPTER -> e.state.chapterIntroSeen = s.chapter
            StoryKind.EPILOGUE -> e.state.endingSeen = true
        }
        _ui.update { it.copy(story = null) }
        save()
        publish()
    }

    /** Volta a mostrar o prólogo (menu "História"). */
    fun replayPrologue() {
        val e = engine ?: return
        e.state.prologueSeen = false
        publish()
    }

    fun newCampaign() {
        val e = engine ?: return
        if (!e.allDone) return
        e.startNewCampaign()
        e.drainEvents()
        ownedCount = -1
        save()
        publish()
    }

    fun resetAll() {
        val fresh = Engine(GameState())
        fresh.state.lastSavedAt = System.currentTimeMillis()
        engine = fresh
        ownedCount = -1
        offline = null
        henrique = null
        cachopas = null
        _ui.update { it.copy(story = null) }
        save()
        publish()
    }

    fun setSound(on: Boolean) = repo.setSound(on)
    fun setVibration(on: Boolean) = repo.setVibration(on)

    fun save() {
        val e = engine ?: return
        e.state.lastSavedAt = System.currentTimeMillis()
        repo.saveState(e.state.encode())
    }

    /** Linhas do ecrã de estatísticas. */
    fun stats(): List<Pair<String, String>> {
        val e = engine ?: return emptyList()
        val s = e.state
        return listOf(
            "Campanha" to "${s.campaign}" + if (s.campaign > 1) " (produção ×${Economy.campaignMult(s.campaign).compact()})" else "",
            "Sites nesta campanha" to "${e.sitesOwned} / ${Sites.total}",
            "Sites ligados (total)" to s.sitesBuiltAllTime.grouped(),
            "Distritos completos" to "${(0 until Sites.chapterCount).count { e.chapterDone(it) }} / ${Sites.chapterCount}",
            "Sites do Cachopas por tomar" to "${e.cachopasLeft}",
            "Toques" to s.totalTaps.grouped(),
            "Maior combo" to s.bestCombo.grouped(),
            "Trabalho feito" to s.totalWork.compact(),
            "Dinheiro ganho" to s.totalMoney.euros(),
            "Disputas ganhas / perdidas" to "${s.duelsWon} / ${s.duelsLost}",
            "Licenças emitidas / indeferidas" to "${s.licensesOk} / ${s.licensesFailed}",
            "\"EU TENHO TODOS!\" ativados" to "${s.frenzies}",
            "Tempo de jogo" to s.playSeconds.duration(),
        )
    }

    // ------------------------------------------------------------------ eventos

    private fun handleEvents(e: Engine) {
        for (ev in e.drainEvents()) when (ev) {
            is GameEvent.SiteBuilt -> {
                val special = ev.site.kind != SiteKind.NORMAL
                sound.play(if (special) Sfx.FANFARE else Sfx.COMBO, if (special) 1f else 0.7f)
                haptics.event()
                _fx.tryEmit(Fx.Built(ev.site, ev.reward, ev.viaDuel))
                if (!ev.viaDuel && Random.nextFloat() < 0.35f) henriqueSays(Story.henriqueBuilt.random(), LineStyle.SHOUT, 2.2)
            }
            is GameEvent.StageUp -> {
                sound.play(Sfx.CRACK, 0.5f, 1.3f)
                _fx.tryEmit(Fx.Stage(ev.stage))
            }
            is GameEvent.ChapterComplete -> {
                sound.play(Sfx.FANFARE)
                haptics.destroy()
                _fx.tryEmit(Fx.ChapterDone(Story.chapterDoneTitle(ev.chapter)))
                storyHold = 2.8
            }
            GameEvent.CampaignComplete -> storyHold = 2.8
            is GameEvent.LicenseResult -> {
                if (ev.ok) {
                    sound.play(Sfx.FANFARE); haptics.event()
                    henriqueSays("LICENÇA EMITIDA. PROCEDIMENTO NORMAL.", LineStyle.SHOUT, 2.5)
                } else {
                    sound.play(Sfx.BREAK); haptics.destroy()
                    cachopasSays("Indeferido! Papelada incompleta!", 2.5)
                }
                _fx.tryEmit(Fx.License(ev.ok))
            }
            is GameEvent.DuelResult -> {
                if (ev.won) {
                    sound.play(Sfx.EXPLOSION); haptics.destroy()
                    cachopasSays(Story.duelHenriqueWins.random(), 3.0)
                } else {
                    sound.play(Sfx.BREAK); haptics.event()
                    cachopasSays(Story.duelCachopasWins.random(), 3.0)
                }
                _fx.tryEmit(Fx.Duel(ev.won, ev.site.name))
            }
            GameEvent.FrenzyOffer -> sound.play(Sfx.POP, 0.8f, 1.4f)
            GameEvent.FrenzyStart -> {
                sound.play(Sfx.ZAP); haptics.event()
                henriqueSays("EU TENHO TODOS!", LineStyle.SHOUT, 2.5)
                _fx.tryEmit(Fx.Frenzy)
            }
            GameEvent.FrenzyEnd -> {}
            is GameEvent.Purchased -> sound.play(Sfx.POP, 0.9f, 1.1f)
            is GameEvent.ComboTier -> {
                if (ev.combo % 20 == 0) sound.play(Sfx.COMBO, 0.5f, 1.2f)
                _fx.tryEmit(Fx.ComboTier(ev.combo))
            }
        }
    }

    /** Falas aleatórias do Henrique e aparições do Cachopas. */
    private fun chatter(e: Engine) {
        if (henrique != null && clock > henriqueUntil) henrique = null
        if (cachopas != null && clock > cachopasUntil) cachopas = null
        val busy = e.license != null || e.duel != null
        if (!busy && clock > nextHenrique) {
            henriqueSays(Story.henriqueBuilding.random(), if (Random.nextFloat() < 0.3f) LineStyle.SHOUT else LineStyle.SPEECH, 3.0)
            nextHenrique = clock + Random.nextDouble(10.0, 18.0)
        }
        if (!busy && clock > nextCachopas) {
            cachopasSays(Story.cachopasRandom.random(), 2.8)
            nextCachopas = clock + Random.nextDouble(25.0, 45.0)
        }
    }

    private fun henriqueSays(text: String, style: LineStyle, seconds: Double) {
        henrique = Bubble(++bubbleId, text, style)
        henriqueUntil = clock + seconds
        nextHenrique = maxOf(nextHenrique, clock + seconds + 4)
    }

    private fun cachopasSays(text: String, seconds: Double) {
        cachopas = Bubble(++bubbleId, text, LineStyle.SPEECH)
        cachopasUntil = clock + seconds
    }

    // ------------------------------------------------------------------ publicação

    private fun storyFor(e: Engine): StoryView? {
        val s = e.state
        return when {
            !s.prologueSeen -> StoryView(StoryKind.PROLOGUE, 0, Story.prologue)
            storyHold > 0 -> null
            e.allDone && !s.endingSeen -> StoryView(StoryKind.EPILOGUE, s.chapter, Story.epilogue)
            !e.allDone && s.chapterIntroSeen < s.chapter -> StoryView(StoryKind.CHAPTER, s.chapter, Story.chapterIntro(s.chapter))
            else -> null
        }
    }

    private fun publish() {
        val e = engine ?: return
        val s = e.state
        val count = e.sitesOwned
        if (count != ownedCount) {
            ownedCount = count
            ownedSnapshot = s.owned.toList()
        }
        val lic = e.license
        val duel = e.duel
        val ups = Upgrade.entries.map { u -> upgradeView(e, u) }
        val current = _ui.value
        _ui.value = current.copy(
            campaign = s.campaign,
            money = s.money,
            rentRate = e.rentRate,
            sitesOwned = count,
            chapter = s.chapter,
            chapterOwned = e.ownedIn(s.chapter),
            chapterTotal = Sites.range(s.chapter).count(),
            site = e.site,
            siteWork = s.siteWork,
            required = e.required,
            progress = e.progress.toFloat(),
            stage = e.stage,
            tapValue = e.tapValue,
            autoRate = e.autoRate,
            combo = e.combo,
            comboMult = e.comboMultiplier,
            blocker = e.blocker,
            licenseCooldown = e.licenseCooldown.toFloat(),
            license = lic?.let {
                LicenseView(Portugal.chapters[s.chapter].capital, it.papers, it.stamped, it.timeLeft.toFloat(), it.totalSeconds.toFloat())
            },
            duel = duel?.let { DuelView(it.site.name, it.position.toFloat(), it.timeLeft.toFloat(), Economy.DUEL_SECONDS.toFloat()) },
            frenzyLeft = e.frenzyLeft.toFloat(),
            offerLeft = e.offerLeft.toFloat(),
            upgrades = ups,
            anyAffordable = ups.any { it.affordable },
            owned = ownedSnapshot,
            cachopasLeft = e.cachopasLeft,
            henrique = henrique,
            cachopas = cachopas,
            story = current.story ?: storyFor(e),
            offline = offline,
        )
    }

    private fun upgradeView(e: Engine, u: Upgrade): UpgradeView {
        val l = e.state.level(u)
        val m = e.mult
        val maxed = l >= u.maxLevel
        fun pct(x: Double) = "×" + String.format(Locale.forLanguageTag("pt-PT"), "%.2f", x)
        val (now, next) = when (u) {
            Upgrade.TOOLS -> (Economy.tapPower(l) * m).compact() + " por toque" to (Economy.tapPower(l + 1) * m).compact() + " por toque"
            Upgrade.TEAM -> (Economy.autoPower(l) * m).compact() + "/s" to (Economy.autoPower(l + 1) * m).compact() + "/s"
            Upgrade.CONTRACTS -> pct(Economy.contractsMult(l)) to pct(Economy.contractsMult(l + 1))
            Upgrade.COFFEE -> "combo até " + pct(Economy.comboMult(9999, l)) to "combo até " + pct(Economy.comboMult(9999, l + 1))
            Upgrade.OFFICE -> "${Economy.licenseSeconds(l).toInt()} s" to "${Economy.licenseSeconds(l + 1).toInt()} s"
        }
        val cost = e.cost(u)
        return UpgradeView(u, l, cost, !maxed && e.state.money >= cost, maxed, now, if (maxed) "MÁXIMO" else next)
    }
}
