package com.tapserious.game.game

import kotlin.math.min
import kotlin.random.Random

/** Estado persistente do jogo (guardado em DataStore). */
data class Progress(
    val score: Long = 0,
    val bestScore: Long = 0,
    val totalTaps: Long = 0,
    val totalPoints: Long = 0,
    val tablesDestroyed: Long = 0,
    val highestCombo: Int = 0,
    val milestones: Set<Int> = emptySet(),
    val tableDamage: Int = 0,
    val tableInspection: Boolean = false,
)

data class Milestone(val taps: Int, val title: String)

/** Resultado de um tap, usado pela UI para efeitos, sons e mensagens. */
data class TapResult(
    val points: Long,
    val critical: Boolean,
    val combo: Int,
    val comboMilestone: Int?,
    val stageBefore: Int,
    val stageAfter: Int,
    val destroyed: Boolean,
    val inspectionFailed: Boolean,
    val inspectionBonus: Long,
    val newMilestones: List<Milestone>,
    val tableCelebration: Long?,
    val newHighestCombo: Boolean,
)

/** Parâmetros de afinação — curva de progressão pensada para nunca frustrar. */
object Tuning {
    const val COMBO_WINDOW_MS = 650L
    const val TABLE_BASE_HP = 24
    const val TABLE_HP_STEP = 5
    const val TABLE_MAX_HP = 120

    fun tableHp(tablesDestroyed: Long): Int =
        min(TABLE_BASE_HP + TABLE_HP_STEP * tablesDestroyed, TABLE_MAX_HP.toLong()).toInt()

    /** Multiplicador de combo: x1 até 9, x2 aos 10, x3 aos 20, ... */
    fun comboMultiplier(combo: Int): Int = 1 + combo / 10

    /** Dano por tap: combos partem mesas mais depressa. */
    fun damage(combo: Int, critical: Boolean): Int = (1 + combo / 12) * (if (critical) 3 else 1)

    fun criticalChance(combo: Int): Double = 0.04 + min(combo, 50) * 0.0015

    fun stageFor(damage: Int, maxHp: Int): Int {
        val r = damage.toFloat() / maxHp
        return when {
            r >= 1f -> 5
            r >= 0.70f -> 4
            r >= 0.45f -> 3
            r >= 0.20f -> 2
            else -> 1
        }
    }

    val COMBO_MILESTONES = listOf(5, 10, 25, 50, 75, 100, 150, 200, 300, 500)

    val TAP_MILESTONES = listOf(
        Milestone(100, "ENGENHEIRO DE MESA"),
        Milestone(500, "FISCAL DE DESTRUIÇÃO"),
        Milestone(1_000, "DIRETOR DE DEMOLIÇÃO"),
        Milestone(2_500, "RESPONSÁVEL TÉCNICO PELO CAOS"),
        Milestone(5_000, "A MESA NÃO PASSOU NA INSPEÇÃO"),
        Milestone(10_000, "ORDEM DOS ENGENHEIROS DA DESTRUIÇÃO"),
        Milestone(25_000, "EU TENHO TODOS (OS TAPS)!"),
    )

    fun isTableCelebration(count: Long): Boolean =
        count in setOf(10L, 25L, 50L, 100L, 250L, 500L, 1000L) || (count > 1000 && count % 500 == 0L)

    fun inspectionBonus(tablesDestroyed: Long): Long = 25L * (1 + tablesDestroyed / 5)
}

/**
 * Motor do jogo: pontuação, combos, dano da mesa, marcos.
 * Não depende de Android — é testado em unit tests.
 */
class GameEngine(initial: Progress, private val random: Random = Random.Default) {

    var progress: Progress = initial
        private set

    var combo: Int = 0
        private set

    private var lastTapAt: Long = Long.MIN_VALUE / 2

    var eventMultiplier: Int = 1
        private set
    var eventLabel: String? = null
        private set
    var eventUntil: Long = 0
        private set
    var eventDurationMs: Long = 1
        private set

    val tableMaxHp: Int get() = Tuning.tableHp(progress.tablesDestroyed)
    val tableStage: Int get() = Tuning.stageFor(progress.tableDamage, tableMaxHp)
    val tableIntegrity: Float get() = (1f - progress.tableDamage.toFloat() / tableMaxHp).coerceIn(0f, 1f)

