package com.tapserious.game.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameEngineTest {

    /** Random que nunca gera críticos nem inspeções (valor alto). */
    private object NoLuck : Random() {
        override fun nextBits(bitCount: Int): Int = (1 shl bitCount) - 1
        override fun nextDouble(): Double = 0.999
    }

    @Test
    fun firstTapGivesOnePoint() {
        val e = GameEngine(Progress(), NoLuck)
        val r = e.tap(1_000)
        assertEquals(1L, r.points)
        assertEquals(1, r.combo)
        assertEquals(1L, e.progress.totalTaps)
    }

    @Test
    fun quickTapsBuildComboAndSlowTapResets() {
        val e = GameEngine(Progress(), NoLuck)
        var t = 0L
        repeat(12) { t += 100; e.tap(t) }
        assertEquals(12, e.combo)
        val r = e.tap(t + Tuning.COMBO_WINDOW_MS + 1)
        assertEquals(1, r.combo)
    }

    @Test
    fun comboExpiresOnTick() {
        val e = GameEngine(Progress(), NoLuck)
        e.tap(0); e.tap(100)
        assertTrue(e.tick(100 + Tuning.COMBO_WINDOW_MS + 1))
        assertEquals(0, e.combo)
    }

    @Test
    fun comboMultipliesScore() {
        val e = GameEngine(Progress(), NoLuck)
        var t = 0L
        var last = 0L
        repeat(10) { t += 100; last = e.tap(t).points }
        assertEquals(2L, last) // combo 10 => x2
    }

    @Test
    fun everyTableEventuallyBreaksAndStagesProgress() {
        val e = GameEngine(Progress(tablesDestroyed = 1_000), NoLuck)
        assertEquals(Tuning.TABLE_MAX_HP, e.tableMaxHp)
        var t = 0L
        var stages = mutableListOf<Int>()
        var destroyed = false
        repeat(500) {
            if (destroyed) return@repeat
            t += 2_000 // sem combo: pior caso
            val r = e.tap(t)
            stages += r.stageAfter
            destroyed = r.destroyed
        }
        assertTrue(destroyed)
        assertEquals(listOf(1, 2, 3, 4, 5), stages.distinct())
        assertEquals(1_001L, e.progress.tablesDestroyed)
        assertEquals(0, e.progress.tableDamage)
    }

    @Test
    fun milestonesUnlockOnce() {
        val e = GameEngine(Progress(totalTaps = 99), NoLuck)
        val r = e.tap(0)
        assertEquals(listOf(100), r.newMilestones.map { it.taps })
        val r2 = e.tap(5_000)
        assertTrue(r2.newMilestones.isEmpty())
    }

    @Test
    fun inspectionGivesBonusWhenTableBreaks() {
        val e = GameEngine(Progress(), NoLuck)
        e.startInspection()
        var t = 0L
        var r: TapResult
        do { t += 2_000; r = e.tap(t) } while (!r.destroyed)
        assertTrue(r.inspectionFailed)
        assertTrue(r.inspectionBonus > 0)
        assertFalse(e.progress.tableInspection)
    }

    @Test
    fun eventMultiplierAppliesAndExpires() {
        val e = GameEngine(Progress(), NoLuck)
        e.startMultiplier(3, 1_000, "ENERGIA", now = 0)
        assertEquals(3L, e.tap(10).points)
        assertTrue(e.tick(1_001))
        assertEquals(1L, e.tap(5_000).points)
    }

    @Test
    fun newMeetingKeepsCareerStats() {
        val e = GameEngine(Progress(score = 500, bestScore = 500, totalTaps = 300, tablesDestroyed = 7), NoLuck)
        e.newMeeting()
        assertEquals(0L, e.progress.score)
        assertEquals(500L, e.progress.bestScore)
        assertEquals(7L, e.progress.tablesDestroyed)
    }
}
