package com.tapserious.todos.game

import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** O que impede a obra de avançar com toques. */
enum class Blocker { NONE, NEEDS_LICENSE, LICENSE_COOLDOWN, NEEDS_DUEL, ALL_DONE }

/** Fases visuais da torre. */
enum class TowerStage(val label: String) {
    FOUNDATION("FUNDAÇÃO"), MAST("MASTRO"), ANTENNAS("ANTENAS"), POWER("ENERGIA");

    companion object {
        fun of(progress: Double): TowerStage = when {
            progress < 0.20 -> FOUNDATION
            progress < 0.60 -> MAST
            progress < 0.85 -> ANTENNAS
            else -> POWER
        }
    }
}

sealed interface GameEvent {
    data class SiteBuilt(val site: Site, val reward: Double, val viaDuel: Boolean) : GameEvent
    data class StageUp(val stage: TowerStage) : GameEvent
    data class ChapterComplete(val chapter: Int) : GameEvent
    data object CampaignComplete : GameEvent
    data class LicenseResult(val ok: Boolean) : GameEvent
    data class DuelResult(val won: Boolean, val site: Site) : GameEvent
    data object FrenzyOffer : GameEvent
    data object FrenzyStart : GameEvent
    data object FrenzyEnd : GameEvent
    data class Purchased(val upgrade: Upgrade, val level: Int) : GameEvent
    data class ComboTier(val combo: Int) : GameEvent
}

/** Licenciamento camarário: carimbar [papers] papéis antes de o tempo acabar. */
class LicenseRun(val papers: Int, val totalSeconds: Double) {
    var stamped = 0
    var timeLeft = totalSeconds
}

/** Disputa com o Cachopas: cabo de guerra. [position] vai de -1 (Cachopas ganha) a +1 (Henrique ganha). */
class DuelRun(val site: Site, val cachopasSpeed: Double, val pushPerTap: Double) {
    var position = 0.0
    var timeLeft = Economy.DUEL_SECONDS
    var elapsed = 0.0
}

data class OfflineReport(val seconds: Double, val money: Double, val sitesBuilt: List<Site>)

/**
 * Motor do "EU TENHO TODOS!". Kotlin puro (sem Android) para ser testável.
 * O tempo avança só por [tick]; os toques entram por [tap].
 */
class Engine(val state: GameState, private val rnd: Random = Random.Default) {

    var combo = 0
        private set
    private var sinceTap = 99.0
    var frenzyLeft = 0.0
        private set
    var offerLeft = 0.0
        private set
    private var nextOfferIn = rnd.nextDouble(Economy.FRENZY_MIN_GAP, Economy.FRENZY_MAX_GAP)
    var license: LicenseRun? = null
        private set
    var licenseCooldown = 0.0
        private set
    var duel: DuelRun? = null
        private set

    private val events = ArrayList<GameEvent>()
    private var lastStage = TowerStage.FOUNDATION

    init {
        ensureSite()
        lastStage = TowerStage.of(progress)
    }

    fun drainEvents(): List<GameEvent> {
        if (events.isEmpty()) return emptyList()
        val copy = ArrayList(events)
        events.clear()
        return copy
    }

    // ------------------------------------------------------------------ leitura

    val sitesOwned: Int get() = state.owned.count { it }
    val allDone: Boolean get() = sitesOwned == Sites.total
    val site: Site? get() = state.currentSite.takeIf { it >= 0 }?.let { Sites.all[it] }
    val chapter: Chapter get() = Portugal.chapters[state.chapter]
    val mult: Double get() = Economy.campaignMult(state.campaign)

    fun ownedIn(chapter: Int): Int = Sites.range(chapter).count { state.owned[it] }
    fun chapterDone(chapter: Int): Boolean = ownedIn(chapter) == Sites.range(chapter).count()
    val cachopasLeft: Int get() = Sites.all.count { it.kind == SiteKind.CACHOPAS && !state.owned[it.id] }
    private val cachopasTaken: Int get() = Sites.cachopasTotal - cachopasLeft

