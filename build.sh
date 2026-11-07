#!/bin/sh
# Builds LudoElephant.jar (needs JDK 17 or later on the PATH)
set -e
cd "$(dirname "$0")"
rm -rf bin && mkdir bin
javac -encoding UTF-8 --release 17 -d bin $(find src -name "*.java")
cp -r resources/* bin/
jar cfm LudoElephant.jar MANIFEST.MF -C bin .
echo "Built LudoElephant.jar - run it with: java -jar LudoElephant.jar"
