@echo off
cd /d "%~dp0"
rem Add the database jar (e.g. lib\h2-2.2.224.jar) to lib\ and create config.properties to save data.
java -cp "out;lib\*" aquaguard.Main
pause
