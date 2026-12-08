@echo off
rem Builds LudoElephant.jar (needs JDK 17 or later on the PATH).
rem The database libraries in lib\ (UCanAccess and its dependencies) are packed into the JAR.
cd /d "%~dp0"
if exist bin rmdir /s /q bin
mkdir bin
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 --release 17 -cp "lib\*" -d bin @sources.txt
if errorlevel 1 ( del sources.txt & echo Build failed. & exit /b 1 )
del sources.txt
pushd bin
for %%j in (..\lib\*.jar) do jar xf "%%j"
popd
rem both hsqldb and UCanAccess register a JDBC driver in the same service file: keep both entries
> bin\META-INF\services\java.sql.Driver echo net.ucanaccess.jdbc.UcanaccessDriver
>> bin\META-INF\services\java.sql.Driver echo org.hsqldb.jdbc.JDBCDriver
del /q bin\META-INF\MANIFEST.MF bin\META-INF\*.SF bin\META-INF\*.RSA bin\META-INF\*.DSA 2> nul
xcopy /e /i /q /y resources bin > nul
jar cfm LudoElephant.jar MANIFEST.MF -C bin .
echo Built LudoElephant.jar - run it with: java -jar LudoElephant.jar
