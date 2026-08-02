param(
  [string]$Serial = "",
  [string]$AdbPath = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe",
  [switch]$SkipBuild
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$package = "com.aistudio.pinbook.kxmt"
$activity = "$package/com.example.MainActivity"
$results = Join-Path $root "test-results\device-smoke"
New-Item -ItemType Directory -Force -Path $results | Out-Null

if (-not (Test-Path -LiteralPath $AdbPath)) {
  throw "ADB was not found at $AdbPath"
}

function Invoke-Adb {
  param([string[]]$Arguments)
  if ($Serial) { & $AdbPath -s $Serial @Arguments } else { & $AdbPath @Arguments }
  if ($LASTEXITCODE -ne 0) { throw "ADB command failed: $Arguments" }
}

if (-not $SkipBuild) {
  Push-Location $root
  try { & .\gradlew.bat assembleDebug --console=plain } finally { Pop-Location }
  if ($LASTEXITCODE -ne 0) { throw "Debug build failed" }
}

$devices = if ($Serial) { @($Serial) } else {
  @((& $AdbPath devices | Select-String "\sdevice$") | ForEach-Object { ($_.ToString().Trim() -split "\s+")[0] })
}
if ($devices.Count -eq 0) { throw "No authorized ADB device found" }
if (-not $Serial) { $Serial = $devices[0] }

$apk = Join-Path $root "app\build\outputs\apk\debug\app-debug.apk"
Invoke-Adb @("install", "-r", $apk) | Out-File (Join-Path $results "install.txt")
Invoke-Adb @("shell", "am", "force-stop", $package)
Invoke-Adb @("shell", "am", "start", "-n", $activity, "-a", "android.intent.action.SEND", "-t", "text/plain", "--es", "android.intent.extra.TEXT", "geo:17.4894729,78.5372689?q=17.4894729,78.5372689") | Out-File (Join-Path $results "launch.txt")
Start-Sleep -Seconds 5
Invoke-Adb @("shell", "dumpsys", "activity", "activities") | Out-File (Join-Path $results "activity.txt")
Invoke-Adb @("exec-out", "uiautomator", "dump", "/dev/tty") | Out-File (Join-Path $results "ui.xml")
Invoke-Adb @("shell", "screencap", "-p", "/sdcard/pinbook-smoke.png")
Invoke-Adb @("pull", "/sdcard/pinbook-smoke.png", (Join-Path $results "screenshot.png")) | Out-Null
Invoke-Adb @("logcat", "-d") | Out-File (Join-Path $results "logcat.txt")

Write-Output "Device smoke results: $results"
