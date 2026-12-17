@echo off
setlocal
cd /d "%~dp0"
call gradlew.bat :hiore-official-example:runClient -PhioreSmoke=true -PhioreScene=true -PhioreResizeTest=true
set "exitCode=%ERRORLEVEL%"
echo.
echo HiOre resize and unload test finished with exit code %exitCode%.
if not "%exitCode%"=="0" pause
exit /b %exitCode%
