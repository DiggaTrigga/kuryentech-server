@echo off
rem Kuryentech server development environment

rem 1. Set Java 25 for compiling the project
set "JAVA_HOME=C:\Program Files\Java\jdk-25.0.2"
set "PATH=%JAVA_HOME%\bin;%PATH%"

rem 2. Move Gradle cache to a path WITHOUT SPACES to fix the DLL error
set "GRADLE_USER_HOME=D:\GradleHome"
if not exist "%GRADLE_USER_HOME%" mkdir "%GRADLE_USER_HOME%"

cd /d "%~dp0"

echo.
echo Kuryentech environment active.
echo JAVA_HOME = %JAVA_HOME%
echo GRADLE_USER_HOME = %GRADLE_USER_HOME%
echo.

java -version
cmd /k