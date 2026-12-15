#!/bin/sh
# Downloads the Nothing Glyph SDK into app/libs. Nothing's licence does not allow redistributing it,
# so it is not in this repository. Without it the app builds the same, without the Glyph lights.
set -e
cd "$(dirname "$0")/.."
mkdir -p app/libs
curl -fsSL -o app/libs/glyph-matrix-sdk-2.0.aar \
  https://github.com/Nothing-Developer-Programme/Glyph-Developer-Kit/raw/main/sdk/glyph-matrix-sdk-2.0.aar
echo "Glyph SDK: app/libs/glyph-matrix-sdk-2.0.aar"
