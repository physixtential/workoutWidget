# Runs the tests on the connected phone or emulator and fetches the pictures they took into device-pictures/.
./gradlew installDebug installDebugAndroidTest || exit 1
adb shell am instrument -w com.workouttracker.test/androidx.test.runner.AndroidJUnitRunner | tee device.log
mkdir -p device-pictures
adb pull /sdcard/Android/data/com.workouttracker/files/. device-pictures
adb logcat -d -s AndroidRuntime:E GlanceAppWidget:* > device-pictures/log.txt
grep -q "^OK (" device.log
