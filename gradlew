#!/bin/sh
# Bootstrap the pinned Gradle distribution (8.13) without requiring a wrapper JAR.
set -eu
APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
GRADLE_HOME="${GRADLE_USER_HOME:-$HOME/.gradle}/wrapper/dists/nerdtube-gradle-8.13"
GRADLE_BIN="$GRADLE_HOME/gradle-8.13/bin/gradle"
if [ ! -x "$GRADLE_BIN" ]; then
  mkdir -p "$GRADLE_HOME"
  ZIP="$GRADLE_HOME/gradle-8.13-bin.zip"
  if [ ! -f "$ZIP" ]; then
    if command -v curl >/dev/null 2>&1; then curl -fL https://services.gradle.org/distributions/gradle-8.13-bin.zip -o "$ZIP"
    elif command -v wget >/dev/null 2>&1; then wget -O "$ZIP" https://services.gradle.org/distributions/gradle-8.13-bin.zip
    else echo "curl or wget is required to download Gradle 8.13." >&2; exit 1; fi
  fi
  unzip -q -o "$ZIP" -d "$GRADLE_HOME"
  rm -f "$ZIP"
fi
exec "$GRADLE_BIN" -p "$APP_HOME" "$@"
