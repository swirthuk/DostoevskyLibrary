@echo off
rem ============================================================
rem  Dostoevsky Library - start everything with one click.
rem    1) server in its own window (Apache Tomcat on :8080)
rem    2) waits until the API answers
rem    3) opens the site in the default browser
rem
rem  ASCII-only on purpose: cmd reads batch files in the OEM code
rem  page, non-ASCII comments break parsing.
rem ============================================================
chcp 65001 >nul
setlocal
cd /d "%~dp0"

echo [1/2] starting server in a separate window...
start "Dostoevsky Library - server" cmd /k "%~dp0start-server.cmd"

echo [2/2] waiting for http://127.0.0.1:8080 ...
set /a tries=0

:wait
set /a tries+=1
powershell -NoProfile -Command "try { Invoke-WebRequest -Uri 'http://127.0.0.1:8080/api/auth/me' -UseBasicParsing -TimeoutSec 2 | Out-Null; exit 0 } catch { if ($_.Exception.Response) { exit 0 } else { exit 1 } }" >nul 2>&1
if not errorlevel 1 goto ready
if %tries% geq 90 goto timeout
rem ping as a portable one-second delay: "timeout" fails when stdin is redirected
ping -n 2 127.0.0.1 >nul
goto wait

:ready
echo server is up, opening the site...
start "" "http://localhost:8080"
exit /b 0

:timeout
echo.
echo [ERROR] Server did not answer in 90 seconds.
echo Look at the server window for the reason (port busy, MySQL is down, wrong password).
pause
exit /b 1
