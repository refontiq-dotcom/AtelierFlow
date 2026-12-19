@echo off
REM ============================================================
REM AtelierFlow - demarrage local (Windows)
REM 1. PostgreSQL (service Windows)
REM 2. Backend Spring Boot sur http://localhost:8080
REM 3. Frontend Angular  sur http://localhost:4200
REM ============================================================
setlocal

REM --- 1. PostgreSQL (service) ---
sc query postgresql-x64-17 | findstr RUNNING >nul
if errorlevel 1 (
  echo [1/3] Demarrage du service PostgreSQL...
  net start postgresql-x64-17
  if errorlevel 1 (
    echo   Attention : impossible de demarrer le service (admin requis ?)
  )
) else (
  echo [1/3] PostgreSQL deja en cours d'execution.
)

REM --- 2. Backend Spring Boot ---
curl -s -o nul -m 3 http://localhost:8080/api/v1/health
if not errorlevel 1 (
  echo [2/3] Backend deja demarre sur http://localhost:8080
) else (
  echo [2/3] Demarrage du backend (fenetre separee)...
  start "AtelierFlow Backend (port 8080)" cmd /k "java -jar backend\target\atelierflow-backend-0.1.0-SNAPSHOT.jar"
  timeout /t 2 >nul
)

REM --- 3. Frontend Angular ---
curl -s -o nul -m 3 http://localhost:4200
if not errorlevel 1 (
  echo [3/3] Frontend deja demarre sur http://localhost:4200
) else (
  echo [3/3] Demarrage du frontend (fenetre separee)...
  start "AtelierFlow Frontend (port 4200)" cmd /k "cd /d %~dp0frontend && npx ng serve"
)

echo.
echo ============================================================
echo  AtelierFlow pret :
echo    - Frontend : http://localhost:4200
echo    - Backend  : http://localhost:8080
echo    - Identifiants de demonstration :
echo        telephone : 0700000000
echo        email     : demo@atelierflow.ci
echo        mot de passe : Demo2026!
echo ============================================================
endlocal
pause
