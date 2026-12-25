#!/usr/bin/env bash
# يشغّل نسخة المعاينة في محاكي أندرويد 15، ويقود صفحتها عبر DevTools، ويلتقط صورًا ويفحص الأعطال
set -u
APK="$1"; PKG=com.almaateeq.dajjal.preview; ACT=$PKG/com.almaateeq.dajjal.MainActivity; mkdir -p shots
export ANDROID_AVD_HOME="$HOME/.android/avd"; mkdir -p "$ANDROID_AVD_HOME"
IMG="system-images;android-${API:-34};google_apis;x86_64"; B="$ANDROID_HOME/cmdline-tools/latest/bin"
yes | "$B/sdkmanager" "$IMG" emulator platform-tools >/dev/null
echo no | "$B/avdmanager" create avd -n t -k "$IMG" -d pixel_6 --force >/dev/null
export PATH="$ANDROID_HOME/platform-tools:$PATH"
"$ANDROID_HOME/emulator/emulator" -avd t -no-window -no-audio -no-boot-anim -gpu "${GPU:-swiftshader_indirect}" -memory 4096 -cores 3 -no-snapshot > shots/emulator.txt 2>&1 &
timeout 240 adb wait-for-device shell 'while [ -z "$(getprop sys.boot_completed)" ]; do sleep 2; done' || { tail -20 shots/emulator.txt; exit 1; }
echo "المحاكي جاهز"; adb install -r "$APK" || exit 1
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS
shot(){ timeout 20 adb exec-out screencap -p > "shots/$1.png"; echo "shot $1"; }
alive(){ adb get-state >/dev/null 2>&1 || { echo "توقف المحاكي نفسه"; tail -5 shots/emulator.txt; exit 1; }; }
js(){ alive; timeout 15 node tools/cdp.mjs "$1"; }
fwd(){ sleep 1; adb forward tcp:9222 "localabstract:webview_devtools_remote_$(adb shell pidof $PKG)" >/dev/null; }
adb logcat -c
adb shell am start -W -n $ACT; sleep 11; fwd; adb logcat -d > shots/logcat-start.txt; shot 1-intro
js "document.getElementById('silent').click()"; sleep 8
js "document.querySelector('#intro > button:last-of-type').click()"; sleep 12; shot 2-chat; adb logcat -d | grep -q "Unable to\|Uncaught" && adb logcat -d | grep "Uncaught" | head -3
js "go('home')"; sleep 14; shot 3-home-banner
js "go('window')"; sleep 12; shot 4-narrations-no-ad
js "pickTheme('light');go('ai')"; sleep 12; shot 5-day
js "pickTheme('auto');isNight()"; adb shell cmd uimode night yes; sleep 3; js "[isNight(),document.documentElement.dataset.theme].join()"; adb shell cmd uimode night no
js "pickTheme('light');testN=NativeApp.testNotify('تجربة الإشعار');1"; sleep 1; adb shell dumpsys notification --noredact | grep -A12 "pkg=$PKG" | grep -E "android.title|android.text|channel=" | head -4
js "go('scale')"; sleep 1
js "for(let i=0;i<8;i++){document.querySelector('[data-a=d]').click();document.querySelector('#nx').click()};document.querySelector('#again')?'quiz done':'no'"
js "go('home');1"; sleep 10; shot 6-after-quiz-ad
adb shell dumpsys activity activities | grep -E "ResumedActivity" | head -2
adb shell am force-stop $PKG; adb shell am start -W -n $ACT; sleep 9; shot 7-second-open; fwd
js "switchLang(false);1"; sleep 9; shot 8-intro-en
adb logcat -d > shots/logcat.txt
if grep -qE "FATAL EXCEPTION" shots/logcat.txt; then grep -A12 "FATAL EXCEPTION" shots/logcat.txt; echo "::error::عطل في التطبيق"; else echo "لا أعطال"; fi
grep -iE " Ads +:|AppUpdate|PlayCore|INFO:CONSOLE" shots/logcat.txt | head -30
adb emu kill >/dev/null 2>&1; exit 0
