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
}
controls() { # name
  key $OK; sleep 1.2; shot "$1-pausa"; key $OK; sleep 3
  key $DOWN; sleep 1.2; shot "$1-controles"
}
film exo "1080p Prueba" 16 tt1727587
controls exo
# The controls go away on their own: then the right arrow skips forward.
sleep 6; key $RIGHT $RIGHT $RIGHT; sleep 5; shot exo-adelante; here exo-adelante
# Every button of the bar: how it looks with the focus, and what it opens.
button() { # name, moves from the play button
  local n=$1; shift; sleep 7; key $DOWN; sleep 1; key "$@"; sleep 0.8; shot "boton-$n"; key $OK; sleep 2.5; shot "boton-$n-abierto"; here "boton-$n"
}
button audio $LEFT; key $BACK
button subtitulos $LEFT $LEFT; key $DOWN; sleep 1; shot boton-subtitulos-lista; key $BACK
button info $RIGHT; key $BACK
button mas $RIGHT $RIGHT; ui texts; for i in 1 2 3 4 5; do key $RIGHT; sleep 0.8; shot "boton-mas-$i"; done; key $BACK; sleep 1; key $BACK; sleep 2; here botones
# Many taps in a row are one jump. It ends in the credits, where the skip button has to come out.
sleep 3; adb shell input keyevent $(printf '22 %.0s' $(seq 70)); shot exo-salto; sleep 5; shot exo-creditos; ui texts
key $OK; sleep 1; shot exo-creditos-saltados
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
key $RIGHT $RIGHT $RIGHT; sleep 6; shot mpv-adelante; here mpv-adelante
key $DOWN; sleep 1; ui tap "Info" 6; sleep 1.5; shot mpv-info; key $BACK
wait $rec; adb pull /sdcard/mpv.mp4 "$OUT/mpv.mp4" > /dev/null
key $BACK $BACK; sleep 3

# The older anime format, H.264 of 10 bits: no TV decodes it, and mpv does without its chip.
film hi10 "Prueba Hi10P" 20 tt0807840
for i in 1 2 3 4; do shot "hi10-$i"; sleep 2; done
key $RIGHT $RIGHT; sleep 6; shot hi10-adelante; here hi10-adelante
wait $rec; adb pull /sdcard/hi10.mp4 "$OUT/hi10.mp4" > /dev/null
adb logcat -d -v time | grep -aE "KaiDiagnostics|PlayerStartup|using font provider|Using font provider|fontconfig|SystemFontCache|PlayerWarmUp|FORMAT_FALLBACK" | cut -c1-190
adb shell "ls -la /data/data/$APP/cache/fontconfig /data/data/$APP/files/fonts.conf"
