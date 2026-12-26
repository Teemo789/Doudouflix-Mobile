param(
    [string]$Avd = "LesLions_Android_14",
    [string]$Serial = ""
)

$ErrorActionPreference = "Stop"
$root = $PSScriptRoot
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { "C:\android-sdk" }
$adb = Join-Path $sdk "platform-tools\adb.exe"
$emulator = Join-Path $sdk "emulator\emulator.exe"
$gradlew = Join-Path $root "gradlew.bat"

function Get-Devices {
    $lines = & $adb devices 2>$null
    return @($lines | Where-Object { $_ -match "\tdevice$" } | ForEach-Object { ($_ -split "\t")[0] })
}

$devices = Get-Devices
if ($devices.Count -eq 0) {
    Write-Host "Démarrage de l'émulateur $Avd..."
    Start-Process -FilePath $emulator -ArgumentList @("-avd", $Avd, "-gpu", "host", "-no-boot-anim") -WindowStyle Minimized
    $deadline = (Get-Date).AddMinutes(4)
    do {
        Start-Sleep -Seconds 2
        $devices = Get-Devices
    } while ($devices.Count -eq 0 -and (Get-Date) -lt $deadline)
    if ($devices.Count -eq 0) {
        throw "Émulateur non détecté par adb."
    }
    & $adb -s $devices[0] wait-for-device
    do {
        Start-Sleep -Seconds 1
        $boot = (& $adb -s $devices[0] shell getprop sys.boot_completed 2>$null).Trim()
    } while ($boot -ne "1")
}

if ($Serial -ne "" -and ($devices -contains $Serial)) {
    $env:ANDROID_SERIAL = $Serial
} elseif ($devices.Count -eq 1) {
    $env:ANDROID_SERIAL = $devices[0]
}

Write-Host "Session Compose Hot Reload sur $($env:ANDROID_SERIAL)..."
Start-Process -FilePath $gradlew -ArgumentList @(":hotRun", "--console=plain") -WorkingDirectory $root -PassThru -NoNewWindow | Out-Null
Start-Sleep -Seconds 12

function Get-SourceSignature {
    $files = Get-ChildItem (Join-Path $root "src\main\kotlin") -Recurse -Filter "*.kt" -ErrorAction SilentlyContinue
    return ($files | Sort-Object FullName | ForEach-Object { "$($_.FullName)|$($_.LastWriteTimeUtc.Ticks)|$($_.Length)" }) -join ";"
}

$signature = Get-SourceSignature
$pendingSince = $null
Write-Host "Hot Reload actif — sauvegarde un fichier .kt pour appliquer la modification en direct (Ctrl+C pour arrêter)."
while ($true) {
    Start-Sleep -Milliseconds 650
    $current = Get-SourceSignature
    if ($current -ne $signature) {
        $signature = $current
        $pendingSince = Get-Date
        continue
    }
    if ($null -ne $pendingSince -and ((Get-Date) - $pendingSince).TotalMilliseconds -gt 900) {
        $pendingSince = $null
        Write-Host "[$(Get-Date -Format 'HH:mm:ss')] Changement détecté → hot reload..."
        & $gradlew ":reload" "--console=plain"
        if ($LASTEXITCODE -eq 0) {
            Write-Host "Hot reload OK." -ForegroundColor Green
        } else {
            Write-Host "Hot reload impossible (changement structurel ?) → relance la session pour prendre le nouveau code." -ForegroundColor Yellow
        }
    }
}
