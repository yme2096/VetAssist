[CmdletBinding()]
param([string]$OutputDirectory = (Join-Path $PSScriptRoot 'backups'), [string]$ProjectName = '')

$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
if (-not (Test-Path -LiteralPath '.env')) { throw 'Missing .env. Configure the database before creating a backup.' }
$username = 'vetassist'
foreach ($line in Get-Content -LiteralPath '.env') { if ($line -match '^\s*DATABASE_USERNAME\s*=\s*(.*?)\s*$') { $username = $Matches[1].Trim('"', "'") } }
if ([string]::IsNullOrWhiteSpace($ProjectName)) { $ProjectName = 'vetassist-local'; foreach ($line in Get-Content -LiteralPath '.env') { if ($line -match '^\s*COMPOSE_PROJECT_NAME\s*=\s*(.*?)\s*$' -and $Matches[1]) { $ProjectName = $Matches[1].Trim('"', "'") } } }
if ($username -notmatch '^[A-Za-z0-9_]+$') { throw 'DATABASE_USERNAME has unsupported characters.' }
if ($ProjectName -notmatch '^[a-z0-9][a-z0-9_-]*$') { throw 'ProjectName may contain lowercase letters, digits, underscores, and dashes.' }
$resolvedDirectory = [IO.Path]::GetFullPath($OutputDirectory)
New-Item -ItemType Directory -Path $resolvedDirectory -Force | Out-Null
$destination = Join-Path $resolvedDirectory ('vetassist-{0}.dump' -f (Get-Date -Format 'yyyyMMdd-HHmmss'))
$start = New-Object System.Diagnostics.ProcessStartInfo
$start.FileName = 'docker'
$start.Arguments = "compose -p $ProjectName exec -T db pg_dump -U $username -d vetassist -Fc"
$start.UseShellExecute = $false
$start.RedirectStandardOutput = $true
$start.CreateNoWindow = $true
$process = New-Object System.Diagnostics.Process
$process.StartInfo = $start
if (-not $process.Start()) { throw 'Could not start pg_dump through Docker Compose.' }
$file = [IO.File]::Open($destination, [IO.FileMode]::CreateNew, [IO.FileAccess]::Write, [IO.FileShare]::None)
try { $process.StandardOutput.BaseStream.CopyTo($file) } finally { $file.Dispose() }
$process.WaitForExit()
if ($process.ExitCode -ne 0 -or (Get-Item -LiteralPath $destination).Length -lt 5) { throw "Backup failed or is incomplete. The partial file is at $destination; inspect Docker logs before retrying." }
$stream = [IO.File]::OpenRead($destination)
try { $header = New-Object byte[] 5; $read = $stream.Read($header, 0, 5) } finally { $stream.Dispose() }
if ($read -ne 5 -or [Text.Encoding]::ASCII.GetString($header) -ne 'PGDMP') { throw "Backup did not have a valid PostgreSQL custom-format header: $destination" }
Write-Host "Backup created: $destination"
Write-Host ("Size: {0:N0} bytes" -f (Get-Item -LiteralPath $destination).Length)
Write-Host 'Store the backup encrypted and outside the source archive.'
