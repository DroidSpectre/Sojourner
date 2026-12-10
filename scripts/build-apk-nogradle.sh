#!/bin/sh
# Gradle-free APK build for Aetherix-Explorer.
set -e
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
APP="$ROOT/android/app/src/main"
OUT="$ROOT/build/nogradle"
JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-17-openjdk-arm64}"
export PATH="$JAVA_HOME/bin:$PATH"
AAPT2="${AAPT2:-$ROOT/tools/aapt2}"
R8JAR="${R8JAR:-$ROOT/tools/r8.jar}"
ANDROID_JAR="${ANDROID_JAR:-/opt/android-sdk/platforms/android-35/android.jar}"
LIB_DIR="$ROOT/libs"
KS="${KS:-$ROOT/aetherix-explorer.keystore}"
KS_PASS="${KS_PASS:-aetherix}"  # maintainer default; set your own via env, never commit a shared password
KS_ALIAS="${KS_ALIAS:-aetherix}"

[ -x "$AAPT2" ] || chmod +x "$AAPT2" 2>/dev/null || true
[ -x "$AAPT2" ] || { echo "aapt2 not executable: $AAPT2" >&2; exit 1; }
[ -f "$R8JAR" ] || { echo "r8.jar missing: $R8JAR" >&2; exit 1; }
[ -f "$ANDROID_JAR" ] || { echo "android.jar missing: $ANDROID_JAR" >&2; exit 1; }
[ -d "$LIB_DIR" ] || { echo "libs directory missing: $LIB_DIR" >&2; exit 1; }
LIB_CP="$(find "$LIB_DIR" -name '*.jar' -print | tr '\n' ':')"
[ -n "$LIB_CP" ] || { echo "no jars found in $LIB_DIR" >&2; exit 1; }

CODE="$(grep '^versionCode=' "$ROOT/next-version.properties" | cut -d= -f2)"
NAME="$(grep '^versionName=' "$ROOT/next-version.properties" | cut -d= -f2)"
MF_CODE="$(grep -o 'android:versionCode="[0-9]*"' "$APP/AndroidManifest.xml" | head -n 1 | cut -d'"' -f2)"
MF_NAME="$(grep -o 'android:versionName="[^"]*"' "$APP/AndroidManifest.xml" | head -n 1 | cut -d'"' -f2)"
[ "$MF_CODE" = "$CODE" ] && [ "$MF_NAME" = "$NAME" ] || {
  echo "VERSION MISMATCH: manifest $MF_NAME/$MF_CODE, properties $NAME/$CODE" >&2
  exit 1
}

DEST="/sdcard/Download/Aetherix-Explorer"
if [ -d /sdcard/Download ] && [ "${OVERWRITE_RELEASE:-0}" != "1" ]; then
  mkdir -p "$DEST/releases"
  for existing in "$DEST"/releases/*; do
    [ -e "$existing" ] || continue
    base="$(basename "$existing")"
    case "$base" in
      *"+$CODE"|*"+$CODE"-r*)
        echo "REFUSING TO PUBLISH: versionCode $CODE already exists ($base)." >&2
        echo "Set OVERWRITE_RELEASE=1 to refresh a development build." >&2
        exit 1
        ;;
    esac
  done
fi

TAG="v${NAME}+${CODE}"
APK="$ROOT/build/nogradle/Aetherix-Explorer-${TAG}.apk"

rm -rf "$OUT"
mkdir -p "$OUT/res" "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "[1/6] aapt2 compile resources"
"$AAPT2" compile --dir "$APP/res" -o "$OUT/res"

echo "[2/6] aapt2 link + R.java"
"$AAPT2" link \
  -o "$OUT/base.apk" \
  -I "$ANDROID_JAR" \
  --manifest "$APP/AndroidManifest.xml" \
  --min-sdk-version 26 \
  --target-sdk-version 35 \
  --java "$OUT/gen" \
  -R "$OUT/res"/*.flat

echo "[3/6] javac"
find "$APP/java" "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
javac -source 8 -target 8 -encoding UTF-8 -Xlint:-options \
  -cp "$ANDROID_JAR:$LIB_CP" -d "$OUT/classes" @"$OUT/sources.txt"

echo "[4/6] D8 dex"
java -cp "$R8JAR" com.android.tools.r8.D8 \
  --lib "$ANDROID_JAR" --min-api 26 --output "$OUT/dex" \
  $(find "$OUT/classes" -name '*.class') $(find "$LIB_DIR" -name '*.jar')

echo "[5/6] package + keystore"
cp "$OUT/base.apk" "$OUT/unsigned.apk"
(cd "$OUT" && zip -qj unsigned.apk dex/classes.dex)
if [ ! -f "$KS" ]; then
  keytool -genkeypair -keystore "$KS" -alias "$KS_ALIAS" \
    -storepass "$KS_PASS" -keypass "$KS_PASS" \
    -keyalg RSA -keysize 2048 -validity 10950 \
    -dname "CN=Aetherix Explorer,O=Aetherix,C=US"
fi

echo "[6/6] zipalign + sign"
zipalign -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
zipalign -c 4 "$OUT/aligned.apk"
apksigner sign --ks "$KS" --ks-key-alias "$KS_ALIAS" \
  --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
  --out "$APK" "$OUT/aligned.apk"
apksigner verify --print-certs "$APK"

echo
echo "APK: $APK"
sha256sum "$APK"

SOURCE="$OUT/Aetherix-Explorer-${TAG}-source.tar.gz"
tar -czf "$SOURCE" \
  --exclude='./build' --exclude='./.superpowers' --exclude='./.git' \
  --exclude='*.apk' --exclude='*.keystore' --exclude='./tools' \
  -C "$ROOT" .
echo "Source: $SOURCE"
sha256sum "$SOURCE"

if [ -d /sdcard/Download ]; then
  RELEASE="$DEST/releases/$TAG"
  mkdir -p "$RELEASE"
  cp "$APK" "$RELEASE/"
  cp "$SOURCE" "$RELEASE/"
  cat > "$RELEASE/INSTALL.txt" <<EOF
Sojourner $TAG
===============

Version: $NAME (versionCode $CODE)

1. Tap the APK and allow install from this source if prompted.
2. Open Sojourner.
3. Tap Grant file access and allow "Allow access to manage all files" on Android 11+.
   On Android 8-10, grant the requested storage permissions instead.
4. Browse, copy, and manage files on this device.
EOF
  (cd "$RELEASE" && sha256sum "$(basename "$APK")" "$(basename "$SOURCE")" > SHA256SUMS)
  echo "published: $RELEASE"
fi
