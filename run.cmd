@echo off
rem ============================================================
rem  Dostoevsky Library - quick start without Maven (javac + JavaFX)
rem  For the canonical Maven build use: mvn javafx:run
rem ============================================================
setlocal
set "ROOT=%~dp0"
set "REPO=%USERPROFILE%\.m2\repository"
set "JFX=%REPO%\org\openjfx"
set "MP=%JFX%\javafx-base\22.0.1\javafx-base-22.0.1-win.jar;%JFX%\javafx-graphics\22.0.1\javafx-graphics-22.0.1-win.jar;%JFX%\javafx-controls\22.0.1\javafx-controls-22.0.1-win.jar;%JFX%\javafx-fxml\22.0.1\javafx-fxml-22.0.1-win.jar"
set "DEPS=%REPO%\com\mysql\mysql-connector-j\8.3.0\mysql-connector-j-8.3.0.jar;%REPO%\org\mindrot\jbcrypt\0.4\jbcrypt-0.4.jar"
set "CP=%ROOT%build\classes;%DEPS%"

if not exist "%JFX%\javafx-controls\22.0.1\javafx-controls-22.0.1-win.jar" (
    echo [ERROR] JavaFX 22.0.1 not found in %JFX%
    exit /b 1
)

echo [build] compiling sources...
if not exist "%ROOT%build\classes" mkdir "%ROOT%build\classes"
dir /s /b "%ROOT%src\main\java\*.java" > "%ROOT%build\sources.txt"
javac -encoding UTF-8 --release 25 -cp "%MP%;%DEPS%" -d "%ROOT%build\classes" @"%ROOT%build\sources.txt"
if errorlevel 1 exit /b 1
xcopy /e /y /q "%ROOT%src\main\resources" "%ROOT%build\classes" >nul

if not exist "%ROOT%build\javafx-cache" mkdir "%ROOT%build\javafx-cache"

echo [run] starting Dostoevsky Library...
java --enable-native-access=javafx.graphics --module-path "%MP%" --add-modules javafx.controls,javafx.fxml "-Djavafx.cachedir=%ROOT%build\javafx-cache" -cp "%CP%" com.dostoevsky.library.Main
endlocal
