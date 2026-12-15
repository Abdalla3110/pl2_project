@echo off
cd /d "%~dp0"
if not exist out mkdir out
echo Compiling Hospital Management System...
javac -encoding UTF-8 -d out src\model\*.java src\storage\*.java src\service\*.java src\gui\*.java
if errorlevel 1 (
  echo Compilation failed. Install a JDK and ensure javac is on PATH.
  pause
  exit /b 1
)
echo Starting Hospital Management System...
java -cp out gui.LoginFrame
if errorlevel 1 pause
