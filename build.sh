#!/bin/sh
# Builds LudoElephant.jar (needs JDK 17 or later on the PATH).
# The database libraries in lib/ (UCanAccess and its dependencies) are packed into the JAR,
# so the game still starts with a double-click and needs no extra files besides the data folder.
set -e
cd "$(dirname "$0")"
CP=$(ls lib/*.jar | tr '\n' ':')
rm -rf bin && mkdir bin
javac -encoding UTF-8 --release 17 -cp "$CP" -d bin $(find src -name "*.java")
(cd bin && for j in ../lib/*.jar; do jar xf "$j"; done)
# both hsqldb and UCanAccess register a JDBC driver in the same service file: keep both entries
cat > bin/META-INF/services/java.sql.Driver <<DRIVERS
net.ucanaccess.jdbc.UcanaccessDriver
org.hsqldb.jdbc.JDBCDriver
DRIVERS
rm -f bin/META-INF/MANIFEST.MF bin/META-INF/*.SF bin/META-INF/*.RSA bin/META-INF/*.DSA
cp -r resources/* bin/
jar cfm LudoElephant.jar MANIFEST.MF -C bin .
echo "Built LudoElephant.jar - run it with: java -jar LudoElephant.jar"
