@REM Licensed to the Apache Software Foundation (ASF) under one
@REM or more contributor license agreements.  See the NOTICE file
@REM distributed with this work for additional information
@REM regarding copyright ownership.  The ASF licenses this file
@REM to you under the Apache License, Version 2.0 (the
@REM "License"); you may not use this file except in compliance
@REM with the License.  You may obtain a copy of the License at
@REM
@REM    http://www.apache.org/licenses/LICENSE-2.0
@REM
@REM Unless required by applicable law or agreed to in writing,
@REM software distributed under the License is distributed on an
@REM "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
@REM KIND, either express or implied.  See the License for the
@REM specific language governing permissions and limitations
@REM under the License.

@REM ----------------------------------------------------------------------------
@REM Apache Maven Wrapper startup batch script, version 3.3.2
@REM ----------------------------------------------------------------------------

@IF "%__MVNW_CMD__%"=="" set __MVNW_CMD__=%~f0
@IF "%__MVNW_CMD__%"=="" set __MVNW_CMD__=mvnw.cmd
@IF "%~1"=="-N" set __MVNW_SKIP__=1
@echo off
setlocal

set WRAPPER_LAUNCHER=org.apache.maven.wrapper.MavenWrapperMain

set "MVNW_VERBOSE=false"
if "%MVNW_VERBOSE%"=="true" echo %__MVNW_CMD__%

set "MVN_EXEC=mvn.cmd"
set "MVN_HOME="

set "PROJECT_DIR=%~dp0"
if "%PROJECT_DIR:~-1%"=="\" set "PROJECT_DIR=%PROJECT_DIR:~0,-1%"

set "WRAPPER_PROPS=%PROJECT_DIR%\.mvn\wrapper\maven-wrapper.properties"
if not exist "%WRAPPER_PROPS%" (
  echo Error: "%WRAPPER_PROPS%" does not exist. 1>&2
  exit /b 1
)

for /F "usebackq tokens=1,2 delims==" %%A in ("%WRAPPER_PROPS%") do (
  if "%%A"=="distributionUrl" set "distributionUrl=%%B"
)

if "%distributionUrl%"=="" (
  echo Error: distributionUrl is not set in "%WRAPPER_PROPS%". 1>&2
  exit /b 1
)

if "%MAVEN_USER_HOME%"=="" set "MAVEN_USER_HOME=%USERPROFILE%\.m2"
set "MVN_DIST_DIR=%MAVEN_USER_HOME%\wrapper\dists\apache-maven-3.9.9"
set "MVN_BIN=%MVN_DIST_DIR%\apache-maven-3.9.9\bin\mvn.cmd"

if not exist "%MVN_BIN%" (
  echo Downloading Apache Maven from %distributionUrl% ...
  if not exist "%MVN_DIST_DIR%" mkdir "%MVN_DIST_DIR%"
  powershell -NoProfile -ExecutionPolicy Bypass -Command ^
    "$ProgressPreference='SilentlyContinue'; [Net.ServicePointManager]::SecurityProtocol=[Net.SecurityProtocolType]::Tls12; $zip=Join-Path '%MVN_DIST_DIR%' 'maven.zip'; Invoke-WebRequest -Uri '%distributionUrl%' -OutFile $zip; Expand-Archive -Path $zip -DestinationPath '%MVN_DIST_DIR%' -Force; Remove-Item $zip -Force"
  if errorlevel 1 (
    echo Error: Failed to download Apache Maven. 1>&2
    exit /b 1
  )
)

set "MAVEN_HOME=%MVN_DIST_DIR%\apache-maven-3.9.9"
call "%MVN_BIN%" %*
exit /b %ERRORLEVEL%
