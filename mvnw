#!/bin/sh
# Apache Maven Wrapper script (only-script)
set -e

PROJECT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
WRAPPER_PROPS="$PROJECT_DIR/.mvn/wrapper/maven-wrapper.properties"

distributionUrl=$(grep '^distributionUrl=' "$WRAPPER_PROPS" | cut -d'=' -f2-)
MAVEN_USER_HOME=${MAVEN_USER_HOME:-"$HOME/.m2"}
MVN_DIST_DIR="$MAVEN_USER_HOME/wrapper/dists/apache-maven-3.9.9"
MVN_BIN="$MVN_DIST_DIR/apache-maven-3.9.9/bin/mvn"

if [ ! -x "$MVN_BIN" ]; then
  echo "Downloading Apache Maven from $distributionUrl ..."
  mkdir -p "$MVN_DIST_DIR"
  if command -v curl >/dev/null 2>&1; then
    curl -fsSL "$distributionUrl" -o "$MVN_DIST_DIR/maven.zip"
  else
    wget -q "$distributionUrl" -O "$MVN_DIST_DIR/maven.zip"
  fi
  unzip -qo "$MVN_DIST_DIR/maven.zip" -d "$MVN_DIST_DIR"
  rm -f "$MVN_DIST_DIR/maven.zip"
fi

exec "$MVN_BIN" "$@"
