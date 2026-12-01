#!/bin/sh
set -u

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
MODE="${1:-final}"
FAILURES=0

fail() { echo "FAIL: $1"; FAILURES=$((FAILURES + 1)); }
ok() { echo "OK: $MODE"; exit 0; }

file() { [ -f "$ROOT/$1" ] || fail "missing file $1"; }
contains() {
  file "$1" || return 0
  grep -Fq -- "$2" "$ROOT/$1" || fail "$1 missing: $2"
}
absent() {
  file "$1" || return 0
  if grep -Fq -- "$2" "$ROOT/$1"; then fail "$1 contains forbidden: $2"; fi
}
absent_re() {
  file "$1" || return 0
  if grep -q -- "$2" "$ROOT/$1"; then fail "$1 contains forbidden regex: $2"; fi
}

case "$MODE" in
  scaffold)
    for path in \
      next-version.properties \
      android/app/src/main/AndroidManifest.xml \
      android/app/src/main/java/com/aetherix/explorer/MainActivity.java \
      android/app/src/main/res/values/strings.xml \
      android/app/src/main/res/values/colors.xml \
      android/app/src/main/res/values/themes.xml \
      android/app/src/main/res/drawable/ic_launcher_foreground.xml \
      scripts/build-apk-nogradle.sh \
      README.md \
      tools/aapt2 \
      tools/r8.jar
    do
      file "$path"
    done

    contains next-version.properties 'versionCode=2'
    contains next-version.properties 'versionName=1.1.0'
    contains android/app/src/main/AndroidManifest.xml 'package="com.aetherix.explorer"'
    contains android/app/src/main/AndroidManifest.xml 'android:versionCode="2"'
    contains android/app/src/main/AndroidManifest.xml 'android:versionName="1.1.0"'
    contains android/app/src/main/AndroidManifest.xml 'android:minSdkVersion="26"'
    contains android/app/src/main/AndroidManifest.xml 'android:targetSdkVersion="35"'
    contains android/app/src/main/AndroidManifest.xml 'android.permission.MANAGE_EXTERNAL_STORAGE'
    contains android/app/src/main/AndroidManifest.xml 'android.permission.READ_EXTERNAL_STORAGE'
    contains android/app/src/main/AndroidManifest.xml 'maxSdkVersion="32"'
    contains android/app/src/main/AndroidManifest.xml 'android.permission.WRITE_EXTERNAL_STORAGE'
    contains android/app/src/main/AndroidManifest.xml 'maxSdkVersion="29"'
    contains android/app/src/main/AndroidManifest.xml 'android:requestLegacyExternalStorage="true"'
    contains android/app/src/main/AndroidManifest.xml '.MainActivity'
    absent scripts/build-apk-nogradle.sh 'zxing'
    absent scripts/build-apk-nogradle.sh 'ServerRuntime'
    absent scripts/build-apk-nogradle.sh 'build-discovery'
    absent scripts/build-apk-nogradle.sh 'Latchkey'
    contains scripts/build-apk-nogradle.sh 'Aetherix-Explorer'
    contains scripts/build-apk-nogradle.sh 'min-api 26'
    contains scripts/build-apk-nogradle.sh '-source 8 -target 8'
    contains scripts/build-apk-nogradle.sh 'zipalign'
    contains scripts/build-apk-nogradle.sh 'apksigner'
    contains README.md 'Sojourner'
    contains README.md 'com.aetherix.explorer'
    ;;
  ui)
    file android/app/src/main/java/com/aetherix/explorer/Ui.java
    for symbol in \
      'BG' 'CARD' 'CARD_DEEP' 'BORDER' 'TEXT' 'MUTED' 'FAINT' 'TEAL' 'RED' \
      'KIND_PRIMARY' 'KIND_SECONDARY' 'KIND_DANGER' 'KIND_MUTED' \
      'static int dp(Context context, float value)' \
      'static int dp(Context context, int value)' \
      'static TextView text(Context context, CharSequence value, float size, int color, Typeface face)' \
      'static GradientDrawable card(Context context, int fill, int stroke, int radiusDp)' \
      'static Typeface sans()' \
      'static Typeface sansMedium()' \
      'static Typeface sansBold()' \
      'static Typeface mono()' \
      'static Button button(Context context, String label, int kind, int accent, boolean compact)' \
      'static ImageView icon(Context context, int iconRes, int tint, int sizeDp)' \
      'static int withAlpha(int color, int alpha)'
    do
      contains android/app/src/main/java/com/aetherix/explorer/Ui.java "$symbol"
    done
    absent_re android/app/src/main/java/com/aetherix/explorer/Ui.java '->'
    absent_re android/app/src/main/java/com/aetherix/explorer/Ui.java 'new [A-Za-z_][A-Za-z0-9_]*<>'
    absent android/app/src/main/java/com/aetherix/explorer/Ui.java 'androidx'
    absent android/app/src/main/java/com/aetherix/explorer/Ui.java 'LanProxy'
    absent android/app/src/main/java/com/aetherix/explorer/Ui.java 'BtProxy'
    absent android/app/src/main/java/com/aetherix/explorer/Ui.java 'JSONObject'
    absent android/app/src/main/java/com/aetherix/explorer/Ui.java 'JSONArray'
    absent android/app/src/main/java/com/aetherix/explorer/Ui.java 'Base64'
    absent android/app/src/main/java/com/aetherix/explorer/Ui.java 'UUID'
    ;;
  files)
    file android/app/src/main/java/com/aetherix/explorer/FilesPage.java
    contains android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'static View build(Activity activity)'
    contains android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'CHUNK = 256 * 1024'
    absent android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'LanProxy'
    absent android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'BtProxy'
    absent android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'JSONObject'
    absent android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'JSONArray'
    absent android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'Base64'
    absent android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'Json.'
    absent android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'lan-rpc'
    absent android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'bt-rpc'
    absent_re android/app/src/main/java/com/aetherix/explorer/FilesPage.java '->'
    absent_re android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'new [A-Za-z_][A-Za-z0-9_]*<>'
    for symbol in 'listEntries(' 'canOpen(' 'exists(' 'copyTree(' 'deleteLocal('; do
      contains android/app/src/main/java/com/aetherix/explorer/FilesPage.java "$symbol"
    done
    contains android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'new CharSequence[] { "Rename", "Replace", "Skip", "Cancel" }'
    contains android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'setCancelable(false)'
    contains android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'new File(path).exists()'
    contains android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'directory.listFiles() != null'
    for symbol in \
      'FileOps.isSame(from, to)' \
      'FileOps.isInside(toDir, fromDir)' \
      'FileOps.entryType(child)' \
      '"link".equals(child.type)' \
      'cannot list folder' \
      'protectedPath(' \
      '"/".equals(path())'
    do
      contains android/app/src/main/java/com/aetherix/explorer/FilesPage.java "$symbol"
    done
    file android/app/src/main/res/drawable/ic_folder.xml
    file android/app/src/main/res/drawable/ic_home.xml
    file android/app/src/main/res/drawable/ic_camera.xml
    ;;
  shell)
    file android/app/src/main/java/com/aetherix/explorer/MainActivity.java
    for symbol in \
      'REQ_STORAGE = 3107' \
      'hasAllFilesAccess()' \
      'openAllFilesSettings()' \
      'onRequestPermissionsResult(' \
      'Build.VERSION.SDK_INT >= 30' \
      'Environment.isExternalStorageManager()' \
      'Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION' \
      'Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION' \
      'Settings.ACTION_APPLICATION_DETAILS_SETTINGS' \
      'requestPermissions(' \
      'FilesPage.build(this)'
    do
      contains android/app/src/main/java/com/aetherix/explorer/MainActivity.java "$symbol"
    done
    absent_re android/app/src/main/java/com/aetherix/explorer/MainActivity.java '->'
    absent_re android/app/src/main/java/com/aetherix/explorer/MainActivity.java 'new [A-Za-z_][A-Za-z0-9_]*<>'
    ;;
  java)
    file tests/FileOpsTest.java
    file android/app/src/main/java/com/aetherix/explorer/FileOps.java
    contains android/app/src/main/java/com/aetherix/explorer/FileOps.java 'public static boolean isSame('
    contains android/app/src/main/java/com/aetherix/explorer/FileOps.java 'public static boolean isInside('
    contains android/app/src/main/java/com/aetherix/explorer/FileOps.java 'public static String entryType('
    JAVA_OUT="${TMPDIR:-/tmp}/aetherix-fileops-test"
    mkdir -p "$JAVA_OUT"
    if ! javac -d "$JAVA_OUT" \
      "$ROOT/android/app/src/main/java/com/aetherix/explorer/FileOps.java" \
      "$ROOT/android/app/src/main/java/com/aetherix/explorer/TrashIndex.java" \
      "$ROOT/tests/FileOpsTest.java" \
      "$ROOT/tests/TrashIndexTest.java" \
      "$ROOT/tests/ProviderPathTest.java" >/dev/null 2>&1; then
      fail "JVM tests failed to compile"
    elif ! java -cp "$JAVA_OUT" FileOpsTest >/dev/null 2>&1; then
      fail "FileOpsTest failed"
    elif ! java -cp "$JAVA_OUT" TrashIndexTest >/dev/null 2>&1; then
      fail "TrashIndexTest failed"
    elif ! java -cp "$JAVA_OUT" ProviderPathTest >/dev/null 2>&1; then
      fail "ProviderPathTest failed"
    fi
    ;;
  trash)
    file android/app/src/main/java/com/aetherix/explorer/TrashIndex.java
    file tests/TrashIndexTest.java
    contains android/app/src/main/java/com/aetherix/explorer/TrashIndex.java 'public static List<TrashRecord> read('
    contains android/app/src/main/java/com/aetherix/explorer/TrashIndex.java 'public static void write('
    absent android/app/src/main/java/com/aetherix/explorer/TrashIndex.java 'JSONObject'
    absent android/app/src/main/java/com/aetherix/explorer/TrashIndex.java 'JSONArray'
    for symbol in 'public static long directorySize(' 'public static boolean isAllowedContentPath('; do
      contains android/app/src/main/java/com/aetherix/explorer/FileOps.java "$symbol"
    done
    for symbol in \
      'trashRoot()' \
      'moveToTrash(' \
      'restoreSelected(' \
      'deleteForeverSelected(' \
      'emptyTrash(' \
      'loadTrashRecords(' \
      'Delete forever?' \
      'Empty Trash?' \
      'Restore' \
      'Empty Trash' \
      'index.tsv' \
      'TRASH_LIMIT = 100 * 1024 * 1024' \
      'TrashIndex.read(' \
      'TrashIndex.write(' \
      'trashIndexWritable('
    do
      contains android/app/src/main/java/com/aetherix/explorer/FilesPage.java "$symbol"
    done
    contains android/app/src/main/java/com/aetherix/explorer/TrashIndex.java 'ATOMIC_MOVE'
    ;;
  view)
    file android/app/src/main/java/com/aetherix/explorer/SojournerFileProvider.java
    contains android/app/src/main/AndroidManifest.xml 'com.aetherix.explorer.files'
    contains android/app/src/main/java/com/aetherix/explorer/SojournerFileProvider.java 'ParcelFileDescriptor'
    contains android/app/src/main/java/com/aetherix/explorer/SojournerFileProvider.java 'OpenableColumns'
    contains android/app/src/main/java/com/aetherix/explorer/SojournerFileProvider.java 'FileOps.isAllowedContentPath('
    contains android/app/src/main/java/com/aetherix/explorer/SojournerFileProvider.java 'uri.getPath()'
    absent android/app/src/main/java/com/aetherix/explorer/SojournerFileProvider.java 'Uri.decode(path)'
    contains android/app/src/main/AndroidManifest.xml 'android:exported="false"'
    for symbol in \
      'Intent.ACTION_VIEW' \
      'FLAG_GRANT_READ_URI_PERMISSION' \
      'MimeTypeMap' \
      'showHidden' \
      'sojourner_prefs' \
      'listEntries(Location location, String directoryPath, boolean includeHidden)' \
      'listEntries(source, fromDir, true)'
    do
      contains android/app/src/main/java/com/aetherix/explorer/FilesPage.java "$symbol"
    done
    ;;
  minors)
    for symbol in \
      'selectedType = null' \
      'exists(current, selected)' \
      'copyBytes' \
      'copyTotal' \
      'copyFiles' \
      'absent_re()'
    do
      if [ "$symbol" = 'absent_re()' ]; then
        contains tests/audit-port.sh 'absent_re()'
      else
        contains android/app/src/main/java/com/aetherix/explorer/FilesPage.java "$symbol"
      fi
    done
    contains tests/audit-port.sh 'grep -Fq -- "$2"'
    ;;
  v11)
    contains next-version.properties 'versionCode=2'
    contains next-version.properties 'versionName=1.1.0'
    contains android/app/src/main/AndroidManifest.xml 'android:versionCode="2"'
    contains android/app/src/main/AndroidManifest.xml 'android:versionName="1.1.0"'
    contains android/app/src/main/res/values/strings.xml 'Sojourner'
    absent android/app/src/main/res/values/strings.xml 'Wayfarer'
    contains README.md 'Sojourner'
    absent README.md 'Wayfarer'
    contains docs/MANUAL_TEST_CHECKLIST.md 'Sojourner'
    absent docs/MANUAL_TEST_CHECKLIST.md 'Wayfarer'
    absent scripts/build-apk-nogradle.sh 'Wayfarer'
    contains scripts/build-apk-nogradle.sh "--exclude='*.keystore'"
    contains scripts/build-apk-nogradle.sh 'Aetherix-Explorer-${TAG}-source.tar.gz'
    RELEASE="/sdcard/Download/Aetherix-Explorer/releases/v1.1.0+2"
    [ -f "$RELEASE/Aetherix-Explorer-v1.1.0+2.apk" ] || fail "missing v1.1 APK"
    [ -f "$RELEASE/Aetherix-Explorer-v1.1.0+2-source.tar.gz" ] || fail "missing v1.1 source archive"
    ;;
  final)
    for child in scaffold ui files shell java trash v11 view minors; do
      if ! sh "$0" "$child" >/dev/null 2>&1; then fail "child audit $child failed"; fi
    done
    file docs/MANUAL_TEST_CHECKLIST.md
    for symbol in 'API 26' 'unlistable' 'Rename' 'recursive' 'CHUNK'; do
      contains docs/MANUAL_TEST_CHECKLIST.md "$symbol"
    done
    for symbol in 'Sojourner' 'com.aetherix.explorer' 'MANAGE_EXTERNAL_STORAGE' 'v1.1.0+2'; do
      contains README.md "$symbol"
    done
    RELEASE="/sdcard/Download/Aetherix-Explorer/releases/v1.1.0+2"
    for artifact in \
      Aetherix-Explorer-v1.1.0+2.apk \
      Aetherix-Explorer-v1.1.0+2-source.tar.gz \
      INSTALL.txt \
      SHA256SUMS
    do
      [ -f "$RELEASE/$artifact" ] || fail "missing release artifact $artifact"
    done
    ;;
  *)
    fail "unknown mode $MODE (expected scaffold|ui|files|shell|final)"
    ;;
esac

[ "$FAILURES" -eq 0 ] && ok
echo "$FAILURES failure(s)"
exit 1
