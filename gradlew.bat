@echo off
where gradle >nul 2>nul
if errorlevel 1 (
  echo Gradle is not installed. Use the GitHub Actions workflow or install Gradle 8.9.
  exit /b 1
)
gradle %*
