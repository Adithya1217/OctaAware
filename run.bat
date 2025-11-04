@echo off
cd /d "%~dp0"
java -cp "bin;lib\sqlite-jdbc-3.50.3.0.jar" com.octaaware.main.App
pause

