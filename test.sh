#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-/workspace/android-tools/sdk}}"
PLATFORM="$SDK/platforms/android-35/android.jar"
python3 tests/test_migration.py
python3 tests/test_localization.py
mkdir -p build/tests
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 \
  -cp "build/classes:$PLATFORM" -d build/tests tests/PolicyTest.java tests/CountryTest.java tests/ColorGroupTest.java
java -cp "build/tests:build/classes:$PLATFORM" PolicyTest
java -cp "build/tests:build/classes:$PLATFORM" org.traveler.therawatch.CountryTest

java -cp "build/tests:build/classes:$PLATFORM" org.traveler.therawatch.ColorGroupTest
python3 tests/test_recovery.py
python3 tests/test_updates.py
