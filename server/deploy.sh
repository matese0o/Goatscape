#!/bin/sh
# Deploys the Goatscape website on the DCISM server (ver.dcism.org).
# Run it over SSH from the cloned repository, outside the subdomain folder:
#
#   sh ~/goatscape-repo/server/deploy.sh <subdomain>
#
# It pulls the latest commit, then copies only server/public/ into
# ~/<subdomain>/, so the source code and the .git folder are never served.
set -eu

SUB="${1:?usage: sh server/deploy.sh <subdomain>}"
REPO="$(cd "$(dirname "$0")/.." && pwd)"
DEST="$HOME/$SUB"

if [ ! -d "$DEST" ]; then
    echo "There is no folder $DEST. Create the subdomain in the DCISM Admin portal first." >&2
    exit 1
fi
case "$DEST" in
    "$REPO"|"$REPO"/*) echo "Clone the repository outside the subdomain folder." >&2; exit 1 ;;
esac

git -C "$REPO" pull --ff-only
cp -R "$REPO/server/public/." "$DEST/"
echo "Deployed to https://$SUB.dcism.org"