    val required: Double
        get() = site?.let { Economy.siteWork(sitesOwned, it.kind == SiteKind.CAPITAL) } ?: 1.0
    val progress: Double get() = if (site == null) 1.0 else (state.siteWork / required).coerceIn(0.0, 1.0)
    val stage: TowerStage get() = TowerStage.of(progress)

    val comboMultiplier: Double get() = Economy.comboMult(combo, state.level(Upgrade.COFFEE))
    val frenzyMultiplier: Double get() = if (frenzyLeft > 0) Economy.FRENZY_MULT else 1.0
    val tapValue: Double
        get() = Economy.tapPower(state.level(Upgrade.TOOLS)) * comboMultiplier * frenzyMultiplier * mult
    val autoRate: Double get() = Economy.autoPower(state.level(Upgrade.TEAM)) * frenzyMultiplier * mult
    val rentRate: Double get() = state.rentBase * Economy.contractsMult(state.level(Upgrade.CONTRACTS)) * mult

    val blocker: Blocker
        get() {
            val s = site ?: return Blocker.ALL_DONE
            return when (s.kind) {
                SiteKind.CACHOPAS -> Blocker.NEEDS_DUEL
                SiteKind.CAPITAL -> when {
                    state.licensed -> Blocker.NONE
                    licenseCooldown > 0 -> Blocker.LICENSE_COOLDOWN
                    else -> Blocker.NEEDS_LICENSE
                }
                SiteKind.NORMAL -> Blocker.NONE
            }
        }

    fun cost(u: Upgrade): Double = Economy.cost(u, state.level(u))
    fun canBuy(u: Upgrade): Boolean = state.level(u) < u.maxLevel && state.money >= cost(u)

    /** Um site pode ser escolhido se for do capítulo atual, livre, e (se for sede) o último que falta. */
    fun canSelect(id: Int): Boolean {
        val s = Sites.all.getOrNull(id) ?: return false
        if (s.chapter != state.chapter || state.owned[id]) return false
        if (license != null || duel != null) return false
        if (s.kind == SiteKind.CAPITAL) {
            return Sites.range(s.chapter).all { it == id || state.owned[it] }
        }
        return true
    }

    // ------------------------------------------------------------------ ações

    /** [count] toques simultâneos (multi-toque). Devolve o trabalho feito na obra. */
    fun tap(count: Int = 1): Double {
        if (count <= 0) return 0.0
        state.totalTaps += count

        license?.let { lic ->
            lic.stamped += count
            if (lic.stamped >= lic.papers) finishLicense(true)
            return 0.0
        }
        duel?.let { d ->
            d.position += d.pushPerTap * count
            if (d.position >= 1.0) finishDuel(true)
            return 0.0
        }

        val before = combo
        combo = if (sinceTap <= Economy.COMBO_WINDOW_S) combo + count else count
        sinceTap = 0.0
        state.bestCombo = max(state.bestCombo, combo)
        if (combo / 10 > before / 10 && combo >= 10) events += GameEvent.ComboTier(combo / 10 * 10)

        if (blocker != Blocker.NONE) return 0.0
        val w = tapValue * count
        addWork(w)
        return w
    }

