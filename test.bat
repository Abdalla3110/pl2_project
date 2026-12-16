@echo off
cd /d "%~dp0"
if not exist test-out mkdir test-out
javac -encoding UTF-8 -d test-out src\model\*.java src\storage\*.java src\service\*.java src\gui\*.java tests\*.java
if errorlevel 1 exit /b 1
if exist test-run rmdir /s /q test-run
if exist test-run-legacy rmdir /s /q test-run-legacy
if not exist test-run mkdir test-run
pushd test-run
java -cp ..\test-out DataFormatSmokeTest
if errorlevel 1 (popd & exit /b 1)
java -cp ..\test-out GuiRoleSmokeTest
if errorlevel 1 (popd & exit /b 1)
java -cp ..\test-out AppointmentAuthorizationSmokeTest
if errorlevel 1 (popd & exit /b 1)
java -cp ..\test-out AvailabilitySmokeTest
if errorlevel 1 (popd & exit /b 1)
java -cp ..\test-out PersistenceSmokeTest
if errorlevel 1 (popd & exit /b 1)
java -cp ..\test-out MedicalRecordSmokeTest
if errorlevel 1 (popd & exit /b 1)
popd
if not exist test-run-legacy mkdir test-run-legacy
pushd test-run-legacy
java -cp ..\test-out LegacyMigrationSmokeTest
if errorlevel 1 (popd & exit /b 1)
popd
echo All smoke tests passed.
