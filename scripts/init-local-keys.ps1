$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
Push-Location $projectRoot
try {
    if (-not (Test-Path -LiteralPath 'supabase/signing_keys.json')) {
        & npm.cmd exec --yes --package=supabase@3.6.0 -- supabase gen signing-key --algorithm ES256
        if ($LASTEXITCODE -ne 0) { throw 'Local signing-key generation failed' }
    }
    Write-Output 'Development signing key ready; never copy it to production.'
} finally { Pop-Location }

