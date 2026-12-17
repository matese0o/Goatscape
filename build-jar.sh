#!/bin/sh
# Builds dist/Goatscape.jar: the whole game in one file, for Java 17 or newer.
# Set the website address in src/assets/leaderboard.properties first, so the
# jar can reach the online high scores.
set -eu
cd "$(dirname "$0")"

rm -rf build/jar
mkdir -p build/jar dist
javac --release 17 -d build/jar src/*.java
cp -R src/assets build/jar/
rm -f build/jar/assets/.DS_Store
jar --create --file dist/Goatscape.jar --main-class App -C build/jar .
echo "Built dist/Goatscape.jar"
