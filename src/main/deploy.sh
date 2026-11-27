#!/usr/bin/env bash
# Builds the forum and puts it into Tomcat.
# Keep this file in the folder that holds java/ and webapp/ (src/main).
#
#   ./deploy.sh            build + deploy, site at http://localhost:8080/forum/
#
# Settings (optional):
#   TOMCAT=~/tomcat        where Tomcat is unpacked
#   APP=forum              part of the address after localhost:8080/

set -euo pipefail

TOMCAT="${TOMCAT:-$HOME/tomcat}"
APP="${APP:-forum}"
SRC="$(cd "$(dirname "$0")" && pwd)"
LIB="$SRC/webapp/WEB-INF/lib"
OUT="$TOMCAT/webapps/$APP"
BUILD="$(mktemp -d)"
trap 'rm -rf "$BUILD"' EXIT

[ -d "$TOMCAT/lib" ]  || { echo "Tomcat not found in $TOMCAT (set TOMCAT=...)"; exit 1; }
[ -d "$SRC/java" ]    || { echo "No java/ folder next to this script"; exit 1; }
[ -d "$SRC/webapp" ]  || { echo "No webapp/ folder next to this script"; exit 1; }
ls "$LIB"/mariadb-java-client-*.jar >/dev/null 2>&1 || { echo "MariaDB driver missing in webapp/WEB-INF/lib"; exit 1; }
ls "$LIB"/gson-*.jar               >/dev/null 2>&1 || { echo "Gson missing in webapp/WEB-INF/lib"; exit 1; }

echo "Compiling Java…"
CP="$TOMCAT/lib/servlet-api.jar"
for jar in "$LIB"/*.jar; do CP="$CP:$jar"; done
find "$SRC/java" -name '*.java' > "$BUILD/sources.txt"
mkdir -p "$BUILD/classes"
javac --release 17 -encoding UTF-8 -cp "$CP" -d "$BUILD/classes" @"$BUILD/sources.txt"

echo "Copying to $OUT…"
rm -rf "$OUT"
mkdir -p "$OUT"
cp -r "$SRC/webapp/." "$OUT/"
mkdir -p "$OUT/WEB-INF/classes"
cp -r "$BUILD/classes/." "$OUT/WEB-INF/classes/"

echo
echo "Done: http://localhost:8080/$APP/"
echo "If Tomcat is stopped, start it with: $TOMCAT/bin/startup.sh"
