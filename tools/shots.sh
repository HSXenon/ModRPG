#!/bin/bash
# Capturas del juego para revisar pantallas, modelos y texturas.
#
#   tools/shots.sh pasos.sh [setup.mcfunction]
#
# Abre el cliente en el mundo de prueba "shots" (plano, modo creativo, con trucos), ejecuta el setup
# una vez al entrar y después los pasos. En pasos.sh hay disponibles:
#   shot NOMBRE      captura en build/shots/NOMBRE.png
#   cmd "/comando"   escribe un comando en el chat
#   xdotool ...      teclas y clics (la ventana mide 1280x720; escala de interfaz 2)
# El setup por defecto (tools/shots/datapack/.../setup.mcfunction) deja al jugador en 0.5 -60 0.5
# mirando al sur, de día y sin criaturas. Necesita xvfb-run, xdotool e imagemagick.
set -e
ROOT=$(cd "$(dirname "$0")/.." && pwd)
STEPS=$(realpath "$1")
SETUP=${2:+$(realpath "$2")}
if [ -z "$DISPLAY" ]; then
  exec env LIBGL_ALWAYS_SOFTWARE=1 timeout 600 xvfb-run -a -s "-screen 0 1280x720x24" bash "$0" "$STEPS" $SETUP
fi
cd "$ROOT"
OUT=build/shots; rm -rf $OUT; mkdir -p $OUT
W=run/saves/shots
[ -f $W/level.dat ] || { mkdir -p $W; cp tools/shots/level.dat $W/; }
rm -rf $W/datapacks/shots $W/data/scoreboard.dat; mkdir -p $W/datapacks
cp -r tools/shots/datapack $W/datapacks/shots
[ -n "$SETUP" ] && cp "$SETUP" $W/datapacks/shots/data/shots/function/setup.mcfunction

shot() { import -window root "$OUT/$1.png" 2>/dev/null; }
cmd() { xdotool key t; sleep 0.7; xdotool type --delay 20 "$1"; xdotool key Return; sleep 1.5; }
trap 'pkill -f KnotClient; pkill -f runClient; true' EXIT

./gradlew runClient --args="--quickPlaySingleplayer shots --width 1280 --height 720" > $OUT/client.log 2>&1 &
for i in $(seq 1 100); do
  sleep 3
  grep -q "Starting integrated minecraft server" $OUT/client.log && break
  # Primer arranque: cierra el aviso de accesibilidad.
  grep -q "Sound engine\|Turning off sounds" $OUT/client.log && xdotool mousemove 800 273 click 1
done
for i in $(seq 1 60); do sleep 2; grep -q "joined the game" $OUT/client.log && break; done
if grep -q "Failed to load function" $OUT/client.log; then
  grep -A1 "Failed to load function" $OUT/client.log; exit 1
fi
sleep 6
source "$STEPS"
echo "Capturas en $OUT"
