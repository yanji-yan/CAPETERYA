@echo off
cd /d "%~dp0"
call build.bat
if errorlevel 1 exit /b 1
java -Dfile.encoding=UTF-8 -jar CAPETERYA.jar
