<#
.SYNOPSIS
  Safely prepares a connected physical Android device for Revenex acceptance testing.

.DESCRIPTION
  Non-destructive helper script:
  - Checks ADB availability and device authorization
  - Verifies the intended APK exists (defaults to app-debug.apk)
  - Verifies local isolated Supabase loopback endpoint (127.0.0.1:54321) when requested
  - Configures adb reverse tcp:54321 tcp:54321 for isolated local backend testing
  - Installs the APK as an update (adb install -r) without uninstalling or clearing user data
  - Optionally launches MainActivity and checks basic logcat readiness

  Never uninstalls apps, never clears app data, never logs secrets.
#>
[CmdletBinding()]
param(
  [ValidateSet('debug', 'review', 'acceptance')]
  [string]$Variant = 'debug',
  [string]$Serial = '',
  [string]$SupabaseUrl = 'http://127.0.0.1:54321',
  [switch]$SkipBackendCheck,
  [switch]$SkipInstall,
  [switch]$SkipLaunch
)

$ErrorActionPreference = 'Stop'

function Write-Step([string]$Message) {
  Write-Host "[Revenex] $Message" -ForegroundColor Cyan
}

function Fail([string]$Message, [int]$Code = 1) {
  Write-Host "[ERROR] $Message" -ForegroundColor Red
  exit $Code
}

$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$apkPath = if ($Variant -eq 'review' -or $Variant -eq 'acceptance') {
  Join-Path $repoRoot 'app\build\outputs\apk\review\app-review.apk'
} else {
  Join-Path $repoRoot 'app\build\outputs\apk\debug\app-debug.apk'
}
$packageId = switch ($Variant) {
  'acceptance' { 'com.revenex.erp.acceptance' }
  'review'     { 'com.revenex.erp.review' }
  default      { 'com.revenex.erp' }
}

Write-Step "Checking ADB availability..."
$adbCmd = Get-Command adb -ErrorAction SilentlyContinue
if (-not $adbCmd) {
  $fallbackAdb = 'D:\Android_NDK_Tools\platform-tools\adb.exe'
  if (Test-Path $fallbackAdb) {
    $adb = $fallbackAdb
  } else {
    Fail "adb not found on PATH or at $fallbackAdb. Install Android Platform-Tools." 2
  }
} else {
  $adb = $adbCmd.Source
}
Write-Host "  ADB: $adb"

Write-Step "Checking APK file ($Variant)..."
if (-not (Test-Path $apkPath)) {
  Fail "APK not found: $apkPath. Build first with .\gradlew.bat assemble$(if ($Variant -eq 'review') {'Review'} else {'Debug'})." 3
}
$apkInfo = Get-Item $apkPath
Write-Host "  APK: $($apkInfo.FullName) ($($apkInfo.Length) bytes, modified $($apkInfo.LastWriteTime.ToString('yyyy-MM-dd HH:mm:ss')))"

Write-Step "Checking APK secret/prompt boundary..."
$pythonCmd = Get-Command python -ErrorAction SilentlyContinue
$boundaryScript = Join-Path $repoRoot 'scripts\check_apk_boundary.py'
if ($pythonCmd -and (Test-Path $boundaryScript)) {
  & $pythonCmd.Source $boundaryScript $apkPath
  if ($LASTEXITCODE -ne 0) {
    Fail "APK boundary check failed for $apkPath. Refusing to install." 4
  }
} else {
  Write-Host "  Skipped (python or check_apk_boundary.py unavailable)." -ForegroundColor Yellow
}

if (-not $SkipBackendCheck) {
  Write-Step "Checking local backend health at $SupabaseUrl/auth/v1/health..."
  try {
    $health = Invoke-WebRequest -Uri "$SupabaseUrl/auth/v1/health" -UseBasicParsing -TimeoutSec 5
    if ($health.StatusCode -ne 200) {
      Write-Host "  [WARN] Backend returned HTTP $($health.StatusCode)." -ForegroundColor Yellow
    } else {
      Write-Host "  Backend Auth health: HTTP 200 OK" -ForegroundColor Green
    }
  } catch {
    Write-Host "  [WARN] Could not reach $SupabaseUrl/auth/v1/health ($($_.Exception.Message))." -ForegroundColor Yellow
    Write-Host "  Start the isolated local Supabase stack before cloud sign-in testing, or use -SkipBackendCheck for offline demo." -ForegroundColor Yellow
  }
}

