#!/usr/bin/env bash
# Helpers for screenshots.sh: install the app, start it, tap by text and take screenshots.
set -euo pipefail
PKG="$(grep -oE 'applicationId = "[^"]+"' app/build.gradle.kts | cut -d'"' -f2)"
mkdir -p screenshots

adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell settings put global hide_error_dialogs 1
sleep 20
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter > /dev/null
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 0941 > /dev/null
adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false > /dev/null

launch() {
  adb logcat -c
  adb shell am start -W -n "$PKG/.MainActivity"
  sleep 6
  dismiss_dialogs
}

# A slow emulator can report that the launcher is not responding. Close that dialog.
dismiss_dialogs() {
  for _ in 1 2 3; do
    ui | grep -q "isn&apos;t responding\|isn't responding" || return 0
    tap "Wait"
  done
}

# Prints the UI tree of the current screen.
ui() {
  for _ in 1 2 3 4 5; do
    if adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1; then
      adb exec-out cat /sdcard/ui.xml
      return
    fi
    sleep 2
  done
  echo "Could not read the UI tree" >&2
  return 1
}

# tap "Text" [occurrence]: taps the view with this text or content description.
tap() {
  local xy
  xy="$(ui | python3 -c '
import re, sys
import xml.etree.ElementTree as ET
nodes = [n for n in ET.fromstring(sys.stdin.read()).iter("node")
         if sys.argv[1] in (n.get("text"), n.get("content-desc"))]
if len(nodes) < int(sys.argv[2]):
    sys.exit("Not on screen: " + sys.argv[1])
x1, y1, x2, y2 = map(int, re.findall(r"\d+", nodes[int(sys.argv[2]) - 1].get("bounds")))
print((x1 + x2) // 2, (y1 + y2) // 2)
' "$1" "${2:-1}")"
  # shellcheck disable=SC2086
  adb shell input tap $xy
  sleep "${TAP_WAIT:-2}"
}

# shot name "Expected text": fails when the app crashed or the text is missing.
shot() {
  dismiss_dialogs
  if adb logcat -d -s AndroidRuntime:E | grep -A 20 "FATAL EXCEPTION"; then
    echo "The app crashed" >&2
    exit 1
  fi
  ui | grep -qF "$2" || { echo "\"$2\" is not on screen" >&2; adb exec-out screencap -p > "screenshots/failed-$1.png"; exit 1; }
  adb exec-out screencap -p > "screenshots/$1.png"
}
