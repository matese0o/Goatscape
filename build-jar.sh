#!/bin/sh
# Builds server/public/Goatscape.jar: the game that the website's PLAY NOW runs
# in the browser (CheerpJ), for Java 17. Run it on your computer after changing
# the game, then commit the jar and deploy.
#
# The music WAVs are left out: in the browser the page plays its own copies
# from server/public/audio/ (see server/make-web-audio.sh), so the jar stays small.
set -eu
cd "$(dirname "$0")"

rm -rf build/jar
mkdir -p build/jar
javac --release 17 -d build/jar src/*.java
cp -R src/assets build/jar/
rm -rf build/jar/assets/audio
rm -f build/jar/assets/.DS_Store build/jar/assets/*/.DS_Store
jar --create --file server/public/Goatscape.jar --main-class App -C build/jar .
echo "Built server/public/Goatscape.jar ($(du -h server/public/Goatscape.jar | cut -f1))"
