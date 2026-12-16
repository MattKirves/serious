package com.tapserious.todos.game

enum class Speaker { NARRATOR, HENRIQUE, CACHOPAS }
enum class LineStyle { CAPTION, SPEECH, SHOUT }

data class StoryLine(val speaker: Speaker, val text: String, val style: LineStyle)

private fun n(t: String) = StoryLine(Speaker.NARRATOR, t, LineStyle.CAPTION)
private fun h(t: String) = StoryLine(Speaker.HENRIQUE, t, LineStyle.SPEECH)
private fun H(t: String) = StoryLine(Speaker.HENRIQUE, t, LineStyle.SHOUT)
private fun c(t: String) = StoryLine(Speaker.CACHOPAS, t, LineStyle.SPEECH)

/** Toda a história e falas do jogo. As frases da piada original mantêm-se como estavam. */
object Story {

    val prologue: List<StoryLine> = listOf(
        n("Lisboa. Sala de reuniões. Uma reunião de coordenação como outra qualquer."),
        H("CACHOPAS!"),
        H("QUANTO SITES TU TENS?"),
        H("10?"),
        H("E VOCÊ? 10?"),
        H("EU TENHO TODOS!"),
        c("Todos? Henrique… Portugal tem ${Sites.total} concelhos."),
        h("Então faltam-me ${Sites.total}."),
        c("E os meus 10?"),
        H("TAMBÉM."),
        n("Assim começou a maior obra das telecomunicações portuguesas: um site em cada concelho. Todos."),
        n("Toca no ecrã para montar a torre. Toques rápidos fazem combo. Compra melhorias no Armazém."),
    )

    /** Uma frase de ambiente por capítulo (pela ordem de [Portugal.chapters]). */
    private val flavour = listOf(
        "Começa-se pela capital. O Henrique nunca começa por baixo.",
        "Do outro lado do Tejo, a península espera pelas torres.",
        "Lezíria a perder de vista. Muito terreno, pouca sombra.",
        "Pinhal, mar e pedreiras. Pedra para as fundações não vai faltar.",
        "A cidade dos estudantes. Aqui até as antenas tocam fado.",
        "Ria, canais e ovos moles. As torres seguem de moliceiro.",
        "A Invicta. O Cachopas jura que Gaia é dele.",
        "O Minho começa aqui. Guimarães é do Cachopas… por enquanto.",
        "O distrito mais a noroeste. Daqui já se vê a Galiza.",
        "Socalcos do Douro: montar torres em escadas de xisto.",
        "Nordeste transmontano. Frio, longe e com espaço de sobra para antenas.",
        "O distrito com mais concelhos do continente. Paciência e café.",
        "A cidade mais alta de Portugal. As torres já começam com vantagem.",
        "Beira Baixa. Poucos concelhos, muitos quilómetros entre eles.",
        "Alto Alentejo. A Serra de São Mamede pede uma torre bem alta.",
        "Centro histórico Património Mundial. Antenas discretas, por favor.",
        "O maior distrito do país. Muita planície, muito cabo.",
        "O Algarve. O Cachopas foi de férias para Albufeira — e levou um site.",
        "Primeira ilha. A torre vai de barco.",
        "Nove ilhas. O último capítulo. Depois disto: TODOS.",
    )

    fun chapterIntro(index: Int): List<StoryLine> {
        val ch = Portugal.chapters[index]
        val lines = ArrayList<StoryLine>()
        lines += n("CAPÍTULO ${index + 1} de ${Portugal.chapters.size} — ${ch.region.uppercase()}")
        lines += n("${ch.concelhos.size} concelhos. ${flavour[index]}")
        ch.cachopasSite?.let {
            lines += c("Este é meu, Henrique. ${it.uppercase()} tem um site do Cachopas!")
            lines += h("Então vamos disputá-lo.")
        }
        lines += n("No fim, a Câmara de ${ch.capital} quer ver a papelada.")
        lines += H(if (index == 0) "VAMOS A ISSO!" else "PRÓXIMO DISTRITO, POR FAVOR.")
        return lines
    }

    val epilogue: List<StoryLine> = listOf(
        n("${Sites.total} concelhos. ${Sites.total} sites. Do Minho ao Algarve, da Madeira aos Açores."),
        n("Na reunião de coordenação seguinte…"),
        c("Henrique… quanto sites tu tens?"),
        H("EU TENHO TODOS!"),
        c("Tbm não precisa bater na mesa!"),
        n("FIM. Ou talvez não: há sempre uma próxima campanha."),
    )

    fun chapterDoneTitle(index: Int): String {
        val ch = Portugal.chapters[index]
        return if (ch.region.startsWith("Região")) "${ch.key.uppercase()}: TODOS!" else "DISTRITO DE ${ch.key.uppercase()}: TODOS!"
    }

    val henriqueBuilding = listOf(
        "ENSAIO DE CARGA EM CURSO.",
        "AZIMUTE VERIFICADO.",
        "TENSÃO NOMINAL ATINGIDA.",
        "ISTO É PROCEDIMENTO NORMAL.",
        "MAIS UM PARA A COLEÇÃO.",
        "LIGUEM A ENERGIA!",
        "A ENERGIA TAMBÉM TRANSFORMA MESAS!",
        "ENGENHARIA ELETROTÉCNICA: MAIS QUE CABOS, SÃO PESSOAS!",
        "SÓ PARA LEMBRAR: O PROJETO TAMBÉM É SÉRIO!",
        "QUANTO SITES TU TENS?",
    )

    val henriqueBuilt = listOf(
        "PRÓXIMO SITE, POR FAVOR.",
        "LIGADO.",
        "EU TENHO TODOS! QUASE.",
        "MAIS UM.",
        "PROJETO APROVADO!",
    )

    val cachopasRandom = listOf(
        "Henrique, isso nem estava no plano!",
        "Eu só perguntei quantos sites!",
        "Tbm não precisa bater na mesa!",
        "Isso não estava no orçamento!",
        "HENRIQUE!",
        "Deixa-me ao menos os meus 10!",
        "Quem é que vai pagar a eletricidade disto?",
        "Já chega de antenas!",
    )

    val duelStart = listOf(
        "Este site é meu, Henrique!",
        "Daqui não sais!",
        "Ao menos este deixa-mo!",
        "Tenho os papéis todos em dia!",
    )
    val duelCachopasWins = listOf(
        "Ainda tenho 10!",
        "Este fica comigo!",
        "Tenta outra vez, se tiveres dedos!",
    )
    val duelHenriqueWins = listOf(
        "Eu só perguntei quantos sites…",
        "Leva lá. Mas os outros são meus!",
        "Tbm não precisa bater na mesa!",
    )
}
