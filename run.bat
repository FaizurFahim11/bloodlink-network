@echo off
setlocal
title BloodLink Network
echo ============================================
echo   BloodLink Network - one-click start
echo   Needs: Java 17+ and Docker Desktop
echo ============================================
echo.
where java >nul 2>&1
if errorlevel 1 (
  echo Java was not found. Install a JDK 17 or newer, for example from https://adoptium.net/
  echo then run this file again.
  pause
  exit /b 1
)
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
echo [4/4] Building and starting BloodLink (the first run downloads Maven and libraries)...
echo       Log in with sysadmin / admin123
call "%~dp0mvnw.cmd" -q compile exec:java
if errorlevel 1 (
  echo.
  echo The application stopped with an error. See the messages above.
  pause
  exit /b 1
)
endlocal
