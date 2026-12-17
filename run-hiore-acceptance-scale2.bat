@echo off
setlocal
cd /d "%~dp0"
call gradlew.bat :hiore-official-example:runClient -PhioreAcceptance=true -PhioreGuiScale=2
set "exitCode=%ERRORLEVEL%"
echo.
echo HiOre Acceptance GUI scale 2 finished with exit code %exitCode%.
pause
exit /b %exitCode%