    fun tick(dt: Double) {
        if (dt <= 0) return
        val step = min(dt, 1.0)
        state.playSeconds += step

        val rent = rentRate * step
        state.money += rent
        state.totalMoney += rent

        sinceTap += step
        if (sinceTap > Economy.COMBO_WINDOW_S) combo = 0

        if (frenzyLeft > 0) {
            frenzyLeft -= step
            if (frenzyLeft <= 0) { frenzyLeft = 0.0; events += GameEvent.FrenzyEnd }
        }
        if (licenseCooldown > 0) licenseCooldown = max(0.0, licenseCooldown - step)

        license?.let { lic ->
            lic.timeLeft -= step
            if (lic.timeLeft <= 0) finishLicense(false)
        }
        duel?.let { d ->
            d.elapsed += step
            d.timeLeft -= step
            d.position -= d.cachopasSpeed * (1.0 + 0.35 * sin(d.elapsed * 2.3)) * step
            if (d.position <= -1.0 || d.timeLeft <= 0) finishDuel(false)
        }

        // Oferta dourada "EU TENHO TODOS!"
        if (offerLeft > 0) {
            offerLeft = max(0.0, offerLeft - step)
        } else if (frenzyLeft <= 0 && license == null && duel == null && blocker == Blocker.NONE) {
            nextOfferIn -= step
            if (nextOfferIn <= 0) {
                offerLeft = Economy.FRENZY_OFFER_SECONDS
                nextOfferIn = rnd.nextDouble(Economy.FRENZY_MIN_GAP, Economy.FRENZY_MAX_GAP)
                events += GameEvent.FrenzyOffer
            }
        }

        if (license == null && duel == null && blocker == Blocker.NONE) {
            val w = autoRate * step
            if (w > 0) addWork(w)
        }
    }

    fun acceptFrenzy(): Boolean {
        if (offerLeft <= 0) return false
        offerLeft = 0.0
        frenzyLeft = Economy.FRENZY_SECONDS
        state.frenzies++
        events += GameEvent.FrenzyStart
        return true
    }

    fun buy(u: Upgrade): Boolean {
        if (!canBuy(u)) return false
        state.money -= cost(u)
        state.levels[u.ordinal]++
        events += GameEvent.Purchased(u, state.level(u))
        return true
    }

    fun select(id: Int): Boolean {
        if (!canSelect(id)) return false
        if (state.currentSite == id) return true
        state.currentSite = id
        state.licensed = false
        state.siteWork = min(state.siteWork, required * 0.999)
        lastStage = stage
        return true
    }

    fun startLicense(): Boolean {
        if (blocker != Blocker.NEEDS_LICENSE || license != null || duel != null) return false
        license = LicenseRun(Economy.licensePapers(state.chapter), Economy.licenseSeconds(state.level(Upgrade.OFFICE)))
        combo = 0
        return true
    }

    fun startDuel(): Boolean {
        val s = site ?: return false
        if (s.kind != SiteKind.CACHOPAS || duel != null || license != null) return false
        duel = DuelRun(s, Economy.duelCachopasSpeed(cachopasTaken), Economy.duelPushPerTap(state.level(Upgrade.TOOLS)))
        combo = 0
        return true
    }

    /** Desiste do mini-jogo em curso (botão voltar). Conta como derrota. */
    fun abandonMinigame() {
        if (license != null) finishLicense(false)
        if (duel != null) finishDuel(false)
    }

    // ------------------------------------------------------------------ offline

    /** Aplica o tempo passado fora: rendas a 100 %, equipa a 50 % (só em sites normais do capítulo). */
    fun applyOffline(seconds: Double): OfflineReport {
        val secs = seconds.coerceIn(0.0, Economy.OFFLINE_CAP_SECONDS)
        if (secs < Economy.OFFLINE_MIN_SECONDS) return OfflineReport(secs, 0.0, emptyList())
        val moneyBefore = state.money
        val rent = rentRate * secs
        state.money += rent
        state.totalMoney += rent

        val built = ArrayList<Site>()
        var budget = Economy.autoPower(state.level(Upgrade.TEAM)) * mult * secs * Economy.OFFLINE_WORK_EFFICIENCY
        while (budget > 0) {
            val s = site ?: break
            if (s.kind != SiteKind.NORMAL) {
                // A equipa não negoceia com o Cachopas nem com a Câmara: procura outro site normal.
                val alt = Sites.inChapter(state.chapter).firstOrNull { it.kind == SiteKind.NORMAL && !state.owned[it.id] } ?: break
                state.currentSite = alt.id
                continue
            }
            val need = required - state.siteWork
            if (budget < need) {
                state.siteWork += budget
                state.totalWork += budget
                budget = 0.0
            } else {
                budget -= need
                state.totalWork += need
                state.siteWork = required
                completeSite(viaDuel = false)
                built += s
            }
        }
        lastStage = stage
        events.removeAll { it is GameEvent.StageUp }
        return OfflineReport(secs, state.money - moneyBefore, built)
    }

