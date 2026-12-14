@echo off
cd /d "%~dp0"
java -cp out AquaGuardTests
java -cp out ProtocolTests
pause
