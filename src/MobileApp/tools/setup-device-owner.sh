#!/usr/bin/env bash
# Makes Keep It Blocked the Device Owner of a connected Android phone (Strict protection).
# Requirements: adb on PATH, USB debugging on, app installed, and no accounts on the phone.
set -euo pipefail

# The "direct" build (the Google Play build has no Strict protection). Class names use the code's package, not PKG.
PKG="com.smajenterprise.incognitoaway.direct"
CODE="com.smajenterprise.incognitoaway"
ADMIN="$PKG/$CODE.feature.protection.receiver.AdminReceiver"

command -v adb >/dev/null || { echo "adb not found. Install Android platform-tools first."; exit 1; }

devices=$(adb devices | awk 'NR>1 && $2=="device" {print $1}')
count=$(printf '%s\n' "$devices" | grep -c . || true)
if [ "$count" -ne 1 ]; then
  echo "Expected exactly one connected device with USB debugging authorised, found $count."
  adb devices
  exit 1
fi

if ! adb shell pm path "$PKG" | grep -q package; then
  echo "Keep It Blocked (the version from outside Google Play) is not installed on the device. Install it first."
  exit 1
fi

accounts=$(adb shell dumpsys account 2>/dev/null | grep -E '^\s*Account \{' || true)
if [ -n "$accounts" ]; then
  echo "These accounts are still on the device and must be removed first (Settings > Accounts):"
  echo "$accounts"
  exit 1
fi

users=$(adb shell pm list users | grep -c 'UserInfo{' || true)
if [ "$users" -gt 1 ]; then
  echo "The device has $users users/profiles (e.g. Samsung Secure Folder or Dual Messenger)."
  echo "Remove the extra ones, then run this again:"
  adb shell pm list users
  exit 1
fi

echo "Setting Keep It Blocked as Device Owner..."
adb shell dpm set-device-owner "$ADMIN"

echo "Opening Keep It Blocked. Go to Protection Level, choose Strict and tap 'Apply Strict protection', then add your accounts back."
adb shell am start -n "$PKG/$CODE.LauncherActivity" >/dev/null
