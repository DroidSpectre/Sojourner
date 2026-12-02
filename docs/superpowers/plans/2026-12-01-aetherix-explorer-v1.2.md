# Aetherix-Explorer v1.2 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add reversed form-fitting breadcrumbs, a Settings pane, themes, device-agnostic MainStorage, in-app activity logs, one-shot in-app clipboard, and List/Grid thumbnail views to Sojourner v1.2.

**Architecture:** Framework-only Android app with a mutable theme palette, process-lifetime state holders for the active pane/current folder/clipboard, an app-private TSV activity log, and a shared file browser that can render either a `ListView` or a `GridView` with cached framework-generated thumbnails.

**Tech Stack:** Android SDK 35, minSdk 26, Java 7-style source, framework-only APIs, SharedPreferences, aapt2/javac/D8/zipalign/apksigner, shell audit + JVM tests.

**Spec:** `/root/Aetherix-Explorer/docs/superpowers/specs/2026-12-01-aetherix-explorer-v1.2-design.md`

## Global Constraints

- Project: `/root/Aetherix-Explorer`; package `com.aetherix.explorer`; title `Sojourner`.
- Version: `1.2.0`, `versionCode=3`.
- No lambda expressions and no diamond operators.
- No AndroidX or third-party runtime libraries.
- `minSdkVersion=26`, `targetSdkVersion=35`; storage permission flow unchanged.
- No hardcoded `/storage/emulated/0/` string in Java sources.
- No key logging, no IME hooks, no key content, no file contents in logs.
- Clipboard remains in-app only; no `android.content.ClipboardManager`.
- Themes: `THEME_TEAL` default, `THEME_PURPLE`, `THEME_AMBER`.
- View modes: `list` default, `grid`.
- Release publishes APK + exact source snapshot + `INSTALL.txt` + `SHA256SUMS`; earlier releases immutable.
- Do not commit unless the user explicitly asks for this version.

## Review Focus

- State across recreate: current folder, active pane, and pending clipboard must survive theme/view-mode recreate; pinned by Task 1 `StateTest`.
- Hidden toggle must move to Settings only, with no duplicate path-row control; pinned by Task 3 `v12` audit.
- MainStorage must resolve through `Environment.getExternalStorageDirectory()` with no hardcoded path; pinned by Task 3 `v12` audit.
- Clipboard must be one-shot on successful paste and in-app only; pinned by Task 1 `StateTest` and Task 3 `v12` audit.
- Logs must never capture key events/content or file contents; pinned by Task 1 `AppLogTest` and Task 5 `v12` audit.

---

### Task 1: Version gate, state holders, palette, and log codec

**Files:**
- Modify: `next-version.properties`, `AndroidManifest.xml`
- Add: `android/app/src/main/java/com/aetherix/explorer/ExplorerState.java`
- Add: `android/app/src/main/java/com/aetherix/explorer/ClipboardStore.java`
- Add: `android/app/src/main/java/com/aetherix/explorer/ThemePalette.java`
- Add: `android/app/src/main/java/com/aetherix/explorer/AppLog.java`
- Add tests: `tests/StateTest.java`, `tests/AppLogTest.java`, `tests/ThemePaletteTest.java`
- Modify: `tests/audit-port.sh`

**Interfaces:**
- Consumes: v1.1 project/build layout.
- Produces:
  - `ExplorerState.showSettings`, `currentLocationKey`, `currentPath` static fields.
  - `ClipboardStore.get()`, `set(ClipboardItem)`, `clear()`.
  - `ClipboardItem` with `source`, `path`, `name`, `type`.
  - `ThemePalette.name(int)`, `accent(int)`, `accentDeep(int)`.
  - `AppLog.format(long timestamp, String category, String event, String message) -> String`.
  - `AppLog.sanitize(String) -> String`.

- [ ] **Step 1: Write failing JVM tests**

Create the three tests. Assert:
  - `ExplorerState` and `ClipboardStore` set/read/clear round-trip.
  - `AppLog.sanitize` replaces tabs/newlines and truncates at 500 chars;
    `format` produces four tab-separated fields.
  - `ThemePalette` has exactly teal/purple/amber names and the exact accent
    values `#2DD4BF`, `#9B7CFF`, `#FFB020`.

- [ ] **Step 2: Run tests to verify failure**

Run: `javac -d /tmp/opencode/v12-test tests/StateTest.java tests/AppLogTest.java tests/ThemePaletteTest.java && java -cp /tmp/opencode/v12-test StateTest`
Expected: FAIL because classes do not exist.

- [ ] **Step 3: Implement classes and version bump**

