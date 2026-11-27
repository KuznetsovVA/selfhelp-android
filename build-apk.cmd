@echo off
chcp 65001 >nul
title Selfhelp Android - build
cd /d "%~dp0"

echo.
echo  ============================================
echo   Сборка APK "Самопомощь"
echo  ============================================
echo.

REM Пути к инструментам
set "JAVA_HOME=C:\Program Files\Java\jdk-17"
set "GRADLE_USER_HOME=%~dp0.gradle-home"
set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
set "GRADLE_BIN=%USERPROFILE%\.gradle\wrapper\dists\gradle-8.10.2-bin\a04bxjujx95o3nb99gddekhwo\gradle-8.10.2\bin\gradle.bat"

if not exist "%GRADLE_BIN%" (
    echo  Gradle 8.10.2 не найден.
    echo  Ожидался путь:
    echo    %GRADLE_BIN%
    echo.
    echo  Установите Gradle 8.10.2 или откройте проект в Android Studio.
    pause
    exit /b 1
)

if not exist "%ANDROID_HOME%" (
    echo  Android SDK не найден: %ANDROID_HOME%
    pause
    exit /b 1
)

echo  Собираю release-APK...
echo.
call "%GRADLE_BIN%" assembleRelease --console=plain
if errorlevel 1 (
    echo.
    echo  Сборка не удалась. Смотрите сообщения выше.
    pause
    exit /b 1
)

echo.
echo  Копирую APK в папку dist...
if not exist "%~dp0dist" mkdir "%~dp0dist"
copy /Y "%~dp0app\build\outputs\apk\release\app-release.apk" "%~dp0dist\Selfhelp-v1.0.apk" >nul

echo.
echo  ============================================
echo   Готово!
echo   Файл: dist\Selfhelp-v1.0.apk
echo  ============================================
echo.
echo  Скопируйте APK на телефон и установите
echo  (разрешите установку из неизвестных источников).
echo.
pause
