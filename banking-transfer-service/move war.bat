@echo off
setlocal

REM ---- Source and Destination ----
set SRC=C:\Users\marce\.m2\repository\com\bankenterprise\transfer-service\1.0.0\transfer-service-1.0.0.war
set DEST_DIR=C:\dev\wildfly-9.0.0.Final\standalone\deployments
set DEST=%DEST_DIR%\transfer-service-1.0.0.war

echo Checking source file...
if not exist "%SRC%" (
echo ERROR: Source WAR not found.
exit /b 1
)

echo Ensuring destination directory exists...
if not exist "%DEST_DIR%" (
mkdir "%DEST_DIR%"
if errorlevel 1 (
echo ERROR: Failed to create destination directory.
exit /b 1
)
)

echo Moving WAR to WildFly deployments...
copy /Y "%SRC%" "%DEST%"
if errorlevel 1 (
echo ERROR: Move failed.
exit /b 1
)

echo Deployment artifact moved successfully.
endlocal
