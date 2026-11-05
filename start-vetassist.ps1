[CmdletBinding()]
param([int]$TimeoutSeconds = 240, [string]$ProjectName = '')

$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot

function Read-LocalSettings {
    $settings = @{}
    foreach ($line in Get-Content -LiteralPath '.env') {
        if ($line -match '^\s*#' -or $line -notmatch '^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*?)\s*$') { continue }
        $value = $Matches[2].Trim()
        if ($value.Length -ge 2 -and (($value.StartsWith('"') -and $value.EndsWith('"')) -or ($value.StartsWith("'") -and $value.EndsWith("'")))) { $value = $value.Substring(1, $value.Length - 2) }
        $settings[$Matches[1]] = $value
    }
    return $settings
}

if (-not (Get-Command docker -ErrorAction SilentlyContinue)) { throw 'Docker CLI is missing. Install Docker Desktop for Windows, start it, then retry.' }
try { docker info *> $null } catch { throw 'Docker Engine is not running. Start Docker Desktop and wait for it to become ready.' }
if ($LASTEXITCODE -ne 0) { throw 'Docker Engine is not running. Start Docker Desktop and wait for it to become ready.' }
if (-not (Test-Path -LiteralPath '.env' -PathType Leaf)) { throw 'Missing .env. Run: Copy-Item .env.example .env; then set DATABASE_PASSWORD and JWT_SECRET in the file.' }

$settings = Read-LocalSettings
if ([string]::IsNullOrWhiteSpace($ProjectName)) { $ProjectName = if ($settings.ContainsKey('COMPOSE_PROJECT_NAME') -and $settings['COMPOSE_PROJECT_NAME']) { $settings['COMPOSE_PROJECT_NAME'] } else { 'vetassist-local' } }
if ($ProjectName -notmatch '^[a-z0-9][a-z0-9_-]*$') { throw 'ProjectName may contain lowercase letters, digits, underscores, and dashes.' }
$compose = @('compose', '-p', $ProjectName)
foreach ($name in @('DATABASE_PASSWORD', 'JWT_SECRET')) {
    if (-not $settings.ContainsKey($name) -or [string]::IsNullOrWhiteSpace($settings[$name])) { throw "Required setting $name is missing from .env. The value is not displayed." }
}
if ($settings['DATABASE_PASSWORD'] -match '^(change-me|replace|password|example)' -or [Text.Encoding]::UTF8.GetByteCount($settings['JWT_SECRET']) -lt 32 -or $settings['JWT_SECRET'] -match '^(change-me|replace|password|example)') {
    throw 'DATABASE_PASSWORD or JWT_SECRET still uses an example or weak value. Set unique local values; secrets are not displayed.'
}
if (($settings.ContainsKey('ADMIN_EMAIL') -and $settings['ADMIN_EMAIL']) -xor ($settings.ContainsKey('ADMIN_PASSWORD') -and $settings['ADMIN_PASSWORD'])) { throw 'Set both ADMIN_EMAIL and ADMIN_PASSWORD for first administrator bootstrap, or leave both blank.' }
$frontendPort = 80
if ($settings.ContainsKey('FRONTEND_PORT') -and $settings['FRONTEND_PORT']) { $parsedPort = 0; if (-not [int]::TryParse($settings['FRONTEND_PORT'], [ref]$parsedPort) -or $parsedPort -lt 1 -or $parsedPort -gt 65535) { throw 'FRONTEND_PORT must be a number between 1 and 65535.' }; $frontendPort = $parsedPort }

docker @compose config --quiet
if ($LASTEXITCODE -ne 0) { throw 'Compose configuration validation failed. Check .env and docker-compose.yml.' }
$port80 = Get-NetTCPConnection -LocalPort $frontendPort -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
$frontendId = docker @compose ps -q frontend
if ($port80 -and [string]::IsNullOrWhiteSpace(($frontendId | Out-String).Trim())) { throw "Port $frontendPort is already in use by another application. Stop that application or set another FRONTEND_PORT in .env." }

Write-Host 'Starting VetAssist. Startup may take a few minutes on the first run.'
docker @compose up -d --build
if ($LASTEXITCODE -ne 0) { throw 'Docker Compose could not start the services. Review: docker compose logs --tail=100' }

$deadline = (Get-Date).AddSeconds($TimeoutSeconds)
foreach ($service in @('db', 'backend', 'frontend')) {
    do {
        $containerId = (docker @compose ps -q $service | Out-String).Trim()
        if ($containerId) { $health = (docker inspect --format '{{.State.Health.Status}}' $containerId 2>$null | Out-String).Trim() } else { $health = '' }
        if ($health -eq 'healthy') { break }
        if ((Get-Date) -ge $deadline) { docker @compose ps; throw "Timed out waiting for $service health. Review: docker compose -p $ProjectName logs --tail=100 $service" }
        Start-Sleep -Seconds 3
    } while ($true)
    Write-Host "$service is healthy."
}
try {
    $api = Invoke-RestMethod -Uri "http://localhost:$frontendPort/api/health" -TimeoutSec 10
    if ($api.status -ne 'UP' -or $api.database -ne 'UP') { throw 'API/database health response is not UP.' }
    $null = Invoke-WebRequest -Uri "http://localhost:$frontendPort/" -UseBasicParsing -TimeoutSec 10
} catch { throw 'Container health passed, but the local API or website check failed. Review: docker compose logs --tail=100' }
Write-Host ''
Write-Host "VetAssist is ready at http://localhost:$frontendPort"
Write-Host "Useful checks: docker compose -p $ProjectName ps | docker compose -p $ProjectName logs --tail=100 backend | .\check-vetassist.ps1 -ProjectName $ProjectName"
