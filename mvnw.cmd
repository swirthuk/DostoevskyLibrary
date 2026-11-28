@echo off
rem ============================================================
rem  Maven launcher for this machine.
rem  1) MAVEN_HOME, if set;  2) local build\tools distribution;
rem  3) mvn from PATH;  4) clear error message.
rem ============================================================
setlocal
set "ROOT=%~dp0"

if defined MAVEN_HOME if exist "%MAVEN_HOME%\bin\mvn.cmd" (
    call "%MAVEN_HOME%\bin\mvn.cmd" %*
    exit /b %ERRORLEVEL%
)

set "LOCAL_MVN=%ROOT%build\tools\apache-maven-3.9.9\bin\mvn.cmd"
if exist "%LOCAL_MVN%" (
    call "%LOCAL_MVN%" %*
    exit /b %ERRORLEVEL%
)

where mvn >nul 2>&1
if not errorlevel 1 (
    call mvn %*
    exit /b %ERRORLEVEL%
)

echo [ERROR] Maven not found.
echo Install Apache Maven 3.9+ and add it to PATH, or set MAVEN_HOME,
echo or unpack a Maven distribution into build\tools\apache-maven-3.9.9.
exit /b 1
