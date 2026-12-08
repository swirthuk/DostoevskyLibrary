@echo off
rem ============================================================
rem  Dostoevsky Library - client (JavaFX).
rem  Requires a running server: start-server.cmd
rem
rem  Note: this file is ASCII-only on purpose. Windows cmd reads
rem  batch files in the OEM code page, so non-ASCII comments break
rem  parsing; console output of Java is UTF-8 and is switched below.
rem ============================================================
chcp 65001 >nul
setlocal
set "MAVEN_OPTS=-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8"
cd /d "%~dp0"

echo [client] starting Dostoevsky Library client...
echo.
call mvnw.cmd -pl client javafx:run
if errorlevel 1 (
    echo.
    echo [ERROR] Client failed to start. See the message above.
    pause
)
endlocal
