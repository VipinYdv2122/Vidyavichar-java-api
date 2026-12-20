@echo off
setlocal enabledelayedexpansion

set "BASE_DIR=%~dp0"
set "PROPS_FILE=%BASE_DIR%.mvn\wrapper\maven-wrapper.properties"

if not exist "%PROPS_FILE%" (
  echo Missing %PROPS_FILE% 1>&2
  exit /b 1
)

for /f "tokens=2 delims==" %%A in ('findstr /b "distributionUrl=" "%PROPS_FILE%"') do set "DIST_URL=%%A"
set "MVN_VERSION=3.9.9"
set "CACHE_ROOT=%USERPROFILE%\.m2\wrapper\dists"
set "MVN_HOME=%CACHE_ROOT%\apache-maven-%MVN_VERSION%"
set "MVN_BIN=%MVN_HOME%\bin\mvn.cmd"

if not exist "%MVN_BIN%" (
  if not exist "%CACHE_ROOT%" mkdir "%CACHE_ROOT%"
  set "TMP_ZIP=%CACHE_ROOT%\apache-maven-%MVN_VERSION%-bin.zip"
  echo Downloading Apache Maven %MVN_VERSION%...
  powershell -NoProfile -Command "Invoke-WebRequest -Uri '%DIST_URL%' -OutFile '%TMP_ZIP%'; Expand-Archive -Path '%TMP_ZIP%' -DestinationPath '%CACHE_ROOT%' -Force; Remove-Item '%TMP_ZIP%'"
)

call "%MVN_BIN%" %*
