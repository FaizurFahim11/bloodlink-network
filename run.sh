#!/bin/sh
# BloodLink Network - one-step start for macOS / Linux.
# Needs: Java 17+ and Docker (Docker Desktop on macOS).
# Usage:  sh run.sh            (starts MySQL in Docker, then the app)
#         sh run.sh --db-only  (starts only the database, e.g. before running from an IDE)
cd "$(dirname "$0")" || exit 1

fail() { echo; echo "$1"; exit 1; }

command -v docker >/dev/null 2>&1 || fail "Docker is not installed. Install Docker Desktop from https://www.docker.com/products/docker-desktop/"
if [ "$1" != "--db-only" ]; then
  command -v java >/dev/null 2>&1 || fail "Java was not found. Install a JDK 17 or newer, e.g. from https://adoptium.net/"
fi

if ! docker info >/dev/null 2>&1; then
  echo "[1/4] Starting Docker..."
  if [ "$(uname)" = "Darwin" ]; then open -a Docker; fi
  tries=0
  until docker info >/dev/null 2>&1; do
    tries=$((tries + 1))
    [ "$tries" -ge 60 ] && fail "Docker did not start after 5 minutes. Start Docker yourself and run this script again."
    sleep 5
  done
fi
echo "[1/4] Docker is running."

echo "[2/4] Starting the MySQL container (first time downloads about 600 MB)..."
docker compose up -d || fail "Could not start the MySQL container. If the message mentions port 3306, stop the other MySQL server on this computer first."

echo "[3/4] Waiting for MySQL to accept connections..."
tries=0
until docker exec bloodlink-mysql mysql -ubloodlink -pbloodlink -e "SELECT 1" bloodlink >/dev/null 2>&1; do
  tries=$((tries + 1))
  [ "$tries" -ge 60 ] && fail "MySQL did not become ready after 5 minutes. Check: docker logs bloodlink-mysql"
  sleep 5
done
echo "[3/4] Database ready."

if [ "$1" = "--db-only" ]; then
  echo "Database is running. Now run the project from your IDE. Login: sysadmin / admin123"
  exit 0
fi

echo "[4/4] Building and starting BloodLink (the first run downloads Maven and libraries)..."
echo "      Log in with sysadmin / admin123"
exec sh ./mvnw -q compile exec:java
