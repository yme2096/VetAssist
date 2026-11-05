@echo off
setlocal
powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0start-vetassist.ps1"
if errorlevel 1 (
  echo.
  echo VetAssist could not start. Read the error above, then run check-vetassist.ps1.
  pause
  exit /b 1
)
echo.
pause
