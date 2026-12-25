#!/usr/bin/env bash
# يشغّل نسخة المعاينة في محاكي أندرويد 15 ويلتقط صورًا ويفحص الأعطال
set -u
APK="$1"; PKG=com.almaateeq.dajjal.preview; mkdir -p shots
IMG="system-images;android-35;google_apis;x86_64"; B="$ANDROID_HOME/cmdline-tools/latest/bin"
yes | "$B/sdkmanager" "$IMG" emulator platform-tools >/dev/null
echo no | "$B/avdmanager" create avd -n t -k "$IMG" -d pixel_6 --force >/dev/null
PATH="$ANDROID_HOME/platform-tools:$PATH"
"$ANDROID_HOME/emulator/emulator" -avd t -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect -no-snapshot >/dev/null 2>&1 &
timeout 300 adb wait-for-device shell 'while [ -z "$(getprop sys.boot_completed)" ]; do sleep 2; done' || exit 1
adb install -r "$APK" || exit 1
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS
shot(){ adb exec-out screencap -p > "shots/$1.png"; }
tap(){ # يضغط العنصر الذي يحمل النص
  adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb pull /sdcard/u.xml /tmp/u.xml >/dev/null 2>&1
  XY=$(python3 - "$1" <<'P'
import re,sys
t=open('/tmp/u.xml',encoding='utf-8').read()
for m in re.finditer(r'<node [^>]*>',t):
    n=m.group(0)
    if sys.argv[1] in n:
        a=re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n)
        if a:
            x1,y1,x2,y2=map(int,a.groups()); print((x1+x2)//2,(y1+y2)//2); break
P
)
  [ -n "$XY" ] && adb shell input tap $XY && echo "tap $1 @ $XY" || echo "NOT FOUND: $1"; }
adb logcat -c
adb shell am start -W -n $PKG/com.almaateeq.dajjal.MainActivity; sleep 12; shot 1-intro
tap "ادخل بلا صوت"; sleep 9; tap "ادخل إلى أبوابي"; sleep 4; shot 2-chat
tap "أبوابي"; sleep 15; shot 3-home-banner
adb shell cmd uimode night yes; sleep 3; shot 4-night; adb shell cmd uimode night no
adb shell am force-stop $PKG; adb shell am start -W -n $PKG/com.almaateeq.dajjal.MainActivity; sleep 10; shot 5-second-open
adb shell input keyevent KEYCODE_HOME; sleep 1
adb logcat -d > shots/logcat.txt
grep -E "FATAL EXCEPTION|AndroidRuntime.*$PKG" shots/logcat.txt && echo "::error::عطل في التطبيق" || echo "لا أعطال"
grep -iE "Ads +:|Play Core|AppUpdate|chromium.*(Uncaught|Error)" shots/logcat.txt | head -30
adb emu kill >/dev/null 2>&1; exit 0
