# Aetherix-Explorer v1 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build Wayfarer, a standalone local-only Android file explorer, by porting LatchKey's stable `FilesPage` UI and removing all remote/proxy dependencies.

**Architecture:** Direct port into a new package `com.aetherix.explorer`. The app has one `MainActivity` that gates on storage access and hosts `FilesPage.build(this)`. A small `Ui` class supplies the theme kit. Reuse the no-Gradle aapt2/javac/D8/apksigner pipeline without LatchKey's server, discovery, zxing, LAN, or Bluetooth pieces.

**Tech Stack:** Android SDK 35, minSdk 26, Java 7-style source compiled with `javac -source 8 -target 8`, framework widgets only, aapt2 + D8 + zipalign + apksigner, shell-based audit script.

**Spec:** `/root/Aetherix-Explorer/docs/superpowers/specs/2026-12-01-aetherix-explorer-v1-design.md`

## Global Constraints

- Project root: `/root/Aetherix-Explorer`.
- Package: `com.aetherix.explorer`.
- App title: `Wayfarer`.
- Version: `versionCode=1`, `versionName=1.0.0`.
- No lambda expressions and no diamond operators in any Java source.
- No AndroidX, Material, third-party runtime libraries, LAN, Bluetooth, TLS, pairing, HTTP server, notifications, or foreground service.
- Android: `minSdkVersion=26`, `targetSdkVersion=35`, `android:requestLegacyExternalStorage="true"`.
- Permissions: `MANAGE_EXTERNAL_STORAGE`; `READ_EXTERNAL_STORAGE` with `maxSdkVersion=32`; `WRITE_EXTERNAL_STORAGE` with `maxSdkVersion=29`.
- API 30+ access check: `Environment.isExternalStorageManager()`; settings action `Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION` with package fallback to `Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION`.
- API 26–29 access check: `WRITE_EXTERNAL_STORAGE` granted; request `READ_EXTERNAL_STORAGE` and `WRITE_EXTERNAL_STORAGE` at runtime with request code `3107`.
- Build publishes to `/sdcard/Download/Aetherix-Explorer/releases/v1.0.0+1/`.
- Use a dedicated debug keystore `aetherix-explorer.keystore`, alias `aetherix`, password `aetherix`; it is not a Play release key.
- Do not commit. The project is not expected to be a git repo; leave all changes on disk.

## Review Focus

- API 26–29 storage fallback: on old devices the app must request legacy storage permissions instead of calling API 30+ methods; pinned by Task 4 `shell` audit and Task 5 manual checklist.
- Unlistable local folder: a breadcrumb whose `File.listFiles()` is `null` must render red and be disabled; pinned by Task 3 `files` audit and Task 5 manual checklist.
- Paste conflict: existing destination must present `Rename / Replace / Skip / Cancel` with no default destructive action; pinned by Task 3 `files` audit and Task 5 manual checklist.
- Recursive folder operations: nested folders must copy and delete recursively without following symlinks into other trees; pinned by Task 3 `files` audit and Task 5 manual checklist.
- Chunked local copy progress: large file copies must use `CHUNK = 256 * 1024` and report progress; pinned by Task 3 `files` audit and Task 5 manual checklist.

---

### Task 1: Scaffold the standalone project and build pipeline

**Files:**
- Create: `/root/Aetherix-Explorer/tests/audit-port.sh`
- Create: `/root/Aetherix-Explorer/next-version.properties`
- Create: `/root/Aetherix-Explorer/android/app/src/main/AndroidManifest.xml`
- Create: `/root/Aetherix-Explorer/android/app/src/main/java/com/aetherix/explorer/MainActivity.java`
- Create: `/root/Aetherix-Explorer/android/app/src/main/res/values/strings.xml`
- Create: `/root/Aetherix-Explorer/android/app/src/main/res/values/colors.xml`
- Create: `/root/Aetherix-Explorer/android/app/src/main/res/values/themes.xml`
- Create: `/root/Aetherix-Explorer/android/app/src/main/res/drawable/ic_launcher_foreground.xml`
- Create: `/root/Aetherix-Explorer/scripts/build-apk-nogradle.sh`
- Create: `/root/Aetherix-Explorer/README.md` stub
- Create: `/root/Aetherix-Explorer/tools/` by copying `aapt2` and `r8.jar` from `/root/Latchkey/tools/`

