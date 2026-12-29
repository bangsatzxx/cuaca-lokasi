#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
SDK_DIR="${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}"
BUILD_TOOLS="$SDK_DIR/build-tools/34.0.0"
PLATFORM="$SDK_DIR/platforms/android-34/android.jar"
BUILD_DIR="$PROJECT_DIR/build"
OUTPUT_APK="${1:-$PROJECT_DIR/Cuaca-Lokasi.apk}"
KEYSTORE="$PROJECT_DIR/debug.keystore"

rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/compiled-res" "$BUILD_DIR/classes" "$BUILD_DIR/dex" "$BUILD_DIR/generated"

"$BUILD_TOOLS/aapt2" compile --dir "$PROJECT_DIR/app/src/main/res" -o "$BUILD_DIR/compiled-res/res.zip"
"$BUILD_TOOLS/aapt2" link \
  -o "$BUILD_DIR/unsigned.apk" \
  -I "$PLATFORM" \
  --manifest "$PROJECT_DIR/app/src/main/AndroidManifest.xml" \
  --java "$BUILD_DIR/generated" \
  --min-sdk-version 26 \
  --target-sdk-version 34 \
  --version-code 6 \
  --version-name 2.0.1 \
  "$BUILD_DIR/compiled-res/res.zip"

find "$PROJECT_DIR/app/src/main/java" "$BUILD_DIR/generated" -name '*.java' > "$BUILD_DIR/sources.txt"
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$PLATFORM" \
  -d "$BUILD_DIR/classes" @"$BUILD_DIR/sources.txt"

"$BUILD_TOOLS/d8" --lib "$PLATFORM" --min-api 26 \
  --output "$BUILD_DIR/dex" $(find "$BUILD_DIR/classes" -name '*.class')

cp "$BUILD_DIR/unsigned.apk" "$BUILD_DIR/with-dex.apk"
(cd "$BUILD_DIR/dex" && zip -q "$BUILD_DIR/with-dex.apk" classes.dex)
"$BUILD_TOOLS/zipalign" -f 4 "$BUILD_DIR/with-dex.apk" "$BUILD_DIR/aligned.apk"

if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair -keystore "$KEYSTORE" -storepass android -keypass android \
    -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Cuaca Lokasi,O=Bangsatzxx,C=ID" >/dev/null
fi

"$BUILD_TOOLS/apksigner" sign \
  --ks "$KEYSTORE" --ks-pass pass:android --key-pass pass:android \
  --out "$OUTPUT_APK" "$BUILD_DIR/aligned.apk"
"$BUILD_TOOLS/apksigner" verify --verbose "$OUTPUT_APK"
"$BUILD_TOOLS/aapt2" dump badging "$OUTPUT_APK" | head -20
ls -lh "$OUTPUT_APK"
