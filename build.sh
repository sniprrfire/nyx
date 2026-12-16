#!/usr/bin/env sh
cd "$(dirname "$0")" || exit 1
command -v java >/dev/null || { echo "[Nyx] Java not found. Install JDK 21."; exit 1; }
./gradlew build || { echo "[Nyx] BUILD FAILED"; exit 1; }
mkdir -p out && cp build/libs/nyx-client-*.jar out/ && rm -f out/*-sources.jar
echo "[Nyx] Done! Jar is in ./out"