**Interfaces:**
- Consumes: nothing.
- Produces:
  - `bash /root/Aetherix-Explorer/scripts/build-apk-nogradle.sh` builds `/root/Aetherix-Explorer/build/nogradle/Aetherix-Explorer-v1.0.0+1.apk`.
  - `bash /root/Aetherix-Explorer/tests/audit-port.sh scaffold` exits 0 only when the scaffold exists and matches package/version/manifest/build rules.
  - `com.aetherix.explorer.MainActivity` exists as a minimal launcher Activity showing a `Wayfarer` placeholder `TextView`.

- [ ] **Step 1: Write the failing scaffold audit**

Create `tests/audit-port.sh` with a POSIX shell script that:
  - accepts one argument: `scaffold`, `ui`, `files`, `shell`, or `final`;
  - defaults to `final` when no argument is given;
  - accumulates failures and exits non-zero if any check fails;
  - prints one clear `FAIL: ...` line per failed check and `OK: <mode>` on success.

For mode `scaffold`, assert all of the following:
  - files listed in the Files block exist;
  - `next-version.properties` contains exactly `versionCode=1` and `versionName=1.0.0`;
  - manifest contains `package="com.aetherix.explorer"`,
    `android:versionCode="1"`, `android:versionName="1.0.0"`,
    `android:minSdkVersion="26"`, `android:targetSdkVersion="35"`;
  - manifest contains `MANAGE_EXTERNAL_STORAGE`, `READ_EXTERNAL_STORAGE` with
    `maxSdkVersion="32"`, `WRITE_EXTERNAL_STORAGE` with `maxSdkVersion="29"`,
    `android:requestLegacyExternalStorage="true"`, and `.MainActivity`;
  - build script contains no `zxing`, `ServerRuntime`, `build-discovery`, or `Latchkey`;
  - build script contains `Aetherix-Explorer`, `min-api 26`, `-source 8 -target 8`,
    `zipalign`, and `apksigner`;
  - README contains `Wayfarer` and `com.aetherix.explorer`.

- [ ] **Step 2: Run the scaffold audit to verify it fails**

Run: `bash /root/Aetherix-Explorer/tests/audit-port.sh scaffold`
Expected: FAIL because no files exist yet.

- [ ] **Step 3: Implement the scaffold**

Create the files from the Files block. The build script must:
  - use `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-arm64` by default;
  - use `/root/Aetherix-Explorer/tools/aapt2`, `/root/Aetherix-Explorer/tools/r8.jar`, and `/opt/android-sdk/platforms/android-35/android.jar`;
  - validate that manifest and `next-version.properties` versions agree;
  - compile resources with `aapt2 compile --dir "$APP/res"`;
  - link with `aapt2 link --min-sdk-version 26 --target-sdk-version 35 --java "$OUT/gen"`;
  - compile Java with `javac -source 8 -target 8 -encoding UTF-8 -Xlint:-options -cp "$ANDROID_JAR"`;
  - dex with D8 `--min-api 26`;
  - create/use `aetherix-explorer.keystore` with alias/password `aetherix`;
  - zipalign and apksign to the exact APK path above;
  - write source archive and `SHA256SUMS`;
  - publish APK, source archive, `INSTALL.txt`, and `SHA256SUMS` to
    `/sdcard/Download/Aetherix-Explorer/releases/v1.0.0+1/`.

`MainActivity` must extend `android.app.Activity`, create a `TextView` with text
`Wayfarer`, and pass it to `setContentView(View)` using explicit generic-free
Java code.

- [ ] **Step 4: Verify scaffold audit and first build**

Run: `bash /root/Aetherix-Explorer/tests/audit-port.sh scaffold && bash /root/Aetherix-Explorer/scripts/build-apk-nogradle.sh`
Expected: audit prints `OK: scaffold`; build prints the exact APK path and a SHA-256 line.

- [ ] **Step 5: Verify APK identity**

Run: `/opt/android-sdk/build-tools/36.0.0/aapt2 dump badging /root/Aetherix-Explorer/build/nogradle/Aetherix-Explorer-v1.0.0+1.apk | rg 'package:'`
Expected: `package: name='com.aetherix.explorer' versionCode='1' versionName='1.0.0'`.

### Task 2: Port the minimal Ui theme kit

