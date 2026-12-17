#!/bin/sh
# Deploys the Goatscape website on the DCISM server (ver.dcism.org).
# Run it over SSH from the cloned repository, outside the subdomain folder:
#
#   sh ~/goatscape-repo/server/deploy.sh <subdomain>
#
# It pulls the latest commit and copies only server/public/ into
# ~/<subdomain>.dcism.org/, so the source code and the .git folder are never
# served. That includes Goatscape.jar, which build-jar.sh makes on your computer
# (the server has no Java compiler).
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

if [ ! -f "$DEST/Goatscape.jar" ]; then
    echo "Warning: Goatscape.jar is missing, so the game won't start. Run build-jar.sh on your computer and commit it." >&2
fi
echo "Deployed to https://$SUB.dcism.org"
