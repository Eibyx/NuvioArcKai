# The steps inside the app. Sourced by play.sh.
shot() { adb exec-out screencap -p > "$OUT/$1.png"; say "picture $1"; }
key() { for k in "$@"; do adb shell input keyevent "$k"; sleep 0.35; done; }
# Nothing after this makes sense if the app has closed: it says so and ends in red.
here() { [ -n "$(adb shell pidof $APP | tr -d '\r')" ] || { say "THE APP CLOSED at: $1"; exit 1; }; }
UP=19 DOWN=20 LEFT=21 RIGHT=22 OK=23 BACK=4

adb shell am start -W -n $APP/com.nuvio.tv.MainActivity | grep -E "TotalTime|Status"
sleep 9; shot 01-entrar
ui tap "Entrar sin cuenta" 40; sleep 14; shot 02-inicio; here inicio

# A small add-on of its own with the film, to go through the same list of sources as any other.
key $UP; sleep 1; ui tap "Ajustes" 10 || { key $RIGHT $RIGHT $RIGHT $RIGHT $RIGHT $RIGHT $RIGHT $LEFT $OK; }
sleep 3; shot 03-ajustes
ui tap "Red y memoria" 15; sleep 2; ui tap "Velocidad de internet" 8; sleep 2; shot 03-red; ui texts
ui tap "Medir mi internet" 10; sleep 5; shot 03-midiendo; sleep 32; shot 03-velocidad; ui texts
key $BACK $BACK $BACK; sleep 1; key $UP; sleep 1; ui tap "Ajustes" 8; sleep 3
ui tap "Complementos" 15; sleep 2; ui tap "Mis complementos" 15; sleep 4
# With the remote, as on a TV: up from the first card is the field, and OK opens it for writing.
# (A touch takes the screen out of remote mode and the focus goes back to the first card.)
key $DOWN; sleep 1; key $UP $UP $UP; sleep 1; key $OK; sleep 2; shot 04-escribir
adb shell input text "http://10.0.2.2/manifest.json"; sleep 1; shot 04-complemento; ui texts
key 66; sleep 6; shot 05-instalado; ui texts
ui wait "3 instalados" 3 || { ui tap "Instalar" 8; sleep 7; shot 05-instalado; ui texts; }
ui wait "3 instalados" 5 || { say "the add-on was not installed"; exit 1; }
here complemento

film() { # name, text of the source, seconds, title
  adb shell am start -a android.intent.action.VIEW -d "nuvio://movie/$4" $APP > /dev/null
  sleep 9; shot "$1-ficha"; ui texts; here "$1-ficha"
  ui tap "Ver ahora" 12 || ui tap "Seguir" 4 || key $OK
  sleep 7; shot "$1-fuentes"; ui texts
  adb shell "screenrecord --size 1280x720 --bit-rate 6000000 --time-limit 120 /sdcard/$1.mp4" & rec=$!
  sleep 1; ui tap "$2" 10 || key $OK
  say "$1: source pressed"
  sleep "$3"; shot "$1-viendo"; here "$1-viendo"
  adb shell "top -b -H -d 4 -n 2 -m 9" | tail -10; adb shell "grep MemAvailable /proc/meminfo"
}
controls() { # name
  key $OK; sleep 1.2; shot "$1-pausa"; key $OK; sleep 3
  key $DOWN; sleep 1.2; shot "$1-controles"
}
# What it costs to play: processor of the app and of the whole machine (which draws for it) in 12 s,
# pictures that reached the screen in the last seconds, and memory.
cost() { # name
  local p q a b c d; p=$(adb shell pidof $APP | tr -d '\r'); q=$(pgrep -f 'qemu-system.*-avd tv' | head -1)
  spent() { sed 's/.*) //' | awk '{print $12 + $13}'; }
  a=$(adb shell cat /proc/$p/stat | spent); c=$(spent < /proc/$q/stat); sleep 12
  b=$(adb shell cat /proc/$p/stat | spent); d=$(spent < /proc/$q/stat)
  say "COST $1: app $(( (b - a) / 12 ))% of a core, machine $(( (d - c) / 12 ))%"; ui frames
  adb shell dumpsys meminfo $APP | grep -E "^ *(Native Heap|Graphics|TOTAL)" | head -4
  adb shell "grep MemAvailable /proc/meminfo"; adb logcat -d | grep -a "mpv draws at" | tail -1
}
film exo "1080p Prueba" 16 tt1727587
controls exo
# The controls go away on their own: then the right arrow skips forward.
sleep 6; key $RIGHT $RIGHT $RIGHT; sleep 5; shot exo-adelante; here exo-adelante
# Every button of the bar with the film paused, so that it stays: how it looks with the focus, and
# what it opens. "Informar" is not pressed: it sends a report to the people who make Nuvio.
button() { # film, name of the option, what has to be read in what it opens
  local n="$1-boton-$2"; ui go "$2" || return 0
  shot "$n"; key $OK; sleep 2.5; shot "$n-abierto"
  if ui wait "$3" 6; then say "OK $n opened"; else say "WRONG $n: '$3' is not on the screen"; ui texts; fi
  key $BACK; sleep 1.5; here "$n"
}
dots() { ui wait "Velocidad" 1 || { ui go "Más"; key $OK; sleep 1.5; }; }
key $OK; sleep 2; ui texts
button exo "Subtítulos" "OpenSubtitles"
button exo "Audio" "Volumen extra"
button exo "Info" "1080"
dots; shot exo-boton-mas-abierto; ui texts
for option in "Fuentes=Prueba anime" "Velocidad=1.5" "Sincronía=Retraso" "Motor=mpv"; do dots; button exo "${option%%=*}" "${option#*=}"; done
dots; ui go "Pantalla"; key $OK; sleep 1.5; shot exo-boton-Pantalla; ui texts
ui go "Reproducir" || ui go "Pausar"; ui texts; key $OK; sleep 7; shot exo-despues; here botones
# Many taps in a row are one jump. It ends in the credits, where the skip button has to come out.
sleep 3; adb shell input keyevent $(printf '22 %.0s' $(seq 70)); shot exo-salto; sleep 3
# The button hides after 10 seconds, and a picture takes two or three of them here: OK goes first, and
# the pictures come out of the recording. Skipped is at the end of the credits; paused is not.
key $OK; sleep 1; shot exo-creditos-saltados; ui texts
wait $rec; adb pull /sdcard/exo.mp4 "$OUT/exo.mp4" > /dev/null
key $BACK $BACK; sleep 3

