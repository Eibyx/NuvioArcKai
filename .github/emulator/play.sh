#!/bin/bash
# Plays a free film (Sintel, Blender Foundation, CC BY 3.0) with the published APK inside a real
# Android, first with ExoPlayer and then with mpv, and keeps a video, pictures and the times.
set -u
export ANDROID_USER_HOME=$HOME/.android ANDROID_AVD_HOME=$HOME/.android/avd; mkdir -p "$ANDROID_AVD_HOME"
HERE=$(cd "$(dirname "$0")" && pwd); ROOT=$PWD; OUT=$ROOT/out; mkdir -p "$OUT" work/www; cd work
APK_URL=${APK_URL:-https://github.com/Eibyx/NuvioArcKai/releases/download/modern-3.1.1/NuvioModern-armeabi-v7a.apk}
APP=com.eibyx.nuviomodern
SDK=${ANDROID_HOME:-/usr/local/lib/android/sdk}; export PATH=$SDK/platform-tools:$SDK/emulator:$SDK/cmdline-tools/latest/bin:$PATH
IMG="system-images;android-30;google_apis;x86"
ui() { python3 "$HERE/ui.py" "$@"; }
say() { echo "[$(date -u +%T)] $*"; }

get_android() { (yes 2>/dev/null || true) | sdkmanager --install emulator platform-tools "$IMG" > sdk.log 2>&1; tr "\r" "\n" < sdk.log | tail -3; }
get_app() { curl -sSfL --retry 3 -o app.apk "$APK_URL" && ls -la app.apk; }
get_film() {
  sudo timeout 300 apt-get install -y -qq ffmpeg nginx-light > apt.log 2>&1
  # Prepared by an earlier run (see the cache of the workflow): nothing to download.
  if [ ! -s www/ass.mkv ]; then
  curl -sSfL --retry 6 --retry-delay 20 --retry-all-errors --speed-limit 50000 --speed-time 60 -o s.zip https://download.blender.org/durian/movies/Sintel.2010.1080p.mkv.zip && unzip -qoj s.zip -d film && rm s.zip
  f=$(find film -name '*.mkv' -size +50M | head -1); ls -la film
  # As it comes: 1080p H.264, surround sound and subtitles in several languages. The whole film, so
  # that the times of its credits (introdb.app, from 12:24 on) are where they have to be.
  ffmpeg -y -loglevel error -i "$f" -map 0 -c copy www/pelicula.mkv
  # Like an anime release: HEVC of 10 bits with styled subtitles (ASS).
  # Cut before reading, so that the lines count from the start of the piece (as the video does).
  ffmpeg -y -loglevel error -ss 100 -t 90 -i "$f" -map 0:s:m:language:spa -t 90 es.ass || ffmpeg -y -loglevel error -ss 100 -t 90 -i "$f" -map 0:s:0 -t 90 es.ass
  sed -i '/^Dialogue: [0-9]*,[^,]*-/d' es.ass; grep ^Dialogue es.ass | sed -n '1,3p;$p'
  sed -i 's/^Style: Default,.*/Style: Default,DejaVu Serif,24,\&H0000E5FF,\&H000000FF,\&H00401060,\&H80000000,-1,0,0,0,100,100,0,0,1,2,1,2,10,10,18,1/' es.ass
  ffmpeg -y -loglevel error -ss 100 -t 90 -i "$f" -i es.ass -map 0:v:0 -map 0:a:0 -map 1:0 -c:v libx265 -preset ultrafast -crf 24 -pix_fmt yuv420p10le -x265-params log-level=error -c:a aac -ac 2 -c:s ass -metadata:s:s:0 language=spa www/anime.mkv
  # H.264 of 10 bits (Hi10P), as many anime of before.
  ffmpeg -y -loglevel error -ss 100 -t 70 -i "$f" -i es.ass -map 0:v:0 -map 0:a:0 -map 1:0 -c:v libx264 -preset superfast -crf 20 -pix_fmt yuv420p10le -c:a aac -ac 2 -c:s ass -metadata:s:s:0 language=spa www/hi10.mkv
  # The usual H.264 with styled subtitles, that ExoPlayer plays by itself.
  ffmpeg -y -loglevel error -ss 100 -t 70 -i "$f" -i es.ass -map 0:v:0 -map 0:a:0 -map 1:0 -c:v libx264 -preset superfast -crf 21 -pix_fmt yuv420p -c:a aac -ac 2 -c:s ass -metadata:s:s:0 language=spa www/ass.mkv
  fi
  [ -s www/pelicula.mkv ] && [ -s www/anime.mkv ] && [ -s www/hi10.mkv ] && [ -s www/ass.mkv ] || { echo "THE FILM COULD NOT BE PREPARED"; touch no-film; return; }
  # The same videos under one title each, so that none resumes where another one was left.
  mkdir -p www/stream/movie && cp "$HERE/addon/manifest.json" www/
  for id in tt1727587 tt1254207 tt0807840 tt2285752; do cp "$HERE/addon/tt1727587.json" www/stream/movie/$id.json; done
  sudo cp -r www/* /var/www/html/ && sudo service nginx start
  for v in pelicula anime hi10 ass; do ffprobe -v error -show_entries stream=codec_name,profile,width,height,pix_fmt -of csv=p=0 www/$v.mkv | sed "s/^/$v: /"; done
}
get_android & get_app & get_film & wait
[ ! -e no-film ] || exit 1
curl -sI http://127.0.0.1/pelicula.mkv | grep -i ranges

echo no | avdmanager create avd -f -n tv -k "$IMG" | tail -2; [ -f "$ANDROID_AVD_HOME/tv.avd/config.ini" ] || { echo "no virtual device"; exit 1; }
cat >> "$ANDROID_AVD_HOME/tv.avd/config.ini" <<EOF
hw.lcd.width=1920
hw.lcd.height=1080
hw.lcd.density=320
hw.keyboard=yes
hw.dPad=yes
hw.initialOrientation=landscape
EOF
nohup emulator -avd tv -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -memory 2048 -cores 4 -skin 1920x1080 > emulator.log 2>&1 &
timeout 90 adb wait-for-device || { tail -20 emulator.log; exit 1; }
for i in $(seq 120); do [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] && break; sleep 2; done
say "Android $(adb shell getprop ro.build.version.release) $(adb shell getprop ro.product.cpu.abilist)"
adb shell "grep -E 'MemTotal|MemAvailable' /proc/meminfo"
adb root > /dev/null; timeout 60 adb wait-for-device
adb shell settings put system accelerometer_rotation 0
for s in window_animation_scale transition_animation_scale animator_duration_scale; do adb shell settings put global $s 1; done
# A TV of 1 GB says it is a device of little memory, and the app chooses its lightest ways by that.
[ "${LIKE_TV:-0}" != 1 ] || adb shell "setprop ro.config.low_ram true; getprop ro.config.low_ram"
adb shell "setprop persist.sys.locale es-PE; setprop ctl.restart zygote"; sleep 8
for i in $(seq 60); do [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] && break; sleep 2; done; sleep 6
adb install -r app.apk; adb logcat -c
# Android 12 and later keep their pictures in normal memory. LIKE_TV=1 does the same on this one.
if [ "${LIKE_TV:-0}" = 1 ]; then
  D=/data/data/$APP/shared_prefs; U=$(adb shell stat -c %U /data/data/$APP | tr -d '\r')
  adb shell "mkdir -p $D; echo '<map><boolean name=\"hardware_bitmaps_enabled\" value=\"false\" /></map>' > $D/image_performance.xml; chown -R $U:$U $D; chmod 771 $D; chmod 660 $D/*; restorecon -R $D; cat $D/image_performance.xml"
fi
# With LIKE_TV=1 it also has the memory of a small TV, 932 MB: this Android never starts with less than
# 2 GB, so the rest is taken away from it here.
if [ "${LIKE_TV:-0}" = 1 ]; then
  EXTRA=$(( $(adb shell "grep MemTotal /proc/meminfo" | tr -dc 0-9) / 1024 - 932 ))
  adb shell "mkdir -p /data/local/taken && mount -t tmpfs -o size=$((EXTRA + 8))m tmpfs /data/local/taken && dd if=/dev/zero of=/data/local/taken/f bs=1048576 count=$EXTRA 2>&1 | tail -1; df -m /data/local/taken | tail -1"
  sleep 5; adb shell "grep -E 'MemTotal|MemAvailable|Shmem:|SwapTotal|SwapFree' /proc/meminfo"
fi
finish() {
  adb logcat -d -v time > "$OUT/logcat.txt" 2>/dev/null
  adb shell dumpsys meminfo $APP > "$OUT/meminfo.txt" 2>/dev/null
  grep -E "FATAL EXCEPTION" -A14 "$OUT/logcat.txt" | head -60
  ls -la "$OUT"
}
trap finish EXIT
source "$HERE/walk.sh"
