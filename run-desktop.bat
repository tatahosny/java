@echo off
title Employee Attendance Desktop - JavaFX Control Center
cd /d "%~dp0"

for /d %%D in ("%~dp0tools\jdk-21*") do set "JAVA_HOME=%%~fD"
if not defined JAVA_HOME (
    set "JAVA_HOME=%USERPROFILE%\.antigravity-ide\extensions\redhat.java-1.58.0-win32-x64\jre\25.0.4.1-win32-x86_64"
)
set "PATH=%JAVA_HOME%\bin;%~dp0tools\apache-maven-3.9.6\bin;%PATH%"

echo ========================================================
echo   Starting JavaFX Desktop Control Center
echo   Java Home: %JAVA_HOME%
echo ========================================================
cd employee-attendance-java\desktop
mvn javafx:run
pause
