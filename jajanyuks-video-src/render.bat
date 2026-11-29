@echo off
rem Double-click to build the video. Uses the bundled Python and ffmpeg in runtime\ and Microsoft Edge.
cd /d "%~dp0"
set "PATH=%~dp0runtime;%PATH%"
if exist "%~dp0runtime\python\python.exe" (
  "%~dp0runtime\python\python.exe" build.py %*
) else (
  python build.py %*
)
echo.
pause
