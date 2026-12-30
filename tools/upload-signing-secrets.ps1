<#
  Uploads the MyLogBook release key to GitHub as encrypted repository secrets, so the
  "Release" workflow (.github/workflows/release.yml) can sign releases without this laptop.

  Run it yourself, once, on the laptop that has the key:
      powershell -ExecutionPolicy Bypass -File tools\upload-signing-secrets.ps1

  It reads keystore.properties and the .jks file it points to, and passes the values straight
  to "gh secret set". Nothing is printed or saved. Needs the GitHub CLI signed in (gh auth login).
  To undo: gh secret delete KEYSTORE_BASE64 (and the other three), or delete them on GitHub.
#>
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$propsFile = Join-Path $root 'keystore.properties'
if (-not (Test-Path $propsFile)) { throw "keystore.properties not found in $root" }

$props = @{}
foreach ($line in Get-Content $propsFile) {
    if ($line -match '^\s*([^#=][^=]*?)\s*=\s*(.*)$') { $props[$Matches[1]] = $Matches[2] }
}
foreach ($k in 'storeFile', 'storePassword', 'keyAlias', 'keyPassword') {
    if (-not $props[$k]) { throw "keystore.properties has no $k" }
}
$storeFile = $props['storeFile']
if (-not [System.IO.Path]::IsPathRooted($storeFile)) { $storeFile = Join-Path (Join-Path $root 'app') $storeFile }
if (-not (Test-Path $storeFile)) { throw "Key file not found: $storeFile" }

$repo = 'Mhsunny624/MyLogBook'
$secrets = [ordered]@{
    KEYSTORE_BASE64   = [Convert]::ToBase64String([System.IO.File]::ReadAllBytes($storeFile))
    KEYSTORE_PASSWORD = $props['storePassword']
    KEY_ALIAS         = $props['keyAlias']
    KEY_PASSWORD      = $props['keyPassword']
}
foreach ($name in $secrets.Keys) {
    $secrets[$name] | gh secret set $name --repo $repo
    if ($LASTEXITCODE -ne 0) { throw "Could not set $name" }
    Write-Host "Set $name"
}
Write-Host "Done. GitHub can now sign releases: Actions -> Release -> Run workflow."
