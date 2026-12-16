#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
rm -rf test-out test-run test-run-legacy
mkdir -p test-out test-run test-run-legacy
javac -encoding UTF-8 -d test-out src/model/*.java src/storage/*.java src/service/*.java src/gui/*.java tests/*.java
(
  cd test-run
  java -cp ../test-out DataFormatSmokeTest
  if command -v xvfb-run >/dev/null 2>&1; then
    xvfb-run -a java -cp ../test-out GuiRoleSmokeTest
  else
    java -cp ../test-out GuiRoleSmokeTest
  fi
  java -cp ../test-out AppointmentAuthorizationSmokeTest
  java -cp ../test-out AvailabilitySmokeTest
  java -cp ../test-out PersistenceSmokeTest
  java -cp ../test-out MedicalRecordSmokeTest
)
(
  cd test-run-legacy
  java -cp ../test-out LegacyMigrationSmokeTest
)
echo "All smoke tests passed."
