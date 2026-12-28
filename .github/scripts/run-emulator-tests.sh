#!/usr/bin/env bash
set +e

echo "EMULATOR_READY" > inst_status.txt
adb devices >> inst_status.txt 2>&1 || true

adb logcat -c >> inst_status.txt 2>&1 || true
stdbuf -oL adb logcat -v time PIX_SHOT:I AndroidRuntime:E libc:F DEBUG:F SurfaceFlinger:E HWUI:E ActivityManager:W *:S > logcat.txt 2>&1 &
LOGCAT_PID=$!

gradle connectedDebugAndroidTest --no-daemon --stacktrace --console=plain > inst.log 2>&1
EC=$?
echo "GRADLE_EXIT=$EC" >> inst_status.txt
adb devices >> inst_status.txt 2>&1 || true
kill "$LOGCAT_PID" 2>/dev/null || true
wait "$LOGCAT_PID" 2>/dev/null || true
cat inst.log

mkdir -p preview_shots
adb pull /sdcard/Download/pix_shots/. preview_shots/ >> inst_status.txt 2>&1 || true
adb shell ls -la /sdcard/Download/pix_shots/ >> inst_status.txt 2>&1 || true
ls -la preview_shots/ >> inst_status.txt 2>&1 || true

if [ "$EC" -ne 0 ]; then
  grep -E "^e: |FAILED|AssertionError|Exception|Error:|What went wrong" inst.log | head -n 25 | while IFS= read -r line; do
    echo "::error::$line"
  done
  if [ -d "app/build/outputs/androidTest-results/connected" ]; then
    grep -rnE "failure|message=" app/build/outputs/androidTest-results/connected/ | head -n 20 | while IFS= read -r line; do
      echo "::error::$line"
    done
  fi
  SHOTS=$(ls -1 preview_shots/*.png 2>/dev/null | wc -l)
  echo "::warning::Screenshots pulled before exit: $SHOTS"
  echo "::warning::=== ADB DEVICES POST-RUN ==="
  tail -n 6 inst_status.txt | while IFS= read -r line; do echo "::warning::$line"; done
  if [ -f "logcat.txt" ]; then
    echo "::warning::=== PIX_SHOT ==="
    grep "PIX_SHOT" logcat.txt | tail -n 30 | while IFS= read -r line; do echo "::warning::$line"; done
    echo "::warning::=== LOGCAT ERRORS ==="
    grep -E "FATAL|SIGSEGV|OutOfMemory|DeadObject|AssertionError|E/AndroidRuntime|E/SurfaceFlinger|E/HWUI" logcat.txt | tail -n 20 | while IFS= read -r line; do echo "::warning::$line"; done
  fi
  echo "::warning::=== HOST MEM / DMESG ==="
  free -m | while IFS= read -r line; do echo "::warning::$line"; done
  dmesg 2>/dev/null | grep -iE "oom|killed|segfault|qemu|emulator" | tail -n 15 | while IFS= read -r line; do echo "::warning::$line"; done
  exit "$EC"
fi

if [ -d "app/build/outputs/androidTest-results/connected" ]; then
  TOTAL=$(find app/build/outputs/androidTest-results/connected -name "*.xml" -exec grep -oE 'tests="[0-9]+"' {} + 2>/dev/null | grep -oE '[0-9]+' | awk '{s+=$1} END {print s+0}')
  FAILS=$(find app/build/outputs/androidTest-results/connected -name "*.xml" -exec grep -oE 'failures="[0-9]+"' {} + 2>/dev/null | grep -oE '[0-9]+' | awk '{s+=$1} END {print s+0}')
  SHOTS=$(ls -1 preview_shots/*.png 2>/dev/null | wc -l)
  echo "::notice::Android Emulator Tests Passed: $TOTAL total, $FAILS failures, $SHOTS screenshots captured"
fi
