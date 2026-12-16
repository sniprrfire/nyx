@echo off
cd /d "%~dp0"
echo [Nyx] Starting Minecraft 1.21.11 dev client with Nyx...
call gradlew.bat runClient
pause
