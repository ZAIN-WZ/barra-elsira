#!/usr/bin/env bash
set -e
BT="${ANDROID_SDK:-/mnt/Data/android-sdk}/build-tools/35.0.0"
AJ="${ANDROID_SDK:-/mnt/Data/android-sdk}/platforms/android-35/android.jar"
cd "$(dirname "$0")"
KS="${BARRA_KS:-.keystore/barra.jks}"
: "${BARRA_KS_PASS:?set BARRA_KS_PASS to your keystore password}"
: "${BARRA_KEY_PASS:?set BARRA_KEY_PASS to your key password}"
VERSION_CODE="${VERSION_CODE:-1}"
VERSION_NAME="${VERSION_NAME:-1.0}"
OUT="${OUT:-dist/barra-elsira.apk}"
rm -rf build/res.zip build/base.apk build/classes build/dex build/app.apk build/aligned.apk
mkdir -p build/classes build/dex
$BT/aapt2 compile --dir res -o build/res.zip
$BT/aapt2 link -o build/base.apk -I "$AJ" --manifest AndroidManifest.xml -R build/res.zip \
  -A assets --java gen --min-sdk-version 26 --target-sdk-version 35 \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" --auto-add-overlay
find src gen -name '*.java' > build/sources.txt
javac --release 17 -encoding UTF-8 -cp "$AJ" -d build/classes @build/sources.txt
find build/classes -name '*.class' > build/classes.txt
$BT/d8 --release --lib "$AJ" --min-api 26 --output build/dex $(cat build/classes.txt)
cp build/base.apk build/app.apk
(cd build/dex && zip -q -j ../app.apk classes.dex)
$BT/zipalign -f -p 4 build/app.apk build/aligned.apk
mkdir -p .keystore
[ -f "$KS" ] || keytool -genkeypair -keystore "$KS" -alias barra -keyalg RSA -keysize 2048 \
  -validity 10000 -storepass "$BARRA_KS_PASS" -keypass "$BARRA_KEY_PASS" \
  -dname "CN=Barra ElSira, O=Barra ElSira, C=PS" >/dev/null 2>&1
$BT/apksigner sign --ks "$KS" --ks-pass pass:"$BARRA_KS_PASS" --key-pass pass:"$BARRA_KEY_PASS" \
  --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
  --out "$OUT" build/aligned.apk
echo "APK: $OUT ($(du -h "$OUT" | cut -f1))"
