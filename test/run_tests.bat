@echo off
rem Automated tests (no window). Build first, then run from the project folder: test\run_tests.bat
rem 1) EngineTest and SetupHistoryTest (the project's rule checks)  2) the JUnit 4 suite AllUnitTests (test\Model, test\Controller)
cd /d "%~dp0\.."
set CP=bin;lib\*;lib\test\*
if exist test-bin rmdir /s /q test-bin
mkdir test-bin
javac -encoding UTF-8 --release 17 -cp "%CP%" -d test-bin test\EngineTest.java test\SetupHistoryTest.java test\AllUnitTests.java test\Model\*.java test\Controller\*.java test\View\*.java || exit /b 1
java -cp "%CP%;test-bin" EngineTest || exit /b 1
java -cp "%CP%;test-bin" SetupHistoryTest || exit /b 1
java -cp "%CP%;test-bin" org.junit.runner.JUnitCore AllUnitTests
