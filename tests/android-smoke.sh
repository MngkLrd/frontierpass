#!/usr/bin/env bash
set -euo pipefail
PKG=com.frontierpass.app
APK=app/build/outputs/apk/debug/app-debug.apk
trap 'adb logcat -b crash -d || true' EXIT
adb shell input keyevent 82
adb install -r "$APK"
adb shell am force-stop "$PKG"
adb logcat -c
adb shell am start -W -n "$PKG/.MainActivity" | tee /tmp/frontier-start.txt
grep -Fq 'Status: ok' /tmp/frontier-start.txt
sleep 5
adb shell pidof "$PKG"
adb shell dumpsys activity activities > /tmp/frontier-activities.txt
grep -E 'mResumedActivity|topResumedActivity' /tmp/frontier-activities.txt | grep -F "$PKG"
adb shell uiautomator dump /sdcard/frontier-window.xml
adb pull /sdcard/frontier-window.xml /tmp/frontier-window.xml
python3 - <<'PY'
import xml.etree.ElementTree as ET
root = ET.parse('/tmp/frontier-window.xml')
texts = [node.get('text','') for node in root.iter('node')]
assert 'frontierpass' in texts, texts
assert 'Найти заведение' in texts, texts
assert 'Обзор' in texts, texts
print('Home screen rendered successfully')
PY
adb logcat -b crash -d > /tmp/frontier-crashes.txt
if grep -Fq "Process: $PKG," /tmp/frontier-crashes.txt; then
  cat /tmp/frontier-crashes.txt
  exit 1
fi
echo 'Android startup smoke test passed'
