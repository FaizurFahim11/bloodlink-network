@echo off
setlocal
title BloodLink - start database
echo ============================================
echo   BloodLink - start the MySQL database only
echo   (use this when you run the app from NetBeans / IntelliJ)
echo ============================================
echo.
cd /d "%~dp0"

where docker >nul 2>&1
if errorlevel 1 (
  echo Docker is not installed. Install Docker Desktop from https://www.docker.com/products/docker-desktop/
  echo then run this file again.
  pause
  exit /b 1
)

docker info >nul 2>&1
if not errorlevel 1 goto dockerready
echo [1/4] Starting Docker Desktop (this can take 1-2 minutes)...
if exist "C:\Program Files\Docker\Docker\Docker Desktop.exe" start "" "C:\Program Files\Docker\Docker\Docker Desktop.exe"
set /a tries=0
:waitdocker
timeout /t 5 /nobreak >nul
docker info >nul 2>&1
if not errorlevel 1 goto dockerready
set /a tries+=1
if %tries% GEQ 60 (
  echo.
  echo Docker Desktop did not start after 5 minutes.
  echo Open Docker Desktop yourself, wait for "Engine running", then run this file again.
  pause
  exit /b 1
)
goto waitdocker

:dockerready
echo [1/4] Docker is running.
echo [2/4] Starting the MySQL container (first time downloads about 600 MB)...
docker compose up -d
if errorlevel 1 (
  echo.
  echo Could not start the MySQL container.
  echo If the message mentions port 3306, another MySQL server is running on this PC:
  echo   Start menu - type services - find MySQL80 - right-click - Stop. Then run this file again.
  pause
  exit /b 1
)

echo [3/4] Waiting for MySQL to accept connections...
set /a tries=0
:waitdb
docker exec bloodlink-mysql mysql -ubloodlink -pbloodlink -e "SELECT 1" bloodlink >nul 2>&1
if not errorlevel 1 goto dbready
set /a tries+=1
if %tries% GEQ 60 (
  echo MySQL did not become ready after 5 minutes. Check: docker logs bloodlink-mysql
  pause
  exit /b 1
)
timeout /t 5 /nobreak >nul
goto waitdb

:dbready
echo [3/4] Database ready.
echo.
echo ============================================
echo   DATABASE READY - now run the project in your IDE
echo   Login: sysadmin / admin123
echo ============================================
pause
endlocal
