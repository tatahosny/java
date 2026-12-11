@echo off
title Employee Attendance System - Launcher
cd /d "%~dp0"

echo ========================================================
echo   Launching Full Enterprise Attendance System
echo ========================================================

echo 1. Starting Backend API...
start "AttendX Backend" cmd /c "%~dp0run-backend.bat"

echo Waiting 6 seconds for backend initialization...
timeout /t 6 /nobreak > nul

echo 2. Starting Desktop Control Center...
start "AttendX Desktop" cmd /c "%~dp0run-desktop.bat"

echo 3. Starting Web Portal...
start "AttendX Web Portal" cmd /c "%~dp0run-web.bat"

echo ========================================================
echo   All services have been launched in separate windows!
echo ========================================================
