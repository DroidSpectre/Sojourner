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

    contains next-version.properties 'versionCode=12'
    contains next-version.properties 'versionName=1.7.0'
    contains android/app/src/main/AndroidManifest.xml 'package="com.aetherix.explorer"'
    contains android/app/src/main/AndroidManifest.xml 'android:versionCode="12"'
    contains android/app/src/main/AndroidManifest.xml 'android:versionName="1.7.0"'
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
    contains android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'store.exists(path)'
    contains android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'directory.listFiles() != null'
    for symbol in \
      'FileOps.isSame(from, to)' \
      'FileOps.isInside(toDir, fromDir)' \
      'FileOps.entryType(child)' \
      '"link".equals(child.type)' \
      'cannot list folder' \
      'protectedPath(' \
      'labels.add("/")'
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
      "$ROOT/android/app/src/main/java/com/aetherix/explorer/ExplorerState.java" \
      "$ROOT/android/app/src/main/java/com/aetherix/explorer/ClipboardItem.java" \
      "$ROOT/android/app/src/main/java/com/aetherix/explorer/ClipboardStore.java" \
      "$ROOT/android/app/src/main/java/com/aetherix/explorer/ThemePalette.java" \
      "$ROOT/android/app/src/main/java/com/aetherix/explorer/AppLog.java" \
      "$ROOT/tests/FileOpsTest.java" \
      "$ROOT/tests/TrashIndexTest.java" \
      "$ROOT/tests/ProviderPathTest.java" \
      "$ROOT/tests/StateTest.java" \
      "$ROOT/tests/AppLogTest.java" \
      "$ROOT/tests/ThemePaletteTest.java" >/dev/null 2>&1; then
      fail "JVM tests failed to compile"
    elif ! java -cp "$JAVA_OUT" FileOpsTest >/dev/null 2>&1; then
      fail "FileOpsTest failed"
    elif ! java -cp "$JAVA_OUT" TrashIndexTest >/dev/null 2>&1; then
      fail "TrashIndexTest failed"
    elif ! java -cp "$JAVA_OUT" ProviderPathTest >/dev/null 2>&1; then
      fail "ProviderPathTest failed"
    elif ! java -cp "$JAVA_OUT" StateTest >/dev/null 2>&1; then
      fail "StateTest failed"
    elif ! java -cp "$JAVA_OUT" AppLogTest >/dev/null 2>&1; then
      fail "AppLogTest failed"
    elif ! java -cp "$JAVA_OUT" ThemePaletteTest >/dev/null 2>&1; then
      fail "ThemePaletteTest failed"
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
      'storeFor(selected).exists(selected)' \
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
  v12)
    contains next-version.properties 'versionCode=12'
    contains next-version.properties 'versionName=1.7.0'
    contains android/app/src/main/AndroidManifest.xml 'android:versionCode="12"'
    contains android/app/src/main/AndroidManifest.xml 'android:versionName="1.7.0"'
    for path in \
      android/app/src/main/java/com/aetherix/explorer/ExplorerState.java \
      android/app/src/main/java/com/aetherix/explorer/ClipboardStore.java \
      android/app/src/main/java/com/aetherix/explorer/ClipboardItem.java \
      android/app/src/main/java/com/aetherix/explorer/ThemePalette.java \
      android/app/src/main/java/com/aetherix/explorer/AppLog.java \
      tests/StateTest.java \
      tests/AppLogTest.java \
      tests/ThemePaletteTest.java
    do
      file "$path"
    done
    contains android/app/src/main/java/com/aetherix/explorer/AppLog.java 'public static String sanitize('
    contains android/app/src/main/java/com/aetherix/explorer/AppLog.java 'public static String format('
    contains android/app/src/main/java/com/aetherix/explorer/ThemePalette.java 'THEME_AMBER'
    for symbol in \
      'applyTheme(' \
      'ACCENT' \
      'ExplorerState.showSettings' \
      '"app", "start"' \
      'loggedStart'
    do
      if [ "$symbol" = 'applyTheme(' ] || [ "$symbol" = 'ACCENT' ]; then
        contains android/app/src/main/java/com/aetherix/explorer/Ui.java "$symbol"
      else
        contains android/app/src/main/java/com/aetherix/explorer/MainActivity.java "$symbol"
      fi
    done
    contains android/app/src/main/java/com/aetherix/explorer/MainActivity.java 'sojourner_prefs'
    absent android/app/src/main/java/com/aetherix/explorer/FilesPage.java '/storage/emulated/0/'
    for symbol in \
      'mainStoragePath(' \
      'Environment.getExternalStorageDirectory()' \
      'buildSettingsPane(' \
      'Open system permissions' \
      'Activity log' \
      'Clipboard' \
      'ClipboardStore.clear()' \
      'ClipboardStore.set(' \
      'AppLogStore.log(' \
      'ThemePalette.THEME_PURPLE' \
      'ThemePalette.THEME_AMBER'
    do
      contains android/app/src/main/java/com/aetherix/explorer/FilesPage.java "$symbol"
    done
    absent android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'hiddenButton'
    for source in /root/Aetherix-Explorer/android/app/src/main/java/com/aetherix/explorer/*.java; do
      if [ "$(basename "$source")" = 'FilesPage.java' ]; then continue; fi
      if grep -q 'ClipboardManager' "$source"; then fail "ClipboardManager found in $(basename "$source")"; fi
    done
    file android/app/src/main/java/com/aetherix/explorer/ThumbnailCache.java
    file android/app/src/main/java/com/aetherix/explorer/TileAdapter.java
    for symbol in 'GridView' 'TileAdapter' 'ThumbnailCache' 'view_mode'; do
      contains android/app/src/main/java/com/aetherix/explorer/FilesPage.java "$symbol"
    done
    contains android/app/src/main/java/com/aetherix/explorer/ThumbnailCache.java 'ThumbnailUtils'
    contains android/app/src/main/java/com/aetherix/explorer/ThumbnailCache.java 'BitmapFactory'
    contains android/app/src/main/java/com/aetherix/explorer/ThumbnailCache.java 'runOnUiThread'
    absent android/app/src/main/java/com/aetherix/explorer/FilesPage.java '/storage/emulated/0'
    for symbol in \
      'ExplorerState.currentLocationKey' \
      'ExplorerState.currentPath' \
      '"trash", "move"' \
      '"trash", "restore"' \
      '"trash", "delete_forever"' \
      '"trash", "empty"' \
      '"view", "no_app"' \
      '"clipboard", "paste"' \
      '"copy", "fail"'
    do
      contains android/app/src/main/java/com/aetherix/explorer/FilesPage.java "$symbol"
    done
    contains tests/audit-port.sh 'tests/StateTest.java'
    contains tests/audit-port.sh 'tests/AppLogTest.java'
    contains tests/audit-port.sh 'tests/ThemePaletteTest.java'
    contains android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'pending.type'
    contains android/app/src/main/java/com/aetherix/explorer/MainActivity.java 'ExplorerState.showSettings = false'
    ;;
  v122)
    contains next-version.properties 'versionCode=12'
    contains next-version.properties 'versionName=1.7.0'
    contains android/app/src/main/AndroidManifest.xml 'android:versionCode="12"'
    contains android/app/src/main/AndroidManifest.xml 'android:versionName="1.7.0"'
    for symbol in \
      'fullScroll(View.FOCUS_RIGHT)' \
      'ActivityNotFoundException' \
      'fullButton(' \
      'rowButton(' \
      'Save activity log' \
      'Share activity log' \
      'Copy activity log' \
      'ACTION_SEND' \
      'ClipData.newPlainText'
    do
      contains android/app/src/main/java/com/aetherix/explorer/FilesPage.java "$symbol"
    done
    absent android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'resolveActivity'
    for source in /root/Aetherix-Explorer/android/app/src/main/java/com/aetherix/explorer/*.java; do
      if [ "$(basename "$source")" = 'FilesPage.java' ]; then continue; fi
      if grep -q 'ClipboardManager' "$source"; then fail "ClipboardManager in $(basename "$source")"; fi
    done
    contains android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'ClipData.newPlainText("Sojourner activity log"'
    RELEASE="/sdcard/Download/Aetherix-Explorer/releases/v1.2.3+6"
    [ -f "$RELEASE/Aetherix-Explorer-v1.2.3+6.apk" ] || fail "missing v1.2.2 APK"
    [ -f "$RELEASE/Aetherix-Explorer-v1.2.3+6-source.tar.gz" ] || fail "missing v1.2.2 source"
    ;;
  v141)
    contains next-version.properties 'versionCode=12'
    contains next-version.properties 'versionName=1.7.0'
    for symbol in 'isRootTree(' 'Choose a folder inside' 'not the card root' 'SingleStreamArchive' 'deleteOnClose' 'Overwrite' 'Skip'; do
      grep -R -l -- "$symbol" /root/Aetherix-Explorer/android/app/src/main/java >/dev/null 2>&1 || fail "missing symbol $symbol"
    done
    RELEASE="/sdcard/Download/Aetherix-Explorer/releases/v1.4.1+8"
    [ -f "$RELEASE/Aetherix-Explorer-v1.4.1+8.apk" ] || fail 'missing v1.4.1 APK'
    [ -f "$RELEASE/Aetherix-Explorer-v1.4.1+8-source.tar.gz" ] || fail 'missing v1.4.1 source'
    ;;
  v14-ui)
    for symbol in 'ArchiveService.open(' 'ArchiveCreator.create(' 'Extract archive' 'Create archive' '"archive", "open"' '"archive", "extract"' '"archive", "create"'; do
      contains android/app/src/main/java/com/aetherix/explorer/FilesPage.java "$symbol"
    done
    ;;
  v14-archive)
    for symbol in 'ArchiveHandle' 'ArchiveService' 'ZipArchive' 'TarArchive' 'RarArchive' 'ArchiveCreator' 'ArchivePasswordPrompt' 'junrar'; do
      if [ "$symbol" = 'junrar' ]; then
        contains libs/LICENSES.md "$symbol"
      else
        grep -R -l -- "$symbol" /root/Aetherix-Explorer/android/app/src/main/java >/dev/null 2>&1 || fail "missing symbol $symbol"
      fi
    done
    for path in tests/ArchiveSmokeTest.java libs/zip4j-2.11.6.jar libs/commons-compress-1.28.0.jar libs/junrar-7.5.5.jar; do
      file "$path"
    done
    ;;
  v123)
    contains next-version.properties 'versionCode=12'
    contains next-version.properties 'versionName=1.7.0'
    contains android/app/src/main/AndroidManifest.xml 'android:versionCode="12"'
    contains android/app/src/main/AndroidManifest.xml 'android:versionName="1.7.0"'
    for symbol in \
      'sort_mode' \
      'setSingleChoiceItems' \
      '⇅' \
      'No Sort' \
      'Name ▲' \
      'Name ▼' \
      'Size ▲' \
      'Size ▼' \
      'Date ▲' \
      'Date ▼' \
      'Type ▲' \
      'Type ▼' \
      'sortEntries('
    do
      contains android/app/src/main/java/com/aetherix/explorer/FilesPage.java "$symbol"
    done
    absent android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'LanProxy'
    absent android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'BtProxy'
    RELEASE="/sdcard/Download/Aetherix-Explorer/releases/v1.2.3+6"
    [ -f "$RELEASE/Aetherix-Explorer-v1.2.3+6.apk" ] || fail "missing v1.2.3 APK"
    [ -f "$RELEASE/Aetherix-Explorer-v1.2.3+6-source.tar.gz" ] || fail "missing v1.2.3 source"
    ;;
  v14-data)
    contains next-version.properties 'versionCode=12'
    contains next-version.properties 'versionName=1.7.0'
    for path in libs/LICENSES.md libs/zip4j-2.11.6.jar libs/commons-compress-1.28.0.jar libs/commons-io-2.20.0.jar libs/commons-codec-1.19.0.jar libs/commons-lang3-3.18.0.jar libs/xz-1.10.jar libs/junrar-7.5.5.jar; do
      file "$path"
    done
    for symbol in 'LocalDataStore' 'toDataItems(' 'DataRegistry.backendFor('; do
      grep -R -l -- "$symbol" /root/Aetherix-Explorer/android/app/src/main/java >/dev/null 2>&1 || fail "missing symbol $symbol"
    done
    absent android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'new RandomAccessFile(selected'
    if find /root/Aetherix-Explorer -type f -name '*.so' | grep -q .; then fail 'native .so found'; fi
    ;;
  v14-select)
    for symbol in 'selectedIds' 'selectionMode' 'onLongItemClick' 'Select all' 'Archive selected' 'selectedIds.clear()'; do
      contains android/app/src/main/java/com/aetherix/explorer/FilesPage.java "$symbol"
    done
    contains android/app/src/main/java/com/aetherix/explorer/TileAdapter.java 'selectedIds'
    ;;
  v14-saf)
    for symbol in 'ACTION_OPEN_DOCUMENT_TREE' 'FLAG_GRANT_PERSISTABLE_URI_PERMISSION' 'getPersistedUriPermissions' 'saf_tree_uri' 'SafDataStore'; do
      grep -R -l -- "$symbol" /root/Aetherix-Explorer/android/app/src/main/java >/dev/null 2>&1 || fail "missing symbol $symbol"
    done
    absent android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'removableStorage()'
    grep -R -l -- 'SDCard' /root/Aetherix-Explorer/android/app/src/main/java >/dev/null 2>&1 || fail 'missing SDCard'
    ;;
  v14)
    contains next-version.properties 'versionCode=12'
    contains next-version.properties 'versionName=1.7.0'
    contains android/app/src/main/AndroidManifest.xml 'android:versionCode="12"'
    contains android/app/src/main/AndroidManifest.xml 'android:versionName="1.7.0"'
    for path in \
      libs/LICENSES.md \
      libs/zip4j-2.11.6.jar \
      libs/commons-compress-1.28.0.jar \
      libs/commons-io-2.20.0.jar \
      libs/commons-codec-1.19.0.jar \
      libs/commons-lang3-3.18.0.jar \
      libs/xz-1.10.jar \
      libs/junrar-7.5.5.jar
    do
      file "$path"
    done
    for symbol in \
      'ACTION_OPEN_DOCUMENT_TREE' \
      'DataItem' \
      'DataStore' \
      'SafDataStore' \
      'selectedIds' \
      'ArchiveHandle' \
      'ArchiveCreator'
    do
      grep -R -l -- "$symbol" /root/Aetherix-Explorer/android/app/src/main/java >/dev/null 2>&1 || fail "missing symbol $symbol"
    done
    contains libs/LICENSES.md 'junrar'
    for symbol in 'LocalDataStore' 'toDataItems(' 'DataRegistry.backendFor('; do
      grep -R -l -- "$symbol" /root/Aetherix-Explorer/android/app/src/main/java >/dev/null 2>&1 || fail "missing symbol $symbol"
    done
    absent android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'new RandomAccessFile(selected'
    if find /root/Aetherix-Explorer -type f -name '*.so' | grep -q .; then fail 'native .so found'; fi
    RELEASE="/sdcard/Download/Aetherix-Explorer/releases/v1.4.0+7"
    [ -f "$RELEASE/Aetherix-Explorer-v1.4.0+7.apk" ] || fail 'missing v1.4 APK'
    [ -f "$RELEASE/Aetherix-Explorer-v1.4.0+7-source.tar.gz" ] || fail 'missing v1.4 source'
    ;;
  v15)
    contains next-version.properties 'versionCode=12'
    contains next-version.properties 'versionName=1.7.0'
    for symbol in 'getExternalFilesDirs' 'getStorageVolumes' 'createOpenDocumentTreeIntent' 'RemovableStore'; do
      grep -R -l -- "$symbol" /root/Aetherix-Explorer/android/app/src/main/java >/dev/null 2>&1 || fail "missing symbol $symbol"
    done
    absent android/app/src/main/java/com/aetherix/explorer/FilesPage.java 'new File("/storage")'
    for source in /root/Aetherix-Explorer/android/app/src/main/java/com/aetherix/explorer/*.java; do
      if grep -Eq '/storage/[A-Za-z0-9]{4}-[A-Za-z0-9]{4}' "$source"; then
        fail "hardcoded removable volume path in $(basename "$source")"
      fi
    done
    RELEASE="/sdcard/Download/Aetherix-Explorer/releases/v1.5.0+9"
    [ -f "$RELEASE/Aetherix-Explorer-v1.5.0+9.apk" ] || fail 'missing v1.5 APK'
    [ -f "$RELEASE/Aetherix-Explorer-v1.5.0+9-source.tar.gz" ] || fail 'missing v1.5 source'
    ;;
  v151)
    contains next-version.properties 'versionCode=12'
    contains next-version.properties 'versionName=1.7.0'
    contains android/app/src/main/AndroidManifest.xml 'android:versionCode="12"'
    contains android/app/src/main/AndroidManifest.xml 'android:versionName="1.7.0"'
    grep -R -l -- 'dialogTitle(' /root/Aetherix-Explorer/android/app/src/main/java >/dev/null 2>&1 \
      || fail 'missing dialogTitle'
    RELEASE="/sdcard/Download/Aetherix-Explorer/releases/v1.5.1+10"
    [ -f "$RELEASE/Aetherix-Explorer-v1.5.1+10.apk" ] || fail 'missing v1.5.1 APK'
    [ -f "$RELEASE/Aetherix-Explorer-v1.5.1+10-source.tar.gz" ] || fail 'missing v1.5.1 source'
    ;;
  v160)
    contains next-version.properties 'versionCode=12'
    contains next-version.properties 'versionName=1.7.0'
    contains android/app/src/main/AndroidManifest.xml 'android:versionCode="12"'
    contains android/app/src/main/AndroidManifest.xml 'android:versionName="1.7.0"'
    for symbol in \
      'current = location.copy();' \
      'current.path = location.defaultPath;' \
      'railWidthDp' \
      '0, Ui.dp(activity, 36), 1f)'
    do
      contains android/app/src/main/java/com/aetherix/explorer/FilesPage.java "$symbol"
    done
    if ! python3 - "$ROOT/android/app/src/main/java/com/aetherix/explorer/FilesPage.java" <<'PY'
import sys

source = open(sys.argv[1], encoding='utf-8').read()
body = source.split('private void loadLocations()', 1)[1].split('private String mainStoragePath()', 1)[0]
markers = ['"main"', '"downloads"', '"images"', '"trash"', '"sdcard"', '"settings"']
positions = [body.find(marker) for marker in markers]
if any(p < 0 for p in positions) or positions != sorted(positions):
    print('rail order:', positions)
    sys.exit(1)
PY
    then fail 'rail order is not main, downloads, images, trash, removable, settings'; fi
    RELEASE="/sdcard/Download/Aetherix-Explorer/releases/v1.6.0+11"
    [ -f "$RELEASE/Aetherix-Explorer-v1.6.0+11.apk" ] || fail 'missing v1.6.0 APK'
    [ -f "$RELEASE/Aetherix-Explorer-v1.6.0+11-source.tar.gz" ] || fail 'missing v1.6.0 source'
    ;;
  v170)
    contains next-version.properties 'versionCode=12'
    contains next-version.properties 'versionName=1.7.0'
    contains android/app/src/main/AndroidManifest.xml 'android:versionCode="12"'
    contains android/app/src/main/AndroidManifest.xml 'android:versionName="1.7.0"'
    for symbol in \
      'private String deviceTrashRoot()' \
      'private void collectDeviceTrash(' \
      'isDeviceTrashEntry(' \
      'Device trash is read-only' \
      'Sojourner Trash only; device trash is read-only.'
    do
      contains android/app/src/main/java/com/aetherix/explorer/FilesPage.java "$symbol"
    done
    RELEASE="/sdcard/Download/Aetherix-Explorer/releases/v1.7.0+12"
    [ -f "$RELEASE/Aetherix-Explorer-v1.7.0+12.apk" ] || fail 'missing v1.7.0 APK'
    [ -f "$RELEASE/Aetherix-Explorer-v1.7.0+12-source.tar.gz" ] || fail 'missing v1.7.0 source'
    ;;
  dialogs)
    if ! python3 - "$ROOT/android/app/src/main/java/com/aetherix/explorer/FilesPage.java" <<'PY'
import sys

source = open(sys.argv[1], encoding='utf-8').read()
bad = 0
for part in source.split('new AlertDialog.Builder(')[1:]:
    block = part.split('.show();', 1)[0].split('.create();', 1)[0]
    if 'setMessage(' in block and ('setItems(' in block or 'setSingleChoiceItems(' in block):
        bad += 1
if bad:
    print('dialogs combining setMessage with items: %d' % bad)
    sys.exit(1)
PY
    then fail 'dialog mixes setMessage with setItems'; fi
    ;;
  final)
    for child in scaffold ui files shell java trash view minors v12 v122 v123 v14 v141 v15 v151 v160 v170 dialogs; do
      if ! sh "$0" "$child" >/dev/null 2>&1; then fail "child audit $child failed"; fi
    done
    file docs/MANUAL_TEST_CHECKLIST.md
    for symbol in 'API 26' 'unlistable' 'Rename' 'recursive' 'CHUNK' 'Theme' 'Grid' 'Activity log'; do
      contains docs/MANUAL_TEST_CHECKLIST.md "$symbol"
    done
    for source in /root/Aetherix-Explorer/android/app/src/main/java/com/aetherix/explorer/*.java; do
      if [ "$(basename "$source")" = 'FilesPage.java' ]; then continue; fi
      if grep -q 'ClipboardManager' "$source"; then fail "ClipboardManager in $(basename "$source")"; fi
    done
    for path in README.md CHANGELOG.md VERSIONS.md; do
      contains "$path" '1.7.0+12'
    done
    for symbol in 'Sojourner' 'com.aetherix.explorer' 'MANAGE_EXTERNAL_STORAGE' 'v1.7.0+12'; do
      contains README.md "$symbol"
    done
    RELEASE="/sdcard/Download/Aetherix-Explorer/releases/v1.7.0+12"
    for artifact in \
      Aetherix-Explorer-v1.7.0+12.apk \
      Aetherix-Explorer-v1.7.0+12-source.tar.gz \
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
