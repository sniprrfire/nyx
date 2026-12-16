@echo off
title Nyx Client - Build
cd /d "%~dp0"

where java >nul 2>nul
if errorlevel 1 (
    echo [Nyx] Java not found. Install JDK 21 ^(e.g. Temurin 21^) and add it to PATH / JAVA_HOME.
    pause
    exit /b 1
)

echo [Nyx] Java version:
java -version
echo.
echo [Nyx] Building... ^(first run downloads Gradle + Minecraft, takes a few minutes^)
call gradlew.bat build
if errorlevel 1 (
    echo.
    echo [Nyx] BUILD FAILED - scroll up for the error.
    pause
    exit /b 1
)

if not exist out mkdir out
copy /y build\libs\nyx-client-*.jar out\ >nul
del /q out\*-sources.jar 2>nul
echo.
echo [Nyx] Done! Your mod is in the "out" folder.
echo [Nyx] Put it in %APPDATA%\.minecraft\mods together with Fabric API.
pause
