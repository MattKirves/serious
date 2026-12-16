package com.tapserious.todos.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class EngineTest {

    private fun engine(seed: Int = 1) = Engine(GameState(), Random(seed))

    /** Toca até o site atual ficar ligado (ou até [max] toques). */
    private fun Engine.tapUntilBuilt(max: Int = 100_000): Boolean {
        val id = state.currentSite
        repeat(max) {
            tap(1)
            tick(0.05)
            if (state.owned[id]) return true
        }
        return false
    }

    @Test
    fun dadosDosConcelhos() {
        assertEquals(308, Sites.total)
        assertEquals(20, Sites.chapterCount)
        assertEquals(10, Sites.cachopasTotal)
        val expected = mapOf(
            "Aveiro" to 19, "Beja" to 14, "Braga" to 14, "Bragança" to 12, "Castelo Branco" to 11,
            "Coimbra" to 17, "Évora" to 14, "Faro" to 16, "Guarda" to 14, "Leiria" to 16, "Lisboa" to 16,
            "Portalegre" to 15, "Porto" to 18, "Santarém" to 21, "Setúbal" to 13, "Viana do Castelo" to 10,
            "Vila Real" to 14, "Viseu" to 24, "Madeira" to 11, "Açores" to 19,
        )
        Portugal.chapters.forEach { ch ->
            assertEquals(ch.key, expected[ch.key], ch.concelhos.size)
            assertEquals(ch.capital, ch.concelhos.last())
            assertEquals(ch.concelhos.size, ch.concelhos.toSet().size)
        }
        // Calheta e Lagoa existem em duas regiões diferentes; não há outros nomes repetidos.
        val dup = Sites.all.groupBy { it.name }.filterValues { it.size > 1 }.keys
        assertEquals(setOf("Calheta", "Lagoa"), dup)
    }

    @Test
    fun primeiroSiteLigaComToques() {
        val e = engine()
        val first = e.site!!
        assertEquals(SiteKind.NORMAL, first.kind)
        assertEquals(0, first.chapter)
        assertTrue(e.tapUntilBuilt())
        assertTrue(e.state.owned[first.id])
        assertEquals(1, e.sitesOwned)
        assertTrue(e.state.money > 0)
        val built = e.drainEvents().filterIsInstance<GameEvent.SiteBuilt>()
        assertEquals(first, built.single().site)
        assertTrue(e.site != first)
    }

    @Test
    fun comboAumentaETerminaSemToques() {
        val e = engine()
        repeat(15) { e.tap(1); e.tick(0.1) }
        assertEquals(15, e.combo)
        assertTrue(e.comboMultiplier > 1.0)
        e.tick(1.0)
        assertEquals(0, e.combo)
    }

    @Test
    fun comprarMelhoria() {
        val e = engine()
        assertFalse(e.buy(Upgrade.TOOLS))
        e.state.money = 1000.0
        val before = e.tapValue
        assertTrue(e.buy(Upgrade.TOOLS))
        assertEquals(1, e.state.level(Upgrade.TOOLS))
        assertTrue(e.tapValue > before)
        assertTrue(e.cost(Upgrade.TOOLS) > Economy.cost(Upgrade.TOOLS, 0))
    }

    @Test
    fun sedeExigeLicenciamento() {
        val e = engine()
        val lisboa = Sites.inChapter(0)
        lisboa.filter { it.kind != SiteKind.CAPITAL }.forEach { e.state.owned[it.id] = true }
        e.state.currentSite = lisboa.last().id
        assertEquals(Blocker.NEEDS_LICENSE, e.blocker)
        assertEquals(0.0, e.tap(5), 0.0)

        // Falhar: deixar o tempo acabar
        assertTrue(e.startLicense())
        while (e.license != null) e.tick(1.0)
        assertEquals(Blocker.LICENSE_COOLDOWN, e.blocker)
        assertTrue(e.drainEvents().contains(GameEvent.LicenseResult(false)))
        repeat(10) { e.tick(1.0) }
        assertEquals(Blocker.NEEDS_LICENSE, e.blocker)

        // Passar: carimbar todos os papéis
        assertTrue(e.startLicense())
        repeat(Economy.licensePapers(0)) { e.tap(1) }
        assertEquals(Blocker.NONE, e.blocker)
        assertTrue(e.tapUntilBuilt())
        assertEquals(1, e.state.chapter)
        assertTrue(e.drainEvents().any { it is GameEvent.ChapterComplete && it.chapter == 0 })
    }

    @Test
    fun disputaComOCachopas() {
        val e = engine()
        val cascais = Sites.all.first { it.name == "Cascais" }
        assertEquals(SiteKind.CACHOPAS, cascais.kind)
        assertTrue(e.select(cascais.id))
        assertEquals(Blocker.NEEDS_DUEL, e.blocker)

        // Sem tocar, o Cachopas ganha
        assertTrue(e.startDuel())
        repeat(40) { e.tick(0.5) }
        assertFalse(e.state.owned[cascais.id])
        assertEquals(1, e.state.duelsLost)

        // A tocar 8 vezes por segundo, o Henrique ganha
        assertTrue(e.startDuel())
        var t = 0
        while (e.duel != null && t < 200) { e.tap(1); e.tick(0.125); t++ }
        assertTrue(e.state.owned[cascais.id])
        assertEquals(1, e.state.duelsWon)
    }

    @Test
    fun sedeSoSeEscolheNoFim() {
        val e = engine()
        val lisboa = Sites.inChapter(0)
        assertFalse(e.select(lisboa.last().id))
        assertFalse(e.select(Sites.inChapter(1).first().id))
        assertTrue(e.select(lisboa[3].id))
    }

    @Test
    fun guardarECarregar() {
        val e = engine()
        e.state.money = 1234.5
        e.state.levels[Upgrade.TEAM.ordinal] = 7
        e.state.owned[3] = true
        e.state.prologueSeen = true
        val copy = GameState.decode(e.state.encode())
        assertEquals(e.state.encode(), copy.encode())
        // Dados corrompidos nunca crasham
        val bad = GameState.decode("owned=xyz\nmoney=NaN\nlevels=a,b\nchapter=999")
        assertEquals(0.0, bad.money, 0.0)
        assertEquals(19, bad.chapter)
    }

    @Test
    fun offlineSoConstroiSitesNormais() {
        val e = engine()
        e.state.levels[Upgrade.TEAM.ordinal] = 60
        e.state.rentBase = 1.0
        val r = e.applyOffline(8 * 3600.0)
        assertTrue(r.money > 0)
        assertTrue(r.sitesBuilt.isNotEmpty())
        assertTrue(r.sitesBuilt.all { it.kind == SiteKind.NORMAL && it.chapter == 0 })
        // Lisboa: 14 normais; Cascais e a sede ficam por fazer
        assertEquals(14, r.sitesBuilt.size)
        assertEquals(0, e.state.chapter)
        assertTrue(e.applyOffline(30.0).sitesBuilt.isEmpty())
    }

    /** Joga uma campanha inteira com um "bot" que toca 5x/s e compra a melhor melhoria. */
    @Test
    fun campanhaCompletaEJogavel() {
        val e = engine(42)
        val dt = 0.2
        var guard = 0
        while (!e.allDone && guard < 400_000) {
            guard++
            when (e.blocker) {
                Blocker.NEEDS_LICENSE -> e.startLicense()
                Blocker.NEEDS_DUEL -> e.startDuel()
                else -> {}
            }
            val taps = if (e.duel != null || e.license != null) 2 else 1 // ~10/s em mini-jogos, 5/s na obra
            e.tap(taps)
            if (e.offerLeft > 0) e.acceptFrenzy()
            e.tick(dt)
            // Compra gananciosa: a melhoria mais barata entre ferramentas e equipa; o resto quando sobra.
            listOf(Upgrade.TOOLS, Upgrade.TEAM).minByOrNull { e.cost(it) }?.let { e.buy(it) }
            for (u in listOf(Upgrade.CONTRACTS, Upgrade.COFFEE, Upgrade.OFFICE)) {
                if (e.cost(u) < e.state.money * 0.3) e.buy(u)
            }
            e.drainEvents()
        }
        assertTrue("campanha não terminou", e.allDone)
        val hours = e.state.playSeconds / 3600
        assertTrue("demorou ${"%.2f".format(hours)} h", hours in 0.8..4.0)
        assertEquals(Sites.total.toLong(), e.state.sitesBuiltAllTime)
        assertEquals(10, e.state.duelsWon)
        assertEquals(20, e.state.licensesOk)

        e.startNewCampaign()
        assertEquals(2, e.state.campaign)
        assertEquals(0, e.sitesOwned)
        assertEquals(2.0, e.mult, 0.0)
        assertTrue(e.site != null)
    }
}
