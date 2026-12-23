# Signs an unsigned release APK with the maintainer's key, which stays outside the repository.
# Usage: powershell -File scripts/sign-release.ps1 app-release-unsigned.apk NeverMiss-2.0.0.apk
param(
    [Parameter(Mandatory)][string]$Unsigned,
    [Parameter(Mandatory)][string]$Signed
)
$ErrorActionPreference = 'Stop'

$signingDirectory = Join-Path $env:USERPROFILE '.android/nevermiss-local'
$keyFile = Join-Path $signingDirectory 'nevermiss.p12'
$passwordFile = Join-Path $signingDirectory 'password.dpapi'
if (!(Test-Path -LiteralPath $keyFile) -or !(Test-Path -LiteralPath $passwordFile)) {
    throw 'The NeverMiss signing key is missing. An update must use the same key as the installed app.'
}

$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA 'Android/Sdk' }
$tools = Get-ChildItem (Join-Path $sdk 'build-tools') -Directory |
    Where-Object Name -Match '^\d+(\.\d+)+$' | Sort-Object { [version]$_.Name } | Select-Object -Last 1
$apksigner = Join-Path $tools.FullName 'lib/apksigner.jar'

$aligned = "$Signed.aligned"
& (Join-Path $tools.FullName 'zipalign.exe') -P 16 -f 4 $Unsigned $aligned
if ($LASTEXITCODE -ne 0) { throw 'zipalign failed.' }

$password = Get-Content -LiteralPath $passwordFile | ConvertTo-SecureString
$env:NEVERMISS_KEY_PASSWORD = [System.Net.NetworkCredential]::new('', $password).Password
try {
    & java -jar $apksigner sign --ks $keyFile --ks-key-alias upload --ks-pass env:NEVERMISS_KEY_PASSWORD --out $Signed $aligned
    if ($LASTEXITCODE -ne 0) { throw 'Signing failed.' }
} finally {
    Remove-Item Env:NEVERMISS_KEY_PASSWORD
    Remove-Item -LiteralPath $aligned
}
& java -jar $apksigner verify --print-certs $Signed
(Get-FileHash -Algorithm SHA256 -LiteralPath $Signed).Hash.ToLower()
