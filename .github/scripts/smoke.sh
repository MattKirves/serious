#!/usr/bin/env bash
# Smoke test: instala, joga, navega e tira capturas. Falha se houver crash.
set -u
mkdir -p shots
PKG=com.tapserious.game
shot() { adb exec-out screencap -p > "shots/$1.png"; echo "captura: $1"; }

# Toca no centro do primeiro elemento com o texto indicado (via uiautomator).
tap_text() {
  rm -f /tmp/ui.xml
  timeout 20 adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1
  [ -f /tmp/ui.xml ] || { echo "uiautomator indisponível"; return 1; }
  local coords
  coords=$(python3 - "$1" <<'PY'
import re, sys
xml = open('/tmp/ui.xml', encoding='utf-8').read()
t = sys.argv[1]
for m in re.finditer(r'text="([^"]*)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml):
    if m.group(1) == t:
        x1, y1, x2, y2 = map(int, m.groups()[1:])
        print((x1 + x2) // 2, (y1 + y2) // 2)
        break
PY
)
  if [ -z "$coords" ]; then echo "texto não encontrado: $1"; return 1; fi
  adb shell input tap $coords
}

# Rajada de toques: dois ciclos sequenciais em paralelo (mão esquerda e direita).
# Nunca mais de 2 processos "input" em simultâneo, para não derrubar o emulador.
burst() {
  local n=$1
  adb shell "for i in \$(seq 1 $n); do input tap 300 1750; done" &
  adb shell "for i in \$(seq 1 $n); do input tap 780 1700; done" &
  wait
}

adb logcat -c
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n $PKG/.MainActivity
sleep 8
shot 01_menu

tap_text "JOGAR" || adb shell input tap 540 1755
sleep 3
shot 02_jogo_inicio

burst 12
shot 03_combo
burst 25
shot 04_mesa_danificada
burst 40
sleep 0.3
shot 05_destruicao
burst 60
shot 06_mais_mesas
# Capturas periódicas enquanto se joga, para apanhar o Cachopas e os eventos
( for i in $(seq -w 1 16); do sleep 2.5; shot "play_$i"; done ) &
SHOTS=$!
burst 120
wait $SHOTS
shot 07_jogo_avancado

adb shell input keyevent KEYCODE_BACK
sleep 2
shot 08_menu_continuar

{ tap_text "ESTATÍSTICAS" || adb shell input tap 313 1985; } && sleep 2 && shot 09_estatisticas
adb shell input keyevent KEYCODE_BACK; sleep 1
{ tap_text "DEFINIÇÕES" || adb shell input tap 761 1985; } && sleep 2 && shot 10_definicoes
adb shell input keyevent KEYCODE_BACK; sleep 1
{ tap_text "SOBRE" || adb shell input tap 761 2155; } && sleep 2 && shot 11_sobre
adb shell input keyevent KEYCODE_BACK; sleep 1

# Persistência: matar e reabrir a app
adb shell am force-stop $PKG
sleep 1
adb shell am start -n $PKG/.MainActivity
sleep 5
shot 12_reaberto

adb logcat -d > shots/logcat.txt
adb logcat -d -s AndroidRuntime:E > shots/crashes.txt
if grep -E "FATAL EXCEPTION|AndroidRuntime: .*$PKG" shots/logcat.txt; then
  echo "CRASH detetado"
  exit 1
fi
echo "Sem crashes."
