[CmdletBinding()]
param([string]$ProjectName = '')
$ErrorActionPreference = 'Continue'
Set-Location -LiteralPath $PSScriptRoot
if ([string]::IsNullOrWhiteSpace($ProjectName)) { $ProjectName = 'vetassist-local'; if (Test-Path -LiteralPath '.env') { foreach ($line in Get-Content -LiteralPath '.env') { if ($line -match '^\s*COMPOSE_PROJECT_NAME\s*=\s*(.*?)\s*$' -and $Matches[1]) { $ProjectName = $Matches[1].Trim('"', "'") } } } }
if ($ProjectName -notmatch '^[a-z0-9][a-z0-9_-]*$') { Write-Host 'Invalid project name.'; exit 1 }
if (-not (Get-Command docker -ErrorAction SilentlyContinue)) { Write-Host 'Docker CLI: missing'; exit 1 }
try { docker info *> $null; $engineOk = ($LASTEXITCODE -eq 0) } catch { $engineOk = $false }
if (-not $engineOk) { Write-Host 'Docker Engine: not running'; exit 1 }
Write-Host 'Docker Engine: running'
$envOk = $false
$frontendPort = 80
if (-not (Test-Path -LiteralPath '.env' -PathType Leaf)) { Write-Host 'Configuration: .env missing (copy .env.example to .env)' }
else {
    $names = @{}
    foreach ($line in Get-Content -LiteralPath '.env') { if ($line -match '^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*?)\s*$') { $names[$Matches[1]] = $Matches[2].Trim('"', "'") } }
    $envOk = -not [string]::IsNullOrWhiteSpace($names['DATABASE_PASSWORD']) -and -not [string]::IsNullOrWhiteSpace($names['JWT_SECRET']) -and [Text.Encoding]::UTF8.GetByteCount($names['JWT_SECRET']) -ge 32
    if ($names['FRONTEND_PORT'] -and $names['FRONTEND_PORT'] -match '^\d+$') { $frontendPort = [int]$names['FRONTEND_PORT'] }
    if ($envOk) { Write-Host 'Configuration: required local settings present (values hidden)' } else { Write-Host 'Configuration: required local settings missing or too short (values hidden)' }
}
docker compose -p $ProjectName ps
docker compose -p $ProjectName config --quiet
$composeOk = ($LASTEXITCODE -eq 0)
if ($composeOk) { Write-Host 'Compose configuration: valid' } else { Write-Host 'Compose configuration: invalid' }
$apiOk = $false
try { $health = Invoke-RestMethod -Uri "http://localhost:$frontendPort/api/health" -TimeoutSec 5; Write-Host ("API: {0}; database: {1}" -f $health.status, $health.database); $apiOk = ($health.status -eq 'UP' -and $health.database -eq 'UP') } catch { Write-Host "API/database: unavailable at http://localhost:$frontendPort/api/health" }
try { $response = Invoke-WebRequest -Uri "http://localhost:$frontendPort/" -UseBasicParsing -TimeoutSec 5; Write-Host ("Website: HTTP {0} at http://localhost:{1}" -f $response.StatusCode, $frontendPort) } catch { Write-Host "Website: unavailable at http://localhost:$frontendPort" }
if (-not ($envOk -and $composeOk -and $apiOk)) { exit 1 }
