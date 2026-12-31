<#
.SYNOPSIS
Builds the homeBuddy app for this installation and installs it on the connected tablet.

.DESCRIPTION
Run it on the homeBuddy computer, in Windows PowerShell 5.1 or PowerShell 7. It reads the domain
from the workspace's .env and the certificate authority from secrets/tls, builds the release
variant, signs it with a key kept in secrets/ of this repository, and installs it with adb.

.PARAMETER Address
This computer's address in the home network. Without it, the script proposes one and asks.

.PARAMETER Device
The serial number of the device, needed when several are connected (see "adb devices").

.PARAMETER Root
The homeBuddy workspace. By default the folder that contains this repository.
#>
[CmdletBinding()]
param(
    [string]$Address,
    [string]$Device,
    [string]$Root
)

$ErrorActionPreference = 'Stop'
$repository = Split-Path -Parent $PSScriptRoot
if (-not $Root) { $Root = Split-Path -Parent $repository }

function Exit-WithMessage([string]$Message) {
    [Console]::Error.WriteLine($Message)
    exit 1
}

function Test-PrivateAddress([string]$Text) {
    if ($Text -notmatch '^(0|[1-9]\d{0,2})(\.(0|[1-9]\d{0,2})){3}$') { return $false }
    $parts = [int[]]($Text -split '\.')
    if (@($parts | Where-Object { $_ -gt 255 }).Count) { return $false }
    return $parts[0] -eq 10 -or ($parts[0] -eq 172 -and $parts[1] -ge 16 -and $parts[1] -le 31) -or
        ($parts[0] -eq 192 -and $parts[1] -eq 168)
}

# The installation's values.
$environment = Join-Path $Root '.env'
$certificate = Join-Path $Root 'secrets/tls/homebuddy-ca.crt'
if (-not (Test-Path -LiteralPath $environment) -or -not (Test-Path -LiteralPath $certificate)) {
    Exit-WithMessage "No certificate authority in $Root. Run 'homebuddy init' there first."
}
$line = @(Get-Content -LiteralPath $environment | Where-Object { $_ -match '^\s*HOMEBUDDY_DOMAIN\s*=' }) | Select-Object -Last 1
$domain = if ($line) { ($line -split '=', 2)[1].Trim().Trim('"', "'") } else { '' }
if ($domain -notmatch '^[A-Za-z0-9.-]+$') { Exit-WithMessage "HOMEBUDDY_DOMAIN is missing in $environment. Run 'homebuddy init' first." }

# The tools.
$properties = Join-Path $repository 'local.properties'
$sdk = $env:ANDROID_HOME
if (-not $sdk -and (Test-Path -LiteralPath $properties)) {
    $entry = @(Get-Content -LiteralPath $properties | Where-Object { $_ -match '^sdk\.dir=' }) | Select-Object -Last 1
    if ($entry) { $sdk = ($entry -split '=', 2)[1] -replace '\\(.)', '$1' }
}
if (-not $sdk -and $env:LOCALAPPDATA) { $sdk = Join-Path $env:LOCALAPPDATA 'Android/Sdk' }
if (-not $sdk -or -not (Test-Path -LiteralPath (Join-Path $sdk 'platforms'))) {
    Exit-WithMessage 'The Android SDK was not found. Set ANDROID_HOME, or sdk.dir in local.properties (see README.md).'
}
$env:ANDROID_HOME = $sdk

$adb = @((Join-Path $sdk 'platform-tools/adb.exe'), "$env:LOCALAPPDATA/Android/platform-tools/adb.exe") |
    Where-Object { Test-Path -LiteralPath $_ } | Select-Object -First 1
if (-not $adb) { $adb = (Get-Command adb -ErrorAction SilentlyContinue).Source }
if (-not $adb) { Exit-WithMessage 'adb was not found. Install the Android platform tools.' }

$keytool = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/keytool.exe' } else { (Get-Command keytool -ErrorAction SilentlyContinue).Source }
if (-not $keytool -or -not (Test-Path -LiteralPath $keytool)) { Exit-WithMessage 'Java was not found. Install a JDK and set JAVA_HOME.' }

