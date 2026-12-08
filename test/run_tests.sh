#!/bin/sh
# Automated tests (no window). Build first, then run from the project folder: sh test/run_tests.sh
# 1) EngineTest and SetupHistoryTest (the project's rule checks)  2) the JUnit 4 suite AllUnitTests (test/Model, test/Controller)
cd "$(dirname "$0")/.."
CP="bin:$(ls lib/*.jar lib/test/*.jar | tr '\n' ':')"
rm -rf test-bin && mkdir -p test-bin
javac -encoding UTF-8 --release 17 -cp "$CP" -d test-bin $(find test -name "*.java" ! -name "GuiPlayTest.java" ! -name "ScreenshotTool.java" ! -name "DialogKeyTest.java")
java -cp "$CP:test-bin" EngineTest && java -cp "$CP:test-bin" SetupHistoryTest || exit 1
java -cp "$CP:test-bin" org.junit.runner.JUnitCore AllUnitTests
