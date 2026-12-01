@echo off
cd /d "%~dp0"
if exist .build rmdir /s /q .build
mkdir .build
javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options -d .build src\*.java
if errorlevel 1 (rmdir /s /q .build & echo BUILD FAILED & exit /b 1)
jar cfe CAPETERYA.jar Main -C .build .
if errorlevel 1 (rmdir /s /q .build & echo JAR BUILD FAILED & exit /b 1)
rmdir /s /q .build
echo Build OK. Run with run.bat