# The device, checked before the build so that a missing one does not cost minutes.
$devices = @(& $adb devices | Where-Object { $_ -match "`tdevice$" } | ForEach-Object { ($_ -split "`t")[0] })
if (-not $devices.Count) { Exit-WithMessage 'No device is connected. Connect the tablet with USB debugging allowed and check "adb devices".' }
if ($Device) {
    if ($devices -notcontains $Device) { Exit-WithMessage "The device $Device is not connected." }
} elseif ($devices.Count -gt 1) {
    Exit-WithMessage "Several devices are connected: $($devices -join ', '). Choose one with -Device."
} else {
    $Device = $devices[0]
}

# The address of this computer.
if (-not $Address) {
    $proposed = Get-NetIPConfiguration | Where-Object { $_.IPv4DefaultGateway } |
        ForEach-Object { $_.IPv4Address.IPAddress } | Where-Object { Test-PrivateAddress $_ } | Select-Object -First 1
    $answer = Read-Host "Address of this computer in the home network [$proposed]"
    $Address = if ($answer) { $answer.Trim() } else { $proposed }
}
if (-not (Test-PrivateAddress $Address)) {
    Exit-WithMessage "'$Address' is not an address in the home network, for example 192.168.1.20."
}

# The signing key: made once and kept, so that an update keeps the app's data.
$secrets = Join-Path $repository 'secrets'
$keystore = Join-Path $secrets 'signing.p12'
$passwordFile = Join-Path $secrets 'signing.password'
if (-not (Test-Path -LiteralPath $keystore)) {
    New-Item -ItemType Directory -Force -Path $secrets | Out-Null
    $bytes = New-Object byte[] 24
    [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    [System.IO.File]::WriteAllText($passwordFile, [Convert]::ToBase64String($bytes))
    $env:HOMEBUDDY_KEY_PASSWORD = [System.IO.File]::ReadAllText($passwordFile)
    & $keytool -genkeypair -keystore $keystore -storetype PKCS12 -alias homebuddy -keyalg RSA -keysize 3072 `
        -validity 36500 -dname 'CN=homeBuddy' '-storepass:env' HOMEBUDDY_KEY_PASSWORD
    if ($LASTEXITCODE -ne 0) { Exit-WithMessage 'The signing key could not be created.' }
    Write-Host "Created the signing key in $secrets. Keep a copy: without it, the app has to be removed before it can be installed again."
}
if (-not (Test-Path -LiteralPath $passwordFile)) { Exit-WithMessage "The password of the signing key is missing: $passwordFile" }

$build = @{
    'ORG_GRADLE_PROJECT_homebuddy.domain'           = $domain
    'ORG_GRADLE_PROJECT_homebuddy.address'          = $Address
    'ORG_GRADLE_PROJECT_homebuddy.ca'               = (Resolve-Path -LiteralPath $certificate).Path
    'ORG_GRADLE_PROJECT_homebuddy.keystore'         = $keystore
    'ORG_GRADLE_PROJECT_homebuddy.keystorePassword' = [System.IO.File]::ReadAllText($passwordFile)
}
try {
    foreach ($name in $build.Keys) { Set-Item -LiteralPath "Env:$name" -Value $build[$name] }
    & (Join-Path $repository 'gradlew.bat') -p $repository --quiet assembleRelease
    if ($LASTEXITCODE -ne 0) { Exit-WithMessage 'The build failed.' }
} finally {
    foreach ($name in $build.Keys) { Remove-Item -LiteralPath "Env:$name" -ErrorAction SilentlyContinue }
    Remove-Item -LiteralPath Env:HOMEBUDDY_KEY_PASSWORD -ErrorAction SilentlyContinue
}

& $adb -s $Device install -r (Join-Path $repository 'app/build/outputs/apk/release/app-release.apk')
if ($LASTEXITCODE -ne 0) {
    Exit-WithMessage ('The installation failed. "not enough space": free storage on the device. ' +
        '"signatures do not match": the signing key changed, so remove the app first (the family signs in again).')
}
Write-Host "homeBuddy is installed on $Device for $domain at $Address."
