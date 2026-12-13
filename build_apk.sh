#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

cd "$HOME/mc-launcher-v2"

ANDROID_JAR="${PREFIX:-/data/data/com.termux/files/usr}/share/android/android.jar"
if [ ! -f "$ANDROID_JAR" ]; then
  ANDROID_JAR="$(find /data/data/com.termux -name 'android.jar' 2>/dev/null | head -n 1)"
fi

if [ -z "${ANDROID_JAR:-}" ] || [ ! -f "$ANDROID_JAR" ]; then
  echo "Error: android.jar not found." >&2
  exit 1
fi

OUT_DIR="/sdcard/Download/DevAPKs"
OUT_APK="$OUT_DIR/mc-java-launcher-android.apk"

rm -rf build/classes build/dex build/gen build/unsigned.apk
mkdir -p build/classes build/dex build/gen "$OUT_DIR"

echo "==> 1/5 Running aapt..."
aapt package -f -m \
  -J build/gen \
  -M AndroidManifest.xml \
  -S res \
  -I "$ANDROID_JAR" \
  -F build/unsigned.apk

echo "==> 2/5 Compiling Java sources with javac..."
mapfile -t JAVA_FILES < <(find build/gen dex_src -name '*.java')
javac -encoding UTF-8 -d build/classes -cp "$ANDROID_JAR:build/gen" "${JAVA_FILES[@]}"

if [ ! -f "build/classes/com/dbarlol/mcjavalauncher/MainActivity.class" ]; then
  echo "Error: MainActivity.class was not generated!" >&2
  exit 1
fi

echo "==> 3/5 Converting class files to DEX with d8..."
mapfile -t CLASS_FILES < <(find build/classes -name '*.class')
d8 --output build/dex "${CLASS_FILES[@]}"

echo "==> 4/5 Packaging classes.dex into unsigned APK..."
zip -j -q build/unsigned.apk build/dex/classes.dex

echo "==> 5/5 Signing and verifying APK..."
apksigner sign \
  --ks debug.keystore \
  --ks-pass pass:android \
  --key-pass pass:android \
  --out "$OUT_APK" \
  build/unsigned.apk
apksigner verify "$OUT_APK"

echo "==> Done:"
ls -lh "$OUT_APK"
unzip -l "$OUT_APK" | grep -E "classes\.dex|AndroidManifest\.xml"
termux-open "$OUT_APK"