# Styled subtitles in ExoPlayer.
film ass "Prueba ASS" 14 tt2285752
for i in 1 2 3 4; do shot "ass-$i"; sleep 2; done
key $RIGHT $RIGHT; sleep 5; shot ass-adelante; here ass-adelante
wait $rec; adb pull /sdcard/ass.mp4 "$OUT/ass.mp4" > /dev/null
key $BACK $BACK; sleep 3

# Like an anime release: this Android cannot decode it, so the player goes to mpv on its own.
film mpv "Prueba anime" 25 tt1254207
for i in 1 2 3 4; do shot "mpv-$i"; sleep 2; done
key $OK; sleep 1.2; shot mpv-pausa; key $OK; sleep 6; shot mpv-despues
cost mpv
key $RIGHT $RIGHT $RIGHT; sleep 6; shot mpv-adelante; here mpv-adelante
key $OK; sleep 2; button mpv "Subtítulos" "Cómo se ve"; button mpv "Audio" "Volumen extra"; button mpv "Info" "mpv"
wait $rec; adb pull /sdcard/mpv.mp4 "$OUT/mpv.mp4" > /dev/null
key $BACK $BACK; sleep 3

# The older anime format, H.264 of 10 bits: no TV decodes it, and mpv does without its chip.
film hi10 "Prueba Hi10P" 20 tt0807840
for i in 1 2 3 4; do shot "hi10-$i"; sleep 2; done
key $LEFT $LEFT $LEFT $LEFT $LEFT $LEFT; sleep 5; cost hi10
key $RIGHT $RIGHT; sleep 6; shot hi10-adelante; here hi10-adelante
wait $rec; adb pull /sdcard/hi10.mp4 "$OUT/hi10.mp4" > /dev/null
key $BACK $BACK; sleep 3

# The same video without the light way, to compare. Out of the player and of the page of the film first.
for i in 1 2 3 4; do ui wait "Barra de búsqueda" 1 || ui wait "Fuentes" 1 || ui wait "Ver ahora" 1 || break; key $BACK $BACK; sleep 2; done
adb shell am start -n $APP/com.nuvio.tv.MainActivity > /dev/null; sleep 3
key $UP; sleep 1; ui tap "Ajustes" 8; sleep 3; ui tap "Reproducción" 10; sleep 2; ui tap "Imagen" 8; sleep 2
# By touch, as the rest of this path: after a touch the arrows start from the list on the left.
found=no
for i in 1 2 3 4 5 6 7 8; do
  ui wait "Verlos más fluidos" 1 && { found=yes; break; }
  adb shell input swipe 1300 850 1300 350 500; sleep 1.5
done
if [ $found = yes ]; then
  shot fluidos; ui tap "Verlos más fluidos" 5; sleep 1.5; shot fluidos-apagado; key $BACK $BACK $BACK; sleep 1
  film hi10b "Prueba Hi10P" 14 tt2285752
  key $LEFT $LEFT $LEFT $LEFT $LEFT $LEFT; sleep 5; cost hi10-sin-ligero; shot hi10b-1; here hi10b
  wait $rec
fi
adb logcat -d -v time | grep -aE "KaiDiagnostics|PlayerStartup|using font provider|Using font provider|fontconfig|SystemFontCache|PlayerWarmUp|FORMAT_FALLBACK" | cut -c1-190
adb shell "ls -la /data/data/$APP/cache/fontconfig /data/data/$APP/files/fonts.conf"
