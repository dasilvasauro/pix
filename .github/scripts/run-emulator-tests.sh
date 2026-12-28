#!/usr/bin/env bash
set +e

echo "EMULATOR_READY" > inst_status.txt
adb devices >> inst_status.txt 2>&1 || true

adb logcat -c >> inst_status.txt 2>&1 || true
stdbuf -oL adb logcat -v time PIX_SHOT:I AndroidRuntime:E libc:F DEBUG:F SurfaceFlinger:E HWUI:E ActivityManager:W *:S > logcat.txt 2>&1 &
LOGCAT_PID=$!

gradle connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.notClass=com.pix.studio.PixScreenshotTest --no-daemon --stacktrace --console=plain > inst.log 2>&1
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
  SHOTS=$(ls -1 preview_shots/*.png 2>/dev/null | wc -l)

  grep -E "^e: |FAILED|AssertionError|What went wrong" inst.log | head -n 5 | while IFS= read -r line; do
    echo "::error::$line"
  done

  if [ -f "logcat.txt" ]; then
    PIX_TAIL=$(grep "PIX_SHOT" logcat.txt | tail -n 14 | sed 's/.*PIX_SHOT([^)]*): //' | awk '{printf "%s | ", $0}')
    echo "::warning::PIX_SHOT_TAIL: ${PIX_TAIL:-EMPTY}"

    LOG_ERR=$(grep -E "FATAL|SIGSEGV|OutOfMemory|DeadObject|AssertionError|E/AndroidRuntime|E/SurfaceFlinger|E/HWUI" logcat.txt | tail -n 8 | awk '{printf "%s | ", $0}')
    echo "::warning::LOGCAT_ERR: ${LOG_ERR:-NONE}"
  else
    echo "::warning::PIX_SHOT_TAIL: NO_LOGCAT_FILE"
  fi

  TEST_TAIL=$(grep -E "Starting|PASSED|FAILED|PixScreenshotTest|PixUiInstrumentedTest|GpuPhotoEngine|CollageAndPersistence" inst.log | tail -n 12 | awk '{printf "%s | ", $0}')
  echo "::warning::TEST_TAIL: ${TEST_TAIL:-EMPTY}"

  HOST_MEM=$(free -m | awk '{printf "%s | ", $0}')
  echo "::warning::HOST_MEM: ${HOST_MEM:-EMPTY}"

  HOST_DMESG=$(dmesg 2>/dev/null | grep -iE "oom|killed|segfault|qemu|emulator|swiftshader|abort" | tail -n 8 | awk '{printf "%s | ", $0}')
  echo "::warning::HOST_DMESG: ${HOST_DMESG:-NONE}"

  ADB_POST=$(tail -n 5 inst_status.txt | awk '{printf "%s | ", $0}')
  echo "::warning::ADB_POST: SHOTS=$SHOTS || ${ADB_POST:-EMPTY}"

  exit "$EC"
fi

if [ -d "app/build/outputs/androidTest-results/connected" ]; then
  TOTAL=$(find app/build/outputs/androidTest-results/connected -name "*.xml" -exec grep -oE 'tests="[0-9]+"' {} + 2>/dev/null | grep -oE '[0-9]+' | awk '{s+=$1} END {print s+0}')
  FAILS=$(find app/build/outputs/androidTest-results/connected -name "*.xml" -exec grep -oE 'failures="[0-9]+"' {} + 2>/dev/null | grep -oE '[0-9]+' | awk '{s+=$1} END {print s+0}')
  SHOTS=$(ls -1 preview_shots/*.png 2>/dev/null | wc -l)
  echo "::notice::Android Emulator Tests Passed: $TOTAL total, $FAILS failures, $SHOTS screenshots captured"
fi
