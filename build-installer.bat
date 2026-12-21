@echo off
rem ---------------------------------------------------------------------------
rem  Builds dist\DebtTracker-1.0.0.exe on Windows.
rem  Needs: JDK 25 (java and jpackage on PATH) and WiX Toolset 3.14 (bin on PATH).
rem  Run from the project folder:  build-installer.bat
rem ---------------------------------------------------------------------------
setlocal
cd /d "%~dp0"

where jpackage >nul 2>nul || (echo [ERROR] jpackage not found. Install JDK 25 and add its bin folder to PATH. & exit /b 1)
where candle >nul 2>nul || (echo [ERROR] WiX not found. Install WiX Toolset 3.14 and add its bin folder to PATH. & exit /b 1)

echo [1/4] Building the jar and collecting dependencies...
call mvnw.cmd -B clean package dependency:copy-dependencies -DoutputDirectory=target\libs -DincludeScope=runtime
if errorlevel 1 (echo [ERROR] Maven build failed. & exit /b 1)

echo [2/4] Copying the app jar next to its dependencies...
copy /Y target\debttracker-1.0.jar target\libs\ >nul

echo [3/4] Removing the old installer...
if exist dist rmdir /S /Q dist

echo [4/4] Running jpackage (this takes a minute)...
jpackage --type exe ^
  --name DebtTracker ^
  --app-version 1.0.0 ^
  --vendor "Uma Adisbek" ^
  --description "DebtTracker - who owes whom. Personal debt and loan tracker." ^
  --input target\libs ^
  --main-jar debttracker-1.0.jar ^
  --main-class kg.ecla.debttracker.Launcher ^
  --java-options "--enable-native-access=ALL-UNNAMED" ^
  --icon src\main\resources\app.ico ^
  --dest dist ^
  --win-shortcut ^
  --win-menu ^
  --win-menu-group "DebtTracker" ^
  --win-dir-chooser ^
  --win-upgrade-uuid 6f1d3c0e-5a8b-4f61-9a7e-2b4c8d9e1f30
if errorlevel 1 (echo [ERROR] jpackage failed. & exit /b 1)

echo.
echo Done: dist\DebtTracker-1.0.0.exe
endlocal
