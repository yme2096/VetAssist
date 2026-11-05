[CmdletBinding()]
param([string]$ProjectName = '')
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
if (-not (Get-Command docker -ErrorAction SilentlyContinue)) { throw 'Docker CLI is missing.' }
if ([string]::IsNullOrWhiteSpace($ProjectName)) { $ProjectName = 'vetassist-local'; if (Test-Path -LiteralPath '.env') { foreach ($line in Get-Content -LiteralPath '.env') { if ($line -match '^\s*COMPOSE_PROJECT_NAME\s*=\s*(.*?)\s*$' -and $Matches[1]) { $ProjectName = $Matches[1].Trim('"', "'") } } } }
if ($ProjectName -notmatch '^[a-z0-9][a-z0-9_-]*$') { throw 'ProjectName may contain lowercase letters, digits, underscores, and dashes.' }
docker compose -p $ProjectName stop
if ($LASTEXITCODE -ne 0) { throw 'Could not stop VetAssist. Check Docker Desktop and run docker compose ps.' }
Write-Host 'VetAssist stopped. The PostgreSQL data volume was preserved.'