Write-Step "Detecting connected Android devices..."
$rawDevices = & $adb devices -l
$deviceLines = @($rawDevices | Select-Object -Skip 1 | Where-Object { $_.Trim() -ne '' })
if ($deviceLines.Count -eq 0) {
  Fail "No Android device detected. Connect your phone via USB, enable Developer Options -> USB Debugging, and rerun." 5
}

$authorized = @()
foreach ($line in $deviceLines) {
  Write-Host "  $line"
  if ($line -match '^(\S+)\s+device(\s|$)') {
    $authorized += $matches[1]
  } elseif ($line -match '^(\S+)\s+unauthorized') {
    Fail "Device $($matches[1]) is unauthorized. Unlock the phone and tap 'Allow USB debugging'." 6
  }
}
if ($authorized.Count -eq 0) {
  Fail "No authorized Android device found. Check USB cable mode and authorization prompt." 7
}

if ($Serial) {
  if ($authorized -notcontains $Serial) {
    Fail "Requested serial '$Serial' is not among authorized devices: $($authorized -join ', ')." 8
  }
  $target = $Serial
} elseif ($authorized.Count -gt 1) {
  Fail "Multiple devices connected ($($authorized -join ', ')). Pass -Serial <id> to select one." 9
} else {
  $target = $authorized[0]
}
Write-Step "Selected device: $target"

Write-Step "Configuring ADB reverse forwarding for local Supabase (tcp:54321 -> tcp:54321)..."
& $adb -s $target reverse tcp:54321 tcp:54321
if ($LASTEXITCODE -ne 0) {
  Write-Host "  [WARN] adb reverse returned exit $LASTEXITCODE. Local loopback cloud testing may not reach host." -ForegroundColor Yellow
} else {
  Write-Host "  Reverse forwarding active: tcp:54321 -> tcp:54321" -ForegroundColor Green
}

if (-not $SkipInstall) {
  Write-Step "Installing $packageId as an update (preserving existing app data)..."
  $prevEap = $ErrorActionPreference
  $ErrorActionPreference = 'Continue'
  $installOut = & $adb -s $target install -r $apkPath 2>&1
  $installExit = $LASTEXITCODE
  $ErrorActionPreference = $prevEap
  Write-Host ($installOut -join "`n")
  if ($installExit -ne 0) {
    if (($installOut -join ' ') -match 'INSTALL_FAILED_USER_RESTRICTED') {
      Fail "Install blocked by device policy (INSTALL_FAILED_USER_RESTRICTED). Unlock the phone, enable 'Install via USB' in Developer Options, and approve the prompt on screen." 10
    }
    if (($installOut -join ' ') -match 'INSTALL_FAILED_VERSION_DOWNGRADE') {
      Fail "Downgrade refused by Android. Your phone has a newer versionCode of $packageId installed. Use -Variant review to test side-by-side without losing data." 14
    }
    if (($installOut -join ' ') -match 'UPDATE_INCOMPATIBLE|INCONSISTENT_CERTIFICATES') {
      Fail "Signing key mismatch for $packageId. Stopping safely - DO NOT uninstall existing school/demo data." 11
    }
    Fail "APK install failed (exit $installExit)." 12
  }
  Write-Host "  Installed $packageId successfully." -ForegroundColor Green
}

if (-not $SkipLaunch) {
  Write-Step "Launching $packageId/com.example.MainActivity..."
  & $adb -s $target shell am force-stop $packageId | Out-Null
  $startOut = & $adb -s $target shell am start -n "$packageId/com.example.MainActivity" 2>&1
  Write-Host ($startOut -join "`n")
  if ($LASTEXITCODE -ne 0) {
    Fail "Failed to launch activity (exit $LASTEXITCODE)." 13
  }
  Write-Host "  App launched. To capture sanitized runtime logs, run:" -ForegroundColor Green
  Write-Host "    `"$adb`" -s $target logcat -v time AndroidRuntime:E *:S"
}

Write-Step "Physical device preparation complete."
exit 0
