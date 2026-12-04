@echo off
setlocal
title OfficeQue - Local Application
cd /d "%~dp0backend"

where java >nul 2>&1
if errorlevel 1 (
    echo Please install Java JDK 21.
    pause
    exit /b 1
)

if not defined DATABASE_URL (
    echo Database configuration is missing.
    echo Follow the production setup instructions in README.md.
    pause
    exit /b 1
)

if not defined PORT set PORT=8080
set OFFICEQUE_PROFILE=production

echo ==================================================
echo   OfficeQue - Youngstown State University
echo   CSCI 5801 - Software Engineering
echo ==================================================
echo   Production mode
echo   Open http://localhost:%PORT% after startup.
echo   Press Ctrl+C to stop the server.
echo ==================================================

call mvnw.cmd spring-boot:run
pause