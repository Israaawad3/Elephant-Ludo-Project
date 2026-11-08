@echo off
rem Engine tests (no window). Run from the project folder: test\run_tests.bat
cd /d "%~dp0\.."
if not exist test-bin mkdir test-bin
javac -encoding UTF-8 --release 17 -cp bin -d test-bin test\EngineTest.java test\SetupHistoryTest.java
java -cp "bin;test-bin" EngineTest && java -cp "bin;test-bin" SetupHistoryTest
