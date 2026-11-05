[CmdletBinding(SupportsShouldProcess = $true, ConfirmImpact = 'High')]
param([Parameter(Mandatory = $true)][string]$BackupFile, [string]$ProjectName = '')

$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
$dump = (Resolve-Path -LiteralPath $BackupFile).Path
$stream = [IO.File]::OpenRead($dump)
try { $header = New-Object byte[] 5; $read = $stream.Read($header, 0, 5) } finally { $stream.Dispose() }
if ($read -ne 5 -or [Text.Encoding]::ASCII.GetString($header) -ne 'PGDMP') { throw 'Input is not a PostgreSQL custom-format dump.' }
if (-not (Test-Path -LiteralPath '.env')) { throw 'Missing .env. Configure/start the PostgreSQL service before restoring.' }
$username = 'vetassist'
foreach ($line in Get-Content -LiteralPath '.env') { if ($line -match '^\s*DATABASE_USERNAME\s*=\s*(.*?)\s*$') { $username = $Matches[1].Trim('"', "'") } }
if ([string]::IsNullOrWhiteSpace($ProjectName)) { $ProjectName = 'vetassist-local'; foreach ($line in Get-Content -LiteralPath '.env') { if ($line -match '^\s*COMPOSE_PROJECT_NAME\s*=\s*(.*?)\s*$' -and $Matches[1]) { $ProjectName = $Matches[1].Trim('"', "'") } } }
if ($username -notmatch '^[A-Za-z0-9_]+$') { throw 'DATABASE_USERNAME has unsupported characters.' }
if ($ProjectName -notmatch '^[a-z0-9][a-z0-9_-]*$') { throw 'ProjectName may contain lowercase letters, digits, underscores, and dashes.' }
$database = 'vetassist_restore_' + (Get-Date -Format 'yyyyMMdd_HHmmss')
if (-not $PSCmdlet.ShouldProcess($database, 'Create a new, separate database and restore the supplied backup into it')) { return }

docker compose -p $ProjectName exec -T db createdb -U $username $database
if ($LASTEXITCODE -ne 0) { throw "Could not create isolated restore database $database; no existing database was changed." }
$start = New-Object System.Diagnostics.ProcessStartInfo
$start.FileName = 'docker'
$start.Arguments = "compose -p $ProjectName exec -T db pg_restore -U $username -d $database --no-owner --no-privileges --exit-on-error"
$start.UseShellExecute = $false
$start.RedirectStandardInput = $true
$start.CreateNoWindow = $true
$process = New-Object System.Diagnostics.Process
$process.StartInfo = $start
if (-not $process.Start()) { throw "Could not start pg_restore. The isolated database $database was left for inspection." }
$file = [IO.File]::OpenRead($dump)
try { $file.CopyTo($process.StandardInput.BaseStream) } finally { $file.Dispose(); $process.StandardInput.Close() }
$process.WaitForExit()
if ($process.ExitCode -ne 0) { throw "Restore failed in isolated database $database. The application's vetassist database was not targeted; inspect the restore DB before cleanup." }
Write-Host "Restore completed to new database: $database"
Write-Host 'The existing vetassist database was not modified. Validate restored rows before using this database.'
