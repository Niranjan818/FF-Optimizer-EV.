#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
export JAVA_HOME="$PWD/toolchain/jdk"
export PATH="$JAVA_HOME/bin:$PATH"
BT="$PWD/toolchain/sdk/build-tools/34.0.0"
AJAR="$PWD/toolchain/sdk/platforms/android-34/android.jar"
rm -rf build && mkdir -p build/classes build/dex build/compiled

"$BT/aapt2" compile --dir res -o build/compiled
"$BT/aapt2" link -o build/base.apk -I "$AJAR" --manifest AndroidManifest.xml build/compiled/*.flat

javac -encoding UTF-8 -source 8 -target 8 -classpath "$AJAR" -d build/classes \
  src/com/ev/ffoptimizer/*.java

"$BT/d8" --lib "$AJAR" --min-api 24 --output build/dex \
  $(find build/classes -name '*.class')

cp build/base.apk build/unsigned.apk
(cd build/dex && zip -q ../unsigned.apk classes.dex)
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk

if [ ! -f debug.keystore ]; then
  keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
    -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=FF Optimizer EV, O=EV, C=IN" >/dev/null 2>&1
fi

"$BT/apksigner" sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android \
  --out FF-Optimizer-EV.apk build/aligned.apk

mkdir -p ~/workspace/your_files
cp FF-Optimizer-EV.apk ~/workspace/your_files/FF-Optimizer-EV.apk
echo "BUILD OK"
