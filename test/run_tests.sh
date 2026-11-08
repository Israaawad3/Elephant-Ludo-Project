#!/bin/sh
# Engine tests (no window). Run from the project folder: sh test/run_tests.sh
cd "$(dirname "$0")/.."
mkdir -p test-bin
javac -encoding UTF-8 --release 17 -cp bin -d test-bin test/EngineTest.java test/SetupHistoryTest.java
java -cp bin:test-bin EngineTest && java -cp bin:test-bin SetupHistoryTest
