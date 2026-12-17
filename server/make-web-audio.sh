#!/bin/sh
# Makes the browser version's sounds in server/public/audio/ (run on macOS,
# after changing any music or sound effect, then commit the results):
#   - the two music tracks as AAC (.m4a), about 2 MB each instead of 20 MB
#   - every sound effect that Sfx synthesises, as a small WAV in sfx/
set -eu
cd "$(dirname "$0")/.."

rm -rf build/audio
mkdir -p build/audio server/public/audio/sfx
javac -d build/audio src/Sfx.java server/tools/ExportSfx.java
java -cp build/audio ExportSfx server/public/audio/sfx \
    rumble avalanche roar hoof bleat pickup unlock hit shield dash beep go bounce
cp src/assets/audio/click.wav server/public/audio/sfx/

for track in menu-music game-music; do
    afconvert -f m4af -d aac -b 128000 "src/assets/audio/$track.wav" "server/public/audio/$track.m4a"
done
echo "Made server/public/audio/"
