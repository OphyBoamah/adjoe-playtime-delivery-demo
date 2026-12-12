#!/usr/bin/env bash
set -euo pipefail

mkdir -p artifacts/screens

adb shell setprop debug.adjoe.logging true
adb logcat -c
adb install -r app/build/outputs/apk/debug/app-debug.apk

adb shell screenrecord --time-limit 180 /sdcard/smoke-video.mp4 &
RECORD_PID=$!

adb shell am start -n com.adjoetest.app/.MainActivity
sleep 5
adb exec-out screencap -p > artifacts/screens/01_launch.png

adb shell uiautomator dump /sdcard/window_dump.xml && adb pull /sdcard/window_dump.xml artifacts/window_dump.xml || true

TAP_COORDS=$(python3 - <<'PY'
import os
import re
import xml.etree.ElementTree as ET

dump_path = "artifacts/window_dump.xml"
if not os.path.exists(dump_path):
    raise SystemExit(0)

try:
    tree = ET.parse(dump_path)
except ET.ParseError:
    raise SystemExit(0)

root = tree.getroot()
bounds_re = re.compile(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]")

def find_button(exact: bool):
    for node in root.iter("node"):
        text = (node.attrib.get("text") or "").strip().lower()
        desc = (node.attrib.get("content-desc") or "").strip().lower()
        matched = (
            (text == "i agree" or desc == "i agree")
            if exact
            else ("i agree" in text or "i agree" in desc)
        )
        if matched:
            m = bounds_re.search(node.attrib.get("bounds") or "")
            if m:
                x1, y1, x2, y2 = map(int, m.groups())
                return (x1 + x2) // 2, (y1 + y2) // 2
    return None

coords = find_button(exact=True) or find_button(exact=False)
if coords:
    print(f"{coords[0]} {coords[1]}")
PY
)

if [ -n "$TAP_COORDS" ]; then
  echo "Tapping 'I agree' button at: $TAP_COORDS"
  read -r TAP_X TAP_Y <<< "$TAP_COORDS"
  adb shell input tap "$TAP_X" "$TAP_Y"
else
  echo "'I agree' button not found in UI hierarchy; continuing without tap."
fi

sleep 5
adb exec-out screencap -p > artifacts/screens/02_after_consent.png

sleep 15
adb exec-out screencap -p > artifacts/screens/03_after_wait.png

adb shell pkill -2 screenrecord || true
sleep 2
kill "$RECORD_PID" 2>/dev/null || true

adb pull /sdcard/smoke-video.mp4 artifacts/smoke-video.mp4 || true
adb logcat -d > artifacts/logcat.txt || true
grep -iE "adjoe|playtime|com\.adjoetest\.app" artifacts/logcat.txt > artifacts/logcat-adjoe.txt || true

if awk '/FATAL EXCEPTION/{flag=1} flag{print} /^$/{flag=0}' artifacts/logcat.txt | grep -q "com.adjoetest.app"; then
  echo "FATAL EXCEPTION detected in com.adjoetest.app:"
  awk '/FATAL EXCEPTION/{flag=1} flag{print} /^$/{flag=0}' artifacts/logcat.txt
  exit 1
fi

echo "Smoke test completed without fatal exceptions in com.adjoetest.app."
