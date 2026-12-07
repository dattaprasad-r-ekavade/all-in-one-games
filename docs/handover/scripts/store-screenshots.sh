#!/usr/bin/env bash
# Play Store screenshots from the real app on an emulator or phone (PC 2). Needs only adb.
# usage: store-screenshots.sh phone|tablet [OUTDIR]     (default OUTDIR: docs/store/screenshots/<kind>)
# The script sizes the screen for Play, cleans the status bar (demo mode), then waits:
# open the screen in the app, come back here and press Enter to save it. Type q then Enter to finish.
set -u
KIND=${1:-phone}
OUT=${2:-docs/store/screenshots/$KIND}
mkdir -p "$OUT"

case "$KIND" in
  # Play: each side 320-3840 px, long side at most twice the short side. 1080x1920 meets the
  # 1080 px minimum Play asks for when it promotes games.
  phone)  SIZE=1080x1920; DENSITY=420 ;;
  # 10-inch tablet in landscape.
  tablet) SIZE=1920x1200; DENSITY=240 ;;
  *) echo "kind must be phone or tablet"; exit 1 ;;
esac

adb get-state >/dev/null || { echo "no device: start the emulator first"; exit 1; }
adb shell wm size "$SIZE"
adb shell wm density "$DENSITY"
adb shell settings put global sysui_demo_allowed 1
demo() { adb shell am broadcast -a com.android.systemui.demo -e command "$@" >/dev/null; }
demo enter
demo clock -e hhmm 0930
demo battery -e level 100 -e plugged false
demo network -e wifi show -e level 4
demo network -e mobile show -e datatype none -e level 4
demo notifications -e visible false

restore() {
  demo exit
  adb shell wm size reset
  adb shell wm density reset
  echo "screen restored; screenshots in $OUT"
}
trap restore EXIT

n=1
while true; do
  read -r -p "Shot $n: open the screen in the app, then Enter (q to finish): " answer
  [ "$answer" = "q" ] && break
  name=$(printf "%s/%02d.png" "$OUT" "$n")
  adb exec-out screencap -p > "$name"
  echo "saved $name"
  n=$((n + 1))
done