    // ------------------------------------------------------------------ campanha

    fun startNewCampaign() {
        state.campaign++
        state.campaignsDone++
        state.owned.fill(false)
        state.chapter = 0
        state.currentSite = -1
        state.siteWork = 0.0
        state.licensed = false
        state.money = 0.0
        state.rentBase = 0.0
        state.levels.fill(0)
        state.chapterIntroSeen = -1
        state.endingSeen = false
        license = null
        duel = null
        frenzyLeft = 0.0
        offerLeft = 0.0
        combo = 0
        ensureSite()
        lastStage = stage
    }

    // ------------------------------------------------------------------ interno

    private fun addWork(w: Double) {
        if (site == null) return
        state.siteWork += w
        state.totalWork += w
        val st = stage
        if (st.ordinal > lastStage.ordinal) events += GameEvent.StageUp(st)
        lastStage = st
        if (state.siteWork >= required) completeSite(viaDuel = false)
    }

    private fun completeSite(viaDuel: Boolean) {
        val s = site ?: return
        val n = sitesOwned
        val special = s.kind != SiteKind.NORMAL
        val reward = Economy.siteReward(n) * Economy.contractsMult(state.level(Upgrade.CONTRACTS)) * mult *
            (if (special) Economy.SPECIAL_REWARD else 1.0)
        state.owned[s.id] = true
        state.money += reward
        state.totalMoney += reward
        state.rentBase += Economy.RENT_FRACTION * Economy.siteReward(n)
        state.sitesBuiltAllTime++
        state.siteWork = 0.0
        state.licensed = false
        state.currentSite = -1
        events += GameEvent.SiteBuilt(s, reward, viaDuel)

        if (chapterDone(state.chapter)) {
            events += GameEvent.ChapterComplete(state.chapter)
            if (state.chapter < Sites.chapterCount - 1) state.chapter++
        }
        if (allDone) events += GameEvent.CampaignComplete
        ensureSite()
        lastStage = TowerStage.FOUNDATION
    }

    /** Garante que há uma obra ativa: normais primeiro, depois o Cachopas, a sede no fim. */
    private fun ensureSite() {
        val cur = state.currentSite
        if (cur >= 0 && !state.owned[cur] && Sites.all[cur].chapter == state.chapter) return
        state.currentSite = nextSite()
        state.siteWork = 0.0
        state.licensed = false
    }

    private fun nextSite(): Int {
        val free = Sites.inChapter(state.chapter).filter { !state.owned[it.id] }
        return (free.firstOrNull { it.kind == SiteKind.NORMAL }
            ?: free.firstOrNull { it.kind == SiteKind.CACHOPAS }
            ?: free.firstOrNull { it.kind == SiteKind.CAPITAL })?.id ?: -1
    }

    private fun finishLicense(ok: Boolean) {
        license = null
        if (ok) {
            state.licensed = true
            state.licensesOk++
        } else {
            state.licensesFailed++
            licenseCooldown = Economy.LICENSE_COOLDOWN_SECONDS
        }
        events += GameEvent.LicenseResult(ok)
    }

    private fun finishDuel(won: Boolean) {
        val d = duel ?: return
        duel = null
        events += GameEvent.DuelResult(won, d.site)
        if (won) {
            state.duelsWon++
            completeSite(viaDuel = true)
        } else {
            state.duelsLost++
        }
    }
}
