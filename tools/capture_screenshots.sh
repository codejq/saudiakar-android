#!/usr/bin/env bash
# Emulator job: installs the APK and captures store screenshots of the real app.
set -x
OUT=screenshots; mkdir -p "$OUT"
PKG=com.piisoft.saudiakar
adb shell settings put secure immersive_mode_confirmations confirmed
adb install -r "$(find out -name '*.apk' | head -1)"
shot() { sleep "${2:-5}"; adb exec-out screencap -p > "$OUT/$1.png"; }
adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1
shot 01_welcome 10
python3 tools/ui.py tap-text "Try the demo"
shot 02_demo_login 20
python3 tools/ui.py tap-edit 0; adb shell input keyevent KEYCODE_MOVE_END; adb shell input keyevent --longpress 67 67 67 67 67 67 67 67 67 67; adb shell input text a
python3 tools/ui.py tap-edit 1; adb shell input keyevent KEYCODE_MOVE_END; adb shell input keyevent --longpress 67 67 67 67 67 67 67 67 67 67; adb shell input text a
adb shell input keyevent KEYCODE_BACK
python3 tools/ui.py tap-text "تسجيل الدخول"
shot 03_dashboard 25
python3 tools/ui.py list > "$OUT/ui_after_login.txt"
adb shell input swipe 540 1700 540 700 400
shot 04_dashboard_scrolled 5
python3 tools/ui.py tap-text "More options"
shot 05_menu 3
adb shell input keyevent KEYCODE_BACK
python3 tools/ui.py list > "$OUT/ui.txt"
ls -la "$OUT"
