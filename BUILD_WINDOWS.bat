@echo off
setlocal
where gradle >nul 2>nul
if errorlevel 1 (
  echo Gradle is not installed or is not available in PATH.
  echo Open this folder in Android Studio and let it configure Gradle,
  echo or install Gradle 9.9.3 and add it to PATH.
  pause
  exit /b 1
)
gradle --version
gradle :app:assembleDebug
if errorlevel 1 (
  echo Build failed. Check Android SDK Platform 36 and JDK 17+ in Android Studio.
  pause
  exit /b 1
)
echo.
echo APK output: app\build\outputs\apk\debug\app-debug.apk
pause