    fun tap(now: Long): TapResult {
        combo = if (now - lastTapAt <= Tuning.COMBO_WINDOW_MS) combo + 1 else 1
        lastTapAt = now

        val critical = random.nextDouble() < Tuning.criticalChance(combo)
        val mult = Tuning.comboMultiplier(combo).toLong() * (if (critical) 3 else 1) * activeMultiplier(now)
        var points = mult

        val maxHp = tableMaxHp
        val stageBefore = Tuning.stageFor(progress.tableDamage, maxHp)
        var damage = progress.tableDamage + Tuning.damage(combo, critical)
        val destroyed = damage >= maxHp
        val stageAfter = if (destroyed) 5 else Tuning.stageFor(damage, maxHp)

        var tables = progress.tablesDestroyed
        var inspection = progress.tableInspection
        var inspectionFailed = false
        var bonus = 0L
        var celebration: Long? = null
        if (destroyed) {
            if (inspection) {
                inspectionFailed = true
                bonus = Tuning.inspectionBonus(tables)
                points += bonus
            }
            tables += 1
            damage = 0
            // Nova mesa: 12% de hipótese de vir com inspeção técnica (nunca nas 2 primeiras).
            inspection = tables >= 2 && random.nextDouble() < 0.12
            if (Tuning.isTableCelebration(tables)) celebration = tables
        }

        val totalTaps = progress.totalTaps + 1
        val newMilestones = Tuning.TAP_MILESTONES.filter {
            totalTaps >= it.taps && it.taps !in progress.milestones
        }
        val newHigh = combo > progress.highestCombo
        val score = progress.score + points

        progress = progress.copy(
            score = score,
            bestScore = maxOf(progress.bestScore, score),
            totalTaps = totalTaps,
            totalPoints = progress.totalPoints + points,
            tablesDestroyed = tables,
            highestCombo = maxOf(progress.highestCombo, combo),
            milestones = progress.milestones + newMilestones.map { it.taps },
            tableDamage = damage,
            tableInspection = inspection,
        )

        return TapResult(
            points = points,
            critical = critical,
            combo = combo,
            comboMilestone = combo.takeIf { it in Tuning.COMBO_MILESTONES },
            stageBefore = stageBefore,
            stageAfter = stageAfter,
            destroyed = destroyed,
            inspectionFailed = inspectionFailed,
            inspectionBonus = bonus,
            newMilestones = newMilestones,
            tableCelebration = celebration,
            newHighestCombo = newHigh,
        )
    }

    /** Atualização periódica: expira combo e multiplicadores. Devolve true se algo mudou. */
    fun tick(now: Long): Boolean {
        var changed = false
        if (combo > 0 && now - lastTapAt > Tuning.COMBO_WINDOW_MS) {
            combo = 0
            changed = true
        }
        if (eventMultiplier > 1 && now >= eventUntil) {
            eventMultiplier = 1
            eventLabel = null
            changed = true
        }
        return changed
    }

    fun activeMultiplier(now: Long): Int = if (now < eventUntil) eventMultiplier else 1

    fun multiplierRemaining(now: Long): Float =
        if (eventMultiplier > 1) ((eventUntil - now).toFloat() / eventDurationMs).coerceIn(0f, 1f) else 0f

    fun startMultiplier(multiplier: Int, durationMs: Long, label: String, now: Long) {
        eventMultiplier = multiplier
        eventLabel = label
        eventUntil = now + durationMs
        eventDurationMs = durationMs
    }

    /** Evento "Inspeção": a mesa atual passa a estar sob inspeção técnica. */
    fun startInspection() {
        progress = progress.copy(tableInspection = true)
    }

    /** Nova reunião: pontuação atual a zero, estatísticas de carreira mantêm-se. */
    fun newMeeting() {
        combo = 0
        progress = progress.copy(score = 0, tableDamage = 0, tableInspection = false)
    }

    fun resetAll() {
        combo = 0
        eventMultiplier = 1
        eventLabel = null
        eventUntil = 0
        progress = Progress()
    }
}
