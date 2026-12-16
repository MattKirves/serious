package com.tapserious.todos.game

import kotlin.math.min
import kotlin.math.pow

/** Melhorias compráveis no Armazém. */
enum class Upgrade(val title: String, val maxLevel: Int) {
    TOOLS("Chave de impacto", 1000),
    TEAM("Equipa de montagem", 1000),
    CONTRACTS("Contratos de arrendamento", 12),
    COFFEE("Café do Henrique", 8),
    OFFICE("Gabinete de licenciamento", 5),
}

/**
 * Todas as fórmulas do jogo num só sítio. Valores afinados por simulação (ver README do módulo):
 * a tocar ~5 vezes por segundo, a campanha completa demora cerca de 2 horas de jogo ativo
 * (menos com a equipa a trabalhar offline); os primeiros sites demoram segundos, os últimos ~1 minuto.
 */
object Economy {
    const val GROWTH = 1.035
    const val BASE_WORK = 60.0
    const val BASE_REWARD = 3.5
    const val RENT_FRACTION = 0.01
    const val CAPITAL_WORK = 1.6
    const val SPECIAL_REWARD = 3.0
    const val MILESTONE_EVERY = 25
    const val MILESTONE_MULT = 1.8

    const val COMBO_WINDOW_S = 0.65
    const val COMBO_STEP = 0.025
    const val COMBO_BASE_CAP = 20
    const val COMBO_CAP_PER_COFFEE = 12

    const val FRENZY_MULT = 3.0
    const val FRENZY_SECONDS = 10.0
    const val FRENZY_OFFER_SECONDS = 5.0
    const val FRENZY_MIN_GAP = 45.0
    const val FRENZY_MAX_GAP = 90.0

    const val OFFLINE_CAP_SECONDS = 8 * 3600.0
    const val OFFLINE_MIN_SECONDS = 60.0
    const val OFFLINE_WORK_EFFICIENCY = 0.5

    const val LICENSE_BASE_SECONDS = 10.0
    const val LICENSE_COOLDOWN_SECONDS = 8.0
    const val DUEL_SECONDS = 15.0

    /** Cada campanha concluída duplica tudo o que o Henrique produz. */
    fun campaignMult(campaign: Int): Double = 2.0.pow((campaign - 1).coerceAtLeast(0))

    /** Trabalho necessário para o (n+1)-ésimo site (n = sites já ligados). */
    fun siteWork(n: Int, capital: Boolean): Double =
        BASE_WORK * GROWTH.pow(n) * (if (capital) CAPITAL_WORK else 1.0)

    /** Recompensa base do (n+1)-ésimo site, antes de contratos e campanha. */
    fun siteReward(n: Int): Double = BASE_REWARD * GROWTH.pow(n)

    private fun milestone(level: Int): Double = MILESTONE_MULT.pow(level / MILESTONE_EVERY)

    fun tapPower(level: Int): Double = (1 + level) * milestone(level)
    fun autoPower(level: Int): Double = 0.5 * level * milestone(level)
    fun contractsMult(level: Int): Double = 1.25.pow(level)

    fun comboCap(coffee: Int): Int = COMBO_BASE_CAP + COMBO_CAP_PER_COFFEE * coffee
    fun comboMult(combo: Int, coffee: Int): Double = 1.0 + min(combo, comboCap(coffee)) * COMBO_STEP

    fun cost(u: Upgrade, level: Int): Double = when (u) {
        Upgrade.TOOLS -> 10.0 * 1.16.pow(level)
        Upgrade.TEAM -> 40.0 * 1.17.pow(level)
        Upgrade.CONTRACTS -> 300.0 * 2.6.pow(level)
        Upgrade.COFFEE -> 150.0 * 4.0.pow(level)
        Upgrade.OFFICE -> 500.0 * 6.0.pow(level)
    }

    fun licensePapers(chapter: Int): Int = 20 + 2 * chapter
    fun licenseSeconds(office: Int): Double = LICENSE_BASE_SECONDS + office

    fun duelPushPerTap(tools: Int): Double = 0.06 * (1 + min(tools, 50) * 0.004)
    fun duelCachopasSpeed(index: Int): Double = 0.10 + 0.025 * index
}
