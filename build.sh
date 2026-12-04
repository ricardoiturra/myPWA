#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

sdk="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
platform="${ANDROID_PLATFORM_JAR:-$sdk/platforms/android-35/android.jar}"
tools="${ANDROID_BUILD_TOOLS:-$sdk/build-tools/35.0.1}"
java_bin="${JAVA_HOME:?Define JAVA_HOME con un JDK 17}/bin"
export PATH="$java_bin:$PATH"

work="$(mktemp -d)"
trap 'find "$work" -depth -delete' EXIT
mkdir "$work/classes" "$work/dex"

javac --release 8 -cp "$platform" -d "$work/classes" src/cl/riturralab/index/*.java
"$tools/d8" --min-api 23 --lib "$platform" --output "$work/dex" "$work"/classes/cl/riturralab/index/*.class

"$tools/aapt2" compile --dir res -o "$work/resources.zip"
"$tools/aapt2" link -I "$platform" --manifest AndroidManifest.xml \
    -o "$work/unsigned.apk" "$work/resources.zip"
zip -qj "$work/unsigned.apk" "$work/dex/classes.dex"
"$tools/zipalign" -f 4 "$work/unsigned.apk" "$work/aligned.apk"

keystore="${RITURRA_INDEX_DEBUG_KEYSTORE:-$HOME/.android/debug.keystore}"
if [ ! -f "$keystore" ]; then
    mkdir -p "$(dirname "$keystore")"
    keytool -genkeypair -keystore "$keystore" -storepass android -keypass android \
        -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
        -dname "CN=Android Debug,O=Android,C=US"
fi
"$tools/apksigner" sign --ks "$keystore" --ks-key-alias androiddebugkey \
    --ks-pass pass:android --key-pass pass:android --out "$work/My-Index.apk" "$work/aligned.apk"
"$tools/apksigner" verify --verbose "$work/My-Index.apk"
mv "$work/My-Index.apk" My-Index.apk
