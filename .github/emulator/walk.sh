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

film() { # name, text of the source, seconds
  adb shell am start -a android.intent.action.VIEW -d "nuvio://movie/tt1727587" $APP > /dev/null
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
film exo "1080p Prueba" 16
controls exo
key $BACK; sleep 1; key $RIGHT $RIGHT $RIGHT; sleep 5; shot exo-adelante
wait $rec; adb pull /sdcard/exo.mp4 "$OUT/exo.mp4" > /dev/null
key $BACK $BACK; sleep 3

# The second one looks like an anime release and goes to mpv from the player itself.
film mpv "Prueba anime" 14
key $DOWN; sleep 1; ui tap "Más" 6; sleep 1.5; shot mpv-mas; ui texts
ui tap "Motor" 6; sleep 1.5; shot mpv-pregunta
ui tap "Cambiar" 6; sleep 14; shot mpv-cambiado
key $OK; sleep 1.2; shot mpv-pausa; key $OK; sleep 6; shot mpv-despues
key $DOWN; sleep 1; ui tap "Info" 6; sleep 1.5; shot mpv-info; key $BACK
wait $rec; adb pull /sdcard/mpv.mp4 "$OUT/mpv.mp4" > /dev/null
