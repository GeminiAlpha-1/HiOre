@echo off
setlocal
cd /d "%~dp0"
call gradlew.bat :hiore-official-example:runClient -PhioreAcceptance=true -PhioreGuiScale=3
set "exitCode=%ERRORLEVEL%"
echo.
echo HiOre Acceptance GUI scale 3 finished with exit code %exitCode%.
pause
exit /b %exitCode%
