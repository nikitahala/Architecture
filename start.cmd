@echo off
cd /d "%~dp0"
if not exist target\focus.jar (
    call mvn clean package
    if errorlevel 1 goto failed
)
java -jar target\focus.jar
if not errorlevel 1 exit /b 0
:failed
echo Check Java 21 and Maven. See the error above.
pause
