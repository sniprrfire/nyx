@echo off
setlocal EnableExtensions
title Nyx Key Generator
cd /d "%~dp0"

rem ---- find Java 17+ (JAVA_HOME first, then PATH) ----
set "JAVA=java"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVA=%JAVA_HOME%\bin\java.exe"
"%JAVA%" -version >nul 2>&1
if errorlevel 1 (
    echo [x] Java was not found. Install a JDK 17 or newer, or set JAVA_HOME.
    pause
    exit /b 1
)
set "KG="%JAVA%" -Dnyx.keygen.dir="%~dp0." KeyGen.java"

rem first start: make the signing key pair and write the public key into the client source
%KG% init

:menu
echo.
echo  ================= NYX KEY GENERATOR =================
echo   [1] Make a new key
echo   [2] List all keys
echo   [3] Revoke a key
echo   [4] Exit
echo  =====================================================
set "CH="
set /p "CH=Choose 1-4: "
if "%CH%"=="1" goto make
if "%CH%"=="2" goto list
if "%CH%"=="3" goto revoke
if "%CH%"=="4" exit /b 0
goto menu

:make
echo.
set "NAME="
set "DUR="
set "HWID="
set /p "NAME=Name for the key (who gets it): "
echo Duration examples: 30m  12h  7d  2w  3mo  1y  lifetime
set /p "DUR=Duration: "
echo HWID: the code shown on the person's Nyx lock screen. Leave empty = works on any PC.
set /p "HWID=HWID (optional): "
%KG% new "%NAME%" "%DUR%" "%HWID%"
if errorlevel 1 goto menu
if exist last_key.txt (
    type last_key.txt | clip
    echo  Key copied to your clipboard - just send it, no rebuild needed. Also saved in issued_keys.csv
)
goto menu

:list
echo.
%KG% list
goto menu

:revoke
echo.
%KG% list
set "RID="
set /p "RID=Key id to revoke: "
%KG% revoke "%RID%"
goto menu
