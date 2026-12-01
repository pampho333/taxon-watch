#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-/workspace/android-tools/sdk}}"
BUILD_TOOLS="${ANDROID_BUILD_TOOLS:-35.0.0}"
TOOLS="$SDK/build-tools/$BUILD_TOOLS"
PLATFORM="$SDK/platforms/android-35/android.jar"
BUILD="build"
rm -rf "$BUILD/gen" "$BUILD/classes" "$BUILD/dex"
mkdir -p "$BUILD/gen" "$BUILD/classes" "$BUILD/dex" "$BUILD/res"
"$TOOLS/aapt2" compile --dir app/src/main/res -o "$BUILD/resources.zip"
"$TOOLS/aapt2" link -o "$BUILD/resources.apk" -I "$PLATFORM" --manifest app/src/main/AndroidManifest.xml --java "$BUILD/gen" "$BUILD/resources.zip"
find app/src/main/java "$BUILD/gen" -name '*.java' > "$BUILD/sources.txt"
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -source 8 -target 8 -bootclasspath "$PLATFORM:$TOOLS/core-lambda-stubs.jar" -d "$BUILD/classes" @"$BUILD/sources.txt"
java -m jdk.jartool/sun.tools.jar.Main cf "$BUILD/classes.jar" -C "$BUILD/classes" .
"$TOOLS/d8" --lib "$PLATFORM" --min-api 26 --output "$BUILD/dex" "$BUILD/classes.jar"
cp "$BUILD/resources.apk" "$BUILD/unsigned.apk"
(cd "$BUILD/dex" && zip -q -u ../unsigned.apk classes.dex)
"$TOOLS/zipalign" -f -p 4 "$BUILD/unsigned.apk" "$BUILD/aligned.apk"
: "${THERAWATCH_KEYSTORE:?Set THERAWATCH_KEYSTORE to your signing key}"
: "${THERAWATCH_STORE_PASSWORD:?Set THERAWATCH_STORE_PASSWORD}"
"$TOOLS/apksigner" sign --ks "$THERAWATCH_KEYSTORE" --ks-key-alias therawatch --ks-pass env:THERAWATCH_STORE_PASSWORD --key-pass env:THERAWATCH_STORE_PASSWORD --out "$BUILD/TaxonWatch-1.7.1.apk" "$BUILD/aligned.apk"
"$TOOLS/apksigner" verify --verbose "$BUILD/TaxonWatch-1.7.1.apk"
