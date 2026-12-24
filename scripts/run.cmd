@echo off
rem Builds the app if needed and starts it. Needs only Java 21 or newer.
rem   scripts\run.cmd          http://localhost:8080
rem   scripts\run.cmd 8090     another port (or set SERVER_PORT)
setlocal EnableExtensions DisableDelayedExpansion
cd /d "%~dp0.."
if errorlevel 1 goto failed

set "JAVA="
set "FOUND="
if defined JAVA_HOME call :check "%JAVA_HOME%\bin\java.exe"
if not defined JAVA call :check java
if not defined JAVA goto nojava

"%JAVA%" --list-modules | findstr /b "jdk.compiler" >nul
if errorlevel 1 goto nojdk

if not "%~1"=="" set "SERVER_PORT=%~1"
if not defined SERVER_PORT set "SERVER_PORT=8080"
if not defined PUBLIC_BASE_URL set "PUBLIC_BASE_URL=http://localhost:%SERVER_PORT%"

"%JAVA%" scripts\Prepare.java "%SERVER_PORT%"
if errorlevel 1 goto failed

set "JAR="
for %%f in (target\volunteer-dispatch-*.jar) do set "JAR=%%f"

echo Starting. Wait for the line "Started VolunteerDispatchApplication", then open:
echo.
echo     http://localhost:%SERVER_PORT%
echo.
if defined DISPATCHER_PIN echo The dispatcher PIN is the one you set in DISPATCHER_PIN.
if not defined DISPATCHER_PIN echo The dispatcher PIN is new at every start. Look for "Dispatcher PIN for this run" below.
echo To stop the app, press Ctrl+C.
echo.

"%JAVA%" -jar "%JAR%"
if %errorlevel% equ 1 goto failed
exit /b %errorlevel%

rem Sets JAVA if the program %1 is Java 21 or newer. Version "1.8.0" gives 1.
:check
set "VERSION="
set "MAJOR=0"
for /f "tokens=3" %%v in ('call %1 -version 2^>^&1 ^| findstr /c:" version "') do set "VERSION=%%~v"
if not defined VERSION exit /b 0
for /f "delims=.-+" %%m in ("%VERSION%") do set "MAJOR=%%m"
set "FOUND=%FOUND% %VERSION%"
if %MAJOR% geq 21 set "JAVA=%~1"
exit /b 0

:nojava
echo This app needs Java 21 or newer (a JDK).
if defined FOUND echo The Java found here is too old:%FOUND%.
if not defined FOUND echo No Java was found.
goto getjava

:nojdk
echo The Java found here can only run programs. Building this app needs a JDK, version 21 or newer.

:getjava
echo Get it from https://adoptium.net, open a new window and run this again.

:failed
rem Keeps the message on screen when the script was started by double click.
echo.
pause
exit /b 1
