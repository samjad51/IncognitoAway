# Makes Keep It Blocked the Device Owner of a connected Android phone (Strict protection).
# Requirements: adb on PATH, USB debugging on, app installed, and no accounts on the phone.
$ErrorActionPreference = "Stop"
# The "direct" build (the Google Play build has no Strict protection). Class names use the code's package, not $Pkg.
$Pkg = "com.smajenterprise.incognitoaway.direct"
$Code = "com.smajenterprise.incognitoaway"
$Admin = "$Pkg/$Code.feature.protection.receiver.AdminReceiver"

if (-not (Get-Command adb -ErrorAction SilentlyContinue)) {
    Write-Host "adb not found. Install Android platform-tools first."; exit 1
}

$devices = @(adb devices | Select-Object -Skip 1 | Where-Object { $_ -match "\tdevice$" })
if ($devices.Count -ne 1) {
    Write-Host "Expected exactly one connected device with USB debugging authorised, found $($devices.Count)."
    adb devices; exit 1
}

if (-not ((adb shell pm path $Pkg) -match "package")) {
    Write-Host "Keep It Blocked (the version from outside Google Play) is not installed on the device. Install it first."; exit 1
}

$accounts = @(adb shell dumpsys account | Where-Object { $_ -match "^\s*Account \{" })
if ($accounts.Count -gt 0) {
    Write-Host "These accounts are still on the device and must be removed first (Settings > Accounts):"
    $accounts | ForEach-Object { Write-Host $_ }; exit 1
}

$users = @(adb shell pm list users | Where-Object { $_ -match "UserInfo\{" })
if ($users.Count -gt 1) {
    Write-Host "The device has $($users.Count) users/profiles (e.g. Samsung Secure Folder or Dual Messenger)."
    Write-Host "Remove the extra ones, then run this again:"
    adb shell pm list users; exit 1
}

Write-Host "Setting Keep It Blocked as Device Owner..."
adb shell dpm set-device-owner $Admin
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "Opening Keep It Blocked. Go to Protection Level, choose Strict and tap 'Apply Strict protection', then add your accounts back."
adb shell am start -n "$Pkg/$Code.LauncherActivity" | Out-Null
