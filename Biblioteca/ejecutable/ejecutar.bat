@echo off
cd /d "%~dp0"
java -jar biblioteca-municipal.jar
if errorlevel 1 pause
