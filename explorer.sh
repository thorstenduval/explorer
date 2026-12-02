#!/bin/bash
# Explorer: a window that asks for your copy of the game jar and builds the game for this computer.
#   ./explorer.sh                                   window
#   ./explorer.sh --build game.jar [--out folder]   same, without a window
# Needs a JDK (javac and jpackage). The app is built for the system this runs on.
set -eu
ROOT="$(cd "$(dirname "$0")" && pwd)"
mkdir -p "$ROOT/build/launcher"
find "$ROOT/launcher" -name '*.java' | sed 's/.*/"&"/' > "$ROOT/build/launcher.files"   # quoted: the path may contain spaces
javac -d "$ROOT/build/launcher" @"$ROOT/build/launcher.files"
exec java -Dexplorer.payload="$ROOT" -cp "$ROOT/build/launcher" com.thorstenduval.explorer.launcher.Main "$@"
