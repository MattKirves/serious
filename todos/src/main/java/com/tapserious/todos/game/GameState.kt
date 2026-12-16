package com.tapserious.todos.game

enum class SiteKind { NORMAL, CACHOPAS, CAPITAL }

data class Site(val id: Int, val name: String, val chapter: Int, val kind: SiteKind)

/** Índice global dos 308 sites, pela ordem dos capítulos. */
object Sites {
    val all: List<Site>
    private val ranges: List<IntRange>

    init {
        val list = ArrayList<Site>()
        val r = ArrayList<IntRange>()
        Portugal.chapters.forEachIndexed { ci, ch ->
            val start = list.size
            ch.concelhos.forEach { name ->
                val kind = when (name) {
                    ch.capital -> SiteKind.CAPITAL
                    ch.cachopasSite -> SiteKind.CACHOPAS
                    else -> SiteKind.NORMAL
                }
                list += Site(list.size, name, ci, kind)
            }
            r += start until list.size
        }
        all = list
        ranges = r
    }

    val total: Int get() = all.size
    val chapterCount: Int get() = ranges.size
    fun range(chapter: Int): IntRange = ranges[chapter]
    fun inChapter(chapter: Int): List<Site> = range(chapter).map { all[it] }
    val cachopasTotal: Int get() = all.count { it.kind == SiteKind.CACHOPAS }
}

/** Estado persistente de uma partida. Mutável e só manipulado pelo [Engine]. */
class GameState {
    var campaign = 1
    val owned = BooleanArray(Sites.total)
    var chapter = 0
    var currentSite = -1
    var siteWork = 0.0
    var licensed = false
    var money = 0.0
    var rentBase = 0.0
    val levels = IntArray(Upgrade.entries.size)

    var prologueSeen = false
    var chapterIntroSeen = -1
    var endingSeen = false

    // Estatísticas (somadas ao longo de todas as campanhas)
    var totalTaps = 0L
    var totalWork = 0.0
    var totalMoney = 0.0
    var bestCombo = 0
    var duelsWon = 0
    var duelsLost = 0
    var licensesOk = 0
    var licensesFailed = 0
    var playSeconds = 0.0
    var frenzies = 0
    var sitesBuiltAllTime = 0L
    var campaignsDone = 0

    var lastSavedAt = 0L

    fun level(u: Upgrade): Int = levels[u.ordinal]

    /** Serialização simples "chave=valor" por linha (sem dependências). */
    fun encode(): String = buildString {
        fun put(k: String, v: Any) { append(k).append('=').append(v.toString()).append('\n') }
        put("v", 1)
        put("campaign", campaign)
        put("owned", owned.joinToString("") { if (it) "1" else "0" })
        put("chapter", chapter)
        put("currentSite", currentSite)
        put("siteWork", siteWork)
        put("licensed", licensed)
        put("money", money)
        put("rentBase", rentBase)
        put("levels", levels.joinToString(","))
        put("prologueSeen", prologueSeen)
        put("chapterIntroSeen", chapterIntroSeen)
        put("endingSeen", endingSeen)
        put("totalTaps", totalTaps)
        put("totalWork", totalWork)
        put("totalMoney", totalMoney)
        put("bestCombo", bestCombo)
        put("duelsWon", duelsWon)
        put("duelsLost", duelsLost)
        put("licensesOk", licensesOk)
        put("licensesFailed", licensesFailed)
        put("playSeconds", playSeconds)
        put("frenzies", frenzies)
        put("sitesBuiltAllTime", sitesBuiltAllTime)
        put("campaignsDone", campaignsDone)
        put("lastSavedAt", lastSavedAt)
    }

    companion object {
        /** Lê o estado; campos em falta ou inválidos ficam com o valor inicial (nunca falha). */
        fun decode(text: String?): GameState {
            val s = GameState()
            if (text.isNullOrBlank()) return s
            val m = text.lineSequence()
                .mapNotNull { line -> line.indexOf('=').takeIf { it > 0 }?.let { line.substring(0, it) to line.substring(it + 1) } }
                .toMap()
            fun int(k: String, d: Int) = m[k]?.toIntOrNull() ?: d
            fun long(k: String, d: Long) = m[k]?.toLongOrNull() ?: d
            fun dbl(k: String, d: Double) = m[k]?.toDoubleOrNull()?.takeIf { it.isFinite() } ?: d
            fun bool(k: String, d: Boolean) = m[k]?.toBooleanStrictOrNull() ?: d

            s.campaign = int("campaign", 1).coerceAtLeast(1)
            m["owned"]?.let { str -> if (str.length == Sites.total) str.forEachIndexed { i, c -> s.owned[i] = c == '1' } }
            s.chapter = int("chapter", 0).coerceIn(0, Sites.chapterCount - 1)
            s.currentSite = int("currentSite", -1).coerceIn(-1, Sites.total - 1)
            s.siteWork = dbl("siteWork", 0.0).coerceAtLeast(0.0)
            s.licensed = bool("licensed", false)
            s.money = dbl("money", 0.0).coerceAtLeast(0.0)
            s.rentBase = dbl("rentBase", 0.0).coerceAtLeast(0.0)
            m["levels"]?.split(',')?.forEachIndexed { i, v ->
                if (i < s.levels.size) s.levels[i] = (v.toIntOrNull() ?: 0).coerceIn(0, Upgrade.entries[i].maxLevel)
            }
            s.prologueSeen = bool("prologueSeen", false)
            s.chapterIntroSeen = int("chapterIntroSeen", -1)
            s.endingSeen = bool("endingSeen", false)
            s.totalTaps = long("totalTaps", 0)
            s.totalWork = dbl("totalWork", 0.0)
            s.totalMoney = dbl("totalMoney", 0.0)
            s.bestCombo = int("bestCombo", 0)
            s.duelsWon = int("duelsWon", 0)
            s.duelsLost = int("duelsLost", 0)
            s.licensesOk = int("licensesOk", 0)
            s.licensesFailed = int("licensesFailed", 0)
            s.playSeconds = dbl("playSeconds", 0.0)
            s.frenzies = int("frenzies", 0)
            s.sitesBuiltAllTime = long("sitesBuiltAllTime", 0)
            s.campaignsDone = int("campaignsDone", 0)
            s.lastSavedAt = long("lastSavedAt", 0)
            return s
        }
    }
}
