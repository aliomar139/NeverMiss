$ErrorActionPreference = 'Stop'
$signingDirectory = Join-Path $env:USERPROFILE '.android/nevermiss-local'
$keyFile = Join-Path $signingDirectory 'nevermiss.p12'
$passwordFile = Join-Path $signingDirectory 'password.dpapi'

if (!(Test-Path -LiteralPath $keyFile -PathType Leaf) -or
    !(Test-Path -LiteralPath $passwordFile -PathType Leaf)) {
    throw 'The NeverMiss local signing key is missing. Keep the same key to update an existing installation.'
}

if (!$env:ANDROID_HOME -and !$env:ANDROID_SDK_ROOT) {
    $defaultSdk = Join-Path $env:LOCALAPPDATA 'Android/Sdk'
    if (Test-Path -LiteralPath $defaultSdk -PathType Container) { $env:ANDROID_HOME = $defaultSdk }
}

$password = Get-Content -LiteralPath $passwordFile | ConvertTo-SecureString
$env:KEYSTORE_PATH = $keyFile
$env:ANDROID_KEYSTORE_PASSWORD = [System.Net.NetworkCredential]::new('', $password).Password
$env:ANDROID_KEY_PASSWORD = $env:ANDROID_KEYSTORE_PASSWORD
$env:ANDROID_KEY_ALIAS = 'upload'
try {
    & (Join-Path $PSScriptRoot 'gradlew.bat') -p $PSScriptRoot :app:assembleRelease --no-configuration-cache
    if ($LASTEXITCODE -ne 0) { throw "Gradle exited with code $LASTEXITCODE." }
} finally {
    Remove-Item Env:ANDROID_KEYSTORE_PASSWORD,Env:ANDROID_KEY_PASSWORD
}
