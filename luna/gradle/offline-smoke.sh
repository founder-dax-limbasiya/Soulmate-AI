#!/usr/bin/env bash
set -euo pipefail
pkg=studio.luna.companion
if [[ "${GITHUB_REF_NAME:-}" == "luna-unslop-ui" ]]; then pkg=studio.luna.companion.uipreview; fi
adb install -r luna/app/build/outputs/apk/debug/app-debug.apk
adb install -r luna/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell run-as "$pkg" mkdir -p files
adb shell -T run-as "$pkg" sh -c "'cat > files/companion.gguf'" < /tmp/model.gguf
adb shell wm size 720x1280
adb shell wm density 320
adb shell settings put secure show_ime_with_hard_keyboard 1
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
adb shell am instrument -w "$pkg.test"/androidx.test.runner.AndroidJUnitRunner | tee /tmp/luna-test-results
mkdir -p luna/ui-review
for frame in 01-onboarding 02-companion 03-memories 04-settings 05-empty-chat 06-composer 07-reply; do
  adb exec-out run-as "$pkg" cat "files/ui-review/$frame.png" > "luna/ui-review/$frame.png"
  test -s "luna/ui-review/$frame.png"
done
grep -F 'OK (3 tests)' /tmp/luna-test-results
