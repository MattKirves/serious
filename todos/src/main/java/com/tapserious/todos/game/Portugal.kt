package com.tapserious.todos.game

/**
 * Os 308 concelhos de Portugal (278 no continente, 11 na Madeira, 19 nos Açores), agrupados por distrito /
 * região autónoma e ordenados pela história do jogo. Em cada capítulo a sede de distrito vem no fim.
 *
 * Fonte: lista de municípios do pacote npm "portugal-holidays" 2.0.1 (MIT), corrigida e verificada:
 * acrescentada a Calheta (São Jorge, Açores), "Corvo" e "Valença" com o nome oficial do município.
 */
data class Chapter(
    val key: String,
    val region: String,
    val capital: String,
    val cachopasSite: String?,
    val concelhos: List<String>,
)

object Portugal {
    val chapters: List<Chapter> = listOf(
        Chapter("Lisboa", "Distrito de Lisboa", "Lisboa", "Cascais",
            listOf("Alenquer", "Amadora", "Arruda dos Vinhos", "Azambuja", "Cadaval", "Cascais", "Loures", "Lourinhã", "Mafra", "Odivelas", "Oeiras", "Sintra", "Sobral de Monte Agraço", "Torres Vedras", "Vila Franca de Xira", "Lisboa")),
        Chapter("Setúbal", "Distrito de Setúbal", "Setúbal", "Almada",
            listOf("Alcácer do Sal", "Alcochete", "Almada", "Barreiro", "Grândola", "Moita", "Montijo", "Palmela", "Santiago do Cacém", "Seixal", "Sesimbra", "Sines", "Setúbal")),
        Chapter("Santarém", "Distrito de Santarém", "Santarém", null,
            listOf("Abrantes", "Alcanena", "Almeirim", "Alpiarça", "Benavente", "Cartaxo", "Chamusca", "Constância", "Coruche", "Entroncamento", "Ferreira do Zêzere", "Golegã", "Mação", "Ourém", "Rio Maior", "Salvaterra de Magos", "Sardoal", "Tomar", "Torres Novas", "Vila Nova da Barquinha", "Santarém")),
        Chapter("Leiria", "Distrito de Leiria", "Leiria", "Nazar\u00e9",
            listOf("Alcobaça", "Alvaiázere", "Ansião", "Batalha", "Bombarral", "Caldas da Rainha", "Castanheira de Pera", "Figueiró dos Vinhos", "Marinha Grande", "Nazaré", "Óbidos", "Pedrógão Grande", "Peniche", "Pombal", "Porto de Mós", "Leiria")),
        Chapter("Coimbra", "Distrito de Coimbra", "Coimbra", "Figueira da Foz",
            listOf("Arganil", "Cantanhede", "Condeixa-a-Nova", "Figueira da Foz", "Góis", "Lousã", "Mira", "Miranda do Corvo", "Montemor-o-Velho", "Oliveira do Hospital", "Pampilhosa da Serra", "Penacova", "Penela", "Soure", "Tábua", "Vila Nova de Poiares", "Coimbra")),
        Chapter("Aveiro", "Distrito de Aveiro", "Aveiro", null,
            listOf("Águeda", "Albergaria-a-Velha", "Anadia", "Arouca", "Castelo de Paiva", "Espinho", "Estarreja", "Ílhavo", "Mealhada", "Murtosa", "Oliveira de Azeméis", "Oliveira do Bairro", "Ovar", "Santa Maria da Feira", "São João da Madeira", "Sever do Vouga", "Vagos", "Vale de Cambra", "Aveiro")),
        Chapter("Porto", "Distrito de Porto", "Porto", "Vila Nova de Gaia",
            listOf("Amarante", "Baião", "Felgueiras", "Gondomar", "Lousada", "Maia", "Marco de Canaveses", "Matosinhos", "Paços de Ferreira", "Paredes", "Penafiel", "Póvoa de Varzim", "Santo Tirso", "Trofa", "Valongo", "Vila do Conde", "Vila Nova de Gaia", "Porto")),
        Chapter("Braga", "Distrito de Braga", "Braga", "Guimar\u00e3es",
            listOf("Amares", "Barcelos", "Cabeceiras de Basto", "Celorico de Basto", "Esposende", "Fafe", "Guimarães", "Póvoa de Lanhoso", "Terras de Bouro", "Vieira do Minho", "Vila Nova de Famalicão", "Vila Verde", "Vizela", "Braga")),
        Chapter("Viana do Castelo", "Distrito de Viana do Castelo", "Viana do Castelo", null,
            listOf("Arcos de Valdevez", "Caminha", "Melgaço", "Monção", "Paredes de Coura", "Ponte da Barca", "Ponte de Lima", "Valença", "Vila Nova de Cerveira", "Viana do Castelo")),
        Chapter("Vila Real", "Distrito de Vila Real", "Vila Real", null,
            listOf("Alijó", "Boticas", "Chaves", "Mesão Frio", "Mondim de Basto", "Montalegre", "Murça", "Peso da Régua", "Ribeira de Pena", "Sabrosa", "Santa Marta de Penaguião", "Valpaços", "Vila Pouca de Aguiar", "Vila Real")),
        Chapter("Bragança", "Distrito de Bragança", "Bragança", null,
            listOf("Alfândega da Fé", "Carrazeda de Ansiães", "Freixo de Espada à Cinta", "Macedo de Cavaleiros", "Miranda do Douro", "Mirandela", "Mogadouro", "Torre de Moncorvo", "Vila Flor", "Vimioso", "Vinhais", "Bragança")),
        Chapter("Viseu", "Distrito de Viseu", "Viseu", "Lamego",
            listOf("Armamar", "Carregal do Sal", "Castro Daire", "Cinfães", "Lamego", "Mangualde", "Moimenta da Beira", "Mortágua", "Nelas", "Oliveira de Frades", "Penalva do Castelo", "Penedono", "Resende", "Santa Comba Dão", "São João da Pesqueira", "São Pedro do Sul", "Sátão", "Sernancelhe", "Tabuaço", "Tarouca", "Tondela", "Vila Nova de Paiva", "Vouzela", "Viseu")),
        Chapter("Guarda", "Distrito de Guarda", "Guarda", null,
            listOf("Aguiar da Beira", "Almeida", "Celorico da Beira", "Figueira de Castelo Rodrigo", "Fornos de Algodres", "Gouveia", "Manteigas", "Mêda", "Pinhel", "Sabugal", "Seia", "Trancoso", "Vila Nova de Foz Côa", "Guarda")),
        Chapter("Castelo Branco", "Distrito de Castelo Branco", "Castelo Branco", null,
            listOf("Belmonte", "Covilhã", "Fundão", "Idanha-a-Nova", "Oleiros", "Penamacor", "Proença-a-Nova", "Sertã", "Vila de Rei", "Vila Velha de Ródão", "Castelo Branco")),
        Chapter("Portalegre", "Distrito de Portalegre", "Portalegre", null,
            listOf("Alter do Chão", "Arronches", "Avis", "Campo Maior", "Castelo de Vide", "Crato", "Elvas", "Fronteira", "Gavião", "Marvão", "Monforte", "Nisa", "Ponte de Sor", "Sousel", "Portalegre")),
        Chapter("Évora", "Distrito de Évora", "Évora", "Estremoz",
            listOf("Alandroal", "Arraiolos", "Borba", "Estremoz", "Montemor-o-Novo", "Mora", "Mourão", "Portel", "Redondo", "Reguengos de Monsaraz", "Vendas Novas", "Viana do Alentejo", "Vila Viçosa", "Évora")),
        Chapter("Beja", "Distrito de Beja", "Beja", null,
            listOf("Aljustrel", "Almodôvar", "Alvito", "Barrancos", "Castro Verde", "Cuba", "Ferreira do Alentejo", "Mértola", "Moura", "Odemira", "Ourique", "Serpa", "Vidigueira", "Beja")),
        Chapter("Faro", "Distrito de Faro", "Faro", "Albufeira",
            listOf("Albufeira", "Alcoutim", "Aljezur", "Castro Marim", "Lagoa", "Lagos", "Loulé", "Monchique", "Olhão", "Portimão", "São Brás de Alportel", "Silves", "Tavira", "Vila do Bispo", "Vila Real de Santo António", "Faro")),
        Chapter("Madeira", "Região Autónoma da Madeira", "Funchal", "Porto Santo",
            listOf("Calheta", "Câmara de Lobos", "Machico", "Ponta do Sol", "Porto Moniz", "Porto Santo", "Ribeira Brava", "Santa Cruz", "Santana", "São Vicente", "Funchal")),
        Chapter("Açores", "Região Autónoma dos Açores", "Ponta Delgada", null,
            listOf("Angra do Heroísmo", "Calheta", "Corvo", "Horta", "Lagoa", "Lajes das Flores", "Lajes do Pico", "Madalena", "Nordeste", "Povoação", "Praia da Vitória", "Ribeira Grande", "Santa Cruz da Graciosa", "Santa Cruz das Flores", "São Roque do Pico", "Velas", "Vila do Porto", "Vila Franca do Campo", "Ponta Delgada")),
    )
}