**Files:**
- Create: `/root/Aetherix-Explorer/android/app/src/main/java/com/aetherix/explorer/Ui.java`
- Modify: `/root/Aetherix-Explorer/tests/audit-port.sh`

**Interfaces:**
- Consumes: scaffold build script and package from Task 1.
- Produces:
  - `static final int` constants `BG`, `CARD`, `CARD_DEEP`, `BORDER`, `TEXT`, `MUTED`, `FAINT`, `TEAL`, `RED`.
  - `static final int` constants `KIND_PRIMARY`, `KIND_SECONDARY`, `KIND_DANGER`, `KIND_MUTED`.
  - `static int dp(Context context, float value)` and `static int dp(Context context, int value)`.
  - `static TextView text(Context context, CharSequence value, float size, int color, Typeface face)`.
  - `static GradientDrawable card(Context context, int fill, int stroke, int radiusDp)`.
  - `static Typeface sans()`, `sansMedium()`, `sansBold()`, `mono()`.
  - `static Button button(Context context, String label, int kind, int accent, boolean compact)`.
  - `static ImageView icon(Context context, int iconRes, int tint, int sizeDp)`.
  - `static int withAlpha(int color, int alpha)`.

- [ ] **Step 1: Add and run the failing ui audit mode**

Add mode `ui` to `tests/audit-port.sh`. It must assert:
  - `Ui.java` exists;
  - it defines every constant and method in the Interfaces block;
  - it contains no `->` and no `new [A-Za-z_][A-Za-z0-9_]*<>`;
  - it contains no `androidx`, `LanProxy`, `BtProxy`, `JSONObject`, `JSONArray`, `Base64`, or `UUID`.

Run: `bash /root/Aetherix-Explorer/tests/audit-port.sh ui`
Expected: FAIL because `Ui.java` does not exist.

- [ ] **Step 2: Implement Ui.java**

Copy only the used parts of `/root/Latchkey/android/app/src/main/java/io/latchkey/bridge/Ui.java` into the new package:
  - constants and methods listed in Interfaces;
  - button styling with `KIND_MUTED` using `FAINT` foreground, `KIND_SECONDARY` using accent foreground/stroke, `KIND_PRIMARY` using accent fill with dark foreground, and `KIND_DANGER` using `RED`;
  - `RippleDrawable` background with `ColorStateList` as in LatchKey;
  - no unused helpers such as `pill`, `divider`, `space`, `margins`, `iconBox`, `gradient`, or `circle`.

- [ ] **Step 3: Verify ui audit and build**

Run: `bash /root/Aetherix-Explorer/tests/audit-port.sh ui && bash /root/Aetherix-Explorer/scripts/build-apk-nogradle.sh`
Expected: audit prints `OK: ui`; build succeeds with the same APK path.

### Task 3: Port FilesPage as a local-only explorer

**Files:**
- Create: `/root/Aetherix-Explorer/android/app/src/main/java/com/aetherix/explorer/FilesPage.java`
- Copy: `ic_folder.xml`, `ic_home.xml`, `ic_camera.xml` from `/root/Latchkey/android/app/src/main/res/drawable/` to `/root/Aetherix-Explorer/android/app/src/main/res/drawable/`
- Modify: `/root/Aetherix-Explorer/tests/audit-port.sh`

**Interfaces:**
- Consumes: `Ui` constants/methods from Task 2 and drawables `ic_folder`, `ic_home`, `ic_camera`.
- Produces:
  - `static View build(Activity activity)`, returning a full-height explorer view.
  - Local-only methods needed by the behavior: `loadLocations()`, `listEntries(Location, String)`, `canOpen(Location, String)`, `exists(Location, String)`, `copyTree(Location, String, Location, String)`, `deleteLocal(File)`.
  - `private static final class Location` with `key()`.

- [ ] **Step 1: Add and run the failing files audit mode**

Add mode `files` to `tests/audit-port.sh`. It must assert:
  - `FilesPage.java` exists and declares `static View build(Activity activity)`;
  - it contains `CHUNK = 256 * 1024`;
  - it contains no `LanProxy`, `BtProxy`, `JSONObject`, `JSONArray`, `Base64`, `UUID`, `Json.`, `lan-rpc`, or `bt-rpc`;
  - it contains no `->` and no `new [A-Za-z_][A-Za-z0-9_]*<>`;
  - it contains `listEntries(`, `canOpen(`, `exists(`, `copyTree(`, and `deleteLocal(`;
  - it contains the exact string `new CharSequence[] { "Rename", "Replace", "Skip", "Cancel" }`;
  - it contains `setCancelable(false)` at least once for delete confirmation;
  - it contains `new File(path).exists()` and `directory.listFiles() != null`;
  - the three copied drawables exist.

