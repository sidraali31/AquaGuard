@echo off
cd /d "%~dp0"
rem For a server on another laptop, change localhost to its IP address.
java -Daquaguard.host=localhost -Daquaguard.port=5050 -cp out aquaguard.gui.DashboardApp
pause
