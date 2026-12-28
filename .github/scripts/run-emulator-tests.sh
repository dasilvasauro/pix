#!/usr/bin/env bash
set +e

echo "EMULATOR_READY" > inst_status.txt
adb devices >> inst_status.txt 2>&1 || true

adb logcat -c >> inst_status.txt 2>&1 || true
adb logcat -v time PIX_SHOT:I AndroidRuntime:E libc:F DEBUG:F ActivityManager:W *:S > logcat.txt 2>&1 &
LOGCAT_PID=$!

gradle connectedDebugAndroidTest --no-daemon --stacktrace --console=plain > inst.log 2>&1
EC=$?
echo "GRADLE_EXIT=$EC" >> inst_status.txt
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
  if [ -f "logcat.txt" ]; then
    grep -E "PIX_SHOT|FATAL|SIGSEGV|OutOfMemory|DeadObject|AssertionError" logcat.txt | tail -n 25 | while IFS= read -r line; do
      echo "::warning::$line"
    done
  fi
  grep -v '^[[:space:]]*$' inst.log | tail -n 15 | while IFS= read -r line; do
    echo "::warning::$line"
  done
  exit "$EC"
fi

if [ -d "app/build/outputs/androidTest-results/connected" ]; then
  TOTAL=$(find app/build/outputs/androidTest-results/connected -name "*.xml" -exec grep -oE 'tests="[0-9]+"' {} + 2>/dev/null | grep -oE '[0-9]+' | awk '{s+=$1} END {print s+0}')
  FAILS=$(find app/build/outputs/androidTest-results/connected -name "*.xml" -exec grep -oE 'failures="[0-9]+"' {} + 2>/dev/null | grep -oE '[0-9]+' | awk '{s+=$1} END {print s+0}')
  SHOTS=$(ls -1 preview_shots/*.png 2>/dev/null | wc -l)
  echo "::notice::Android Emulator Tests Passed: $TOTAL total, $FAILS failures, $SHOTS screenshots captured"
fi