Run: `bash /root/Aetherix-Explorer/tests/audit-port.sh files`
Expected: FAIL because `FilesPage.java` and drawables do not exist.

- [ ] **Step 2: Implement local-only FilesPage**

Port `/root/Latchkey/android/app/src/main/java/io/latchkey/bridge/FilesPage.java` into the new package with these exact changes:
  - keep the full-height horizontal root, rail `ScrollView`, weighted file `ListView`, two action rows, history/forward stacks, breadcrumbs, selection, double-tap, `Open`, progress dialog, rename/replace/skip/cancel conflict dialog, and delete confirmation;
  - remove `LanProxy`, `BtProxy`, JSON, Base64, UUID, and every remote branch;
  - `loadLocations()` adds only `SDCARD` if a readable `/storage/*` entry exists excluding `emulated` and `self`, plus `MainStorage` at `/`, `Downloads` under `Environment.getExternalStorageDirectory()`, `Images` at `DCIM`, and `Recycle Bin` from the existing `.Trash` candidate probe;
  - `listEntries`, `canOpen`, `exists`, `sizeOf`, `readChunk`, `writeChunk`, `ensureDirectory`, and `deleteSelected` operate only on local `File` / `RandomAccessFile`;
  - keep `Location.key()` as `type + ":" + id` so history remains stable;
  - keep `EntryAdapter` using `Ui.icon`, `Ui.text`, `formatSize`, and `Ui.card`;
  - use `android.R.drawable.ic_menu_delete` and `android.R.drawable.ic_menu_save` exactly as the source does.

Do not add search, sorting, preview, undo, cloud, or remote features.

- [ ] **Step 3: Verify files audit and build**

Run: `bash /root/Aetherix-Explorer/tests/audit-port.sh files && bash /root/Aetherix-Explorer/scripts/build-apk-nogradle.sh`
Expected: audit prints `OK: files`; build succeeds.

### Task 4: Wire the permission gate and explorer host

**Files:**
- Modify: `/root/Aetherix-Explorer/android/app/src/main/java/com/aetherix/explorer/MainActivity.java`
- Modify: `/root/Aetherix-Explorer/tests/audit-port.sh`

**Interfaces:**
- Consumes: `FilesPage.build(Activity activity) -> View` from Task 3.
- Produces:
  - `private static final int REQ_STORAGE = 3107`.
  - `private boolean hasAllFilesAccess()`.
  - `private void openAllFilesSettings()`.
  - `private void showExplorer()`.
  - `MainActivity` displays the explorer only after storage access is available.

- [ ] **Step 1: Add and run the failing shell audit mode**

Add mode `shell` to `tests/audit-port.sh`. It must assert `MainActivity.java` contains:
  - `REQ_STORAGE = 3107`;
  - `hasAllFilesAccess()`;
  - `openAllFilesSettings()`;
  - `onRequestPermissionsResult(`;
  - `Build.VERSION.SDK_INT >= 30`;
  - `Environment.isExternalStorageManager()`;
  - `Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION`;
  - `Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION`;
  - `requestPermissions(`;
  - `FilesPage.build(this)`;
  - no `->` and no `new [A-Za-z_][A-Za-z0-9_]*<>`.

Run: `bash /root/Aetherix-Explorer/tests/audit-port.sh shell`
Expected: FAIL because MainActivity is still the stub.

- [ ] **Step 2: Implement MainActivity permission gate**

Replace the stub Activity with:
  - a root `FrameLayout`;
  - `hasAllFilesAccess()` returning `Environment.isExternalStorageManager()` on API 30+ and `checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED` on API 26–29;
  - `openAllFilesSettings()` opening the API 30+ app-specific All-files action with package URI, falling back to the generic All-files action, then falling back to `requestPermissions(...)` for `READ_EXTERNAL_STORAGE` and `WRITE_EXTERNAL_STORAGE` on API 26–29;
  - a grant panel with a `TextView` explanation and a `Button` that calls `openAllFilesSettings()`;
  - `showExplorer()` removing all root views and adding `FilesPage.build(this)` with `MATCH_PARENT` layout params;
  - `onResume()` calling `showExplorer()` when access is granted, otherwise showing the grant panel;
  - `onRequestPermissionsResult(...)` rechecking access with request code `REQ_STORAGE`;
  - the same root inset-padding listener used by LatchKey's `applyInsets`.

