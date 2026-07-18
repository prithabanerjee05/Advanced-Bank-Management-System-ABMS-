@echo off
REM =============================================================================
REM Bank Management System — Java Build Script
REM =============================================================================
REM Prerequisites:
REM   - JDK 17+ installed and JAVA_HOME set
REM   - MySQL Connector/J JAR in the lib/ folder
REM
REM Usage:
REM   compile.bat          — Compile and run the application
REM   compile.bat build    — Compile only (no run)
REM =============================================================================

echo =========================================
echo   BMS Java Application — Build Script
echo =========================================

REM Set paths
set SRC_DIR=src
set OUT_DIR=out
set LIB_DIR=lib
set MAIN_CLASS=com.bms.Main

REM Check for JDK
where javac >nul 2>nul
if %ERRORLEVEL% neq 0 (
    echo [ERROR] javac not found! Please install JDK 17+ and add to PATH.
    pause
    exit /b 1
)

REM Create output directory
if not exist %OUT_DIR% mkdir %OUT_DIR%

REM Build classpath from lib folder
set CLASSPATH=.
if exist %LIB_DIR% (
    for %%f in (%LIB_DIR%\*.jar) do set CLASSPATH=!CLASSPATH!;%%f
)

REM Enable delayed expansion for classpath building
setlocal enabledelayedexpansion
set CP=.
if exist %LIB_DIR% (
    for %%f in (%LIB_DIR%\*.jar) do set CP=!CP!;%%f
)

echo [INFO] Classpath: %CP%
echo [INFO] Compiling Java sources...

REM Compile all Java files
javac -d %OUT_DIR% -cp "%CP%" -sourcepath %SRC_DIR% %SRC_DIR%\com\bms\Main.java %SRC_DIR%\com\bms\db\*.java %SRC_DIR%\com\bms\model\*.java %SRC_DIR%\com\bms\dao\*.java %SRC_DIR%\com\bms\service\*.java %SRC_DIR%\com\bms\client\*.java %SRC_DIR%\com\bms\ui\*.java

if %ERRORLEVEL% neq 0 (
    echo [ERROR] Compilation failed!
    pause
    exit /b 1
)

echo [SUCCESS] Compilation complete!

REM Check if build-only mode
if "%1"=="build" (
    echo [INFO] Build-only mode. Skipping execution.
    endlocal
    pause
    exit /b 0
)

REM Run the application
echo [INFO] Launching BMS application...
echo.

java -cp "%OUT_DIR%;%CP%" %MAIN_CLASS%

endlocal
pause
