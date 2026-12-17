@echo off
cd /d "%~dp0"
if not defined APP_STATUS_KEY (echo Set APP_STATUS_KEY to a fictional local test key first. & exit /b 1)
set "LAB_ENV=%~1"
if not defined LAB_ENV set "LAB_ENV=dev"
java "-Dapp.config=config/%LAB_ENV%.properties" -jar targetpplication.jar
exit /b %errorlevel%
