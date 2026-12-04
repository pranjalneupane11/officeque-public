@echo off
setlocal
title OfficeQue - reset demo data
cd /d "%~dp0backend"
echo This deletes the local OfficeQue database and uploaded files in backend\data
echo and restores the original demo data the next time OfficeQue starts.
echo Stop OfficeQue first (close its window or press Ctrl+C there).
echo.
set /p ok=Type YES to reset: 
if /I not "%ok%"=="YES" (
  echo Cancelled. Nothing was deleted.
  pause
  exit /b 0
)
if exist data rmdir /s /q data
echo Done. Start OfficeQue again with RUN_OFFICEQUE_WINDOWS.bat
pause
