$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
Push-Location $projectRoot
try {
    $statusText = & npm.cmd exec --yes --package=supabase@3.6.0 -- supabase status --output json
    if ($LASTEXITCODE -ne 0) { throw 'Start the local Supabase stack first.' }
    $localStatus = ($statusText -join "`n") | ConvertFrom-Json
    if (([uri]$localStatus.API_URL).Host -ne '127.0.0.1') { throw 'Local stack required.' }
    $localPassword = [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')
    $provisionSql = @'
do $photoai$
begin
  if not exists(select 1 from pg_roles where rolname='photoai_dev') then
    create role photoai_dev login inherit;
  end if;
end $photoai$;
alter role photoai_dev password '__PASSWORD__';
grant photoai_runtime to photoai_dev;
'@
    $provisionSql.Replace('__PASSWORD__', $localPassword) |
        & docker exec -i supabase_db_photoai_studio psql -X -v ON_ERROR_STOP=1 -U postgres -d postgres | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Local runtime provisioning failed.' }
    $env:DATABASE_URL = 'jdbc:postgresql://127.0.0.1:54322/postgres'
    $env:DATABASE_USER = 'photoai_dev'
    $env:DATABASE_PASSWORD = $localPassword
    $env:JWT_ISSUER_URI = $localStatus.API_URL + '/auth/v1'
    $env:JWT_JWKS_URI = $env:JWT_ISSUER_URI + '/.well-known/jwks.json'
    $env:JWT_AUDIENCE = 'authenticated'
    & java -jar backend/target/backend-0.1.0-SNAPSHOT.jar
    if ($LASTEXITCODE -ne 0) { throw 'Backend exited with an error.' }
} finally {
    Remove-Item Env:DATABASE_PASSWORD -ErrorAction SilentlyContinue
    Pop-Location
}

