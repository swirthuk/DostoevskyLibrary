@echo off
rem ============================================================
rem  Maven launcher for this machine.
rem  1) local build\tools distribution (pinned version);
rem  2) MAVEN_HOME;  3) mvn from PATH;  4) clear error message.
rem
rem  Local repository is kept inside the project (build\m2),
rem  so the build does not depend on permissions of the user
rem  profile and can run fully offline.
rem ============================================================
setlocal
set "ROOT=%~dp0"
set "REPO=%ROOT%build\m2\repository"
set "LOCAL_MVN=%ROOT%build\tools\apache-maven-3.9.9\bin\mvn.cmd"

if exist "%LOCAL_MVN%" (
    call "%LOCAL_MVN%" "-Dmaven.repo.local=%REPO%" %*
    exit /b %ERRORLEVEL%
)

if defined MAVEN_HOME if exist "%MAVEN_HOME%\bin\mvn.cmd" (
    call "%MAVEN_HOME%\bin\mvn.cmd" "-Dmaven.repo.local=%REPO%" %*
    exit /b %ERRORLEVEL%
)

where mvn >nul 2>&1
if not errorlevel 1 (
    call mvn "-Dmaven.repo.local=%REPO%" %*
    exit /b %ERRORLEVEL%
)

echo [ERROR] Maven not found.
echo Install Apache Maven 3.9+ and add it to PATH, or set MAVEN_HOME,
echo or unpack a Maven distribution into build\tools\apache-maven-3.9.9.
exit /b 1
