#!/usr/bin/env bash
# Manual APK pipeline: aapt2 + javac + d8 + zipalign + apksigner (no Gradle).
# Usage: ./build.sh [output.apk]   (default: ~/workspace/your_files/my-workouts.apk)
set -euo pipefail

APP_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
TOOLCHAIN="${ANDROID_TOOLCHAIN:-$HOME/workspace/android-toolchain}"
export JAVA_HOME="$TOOLCHAIN/jdk-17"
export ANDROID_HOME="$TOOLCHAIN/android-sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/build-tools/35.0.0:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
# RAM on this machine is tight; keep every JVM small.
export _JAVA_OPTIONS="-Xmx512m"

BUILD_TOOLS="$ANDROID_HOME/build-tools/35.0.0"
ANDROID_JAR="$ANDROID_HOME/platforms/android-35/android.jar"
KEYSTORE="$TOOLCHAIN/keystore/debug.keystore"
OUT="${1:-$HOME/workspace/your_files/my-workouts.apk}"
BUILD="$APP_DIR/build"

mkdir -p "$BUILD/gen" "$BUILD/classes" "$BUILD/dex" "$(dirname "$OUT")" "$(dirname "$KEYSTORE")"

# Debug keystore: generated once, reused forever so updates install over the old APK.
if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair -v \
    -keystore "$KEYSTORE" -storepass android -keypass android \
    -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US"
fi

rm -rf "$BUILD/gen" "$BUILD/classes" "$BUILD/dex"
mkdir -p "$BUILD/gen" "$BUILD/classes" "$BUILD/dex"

# 1. Compile resources
"$BUILD_TOOLS/aapt2" compile --dir "$APP_DIR/res" -o "$BUILD/res.zip"

# 2. Link resources + manifest, generate R.java
"$BUILD_TOOLS/aapt2" link \
  -o "$BUILD/unsigned.apk" \
  -I "$ANDROID_JAR" \
  --manifest "$APP_DIR/AndroidManifest.xml" \
  -A "$APP_DIR/assets" \
  --java "$BUILD/gen" \
  "$BUILD/res.zip"

# 3. Compile Java (source/target 8 against android.jar; no lambdas/desugaring needed)
find "$BUILD/gen" "$APP_DIR/src" -name '*.java' > "$BUILD/sources.txt"
javac -encoding UTF-8 -source 8 -target 8 \
  -bootclasspath "$ANDROID_JAR" \
  -classpath "$ANDROID_JAR" \
  -d "$BUILD/classes" \
  @"$BUILD/sources.txt"

# 4. Dex
"$BUILD_TOOLS/d8" --lib "$ANDROID_JAR" --min-api 26 \
  --output "$BUILD/dex" \
  $(find "$BUILD/classes" -name '*.class')

# 5. Add classes.dex to the APK, align, sign
zip -q -j "$BUILD/unsigned.apk" "$BUILD/dex/classes.dex"
"$BUILD_TOOLS/zipalign" -f -p 4 "$BUILD/unsigned.apk" "$BUILD/aligned.apk"
"$BUILD_TOOLS/apksigner" sign \
  --ks "$KEYSTORE" --ks-pass pass:android --key-pass pass:android \
  --ks-key-alias androiddebugkey \
  --out "$OUT" "$BUILD/aligned.apk"

# 6. Verify
"$BUILD_TOOLS/apksigner" verify --verbose "$OUT"
"$BUILD_TOOLS/aapt2" dump badging "$OUT"
ls -lh "$OUT"
echo "APK built: $OUT"
