@echo off
powershell.exe -NoProfile -File "%~dp0start-system.ps1"
exit /b %errorlevel%
