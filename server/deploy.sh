#!/bin/sh
# Deploys the Goatscape website on the DCISM server (ver.dcism.org).
# Run it over SSH from the cloned repository, outside the subdomain folder:
#
#   sh ~/goatscape-repo/server/deploy.sh <subdomain>
#
# It pulls the latest commit, copies only server/public/ into
# ~/<subdomain>.dcism.org/ (so the source code and the .git folder are never
# served), and builds Goatscape.jar there for PLAY NOW.
set -eu

SUB="${1:?usage: sh server/deploy.sh <subdomain>   (e.g. goatscape)}"
SUB="${SUB%.dcism.org}"
REPO="$(cd "$(dirname "$0")/.." && pwd)"

# DCISM names the website folder after the full address, e.g. ~/goatscape.dcism.org
if [ -d "$HOME/$SUB.dcism.org" ]; then
    DEST="$HOME/$SUB.dcism.org"
elif [ -d "$HOME/$SUB" ]; then
    DEST="$HOME/$SUB"
else
    echo "There is no folder ~/$SUB.dcism.org. Create the subdomain in the DCISM Admin portal first." >&2
    exit 1
fi
case "$DEST" in
    "$REPO"|"$REPO"/*) echo "Clone the repository outside the subdomain folder." >&2; exit 1 ;;
esac

git -C "$REPO" pull --ff-only
cp -R "$REPO/server/public/." "$DEST/"

# PLAY NOW runs Goatscape.jar in the browser (CheerpJ). Build it here from the
# source that was just pulled, then swap it in whole, so a player never loads half a file.
if command -v javac >/dev/null 2>&1 && sh "$REPO/build-jar.sh" >/dev/null; then
    cp "$REPO/dist/Goatscape.jar" "$DEST/Goatscape.jar.part"
    mv -f "$DEST/Goatscape.jar.part" "$DEST/Goatscape.jar"
    echo "Built Goatscape.jar for PLAY NOW"
else
    echo "Warning: could not build Goatscape.jar here (needs javac 17 or newer)." >&2
    echo "Upload it from your computer instead: see 'Website and online high scores' in README.md." >&2
fi
echo "Deployed to https://$SUB.dcism.org"
