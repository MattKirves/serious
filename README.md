# TAP SERIOUS

**A ENERGIA TAMBÉM TRANSFORMA MESAS!**

Jogo arcade para Android, de toque infinito. O Henrique — engenheiro eletrotécnico, fato azul, óculos escuros, zero dúvidas — parte mesas com a máxima seriedade. Tu tocas no ecrã. A mesa não sobrevive. O Cachopas está aterrorizado.

> TAP THE TABLE. DESTROY THE PROJECT. CACHOPAS IS WATCHING.

> **Novo:** o segundo jogo, **EU TENHO TODOS!** (um site em cada um dos 308 concelhos de Portugal),
> está no módulo [`todos/`](todos/README.md). É uma app à parte que se instala ao lado desta.

---

## 1. O que é o jogo

- **Toca em qualquer sítio do ecrã**: o Henrique bate na mesa (mão esquerda ou direita, consoante o lado do toque; multi-toque conta).
- **+1 ponto por tap**, multiplicado pelo **combo** (toques rápidos, janela de 650 ms): COMBO x10 = pontos x2, x20 = x3, …
- **Críticos** aleatórios (mais prováveis com combos altos): pontos x3 e dano x3.
- **Mesa com integridade** e 5 estádios visuais: intacta → pequenas fissuras → fissuras grandes e lascas → tampo partido ao meio → destruição total (explosão de madeira, tremor de ecrã, “DESTRUÍDA!” / “PROJETO APROVADO!”). Cai logo uma mesa nova.
- Cada mesa é ligeiramente mais resistente (24 → máx. 120 de integridade) e os combos aumentam o dano — **todas as mesas partem**.
- **Cachopas** aparece de forma imprevisível (≈ 10–35 s, marcos, combos grandes, depois de destruições): espreita dos lados, esconde-se atrás da mesa, salta de baixo ou aparece num balão-retrato. Às vezes só a cara de pânico, sem fala. Raramente aparece a “PROVA FOTOGRÁFICA”.
- **Henrique** larga frases a meio do jogo e, ocasionalmente, a **cutscene** “CACHOPAS!” → “QUANTO SITES TU TENS?” → “10?” → “E VOCÊ? 10?” → “EU TENHO TODOS!” (sem parar o jogo).
- **Eventos especiais**: “EU TENHO TODOS!” (flash dourado, pontos x2 durante 8 s), “ENERGIA!” (raios, pontos x3 durante 6 s), pânico do Cachopas, “ESTRUTURA EM RISCO!”, “INSPEÇÃO TÉCNICA!” → “INSPEÇÃO REPROVADA!” (bónus).
- **Marcos**: 100 taps “ENGENHEIRO DE MESA”, 500 “FISCAL DE DESTRUIÇÃO”, 1.000 “DIRETOR DE DEMOLIÇÃO”, 5.000 “A MESA NÃO PASSOU NA INSPEÇÃO”, 10.000 “ORDEM DOS ENGENHEIROS DA DESTRUIÇÃO” (+ extras).
- **Progresso guardado** localmente (DataStore): taps, pontos, mesas, combo máximo, recorde, certificações e o estado da mesa atual. Sai e volta quando quiseres.
- **Relatório de Destruição** (estatísticas) com opção de apagar tudo (com confirmação). **Definições**: som e vibração ON/OFF.
- Offline, sem login, sem servidor, sem anúncios. Única permissão: `VIBRATE`.

## 2. Abrir no Android Studio

1. Instala o Android Studio (Koala ou mais recente) com o Android SDK 34.
2. `File → Open…` e escolhe a pasta deste repositório.
3. Espera pelo *Gradle sync* (usa o Gradle wrapper 8.9 e JDK 17 — o Android Studio traz um JDK compatível).
4. Liga um telemóvel com *Depuração USB* ou cria um emulador e carrega em **Run ▶**.

## 3. Compilar localmente

Requisitos: JDK 17 e Android SDK (variável `ANDROID_HOME` ou ficheiro `local.properties` com `sdk.dir=...`).

```bash
./gradlew testDebugUnitTest   # testes do motor de jogo
./gradlew assembleDebug       # APK em app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease     # APK minificado em app/build/outputs/apk/release/app-release.apk
```

