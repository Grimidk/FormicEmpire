@echo off
setlocal enabledelayedexpansion

for %%I in ("%~dp0..") do set "ROOT=%%~fI"
cd /d "%ROOT%"

set "DO_CLEAN="
set "SKIP_TESTS=-DskipTests"

:parse_args
if "%~1"=="" goto args_done
if /I "%~1"=="--clean" (
    set "DO_CLEAN=clean"
) else if /I "%~1"=="--test" (
    set "SKIP_TESTS="
) else if /I "%~1"=="--help" (
    echo Usage: scripts\run.bat [--clean] [--test]
    echo   --clean   Run Maven clean before packaging
    echo   --test    Run full test suite before launching
    exit /b 0
) else if /I "%~1"=="-h" (
    echo Usage: scripts\run.bat [--clean] [--test]
    echo   --clean   Run Maven clean before packaging
    echo   --test    Run full test suite before launching
    exit /b 0
) else (
    echo Unknown option: %~1 ^(use --help for usage^)
    exit /b 1
)
shift
goto parse_args
:args_done

set "JAVA_BIN="
if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_BIN=%JAVA_HOME%\bin\java.exe"
)
if not defined JAVA_BIN (
    for /f "delims=" %%J in ('where java 2^>nul') do (
        if not defined JAVA_BIN set "JAVA_BIN=%%J"
    )
)
if not defined JAVA_BIN (
    echo Error: Java 17+ is required ^(set JAVA_HOME or install JDK 17+ on PATH^).
    exit /b 1
)

if not exist "%ROOT%\mvnw.cmd" (
    echo Error: Could not find Maven Wrapper ^(mvnw.cmd^).
    exit /b 1
)

echo [Build] Syncing music tracks...
"%JAVA_BIN%" "%ROOT%\tools\MusicTracksCodegen.java" "%ROOT%\src\main\resources\audio\music" "%ROOT%\src\main\java\com\grimidk\formicempire\classes\infrasctructure\registries\MusicTracks.java"
if errorlevel 1 exit /b 1

if not exist "%ROOT%\src\main\resources\maps" mkdir "%ROOT%\src\main\resources\maps"
if not exist "%ROOT%\saves\saved_maps" mkdir "%ROOT%\saves\saved_maps"
if exist "%ROOT%\saves\saved_maps\Earth.json" (
    if not exist "%ROOT%\src\main\resources\maps\Earth.json" (
        copy /Y "%ROOT%\saves\saved_maps\Earth.json" "%ROOT%\src\main\resources\maps\Earth.json" >nul
    )
) else if exist "%ROOT%\src\main\resources\maps\Earth.json" (
    copy /Y "%ROOT%\src\main\resources\maps\Earth.json" "%ROOT%\saves\saved_maps\Earth.json" >nul
)

echo [Build] Building Formic Empire...
call "%ROOT%\mvnw.cmd" %DO_CLEAN% package %SKIP_TESTS%
if errorlevel 1 exit /b 1

if not exist "%ROOT%\saves" mkdir "%ROOT%\saves"

echo [Run] Starting the Game...
"%JAVA_BIN%" -jar "%ROOT%\target\FormicEmpire.jar"
exit /b %errorlevel%
