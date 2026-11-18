package com.tapserious.game.game

/** Todo o texto do jogo. As frases do Henrique e do Cachopas são as da piada interna. */
object Content {

    // Frases exatas do Henrique
    const val CACHOPAS = "CACHOPAS!"
    const val QUANTO_SITES = "QUANTO SITES TU TENS?"
    const val DEZ = "10?"
    const val E_VOCE = "E VOCÊ? 10?"
    const val TENHO_TODOS = "EU TENHO TODOS!"
    const val ENERGIA = "A ENERGIA TAMBÉM TRANSFORMA MESAS!"
    const val ENGENHARIA = "ENGENHARIA ELETROTÉCNICA: MAIS QUE CABOS, SÃO PESSOAS!"
    const val PROJETO_SERIO = "SÓ PARA LEMBRAR: O PROJETO TAMBÉM É SÉRIO!"

    /** A sequência da conversa, apresentada como cutscene sem parar o jogo. */
    val SEQUENCE = listOf(CACHOPAS, QUANTO_SITES, DEZ, E_VOCE, TENHO_TODOS)

    /** Falas aleatórias do Henrique durante o jogo. */
    val HENRIQUE_RANDOM = listOf(
        CACHOPAS,
        QUANTO_SITES,
        TENHO_TODOS,
        ENERGIA,
        ENGENHARIA,
        PROJETO_SERIO,
        // Declarações de engenharia absurdas (decisão criativa)
        "ENSAIO DE CARGA EM CURSO.",
        "A MESA NÃO CUMPRIA O EUROCÓDIGO.",
        "VERIFICAÇÃO DE ESTABILIDADE: CONCLUÍDA.",
        "TENSÃO NOMINAL ATINGIDA.",
        "PRÓXIMA MESA, POR FAVOR.",
        "ISTO É PROCEDIMENTO NORMAL.",
        "MESA CERTIFICADA PARA DESTRUIÇÃO.",
    )

    /** Falas que saem sempre como grito (balão explosivo). */
    val HENRIQUE_SHOUTS = setOf(CACHOPAS, TENHO_TODOS, ENERGIA, DEZ, E_VOCE, QUANTO_SITES)

    val CACHOPAS_LINES = listOf(
        "Tbm não precisa bater na mesa!",
        "Henrique, CALMA!",
        "A mesa não tem culpa!",
        "Isso estava no projeto?",
        "Foda-se, Henrique!",
        "Vai partir essa merda toda!",
        "É só uma reunião!",
        "A mesa é património!",
        "Eu só perguntei quantos sites!",
        "Por amor de Deus!",
        "Isso não estava no orçamento!",
        "HENRIQUE!",
        "Já chega!",
        "Não é preciso demonstrar!",
        "Eu retiro a pergunta!",
    )

    const val CACHOPAS_COMBO_25 = "ISSO É UM COMBO OU UMA OBRA DE DEMOLIÇÃO?"
    const val CACHOPAS_PANIC = "TBM NÃO PRECISA BATER NA MESA!"

    val DESTROY_TITLES = listOf("DESTRUÍDA!", "PROJETO APROVADO!")
    const val INSPECTION_START = "INSPEÇÃO TÉCNICA!"
    const val INSPECTION_FAIL = "INSPEÇÃO REPROVADA!"
    const val STRUCTURE_AT_RISK = "ESTRUTURA EM RISCO!"

    val CELEBRATION_SUBTITLES = listOf(
        "ESTE HOMEM NÃO PODE SER DEIXADO SOZINHO COM MOBILIÁRIO.",
        "ENGENHARIA APROVADA.",
        "JÁ NÃO HÁ MESAS NA SALA.",
    )

    val HIT_WORDS = listOf("PÁ!", "BAM!", "SLAP!", "TUM!", "POW!", "PAH!", "TÁS!")
    val CRIT_WORDS = listOf("CRÍTICO!", "KRAK!", "BADABUM!", "MEGA PÁ!")
    val BREAK_WORDS = listOf("CATRAPUM!", "KRAAASH!", "BUUUM!")
}
