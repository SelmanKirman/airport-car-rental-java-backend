#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p build/classes
javac -encoding UTF-8 -d build/classes $(find src/main/java src/test/java -name '*.java')
java -ea -cp build/classes com.airportrent.RentalServiceTest
