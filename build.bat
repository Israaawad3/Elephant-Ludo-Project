@echo off
rem Builds LudoElephant.jar (needs JDK 17 or later on the PATH)
if exist bin rmdir /s /q bin
mkdir bin
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 --release 17 -d bin @sources.txt
if errorlevel 1 ( del sources.txt & echo Build failed. & exit /b 1 )
del sources.txt
xcopy /e /i /q /y resources bin > nul
jar cfm LudoElephant.jar MANIFEST.MF -C bin .
echo Built LudoElephant.jar - run it with: java -jar LudoElephant.jar