Set `versionCode=3`, `versionName=1.2.0` in properties and manifest. Implement the pure-Java state/palette/log formatting classes. `AppLog` file I/O can be added later; its format methods must be JVM-safe here.

- [ ] **Step 4: Run tests**

Run the Step 2 command and also `java -cp /tmp/opencode/v12-test AppLogTest && java -cp /tmp/opencode/v12-test ThemePaletteTest`.
Expected: all three print `OK`.

- [ ] **Step 5: Add and verify v12 audit mode**

Add mode `v12` with initial checks for version and the new class files. Run:
`bash /root/Aetherix-Explorer/tests/audit-port.sh v12`
Expected: `OK: v12`.

### Task 2: Mutable themes and MainActivity state/log start

**Files:**
- Modify: `Ui.java`, `MainActivity.java`, `tests/audit-port.sh`

**Interfaces:**
- Consumes: `ThemePalette` from Task 1.
- Produces:
  - `Ui.applyTheme(int themeId)`.
  - Mutable `Ui.ACCENT` and `Ui.ACCENT_DEEP`.
  - MainActivity applies saved theme before inflating and restores `ExplorerState.showSettings`.

- [ ] **Step 1: Add and run failing theme audit checks**

Extend `v12` mode to require `Ui.applyTheme(`, `Ui.ACCENT`, `sojourner_prefs`, `ExplorerState.showSettings`, and `app/start` with a static guard. Run:
`bash /root/Aetherix-Explorer/tests/audit-port.sh v12`
Expected: FAIL because Ui/MainActivity are unchanged.

- [ ] **Step 2: Implement Ui theme mutation**

Replace `static final int TEAL` dominant usage with mutable `ACCENT`/`ACCENT_DEEP`. Keep `RED` constant. Add `applyTheme(int)` using `ThemePalette` and persist to `sojourner_prefs` key `theme`. MainActivity calls `Ui.applyTheme(savedTheme)` in `onCreate` before `buildShell()`.

- [ ] **Step 3: Implement MainActivity state/start log**

Add static `loggedStart` guard; log `app/start` once per process. Save/restore `ExplorerState.showSettings` through `onSaveInstanceState`. Do not add key listeners.

- [ ] **Step 4: Verify audit and build**

Run: `bash /root/Aetherix-Explorer/tests/audit-port.sh v12 && OVERWRITE_RELEASE=1 bash /root/Aetherix-Explorer/scripts/build-apk-nogradle.sh`
Expected: audit OK; build succeeds.

### Task 3: Breadcrumbs, MainStorage, Settings, clipboard, and logs in FilesPage

**Files:**
- Modify: `FilesPage.java`, `AppLog.java`, `tests/audit-port.sh`

**Interfaces:**
- Consumes: `Ui.ACCENT`, `ExplorerState`, `ClipboardStore`, `AppLog`, `ThemePalette`.
- Produces:
  - `mainStoragePath() -> String`.
  - `buildSettingsPane() -> View`.
  - `setViewMode(String)` and `setTheme(int)` behavior through Settings.
  - `clearClipboard()`.
  - `viewLog()` / `clearLog()` in Settings.

- [ ] **Step 1: Add and run failing UI audit checks**

Extend `v12` mode to require:
  - no literal `/storage/emulated/0/` in `FilesPage.java`;
  - `mainStoragePath(` and `Environment.getExternalStorageDirectory()`;
  - `buildSettingsPane(`, `Open system permissions`, `Activity log`, `Clipboard`;
  - no `hiddenButton` in the path row and no `ClipboardManager`;
  - `ClipboardStore.clear()` in successful paste path;
  - `AppLog.log(` calls for nav/copy/trash/view/theme/hidden;
  - `ThemePalette.THEME_PURPLE` and `ThemePalette.THEME_AMBER`.

Run: `bash /root/Aetherix-Explorer/tests/audit-port.sh v12`
Expected: FAIL.

- [ ] **Step 2: Breadcrumbs and MainStorage**

Render breadcrumbs current-first with `WRAP_CONTENT`, 28dp height, 10.5sp text, 6dp padding. Remove the hidden button from the path row. Change MainStorage location to `mainStoragePath()` using `Environment.getExternalStorageDirectory().getAbsolutePath()`.

- [ ] **Step 3: Add Settings pane**

Add a rail `settings` item at the bottom. Selecting it swaps the pane to Settings: theme buttons, view mode buttons, permission status rows + Open system permissions button, hidden toggle, clipboard viewer/clear, activity-log view/clear. Restore from `ExplorerState.showSettings`. Theme/view-mode changes persist and call `activity.recreate()`.

