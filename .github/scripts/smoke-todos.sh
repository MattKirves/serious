#!/usr/bin/env bash
# Smoke test do EU TENHO TODOS!: história, obra, disputa, licença, mapa, armazém, menus, offline.
set -u
mkdir -p shots
PKG=com.tapserious.todos
APK=todos/build/outputs/apk/debug/todos-debug.apk
shot() { adb exec-out screencap -p > "shots/$1.png"; echo "captura: $1"; }

dump_ui() {
  rm -f /tmp/ui.xml
  timeout 20 adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1
  [ -f /tmp/ui.xml ]
}

# Coordenadas do centro do primeiro elemento cujo texto é exatamente $1 (vazio se não existir).
find_text() {
  dump_ui || return 1
  python3 - "$1" <<'PY'
import re, sys
xml = open('/tmp/ui.xml', encoding='utf-8').read()
t = sys.argv[1]
for m in re.finditer(r'text="([^"]*)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml):
    if m.group(1) == t:
        x1, y1, x2, y2 = map(int, m.groups()[1:])
        print((x1 + x2) // 2, (y1 + y2) // 2)
        break
PY
}

tap_text() {
  local c
  c=$(find_text "$1")
  if [ -z "$c" ]; then echo "texto não encontrado: $1"; return 1; fi
  adb shell input tap $c
}

has_text() { [ -n "$(find_text "$1")" ]; }

# Rajada de toques na zona da torre: dois ciclos em paralelo (nunca mais de 2 "input" ao mesmo tempo).
burst() {
  local n=$1
  adb shell "for i in \$(seq 1 $n); do input tap 760 1250; done" &
  adb shell "for i in \$(seq 1 $n); do input tap 600 1450; done" &
  wait
}

adb logcat -c
adb install -r "$APK"
adb shell am start -n $PKG/.MainActivity --ei smoke_tap_mult 6
sleep 8
shot 01_menu

tap_text "JOGAR" || adb shell input tap 540 1900
sleep 2
shot 02_prologo_1
for i in $(seq 1 12); do
  adb shell input tap 540 1300; sleep 0.9
  case $i in 1|4|5|6|7|10) shot "03_prologo_$((i+1))";; esac
done
sleep 1
shot 04_capitulo_1
for i in $(seq 1 8); do adb shell input tap 540 1300; sleep 0.8; done
sleep 1
shot 05_obra_inicio

burst 15
shot 06_obra_toques
burst 30
shot 07_obra_mais

# Jogar Lisboa: normais, depois Cascais (disputa) e a sede (licença)
for round in $(seq 1 30); do
  if has_text "DISPUTAR!"; then
    shot "08_disputa_aviso_r$round"
    tap_text "DISPUTAR!"; sleep 0.8
    shot "09_disputa_r$round"
    burst 30
    shot "10_disputa_fim_r$round"
    sleep 3
    continue
  fi
  if has_text "PEDIR LICENÇA"; then
    shot "11_licenca_aviso_r$round"
    tap_text "PEDIR LICENÇA"; sleep 0.8
    adb shell input tap 540 1300; adb shell input tap 540 1300
    shot "12_licenca_r$round"
    burst 20
    shot "13_licenca_fim_r$round"
    sleep 3
    continue
  fi
  if has_text "SALTAR ›"; then
    shot "14_capitulo_2"
    tap_text "SALTAR ›"; sleep 1
    break
  fi
  # A oferta "EU TENHO TODOS!" aparece de vez em quando
  if has_text "TODOS!"; then tap_text "TODOS!" && shot "15_oferta_todos_$round"; fi
  burst 25
  [ $((round % 5)) -eq 0 ] && shot "16_obra_r$round"
done
shot 17_depois_lisboa

tap_text "MAPA"; sleep 2
shot 18_mapa
adb shell input tap 470 700; sleep 1
shot 19_mapa_distrito
tap_text "ARMAZÉM"; sleep 1.5
shot 20_armazem
# comprar o que for possível (botões verdes na coluna direita)
for y in 520 760 1000 1240 1480; do adb shell input tap 930 $y; sleep 0.3; done
shot 21_armazem_compras
tap_text "OBRA"; sleep 1
shot 22_obra

adb shell input keyevent KEYCODE_BACK; sleep 2
shot 23_menu_continuar
{ tap_text "ESTATÍSTICAS" || adb shell input tap 300 2150; } && sleep 2 && shot 24_estatisticas
adb shell input keyevent KEYCODE_BACK; sleep 1
{ tap_text "DEFINIÇÕES" || adb shell input tap 780 2150; } && sleep 2 && shot 25_definicoes
adb shell input keyevent KEYCODE_BACK; sleep 1
{ tap_text "SOBRE" || adb shell input tap 540 2300; } && sleep 2 && shot 26_sobre
adb shell input keyevent KEYCODE_BACK; sleep 1

# Persistência + progresso offline: fechar, esperar mais de 60 s, reabrir
adb shell am force-stop $PKG
sleep 70
adb shell am start -n $PKG/.MainActivity --ei smoke_tap_mult 6
sleep 5
shot 27_reaberto
tap_text "CONTINUAR"; sleep 2
shot 28_offline

adb logcat -d > shots/logcat.txt
adb logcat -d -s AndroidRuntime:E > shots/crashes.txt
if grep -E "FATAL EXCEPTION" shots/logcat.txt; then
  echo "CRASH detetado"
  exit 1
fi
echo "Sem crashes."