No Windows usa `gradlew.bat` em vez de `./gradlew`.

## 4. Descarregar o APK do GitHub Actions

Cada *push* (qualquer ramo), *pull request* ou execução manual corre o workflow **Build APK** (`.github/workflows/build-apk.yml`):

1. No GitHub, abre o separador **Actions**.
2. Escolhe a execução mais recente de **Build APK** com ✅.
3. Em **Artifacts**, descarrega `tap-serious-debug-apk` (vem num `.zip` com o `.apk` dentro).

Para correr manualmente: **Actions → Build APK → Run workflow** (com a opção de compilar também o APK de release).

## 5. Criar uma release

```bash
git tag v1.0.0
git push origin v1.0.0
```

Alternativa sem linha de comandos: **Actions → Build APK → Run workflow**, preenche `release_tag` (ex.: `v1.0.1`) e corre.

A tag `v*` dispara o workflow, que compila o APK de release e cria automaticamente uma **GitHub Release** com os APKs anexados (separador **Releases**).

**Assinatura.** O repositório inclui `app/debug.keystore` (chave de debug, não secreta) para que todos os APKs do CI tenham a mesma assinatura — assim podes atualizar a app por cima sem desinstalar. Para assinar a release com uma chave própria, cria estes *secrets* em **Settings → Secrets and variables → Actions**:

| Secret | Conteúdo |
|---|---|
| `KEYSTORE_BASE64` | o keystore em base64 (`base64 -w0 release.jks`) |
| `KEYSTORE_PASSWORD` | password do keystore |
| `KEY_ALIAS` | alias da chave |
| `KEY_PASSWORD` | password da chave |

Sem estes secrets, a release é assinada com a chave de debug do repositório (instalável na mesma). Atenção: mudar de chave obriga a desinstalar a versão anterior.

## 6. Instalar o APK no Android

1. Passa o `.apk` para o telemóvel (descarrega diretamente no browser do telemóvel a partir da Release, ou copia por cabo/Drive). Se vier em `.zip` (artefacto do Actions), extrai primeiro.
2. Abre o ficheiro. O Android pede para **permitir instalar apps desta origem** (browser/gestor de ficheiros) — autoriza.
3. Instala e abre **TAP SERIOUS**. Requer Android 8.0 (API 26) ou superior.

---

## Estrutura

```
app/src/main/java/com/tapserious/game/
├── MainActivity.kt            # navegação entre ecrãs, botão voltar
├── TapSeriousApplication.kt   # dependências partilhadas
├── game/
│   ├── GameEngine.kt          # pontuação, combos, dano, marcos (puro Kotlin, testado)
│   ├── GameViewModel.kt       # "realizador": eventos aleatórios, Cachopas, falas, gravação
│   ├── Content.kt             # todas as frases
│   └── Format.kt
├── data/GameRepository.kt     # DataStore (progresso + definições)
├── audio/                     # SoundPool (pitch aleatório) e vibração
└── ui/
    ├── theme/                 # paleta laranja/castanho/azul-marinho, fonte Bangers
    ├── components/Comic.kt    # texto com contorno, balões, botões de BD
    └── screens/               # jogo, mesa (Canvas), partículas, menus
app/src/main/res/
├── drawable-nodpi/            # recortes da imagem de referência (Henrique, mãos, Cachopas)
├── raw/                       # efeitos sonoros gerados por síntese
└── font/bangers.ttf           # SIL OFL
```

**Arte:** o Henrique e o Cachopas foram recortados da ilustração “Henrique e a Mesa da Energia” (fundo removido, contorno preto de BD). As mãos são sprites separados desenhados por cima do tampo, para o golpe se sentir físico. A mesa é desenhada em código (Canvas), com fissuras geradas por semente — cada mesa parte de maneira diferente.

## Licença

Código sob MIT (ver `LICENSE`). As imagens das pessoas retratadas são de uso pessoal e **não** estão abrangidas pela MIT. Fonte Bangers sob SIL OFL 1.1 (`licenses/OFL-Bangers.txt`).
