@echo off
cd /d "%~dp0"
java -jar target\application.jar
exit /b %errorlevel%
