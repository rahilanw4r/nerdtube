@echo off
setlocal
set "APP_HOME=%~dp0"
set "GRADLE_HOME=%USERPROFILE%\.gradle\wrapper\dists\nerdtube-gradle-8.13"
set "GRADLE_BIN=%GRADLE_HOME%\gradle-8.13\bin\gradle.bat"
if not exist "%GRADLE_BIN%" (
  if not exist "%GRADLE_HOME%" mkdir "%GRADLE_HOME%"
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; Invoke-WebRequest 'https://services.gradle.org/distributions/gradle-8.13-bin.zip' -OutFile '%GRADLE_HOME%\gradle-8.13-bin.zip'; Expand-Archive -Force '%GRADLE_HOME%\gradle-8.13-bin.zip' '%GRADLE_HOME%'; Remove-Item '%GRADLE_HOME%\gradle-8.13-bin.zip'"
  if errorlevel 1 exit /b 1
)
call "%GRADLE_BIN%" -p "%APP_HOME%" %*
endlocal