- [ ] **Step 3: Verify shell audit and build**

Run: `bash /root/Aetherix-Explorer/tests/audit-port.sh shell && bash /root/Aetherix-Explorer/scripts/build-apk-nogradle.sh`
Expected: audit prints `OK: shell`; build succeeds.

### Task 5: Release docs, final audit, and installable export

**Files:**
- Modify: `/root/Aetherix-Explorer/README.md`
- Create: `/root/Aetherix-Explorer/docs/MANUAL_TEST_CHECKLIST.md`
- Modify: `/root/Aetherix-Explorer/tests/audit-port.sh`

**Interfaces:**
- Consumes: all previous tasks.
- Produces:
  - a final audit mode that runs all other modes;
  - a release directory at `/sdcard/Download/Aetherix-Explorer/releases/v1.0.0+1/` containing APK, source archive, `INSTALL.txt`, and `SHA256SUMS`;
  - a manual checklist covering every Review Focus item.

- [ ] **Step 1: Add and run the failing final audit mode**

Add mode `final` so it runs `scaffold`, `ui`, `files`, and `shell` checks, then asserts:
  - `docs/MANUAL_TEST_CHECKLIST.md` exists and contains the strings `API 26`, `unlistable`, `Rename`, `recursive`, and `CHUNK`;
  - README contains `Wayfarer`, `com.aetherix.explorer`, `MANAGE_EXTERNAL_STORAGE`, and `v1.0.0+1`;
  - release directory contains `Aetherix-Explorer-v1.0.0+1.apk`, `Aetherix-Explorer-v1.0.0+1-source.tar.gz`, `INSTALL.txt`, and `SHA256SUMS`.

Run: `bash /root/Aetherix-Explorer/tests/audit-port.sh final`
Expected: FAIL because docs/release artifacts are not complete.

- [ ] **Step 2: Write release documentation**

Write README with:
  - title `Wayfarer`, package `com.aetherix.explorer`, version `1.0.0+1`;
  - local-only scope and non-goals;
  - install steps including All-files access and the API 26–29 legacy permission path;
  - build commands;
  - verification commands;
  - Play-policy caveat for `MANAGE_EXTERNAL_STORAGE`.

Write `docs/MANUAL_TEST_CHECKLIST.md` with explicit steps for:
  - API 30+ All-files grant and API 26–29 runtime storage grant;
  - local locations and removable SD detection;
  - red disabled unlistable breadcrumbs;
  - selection/Open/double-tap;
  - file copy and recursive folder copy;
  - `Rename`, `Replace`, `Skip`, and `Cancel` on paste conflict;
  - file/folder delete confirmation;
  - large file copy using the 256 KiB `CHUNK`;
  - full-height scrollable browser.

- [ ] **Step 3: Build and publish final release**

Run: `bash /root/Aetherix-Explorer/scripts/build-apk-nogradle.sh`
Expected: build prints:
  - `APK: /root/Aetherix-Explorer/build/nogradle/Aetherix-Explorer-v1.0.0+1.apk`;
  - SHA-256;
  - `published: /sdcard/Download/Aetherix-Explorer/releases/v1.0.0+1`.

- [ ] **Step 4: Verify final artifact identity**

Run:
`bash /root/Aetherix-Explorer/tests/audit-port.sh final && /opt/android-sdk/build-tools/36.0.0/aapt2 dump badging /root/Aetherix-Explorer/build/nogradle/Aetherix-Explorer-v1.0.0+1.apk | rg 'package:' && (cd /sdcard/Download/Aetherix-Explorer/releases/v1.0.0+1 && sha256sum -c SHA256SUMS)`
Expected: `OK: final`; badging shows `name='com.aetherix.explorer' versionCode='1' versionName='1.0.0'`; checksum verification passes.

- [ ] **Step 5: Record the installed artifact for handoff**

Report the final APK path, its SHA-256, the release directory, and the manual checklist path. Do not push or install automatically unless the user asks.
