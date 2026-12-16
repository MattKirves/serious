# EU TENHO TODOS!

> CACHOPAS! · QUANTO SITES TU TENS? · 10? · E VOCÊ? 10? · **EU TENHO TODOS!**

Segundo jogo do universo TAP SERIOUS. O Henrique aposta que vai ter um site de telecomunicações em
**cada um dos 308 concelhos de Portugal**. Tu tocas no ecrã, a torre sobe, o concelho fica dele.
O Cachopas tem 10 sites e não os larga sem luta.

App Android à parte (`com.tapserious.todos`), instala-se ao lado do TAP SERIOUS.

## Como se joga

- **Obra.** Cada toque faz trabalho na torre: fundação → mastro → antenas → energia. Toques rápidos fazem
  **combo** (até ×1,5; com café até ×3,9). Multi-toque conta.
- **Site ligado.** Paga uma recompensa e passa a dar **renda** por segundo.
- **Capítulos.** 20 capítulos pela ordem da história: Lisboa, Setúbal, Santarém, Leiria, Coimbra, Aveiro,
  Porto, Braga, Viana do Castelo, Vila Real, Bragança, Viseu, Guarda, Castelo Branco, Portalegre, Évora,
  Beja, Faro, Madeira e Açores. Cada capítulo abre com uma cena de BD.
- **Licenciamento.** A sede de distrito é sempre a última e precisa de licença da Câmara: carimbar
  20–58 papéis em 10–15 segundos. Se falhar, "reclamação em análise" durante 8 s.
- **Disputas.** O Cachopas tem 10 sites (Cascais, Almada, Nazaré, Figueira da Foz, Vila Nova de Gaia,
  Guimarães, Lamego, Estremoz, Albufeira e Porto Santo). Para os ter, ganha-lhe o cabo de guerra:
  15 segundos a tocar mais depressa do que ele (cada disputa é mais difícil).
- **"EU TENHO TODOS!"** De 45 em 45–90 s aparece um balão dourado: toca-lhe e tudo rende ×3 durante 10 s.
- **Armazém.** Chave de impacto (por toque), Equipa de montagem (trabalho automático), Contratos de
  arrendamento (+25 % recompensas e rendas, máx. 12), Café do Henrique (combo maior, máx. 8),
  Gabinete de licenciamento (+1 s na Câmara, máx. 5).
- **Offline.** Fora do jogo, as rendas continuam a 100 % e a equipa a 50 % (até 8 h), só em sites normais.
- **Nova campanha.** Depois dos 308, recomeça do zero com tudo ×2 (×4, ×8…).

## Equilíbrio

As fórmulas estão todas em `game/Economy.kt`. Com um jogador a tocar 5 vezes por segundo e a comprar
melhorias com critério, a primeira campanha leva cerca de **1 h 40 min de jogo ativo** (2 h 30 min a 3 toques/s):
os primeiros sites ligam-se em segundos, os últimos em cerca de um minuto. O teste
`campanhaCompletaEJogavel` joga a campanha inteira e falha se ela não terminar entre 0,8 h e 4 h.

## Dados

- **Concelhos:** lista do pacote npm `portugal-holidays` 2.0.1 (MIT), revista e completada: faltava a
  Calheta (São Jorge, Açores) e foram usados os nomes oficiais "Corvo" e "Valença". Total verificado:
  308 (278 no continente, 11 na Madeira, 19 nos Açores), com o número de concelhos de cada distrito
  confirmado nos testes.
- **Mapa:** contornos dos distritos do pacote `react-map-portugal-svg` 0.2.6 (MIT, © Orivelton César),
  em `src/main/assets/districts.txt`.

## Estrutura

```
todos/
├── src/main/java/com/tapserious/todos/
│   ├── game/      motor em Kotlin puro (Engine, Economy, GameState, Portugal, Story, Format)
│   ├── vm/        GameViewModel (ciclo de jogo a ~30 fps, efeitos, gravação, offline)
│   ├── data/      Repository (DataStore)
│   ├── audio/     sons e vibração (os mesmos do TAP SERIOUS)
│   └── ui/        Compose: obra, mapa, armazém, licença, disputa, história, menus
└── src/test/      EngineTest (dados, regras, gravação, offline, campanha completa)
```

## Compilar

`./gradlew :todos:assembleDebug` (ou o workflow **Build APK**, que compila as duas apps).
O workflow **Smoke test EU TENHO TODOS!** joga o capítulo de Lisboa num emulador e publica as capturas
no ramo `ci-screenshots-todos`.
