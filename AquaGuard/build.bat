@echo off
cd /d "%~dp0"
if not exist out mkdir out
dir /s /b src\*.java test\*.java > sources.txt
javac -d out @sources.txt
if errorlevel 1 (echo BUILD FAILED) else (echo BUILD OK)
pause
