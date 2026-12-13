#!/usr/bin/env bash
set -euo pipefail

GRADLE_CMD="gradle"
if [ -x "./gradlew" ]; then
  GRADLE_CMD="./gradlew"
fi

# Build APK and provision true zero-exit Device Owner Kiosk mode
"${GRADLE_CMD}" assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk

echo "Setting com.wallkiosk.homeassistant as Device Owner (tablet must have no Google accounts signed in yet)..."
adb shell dpm set-device-owner "com.wallkiosk.homeassistant/.KioskDeviceAdminReceiver"

echo "Launching HA Wall Kiosk..."
adb shell am start -n "com.wallkiosk.homeassistant/.MainActivity"
