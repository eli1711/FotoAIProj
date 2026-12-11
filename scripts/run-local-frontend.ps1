$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
Push-Location $projectRoot
try {
    $statusText = & npm.cmd exec --yes --package=supabase@3.6.0 -- supabase status --output json
    if ($LASTEXITCODE -ne 0) { throw 'Start local Supabase first.' }
    $localStatus = ($statusText -join "`n") | ConvertFrom-Json
    if (([uri]$localStatus.API_URL).Host -ne '127.0.0.1') { throw 'Local stack required.' }
    $flutterCommand = Join-Path $projectRoot '.tools/flutter/bin/flutter.bat'
    if (-not (Test-Path -LiteralPath $flutterCommand)) { $flutterCommand = (Get-Command flutter).Source }
    Set-Location frontend
    & $flutterCommand run -d windows "--dart-define=SUPABASE_URL=$($localStatus.API_URL)" "--dart-define=SUPABASE_PUBLISHABLE_KEY=$($localStatus.PUBLISHABLE_KEY)" '--dart-define=API_BASE_URL=http://127.0.0.1:8080/api/v1'
    if ($LASTEXITCODE -ne 0) { throw 'Flutter exited with an error.' }
} finally { Pop-Location }

