@echo off
rem Runs the Gradle wrapper of this project. It needs a JDK 25: either JAVA_HOME points to it, or the file
rem tools\jdk.cmd does (it is not part of the repository and only has to set JAVA_HOME).
rem Usage: tools\gradle.cmd build    or    tools\gradle.cmd runClient
setlocal
if exist "%~dp0jdk.cmd" call "%~dp0jdk.cmd"
cd /d "%~dp0.."
call gradlew.bat %*
endlocal
