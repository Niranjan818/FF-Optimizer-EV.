#!/usr/bin/env bash
# Heaven Society Free Fire Booster — manual Android SDK build (no Gradle).
#
# Toolchain layout (either set the env vars, or use ./toolchain):
#   JAVA_HOME        JDK 17+        (default: ./toolchain/jdk if present)
#   ANDROID_SDK_ROOT Android SDK    (default: ./toolchain/sdk if present;
#                                    ANDROID_HOME is also honoured)
#   BUILD_TOOLS_VERSION  default 34.0.0
#   ANDROID_PLATFORM     default 34
#
# Signing:
#   Default is a local DEBUG keystore (debug.keystore, gitignored) for
#   personal testing only. For a release build, set:
#     KEYSTORE=/path/to/release.keystore KEY_ALIAS=your-alias \
#     KEYSTORE_PASSWORD=... KEY_PASSWORD=... ./build.sh
#   Never commit a keystore or its passwords.
#
# Output: ${OUTPUT_APK:-./Heaven-Society-FF.apk}
set -euo pipefail
cd "$(dirname "$0")"
ROOT="$PWD"

if [ -z "${JAVA_HOME:-}" ] && [ -x "$ROOT/toolchain/jdk/bin/javac" ]; then
  JAVA_HOME="$ROOT/toolchain/jdk"
fi
if [ -n "${JAVA_HOME:-}" ]; then
  # d8/apksigner wrappers look for `java` on PATH, not only JAVA_HOME.
  export PATH="$JAVA_HOME/bin:$PATH"
fi
if [ -z "${ANDROID_SDK_ROOT:-}" ]; then
  ANDROID_SDK_ROOT="${ANDROID_HOME:-$ROOT/toolchain/sdk}"
fi
BUILD_TOOLS_VERSION="${BUILD_TOOLS_VERSION:-34.0.0}"
ANDROID_PLATFORM="${ANDROID_PLATFORM:-34}"
BT="$ANDROID_SDK_ROOT/build-tools/$BUILD_TOOLS_VERSION"
AJAR="$ANDROID_SDK_ROOT/platforms/android-$ANDROID_PLATFORM/android.jar"
OUTPUT_APK="${OUTPUT_APK:-$ROOT/Heaven-Society-FF.apk}"

missing=0
for tool in "$BT/aapt2" "$BT/d8" "$BT/zipalign" "$BT/apksigner" "$AJAR"; do
  if [ ! -e "$tool" ]; then
    echo "Missing: $tool" >&2
    missing=1
  fi
done
if [ -n "${JAVA_HOME:-}" ]; then
  JAVAC="$JAVA_HOME/bin/javac"
  KEYTOOL="$JAVA_HOME/bin/keytool"
else
  JAVAC="$(command -v javac || true)"
  KEYTOOL="$(command -v keytool || true)"
fi
for tool in "$JAVAC" "$KEYTOOL"; do
  if [ -z "$tool" ] || [ ! -x "$tool" ]; then
    echo "Missing JDK tool: ${tool:-javac/keytool} (install JDK 17+ or set JAVA_HOME)" >&2
    missing=1
  fi
done
if [ "$missing" -ne 0 ]; then
  cat >&2 <<'EOF'

Toolchain not found. Install JDK 17+ and the Android SDK command-line tools,
then install the SDK packages, for example:

  sdkmanager "platforms;android-34" "build-tools;34.0.0"

and either set JAVA_HOME + ANDROID_SDK_ROOT, or place them at:
  ./toolchain/jdk   (JDK, with bin/javac)
  ./toolchain/sdk   (Android SDK, with platforms/ and build-tools/)

See README.md for details.
EOF
  exit 1
fi

# Only ever remove our own build directory inside this repo.
case "$ROOT/build" in
  "$ROOT"/build) rm -rf "$ROOT/build" ;;
  *) echo "Refusing to clean unexpected build path" >&2; exit 1 ;;
esac
mkdir -p build/classes build/dex build/compiled

"$BT/aapt2" compile --dir res -o build/compiled
"$BT/aapt2" link -o build/base.apk -I "$AJAR" \
  --manifest AndroidManifest.xml build/compiled/*.flat

"$JAVAC" -encoding UTF-8 -source 8 -target 8 -classpath "$AJAR" \
  -d build/classes src/com/ev/ffoptimizer/*.java

# shellcheck disable=SC2046
"$BT/d8" --lib "$AJAR" --min-api 24 --output build/dex \
  $(find build/classes -name '*.class' | sort)

cp build/base.apk build/unsigned.apk
(cd build/dex && zip -q ../unsigned.apk classes.dex)
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk

if [ -n "${KEYSTORE:-}" ]; then
  : "${KEY_ALIAS:?Set KEY_ALIAS for release signing}"
  : "${KEYSTORE_PASSWORD:?Set KEYSTORE_PASSWORD for release signing}"
  : "${KEY_PASSWORD:?Set KEY_PASSWORD for release signing}"
  "$BT/apksigner" sign --ks "$KEYSTORE" --ks-key-alias "$KEY_ALIAS" \
    --ks-pass env:KEYSTORE_PASSWORD --key-pass env:KEY_PASSWORD \
    --out "$OUTPUT_APK" build/aligned.apk
  SIGNING="release keystore ($KEYSTORE)"
else
  if [ ! -f debug.keystore ]; then
    "$KEYTOOL" -genkeypair -keystore debug.keystore \
      -storepass android -keypass android \
      -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
      -dname "CN=Heaven Society Debug, O=EV, C=IN" >/dev/null 2>&1
  fi
  "$BT/apksigner" sign --ks debug.keystore --ks-pass pass:android \
    --key-pass pass:android --out "$OUTPUT_APK" build/aligned.apk
  SIGNING="DEBUG keystore (personal testing only, do not distribute)"
fi

"$BT/apksigner" verify "$OUTPUT_APK"
echo "BUILD OK"
echo "APK: $OUTPUT_APK"
echo "Signing: $SIGNING"
