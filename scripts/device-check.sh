#!/usr/bin/env bash
# Installs an APK on a rooted emulator and checks that NeverMiss starts, records, and notices being killed.
# Usage: scripts/device-check.sh path/to/app.apk
set -euo pipefail

apk=$1
app=io.github.aliomar139.nevermiss
listener=$app/$app.service.NotificationRecorderService
sdk=$(adb shell getprop ro.build.version.sdk | tr -d '\r')

fail() { echo "FAIL: $1"; adb logcat -d | grep -E "AndroidRuntime|NotifRecorder" | tail -40; exit 1; }
screen() { adb shell "uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; cat /sdcard/ui.xml"; }
wait_for() {
  for _ in $(seq 20); do screen | grep -qF "$1" && return 0; sleep 1; done
  fail "\"$1\" did not appear"
}
tap() {
  local box
  box=$(screen | tr '>' '\n' | grep -F "text=\"$1\"" | head -1 | grep -oE 'bounds="[^"]+"' | grep -oE '[0-9]+' | tr '\n' ' ')
  [ -n "$box" ] || fail "\"$1\" is not on screen"
  set -- $box
  adb shell input tap $((($1 + $3) / 2)) $((($2 + $4) / 2))
}
post() { adb shell "cmd notification post -t '$1' '$2' '$3'" >/dev/null; }

echo "Android API $sdk"
timeout 180 adb install --no-streaming -r "$apk"
adb logcat -c || echo "Old log lines could not be cleared"
adb shell am start -W -n "$app/$app.MainActivity" >/dev/null
wait_for "Grant notification access"
echo "ok: first start shows setup"

if [ "$sdk" -ge 27 ]; then adb shell cmd notification allow_listener "$listener"
else adb shell settings put secure enabled_notification_listeners "$listener"; fi
adb shell input keyevent HOME
adb shell am start -n "$app/$app.MainActivity" >/dev/null
wait_for "Open NeverMiss"
tap "Open NeverMiss"
wait_for "Recording on"
echo "ok: recorder connects"

# The shell command that posts notifications exists from Android 10.
if [ "$sdk" -ge 29 ]; then
  post "Device check" one "Saved by the recorder"
  wait_for "Saved by the recorder"
  echo "ok: notification is saved"
  adb shell "cmd notification post -S inbox --line 'Mail one' -t Inbox mail x" >/dev/null; sleep 1
  adb shell "cmd notification post -S inbox --line 'Mail one' --line 'Mail two' -t Inbox mail x" >/dev/null
  wait_for "Mail two"
  wait_for "3 saved"
  echo "ok: inbox lines are saved once each"

  adb root >/dev/null; adb wait-for-device; sleep 2
  adb shell input keyevent HOME
  adb shell "end=\$((\$(date +%s) + 12)); while [ \$(date +%s) -lt \$end ]; do p=\$(pidof $app); [ -n \"\$p\" ] && kill -9 \$p; sleep 0.2; done" || true
  adb shell am start -n "$app/$app.MainActivity" >/dev/null
  wait_for "Recording on"
  sleep 3
  wait_for "3 saved"
  echo "ok: restarting saves nothing twice"
  tap "Status"
  wait_for "found"
  screen | grep -qF 'text="0 found"' && fail "killing the recorder left no gap"
  echo "ok: a killed recorder leaves a gap"
fi

adb logcat -d -s AndroidRuntime:E | grep -F "$app" && fail "the app crashed"
echo "PASS"
