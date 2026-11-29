#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
TMP_DIR="/tmp/rebar-folia-build"
OUT_DIR="$ROOT_DIR/buildfolia"

rm -rf "$TMP_DIR"
mkdir -p "$TMP_DIR" "$OUT_DIR"

echo "==> Copying project to $TMP_DIR..."
cp -a "$ROOT_DIR/." "$TMP_DIR/"

cd "$TMP_DIR"

# The working tree carries the ResearchUnlockEvent wiring for the plain
# (non-Folia) build plus uncommitted source fixes that the Folia patch chain
# (0020/0019) applies itself; restore the pristine tracked state before
# applying patches so hunks never collide with working-tree edits.
git checkout -- .
rm -f rebar/src/main/kotlin/io/github/pylonmc/rebar/event/ResearchUnlockEvent.kt

echo "==> Applying patches..."
for patch in "$TMP_DIR"/patches/*.patch; do
    echo "Applying $(basename "$patch")..."
    git apply --whitespace=nowarn "$patch"
done

echo "==> Building Folia jar..."
./gradlew :rebar:shadowJar -x test

mkdir -p "$OUT_DIR"
JAR_SRC="$TMP_DIR/rebar/build/libs/rebar-1.0.0-SNAPSHOT.jar"
JAR_DST="$OUT_DIR/rebar-folia-1.0.0-SNAPSHOT.jar"
cp -f "$JAR_SRC" "$JAR_DST"

rm -rf "$TMP_DIR"
echo "==> Done! Output: $JAR_DST"