- [ ] **Step 4: Wire one-shot clipboard and logging**

Replace instance clipboard with `ClipboardStore`. Clear only after `finish()` success. Log named events without key/file contents. Ensure no key listeners and no `ClipboardManager`.

- [ ] **Step 5: Verify audit and build**

Run: `bash /root/Aetherix-Explorer/tests/audit-port.sh v12 && OVERWRITE_RELEASE=1 bash /root/Aetherix-Explorer/scripts/build-apk-nogradle.sh`
Expected: audit OK; build succeeds.

### Task 4: List/Grid views and framework thumbnails

**Files:**
- Add: `ThumbnailCache.java`, `TileAdapter.java`
- Modify: `FilesPage.java`, `tests/audit-port.sh`

**Interfaces:**
- Consumes: `Ui.ACCENT`, `FileOps.entryType`.
- Produces:
  - `ThumbnailCache.get(File file, int sizeDp, android.widget.ImageView target)`.
  - `TileAdapter extends BaseAdapter`.
  - `view_mode` preference honored by FilesPage.

- [ ] **Step 1: Add and run failing grid audit checks**

Extend `v12` mode to require `GridView`, `TileAdapter`, `ThumbnailCache`, `ThumbnailUtils`, `BitmapFactory`, `view_mode`, and `runOnUiThread` in thumbnail posting. Run:
`bash /root/Aetherix-Explorer/tests/audit-port.sh v12`
Expected: FAIL.

- [ ] **Step 2: Implement ThumbnailCache**

Bounded LRU cache. Decode images with `BitmapFactory.inSampleSize`, videos with `ThumbnailUtils.createVideoThumbnail`, APK icons with `PackageManager`, other files/folders via generic icons. Decode on one background worker and post bitmaps to UI with generation checks.

- [ ] **Step 3: Implement TileAdapter and view switch**

Add `GridView` beside `ListView`, show one based on `view_mode`. Selection, double-tap, actions, and breadcrumbs must work identically. Update both adapters on selection/refresh.

- [ ] **Step 4: Verify audit and build**

Run: `bash /root/Aetherix-Explorer/tests/audit-port.sh v12 && OVERWRITE_RELEASE=1 bash /root/Aetherix-Explorer/scripts/build-apk-nogradle.sh`
Expected: audit OK; build succeeds.

### Task 5: Documentation, final audit, and release pair

**Files:**
- Modify: `README.md`, `CHANGELOG.md`, `VERSIONS.md`, `RELEASING.md`, `docs/TESTING.md`, `docs/MANUAL_TEST_CHECKLIST.md`, `docs/DECISIONS.md`
- Modify: `tests/audit-port.sh`

**Interfaces:**
- Consumes: all earlier tasks.
- Produces: v1.2 final audit, docs, APK/source release pair.

- [ ] **Step 1: Add and run failing final-v12 checks**

Extend `final` to include `v12`. Add audit checks for README/CHANGELOG/VERSIONS containing `1.2.0+3`, manual checklist containing `Theme`, `Grid`, `Activity log`, and no `ClipboardManager` in any Java source. Run:
`bash /root/Aetherix-Explorer/tests/audit-port.sh final`
Expected: FAIL.

- [ ] **Step 2: Update documentation**

Describe themes, List/Grid, Settings permissions, in-app log policy, one-shot clipboard, device-agnostic MainStorage, and reversed breadcrumbs. Add manual steps for each.

- [ ] **Step 3: Run full suite**

Run:
`bash /root/Aetherix-Explorer/tests/audit-port.sh final && javac -d /tmp/opencode/v12-test /root/Aetherix-Explorer/tests/StateTest.java /root/Aetherix-Explorer/tests/AppLogTest.java /root/Aetherix-Explorer/tests/ThemePaletteTest.java && java -cp /tmp/opencode/v12-test StateTest && java -cp /tmp/opencode/v12-test AppLogTest && java -cp /tmp/opencode/v12-test ThemePaletteTest`
Expected: all pass.

- [ ] **Step 4: Build and verify artifacts**

Run:
`bash /root/Aetherix-Explorer/scripts/build-apk-nogradle.sh && /opt/android-sdk/build-tools/36.0.0/aapt2 dump badging /root/Aetherix-Explorer/build/nogradle/Aetherix-Explorer-v1.2.0+3.apk | rg 'package:' && (cd /sdcard/Download/Aetherix-Explorer/releases/v1.2.0+3 && sha256sum -c SHA256SUMS)`
Expected: code 3/name 1.2.0; checksums pass; prior release directories unchanged.
