@echo off
title Employee Attendance Web Portal - Next.js
cd /d "%~dp0"

echo ========================================================
echo   Starting Employee Attendance Web & Mobile Portal
echo   URL: http://localhost:3000
echo ========================================================
cd employee-attendance-web
npm run dev
pause
